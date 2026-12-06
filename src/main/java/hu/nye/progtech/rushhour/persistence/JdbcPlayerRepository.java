package hu.nye.progtech.rushhour.persistence;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import hu.nye.progtech.rushhour.exception.PlayerDatabaseException;

/**
 * A játékosok és győzelmeik tárolása JDBC-vel (SQL-adatbázisban, pl. beágyazott H2-ben).
 * Minden művelet a saját kapcsolatát nyitja és zárja, minden lekérdezés {@link PreparedStatement}.
 */
public class JdbcPlayerRepository implements PlayerRepository {

    /** A játékosnév legnagyobb hossza (az oszlop mérete). */
    public static final int MAX_NAME_LENGTH = 255;

    private static final Logger LOGGER = LoggerFactory.getLogger(JdbcPlayerRepository.class);

    private static final String CREATE_TABLE = "CREATE TABLE IF NOT EXISTS players ("
            + "name VARCHAR(" + MAX_NAME_LENGTH + ") PRIMARY KEY, "
            + "wins INT NOT NULL)";
    private static final String INCREMENT_WINS = "UPDATE players SET wins = wins + 1 WHERE name = ?";
    private static final String INSERT_PLAYER = "INSERT INTO players (name, wins) VALUES (?, 1)";
    private static final String SELECT_WINS = "SELECT wins FROM players WHERE name = ?";
    private static final String SELECT_TOP = "SELECT name, wins FROM players ORDER BY wins DESC, name ASC LIMIT ?";

    private final String url;

    /**
     * Létrehozza a tárolót, és ha kell, a táblát is.
     *
     * @param url a JDBC URL, pl. {@code jdbc:h2:./rushhour-players} vagy {@code jdbc:h2:mem:teszt}
     * @throws PlayerDatabaseException ha az adatbázis nem nyitható meg
     */
    public JdbcPlayerRepository(String url) {
        this.url = Objects.requireNonNull(url, "url");
        createTable();
    }

    @Override
    public void recordWin(String playerName) {
        String name = validate(playerName);
        try (Connection connection = DriverManager.getConnection(url)) {
            connection.setAutoCommit(false);
            try {
                if (incrementWins(connection, name) == 0) {
                    insertPlayer(connection, name);
                }
                connection.commit();
            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }
            LOGGER.info("Győzelem rögzítve: {}", name);
        } catch (SQLException e) {
            throw new PlayerDatabaseException("A győzelem nem menthető az adatbázisba: " + e.getMessage(), e);
        }
    }

    @Override
    public int getWins(String playerName) {
        String name = validate(playerName);
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement statement = connection.prepareStatement(SELECT_WINS)) {
            statement.setString(1, name);
            try (ResultSet result = statement.executeQuery()) {
                return result.next() ? result.getInt("wins") : 0;
            }
        } catch (SQLException e) {
            throw new PlayerDatabaseException("A győzelmek száma nem kérdezhető le: " + e.getMessage(), e);
        }
    }

    @Override
    public List<PlayerStats> findTopPlayers(int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("A limit legalább 1 legyen: " + limit);
        }
        try (Connection connection = DriverManager.getConnection(url);
             PreparedStatement statement = connection.prepareStatement(SELECT_TOP)) {
            statement.setInt(1, limit);
            try (ResultSet result = statement.executeQuery()) {
                List<PlayerStats> players = new ArrayList<>();
                while (result.next()) {
                    players.add(new PlayerStats(result.getString("name"), result.getInt("wins")));
                }
                return players;
            }
        } catch (SQLException e) {
            throw new PlayerDatabaseException("A ranglista nem kérdezhető le: " + e.getMessage(), e);
        }
    }

    private void createTable() {
        try (Connection connection = DriverManager.getConnection(url);
             Statement statement = connection.createStatement()) {
            statement.execute(CREATE_TABLE);
            LOGGER.info("Játékosadatbázis megnyitva: {}", url);
        } catch (SQLException e) {
            throw new PlayerDatabaseException("Az adatbázis nem nyitható meg (" + url + "): " + e.getMessage(), e);
        }
    }

    private int incrementWins(Connection connection, String name) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INCREMENT_WINS)) {
            statement.setString(1, name);
            return statement.executeUpdate();
        }
    }

    private void insertPlayer(Connection connection, String name) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT_PLAYER)) {
            statement.setString(1, name);
            statement.executeUpdate();
        }
    }

    private String validate(String playerName) {
        if (playerName == null || playerName.isBlank()) {
            throw new PlayerDatabaseException("A játékos neve nem lehet üres.");
        }
        String name = playerName.trim();
        if (name.length() > MAX_NAME_LENGTH) {
            throw new PlayerDatabaseException("A játékos neve legfeljebb " + MAX_NAME_LENGTH + " karakter lehet.");
        }
        return name;
    }
}
