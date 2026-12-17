package de.zettsystems.einvoice;

import de.zettsystems.girocode.GiroCode;

import java.math.BigDecimal;
import java.util.Set;

/**
 * Account the invoice has to be paid to. The account holder is the seller.
 *
 * @param iban IBAN, spaces allowed
 * @param bic  BIC, may be empty within the EEA
 */
public record BankAccount(String iban, String bic) {
    private static final int IBAN_GROUP = 4;

    /** Removes spaces and converts to upper case. */
    public BankAccount {
        iban = Texts.compact(iban);
        bic = Texts.compact(bic);
    }

    boolean hasValidIban() {
        return !transferProblems().contains(GiroCode.Problem.IBAN_INVALID);
    }

    boolean hasValidBic() {
        return !transferProblems().contains(GiroCode.Problem.BIC_INVALID);
    }

    /** IBAN in groups of four as printed on paper. */
    String printedIban() {
        return iban.replaceAll("(.{" + IBAN_GROUP + "})(?!$)", "$1 ");
    }

    private Set<GiroCode.Problem> transferProblems() {
        return new GiroCode("-", iban, bic, BigDecimal.ONE, "").problems();
    }
}
