package de.zettsystems.einvoice;

import java.math.BigDecimal;

/**
 * Sum of all items that are taxed the same way.
 *
 * @param vat       taxation
 * @param netAmount sum of the net amounts
 * @param vatAmount VAT on that sum, rounded half up to cents
 */
public record VatSubtotal(Vat vat, BigDecimal netAmount, BigDecimal vatAmount) {
}
