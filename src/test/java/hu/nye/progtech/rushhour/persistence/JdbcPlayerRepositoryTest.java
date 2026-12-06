package hu.nye.progtech.rushhour.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import hu.nye.progtech.rushhour.exception.PlayerDatabaseException;

class JdbcPlayerRepositoryTest {

    @TempDir
    Path directory;

    /** Minden teszt saját, a kapcsolatok lezárása után is megmaradó memóriabeli adatbázist kap. */
    private static String memoryUrl() {
        return "jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1";
    }

    @Test
    void unknownPlayerHasNoWins() {
        JdbcPlayerRepository repository = new JdbcPlayerRepository(memoryUrl());

        assertEquals(0, repository.getWins("Anna"));
    }

    @Test
    void firstWinInsertsTheNewPlayer() {
        JdbcPlayerRepository repository = new JdbcPlayerRepository(memoryUrl());

        repository.recordWin("Anna");

        assertEquals(1, repository.getWins("Anna"));
        assertEquals(List.of(new PlayerStats("Anna", 1)), repository.findTopPlayers(10));
    }

    @Test
    void everyFurtherWinIncrementsTheCounter() {
        JdbcPlayerRepository repository = new JdbcPlayerRepository(memoryUrl());

        repository.recordWin("Anna");
        repository.recordWin("Anna");
        repository.recordWin("Anna");

        assertEquals(3, repository.getWins("Anna"));
        assertEquals(1, repository.findTopPlayers(10).size());
    }

    @Test
    void playersAreCountedSeparately() {
        JdbcPlayerRepository repository = new JdbcPlayerRepository(memoryUrl());

        repository.recordWin("Anna");
        repository.recordWin("Béla");
        repository.recordWin("Béla");

        assertEquals(1, repository.getWins("Anna"));
        assertEquals(2, repository.getWins("Béla"));
    }

    @Test
    void surroundingWhitespaceInTheNameIsIgnored() {
        JdbcPlayerRepository repository = new JdbcPlayerRepository(memoryUrl());

        repository.recordWin("  Anna ");

        assertEquals(1, repository.getWins("Anna"));
    }

    @Test
    void namesWithQuotesAreStoredAsPlainText() {
        JdbcPlayerRepository repository = new JdbcPlayerRepository(memoryUrl());
        String name = "Robert'); DROP TABLE players;--";

        repository.recordWin(name);

        assertEquals(1, repository.getWins(name));
        assertEquals(1, repository.findTopPlayers(10).size());
    }

    @Test
    void topPlayersAreOrderedByWinsThenByName() {
        JdbcPlayerRepository repository = new JdbcPlayerRepository(memoryUrl());
        repository.recordWin("Zoli");
        repository.recordWin("Béla");
        repository.recordWin("Anna");
        repository.recordWin("Anna");
        repository.recordWin("Zoli");
        repository.recordWin("Csaba");

        List<PlayerStats> top = repository.findTopPlayers(10);

        assertEquals(List.of(new PlayerStats("Anna", 2), new PlayerStats("Zoli", 2),
                new PlayerStats("Béla", 1), new PlayerStats("Csaba", 1)), top);
    }

    @Test
    void topPlayersAreLimited() {
        JdbcPlayerRepository repository = new JdbcPlayerRepository(memoryUrl());
        repository.recordWin("Anna");
        repository.recordWin("Anna");
        repository.recordWin("Béla");

        assertEquals(List.of(new PlayerStats("Anna", 2)), repository.findTopPlayers(1));
    }

    @Test
    void topPlayersOfAnEmptyDatabaseIsEmpty() {
        JdbcPlayerRepository repository = new JdbcPlayerRepository(memoryUrl());

        assertTrue(repository.findTopPlayers(10).isEmpty());
    }

    @Test
    void limitMustBePositive() {
        JdbcPlayerRepository repository = new JdbcPlayerRepository(memoryUrl());

        assertThrows(IllegalArgumentException.class, () -> repository.findTopPlayers(0));
    }

    @Test
    void blankOrMissingNamesAreRejected() {
        JdbcPlayerRepository repository = new JdbcPlayerRepository(memoryUrl());

        assertThrows(PlayerDatabaseException.class, () -> repository.recordWin(null));
        assertThrows(PlayerDatabaseException.class, () -> repository.recordWin("   "));
        assertThrows(PlayerDatabaseException.class, () -> repository.getWins(""));
        assertTrue(repository.findTopPlayers(10).isEmpty());
    }

    @Test
    void tooLongNamesAreRejected() {
        JdbcPlayerRepository repository = new JdbcPlayerRepository(memoryUrl());
        String tooLong = "x".repeat(JdbcPlayerRepository.MAX_NAME_LENGTH + 1);

        PlayerDatabaseException e = assertThrows(PlayerDatabaseException.class, () -> repository.recordWin(tooLong));

        assertTrue(e.getMessage().contains("legfeljebb"), e.getMessage());
    }

    @Test
    void nameOfMaximumLengthIsAccepted() {
        JdbcPlayerRepository repository = new JdbcPlayerRepository(memoryUrl());
        String longest = "x".repeat(JdbcPlayerRepository.MAX_NAME_LENGTH);

        repository.recordWin(longest);

        assertEquals(1, repository.getWins(longest));
    }

    @Test
    void dataSurvivesRestartingTheApplication() {
        String url = "jdbc:h2:" + directory.resolve("players");
        new JdbcPlayerRepository(url).recordWin("Anna");

        JdbcPlayerRepository afterRestart = new JdbcPlayerRepository(url);
        afterRestart.recordWin("Anna");

        assertEquals(2, afterRestart.getWins("Anna"));
    }

    @Test
    void openingTheSameDatabaseAgainKeepsTheTable() {
        String url = memoryUrl();
        new JdbcPlayerRepository(url).recordWin("Anna");

        JdbcPlayerRepository second = new JdbcPlayerRepository(url);

        assertEquals(1, second.getWins("Anna"));
    }

    @Test
    void unreachableDatabaseIsReportedWhenOpening() {
        PlayerDatabaseException e = assertThrows(PlayerDatabaseException.class,
                () -> new JdbcPlayerRepository("jdbc:nincsilyen:valami"));

        assertTrue(e.getMessage().contains("nem nyitható meg"), e.getMessage());
    }

    @Test
    void failingQueriesAreReportedAsDatabaseErrors() throws SQLException {
        String url = memoryUrl();
        JdbcPlayerRepository repository = new JdbcPlayerRepository(url);
        try (Connection connection = DriverManager.getConnection(url);
             Statement statement = connection.createStatement()) {
            statement.execute("DROP TABLE players");
        }

        assertThrows(PlayerDatabaseException.class, () -> repository.recordWin("Anna"));
        assertThrows(PlayerDatabaseException.class, () -> repository.getWins("Anna"));
        assertThrows(PlayerDatabaseException.class, () -> repository.findTopPlayers(10));
    }
}
