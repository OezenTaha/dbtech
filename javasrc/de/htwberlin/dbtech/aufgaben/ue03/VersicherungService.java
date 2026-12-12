package de.htwberlin.dbtech.aufgaben.ue03;

/*
  @author Ingo Classen
 */

import de.htwberlin.dbtech.exceptions.DeckungsartExistiertNichtException;
import de.htwberlin.dbtech.exceptions.DeckungsartNichtRegelkonformException;
import de.htwberlin.dbtech.exceptions.DeckungsartPasstNichtZuProduktException;
import de.htwberlin.dbtech.exceptions.DeckungspreisNichtVorhandenException;
import de.htwberlin.dbtech.exceptions.UngueltigerDeckungsbetragException;
import de.htwberlin.dbtech.exceptions.VertragExistiertNichtException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.Period;

/**
 * Fachlogik fuer createDeckung.
 * Architektur: Service + DAO. Diese Klasse enthaelt keinen SQL-Code, sondern nur die
 * fachlichen Pruefungen. Jede Pruefung ist eine eigene kleine Methode, sodass
 * createDeckung den Ablauf wie eine Checkliste lesbar macht.
 */
public class VersicherungService implements IVersicherungService {
    private static final Logger L = LoggerFactory.getLogger(VersicherungService.class);
    private final IVersicherungDao dao;

    public VersicherungService() {
        this(new VersicherungDao());
    }

    /**
     * Erlaubt das Einsetzen eines anderen DAO, z. B. einer In-Memory-Variante zum Testen.
     */
    VersicherungService(IVersicherungDao dao) {
        this.dao = dao;
    }

    @Override
    public void setConnection(Connection connection) {
        dao.setConnection(connection);
    }

    @Override
    public void createDeckung(Integer vertragsId, Integer deckungsartId, BigDecimal deckungsbetrag) {
        L.info("vertragsId: " + vertragsId + ", deckungsartId: " + deckungsartId
                + ", deckungsbetrag: " + deckungsbetrag);

        Vertrag vertrag = holeVertrag(vertragsId);
        Deckungsart deckungsart = holeDeckungsart(deckungsartId);
        pruefeDeckungsartPasstZuProdukt(deckungsart, vertrag);
        Integer deckungsbetragId = holeDeckungsbetragId(deckungsartId, deckungsbetrag);
        pruefeDeckungspreisVorhanden(deckungsbetragId, vertrag, deckungsbetrag);
        pruefeAblehnungsregeln(deckungsartId, deckungsbetrag, vertrag);

        dao.insertDeckung(vertragsId, deckungsartId, deckungsbetrag);
        L.info("ende");
    }

    private Vertrag holeVertrag(Integer vertragsId) {
        return dao.findVertrag(vertragsId)
                .orElseThrow(() -> new VertragExistiertNichtException(vertragsId));
    }

    private Deckungsart holeDeckungsart(Integer deckungsartId) {
        return dao.findDeckungsart(deckungsartId)
                .orElseThrow(() -> new DeckungsartExistiertNichtException(deckungsartId));
    }

    private void pruefeDeckungsartPasstZuProdukt(Deckungsart deckungsart, Vertrag vertrag) {
        if (!deckungsart.passtZuProdukt(vertrag.produktId())) {
            throw new DeckungsartPasstNichtZuProduktException(deckungsart.produktId(), vertrag.produktId());
        }
    }

    private Integer holeDeckungsbetragId(Integer deckungsartId, BigDecimal deckungsbetrag) {
        return dao.findDeckungsbetragId(deckungsartId, deckungsbetrag)
                .orElseThrow(() -> new UngueltigerDeckungsbetragException(deckungsbetrag));
    }

    /**
     * Massgeblich ist der Preis, der zum Versicherungsbeginn gueltig ist.
     */
    private void pruefeDeckungspreisVorhanden(Integer deckungsbetragId, Vertrag vertrag, BigDecimal deckungsbetrag) {
        if (!dao.existiertDeckungspreis(deckungsbetragId, vertrag.versicherungsbeginn())) {
            throw new DeckungspreisNichtVorhandenException(deckungsbetrag);
        }
    }

    /**
     * Trifft irgendeine Regel der Deckungsart zu, wird die Deckung abgelehnt.
     */
    private void pruefeAblehnungsregeln(Integer deckungsartId, BigDecimal deckungsbetrag, Vertrag vertrag) {
        int alter = berechneAlterBeiVersicherungsbeginn(vertrag);
        boolean abgelehnt = dao.findAblehnungsregeln(deckungsartId).stream()
                .anyMatch(regel -> regel.trifftZu(deckungsbetrag, alter));
        if (abgelehnt) {
            throw new DeckungsartNichtRegelkonformException(deckungsartId);
        }
    }

    /**
     * Laut Test bezieht sich das Alter auf den Versicherungszeitraum, nicht auf heute.
     */
    private int berechneAlterBeiVersicherungsbeginn(Vertrag vertrag) {
        LocalDate geburtsdatum = dao.findGeburtsdatum(vertrag.kundeId());
        return Period.between(geburtsdatum, vertrag.versicherungsbeginn()).getYears();
    }
}
