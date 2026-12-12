package de.htwberlin.dbtech.aufgaben.ue03;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Data Access Object: kapselt saemtlichen SQL-Code fuer den VersicherungService.
 * Der Service selbst enthaelt nur noch Fachlogik.
 */
public interface IVersicherungDao {

    void setConnection(Connection connection);

    Optional<Vertrag> findVertrag(Integer vertragsId);

    Optional<Deckungsart> findDeckungsart(Integer deckungsartId);

    /**
     * Liefert die ID des Deckungsbetrag-Datensatzes, falls der Betrag fuer die Deckungsart angeboten wird.
     */
    Optional<Integer> findDeckungsbetragId(Integer deckungsartId, BigDecimal deckungsbetrag);

    /**
     * Gibt es fuer den Deckungsbetrag einen Preis, der zum Stichtag gueltig ist?
     */
    boolean existiertDeckungspreis(Integer deckungsbetragId, LocalDate stichtag);

    List<Ablehnungsregel> findAblehnungsregeln(Integer deckungsartId);

    LocalDate findGeburtsdatum(Integer kundeId);

    void insertDeckung(Integer vertragsId, Integer deckungsartId, BigDecimal deckungsbetrag);
}
