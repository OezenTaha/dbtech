package de.htwberlin.dbtech.aufgaben.ue03;

import de.htwberlin.dbtech.exceptions.DataException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC-Implementierung des DAO.
 * Die Fachmethoden bestehen nur aus SQL + Abbildung einer Zeile auf ein Objekt.
 * Der wiederkehrende JDBC-Code (Statement vorbereiten, ResultSet durchlaufen,
 * Ressourcen schliessen, SQLException umwandeln) steckt in den Hilfsmethoden unten.
 * Die Connection wird von aussen gesetzt und hier nicht geschlossen.
 */
public class VersicherungDao implements IVersicherungDao {
    private static final Logger L = LoggerFactory.getLogger(VersicherungDao.class);
    private Connection connection;

    @Override
    public void setConnection(Connection connection) {
        this.connection = connection;
    }

    // ---------------------------------------------------------------- Fachmethoden

    @Override
    public Optional<Vertrag> findVertrag(Integer vertragsId) {
        String sql = "select ID, Produkt_FK, Kunde_FK, Versicherungsbeginn from Vertrag where ID = ?";
        return queryOne(sql, rs -> new Vertrag(
                rs.getInt("ID"),
                rs.getInt("Produkt_FK"),
                rs.getInt("Kunde_FK"),
                rs.getDate("Versicherungsbeginn").toLocalDate()), vertragsId);
    }

    @Override
    public Optional<Deckungsart> findDeckungsart(Integer deckungsartId) {
        String sql = "select ID, Produkt_FK from Deckungsart where ID = ?";
        return queryOne(sql, rs -> new Deckungsart(rs.getInt("ID"), rs.getInt("Produkt_FK")), deckungsartId);
    }

    @Override
    public Optional<Integer> findDeckungsbetragId(Integer deckungsartId, BigDecimal deckungsbetrag) {
        String sql = "select ID from Deckungsbetrag where Deckungsart_FK = ? and Deckungsbetrag = ?";
        return queryOne(sql, rs -> rs.getInt("ID"), deckungsartId, deckungsbetrag);
    }

    @Override
    public boolean existiertDeckungspreis(Integer deckungsbetragId, LocalDate stichtag) {
        String sql = "select ID from Deckungspreis "
                + "where Deckungsbetrag_FK = ? and ? between Gueltig_Von and Gueltig_Bis";
        return queryOne(sql, rs -> rs.getInt("ID"), deckungsbetragId, Date.valueOf(stichtag)).isPresent();
    }

    @Override
    public List<Ablehnungsregel> findAblehnungsregeln(Integer deckungsartId) {
        String sql = "select R_Betrag, R_Alter from Ablehnungsregel where Deckungsart_FK = ? order by LfdNr";
        return query(sql, rs -> new Ablehnungsregel(rs.getString("R_Betrag"), rs.getString("R_Alter")),
                deckungsartId);
    }

    @Override
    public LocalDate findGeburtsdatum(Integer kundeId) {
        String sql = "select Geburtsdatum from Kunde where ID = ?";
        return queryOne(sql, rs -> rs.getDate("Geburtsdatum").toLocalDate(), kundeId)
                .orElseThrow(() -> new DataException("Kein Geburtsdatum fuer Kunde " + kundeId));
    }

    @Override
    public void insertDeckung(Integer vertragsId, Integer deckungsartId, BigDecimal deckungsbetrag) {
        String sql = "insert into Deckung (Vertrag_FK, Deckungsart_FK, Deckungsbetrag) values (?, ?, ?)";
        update(sql, vertragsId, deckungsartId, deckungsbetrag);
    }

    // ---------------------------------------------------------------- JDBC-Hilfsmethoden

    /**
     * Bildet die aktuelle Zeile eines ResultSets auf ein Objekt ab.
     */
    @FunctionalInterface
    private interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    private <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
        try (PreparedStatement ps = prepare(sql, params);
             ResultSet rs = ps.executeQuery()) {
            List<T> ergebnis = new ArrayList<>();
            while (rs.next()) {
                ergebnis.add(mapper.map(rs));
            }
            return ergebnis;
        } catch (SQLException e) {
            L.error("", e);
            throw new DataException(e);
        }
    }

    private <T> Optional<T> queryOne(String sql, RowMapper<T> mapper, Object... params) {
        return query(sql, mapper, params).stream().findFirst();
    }

    private void update(String sql, Object... params) {
        try (PreparedStatement ps = prepare(sql, params)) {
            ps.executeUpdate();
        } catch (SQLException e) {
            L.error("", e);
            throw new DataException(e);
        }
    }

    private PreparedStatement prepare(String sql, Object... params) throws SQLException {
        PreparedStatement ps = useConnection().prepareStatement(sql);
        try {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            return ps;
        } catch (SQLException e) {
            ps.close();
            throw e;
        }
    }

    private Connection useConnection() {
        if (connection == null) {
            throw new DataException("Connection not set");
        }
        return connection;
    }
}
