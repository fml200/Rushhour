package hu.nye.progtech.rushhour.ui.command;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;

import hu.nye.progtech.rushhour.exception.PlayerDatabaseException;
import hu.nye.progtech.rushhour.persistence.PlayerStats;

class ScoresCommandTest {

    private final CommandFixture fixture = new CommandFixture();
    private final ScoresCommand command = new ScoresCommand();

    @Test
    void listsThePlayersInTheOrderTheRepositoryReturnsThem() {
        when(fixture.players.findTopPlayers(10))
                .thenReturn(List.of(new PlayerStats("Anna", 5), new PlayerStats("Béla", 2)));

        fixture.run(command, "scores");

        String output = fixture.output();
        assertTrue(output.contains("Ranglista:"), output);
        assertTrue(output.indexOf("Anna") < output.indexOf("Béla"), output);
        assertTrue(output.contains(" 1. Anna"), output);
        assertTrue(output.contains("5 győzelem"), output);
        assertTrue(output.contains(" 2. Béla"), output);
    }

    @Test
    void tellsIfNobodyHasWonYet() {
        when(fixture.players.findTopPlayers(10)).thenReturn(List.of());

        fixture.run(command, "scores");

        String output = fixture.output();
        assertTrue(output.contains("Még nincs mentett győzelem."), output);
        assertFalse(output.contains("Ranglista:"), output);
    }

    @Test
    void databaseErrorsAreLeftToTheGameLoopToReport() {
        when(fixture.players.findTopPlayers(10)).thenThrow(new PlayerDatabaseException("nincs kapcsolat"));

        assertThrows(PlayerDatabaseException.class, () -> fixture.run(command, "scores"));
    }

    @Test
    void isAvailableInEveryPhase() {
        assertTrue(command.isAllowedIn(GamePhase.PLAYING));
        assertTrue(command.isAllowedIn(GamePhase.FINISHED));
    }
}
