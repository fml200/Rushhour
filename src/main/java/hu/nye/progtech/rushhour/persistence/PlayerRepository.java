package hu.nye.progtech.rushhour.persistence;

import java.util.List;

/**
 * A játékosok és győzelmeik tárolása. Interfész, hogy a játék a konkrét adatbázis nélkül,
 * például Mockito mockkal is tesztelhető legyen.
 */
public interface PlayerRepository {

    /**
     * Eggyel növeli a játékos győzelmeinek számát; ha a játékos még nem szerepel, felveszi 1 győzelemmel.
     *
     * @param playerName a nyertes játékos neve
     * @throws hu.nye.progtech.rushhour.exception.PlayerDatabaseException ha a név érvénytelen,
     *                                                                     vagy az adatbázis nem elérhető
     */
    void recordWin(String playerName);

    /**
     * A játékos győzelmeinek száma.
     *
     * @param playerName a játékos neve
     * @return a győzelmek száma, ismeretlen játékosnál 0
     * @throws hu.nye.progtech.rushhour.exception.PlayerDatabaseException ha az adatbázis nem elérhető
     */
    int getWins(String playerName);

    /**
     * A legtöbb győzelemmel rendelkező játékosok, győzelmek szerint csökkenő, azon belül név szerinti sorrendben.
     *
     * @param limit legfeljebb ennyi játékos kerül a listába (legalább 1)
     * @throws hu.nye.progtech.rushhour.exception.PlayerDatabaseException ha az adatbázis nem elérhető
     */
    List<PlayerStats> findTopPlayers(int limit);
}
