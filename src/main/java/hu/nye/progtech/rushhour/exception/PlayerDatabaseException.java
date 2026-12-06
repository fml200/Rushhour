package hu.nye.progtech.rushhour.exception;

/** A játékosok adatbázisa nem elérhető, vagy a művelet nem hajtható végre rajta. */
public class PlayerDatabaseException extends GameException {

    private static final long serialVersionUID = 1L;

    public PlayerDatabaseException(String message) {
        super(message);
    }

    public PlayerDatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
