package hu.nye.progtech.rushhour.persistence;

/**
 * Egy játékos statisztikája: a neve és a megnyert játszmáinak száma.
 *
 * @param name a játékos neve
 * @param wins a győzelmei száma
 */
public record PlayerStats(String name, int wins) {
}
