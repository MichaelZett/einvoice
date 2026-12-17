package de.zettsystems.einvoice;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * How an item is taxed. Use one of the factory methods.
 *
 * @param category        kind of taxation
 * @param percent         VAT rate in percent, e.g. 19; zero unless the category is {@link Category#STANDARD}
 * @param exemptionReason text explaining why there is no VAT, empty for {@link Category#STANDARD}
 */
public record Vat(Category category, BigDecimal percent, String exemptionReason) {
    private static final int MAX_DECIMALS = 2;
    private static final BigDecimal ONE_HUNDRED = BigDecimal.valueOf(100);

    /** Kind of taxation. */
    public enum Category {
        /** VAT is charged at a rate above zero. */
        STANDARD("S"),
        /** Exempt from VAT, also for small businesses. */
        EXEMPT("E"),
        /** The buyer owes the VAT. */
        REVERSE_CHARGE("AE");

        /** Code from UNTDID 5305, used in the XML. */
        private final String code;

        Category(String code) {
            this.code = code;
        }

        String code() {
            return code;
        }
    }

    /** Tidies the values up, so that 19 and 19.0 percent are the same. */
    public Vat {
        Objects.requireNonNull(category, "category");
        percent = percent.stripTrailingZeros();
        exemptionReason = Texts.singleLine(exemptionReason);
    }

    /**
     * VAT at the given rate.
     *
     * @param percent rate in percent, e.g. 19 or 7
     * @return the taxation
     */
    public static Vat percent(BigDecimal percent) {
        return new Vat(Category.STANDARD, percent, "");
    }

    /**
     * VAT at the given rate.
     *
     * @param percent rate in percent, e.g. 19 or 7
     * @return the taxation
     */
    public static Vat percent(int percent) {
        return percent(BigDecimal.valueOf(percent));
    }

    /**
     * Exempt from VAT.
     *
     * @param reason text for the invoice, e.g. {@code Umsatzsteuerfrei nach § 4 Nr. 21 UStG}
     * @return the taxation
     */
    public static Vat exempt(String reason) {
        return new Vat(Category.EXEMPT, BigDecimal.ZERO, reason);
    }

    /**
     * Small business without VAT (Kleinunternehmer, § 19 UStG).
     *
     * @return the taxation
     */
    public static Vat smallBusiness() {
        return exempt("Umsatzsteuerfrei nach § 19 UStG (Kleinunternehmer)");
    }

    /**
     * The buyer owes the VAT (§ 13b UStG), typical for services to companies in other EU countries.
     *
     * @return the taxation
     */
    public static Vat reverseCharge() {
        return new Vat(Category.REVERSE_CHARGE, BigDecimal.ZERO, "Steuerschuldnerschaft des Leistungsempfängers");
    }

    boolean hasValidPercent() {
        if (category != Category.STANDARD) {
            return percent.signum() == 0;
        }
        return percent.signum() > 0 && percent.compareTo(ONE_HUNDRED) <= 0 && percent.scale() <= MAX_DECIMALS;
    }

    boolean lacksReason() {
        return category != Category.STANDARD && exemptionReason.isEmpty();
    }
}
