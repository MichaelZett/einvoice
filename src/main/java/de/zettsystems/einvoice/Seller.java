package de.zettsystems.einvoice;

import java.util.Objects;

/**
 * The business issuing the invoice.
 *
 * @param address     name and address
 * @param taxNumber   tax number from the tax office (Steuernummer), may be empty if there is a VAT ID
 * @param vatId       VAT identification number (USt-IdNr.), may be empty if there is a tax number
 * @param bankAccount account for the payment
 */
public record Seller(Address address, String taxNumber, String vatId, BankAccount bankAccount) {
    /** Tidies the values up. */
    public Seller {
        Objects.requireNonNull(address, "address");
        taxNumber = Texts.singleLine(taxNumber);
        vatId = Texts.compact(vatId);
        Objects.requireNonNull(bankAccount, "bankAccount");
    }
}
