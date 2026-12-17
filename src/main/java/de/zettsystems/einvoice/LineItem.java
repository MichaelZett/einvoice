package de.zettsystems.einvoice;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * One item of an invoice.
 *
 * @param name        what was sold, one line
 * @param description further details, may have several lines or be empty
 * @param quantity    quantity with at most four decimals, negative for a reduction
 * @param unit        unit of the quantity
 * @param unitPrice   net price per unit in euros with at most four decimals
 * @param vat         taxation
 */
public record LineItem(String name, String description, BigDecimal quantity, Unit unit, BigDecimal unitPrice, Vat vat) {
    private static final int MAX_DECIMALS = 4;

    /** Tidies the texts up: no repeated spaces and no empty lines. */
    public LineItem {
        name = Texts.singleLine(name);
        description = Texts.multiLine(description);
        Objects.requireNonNull(quantity, "quantity");
        Objects.requireNonNull(unit, "unit");
        Objects.requireNonNull(unitPrice, "unitPrice");
        Objects.requireNonNull(vat, "vat");
    }

    /**
     * Net amount, rounded half up to cents.
     *
     * @return quantity times unit price
     */
    public BigDecimal netAmount() {
        return quantity.multiply(unitPrice).setScale(Invoice.MONEY_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Checks this item on its own, e.g. to mark a row in a form.
     *
     * @return all problems found, empty if the item is valid
     */
    public Set<InvoiceProblem> problems() {
        Set<InvoiceProblem> problems = EnumSet.noneOf(InvoiceProblem.class);
        if (name.isEmpty()) {
            problems.add(InvoiceProblem.ITEM_NAME_MISSING);
        }
        if (quantity.signum() == 0 || hasTooManyDecimals(quantity)) {
            problems.add(InvoiceProblem.ITEM_QUANTITY_INVALID);
        }
        if (unitPrice.signum() < 0 || hasTooManyDecimals(unitPrice)) {
            problems.add(InvoiceProblem.ITEM_PRICE_INVALID);
        }
        if (!vat.hasValidPercent()) {
            problems.add(InvoiceProblem.ITEM_VAT_RATE_INVALID);
        }
        if (vat.lacksReason()) {
            problems.add(InvoiceProblem.ITEM_EXEMPTION_REASON_MISSING);
        }
        return Collections.unmodifiableSet(problems);
    }

    private static boolean hasTooManyDecimals(BigDecimal value) {
        return value.stripTrailingZeros().scale() > MAX_DECIMALS;
    }
}
