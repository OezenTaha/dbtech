package de.htwberlin.dbtech.aufgaben.ue03;

import java.time.LocalDate;

/**
 * Datenbehaelter (DTO) fuer die fuer createDeckung relevanten Spalten eines Vertrags.
 */
public record Vertrag(Integer id, Integer produktId, Integer kundeId, LocalDate versicherungsbeginn) {
}
