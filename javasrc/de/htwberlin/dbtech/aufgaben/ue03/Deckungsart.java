package de.htwberlin.dbtech.aufgaben.ue03;

/**
 * Datenbehaelter (DTO) fuer eine Deckungsart.
 */
public record Deckungsart(Integer id, Integer produktId) {

    public boolean passtZuProdukt(Integer produktId) {
        return this.produktId.equals(produktId);
    }
}
