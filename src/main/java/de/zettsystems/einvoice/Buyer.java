package de.zettsystems.einvoice;

import java.util.Objects;

/**
 * The company or private person receiving the invoice.
 *
 * @param address name and address
 * @param vatId   VAT identification number (USt-IdNr.), empty for private persons and if not needed
 */
public record Buyer(Address address, String vatId) {
    /** Tidies the values up. */
    public Buyer {
        Objects.requireNonNull(address, "address");
        vatId = Texts.compact(vatId);
    }

    /**
     * A buyer without VAT ID.
     *
     * @param address name and address
     */
    public Buyer(Address address) {
        this(address, "");
    }
}
