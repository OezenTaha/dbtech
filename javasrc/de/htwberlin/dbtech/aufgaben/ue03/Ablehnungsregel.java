package de.htwberlin.dbtech.aufgaben.ue03;

import java.math.BigDecimal;

/**
 * Eine Zeile der Tabelle Ablehnungsregel inkl. Auswertung (Interpreter).
 * Eine Regel besteht aus zwei Bedingungen (R_Betrag, R_Alter) der Form "RelOp Wert",
 * z. B. "&gt;= 300000". "- -" bedeutet: Bedingung spielt keine Rolle.
 * Die Regel trifft zu, wenn beide Bedingungen zutreffen.
 */
public record Ablehnungsregel(String rBetrag, String rAlter) {

    private static final String KEINE_BEDINGUNG = "-";

    public boolean trifftZu(BigDecimal deckungsbetrag, int alter) {
        return pruefeRegelbestandteil(deckungsbetrag, rBetrag)
                && pruefeRegelbestandteil(BigDecimal.valueOf(alter), rAlter);
    }

    static boolean pruefeRegelbestandteil(BigDecimal wert, String bedingung) {
        String[] teile = bedingung.trim().split("\\s+");
        String relOp = teile[0];
        if (KEINE_BEDINGUNG.equals(relOp)) {
            return true;
        }
        return vergleiche(wert, relOp, new BigDecimal(teile[1]));
    }

    private static boolean vergleiche(BigDecimal wert, String relOp, BigDecimal regelwert) {
        int vergleich = wert.compareTo(regelwert);
        return switch (relOp) {
            case "=" -> vergleich == 0;
            case "!=" -> vergleich != 0;
            case "<" -> vergleich < 0;
            case "<=" -> vergleich <= 0;
            case ">" -> vergleich > 0;
            case ">=" -> vergleich >= 0;
            default -> throw new IllegalArgumentException("Unbekannter Vergleichsoperator: " + relOp);
        };
    }
}
