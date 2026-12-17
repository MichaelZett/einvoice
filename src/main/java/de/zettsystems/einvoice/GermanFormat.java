package de.zettsystems.einvoice;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** German notation for the printed invoice. Independent of the locale data, which a reduced Java runtime may lack. */
final class GermanFormat {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.ROOT);
    private static final String MONEY_PATTERN = "#,##0.00 €";
    /** Unit prices may have up to four decimals. */
    private static final String PRICE_PATTERN = "#,##0.00## €";
    private static final String NUMBER_PATTERN = "#,##0.####";

    private GermanFormat() {
    }

    static String money(BigDecimal value) {
        return format(MONEY_PATTERN, value);
    }

    static String price(BigDecimal value) {
        return format(PRICE_PATTERN, value);
    }

    static String percent(BigDecimal percent) {
        return format(NUMBER_PATTERN, percent) + " %";
    }

    static String quantity(BigDecimal quantity, Unit unit) {
        return format(NUMBER_PATTERN, quantity) + " " + unit.germanName(quantity.abs().compareTo(BigDecimal.ONE) == 0);
    }

    static String date(LocalDate date) {
        return DATE.format(date);
    }

    static String period(ServicePeriod period) {
        return period.isSingleDay()
                ? "Leistungsdatum: " + date(period.start())
                : "Leistungszeitraum: " + date(period.start()) + " – " + date(period.end());
    }

    /** DecimalFormat is not thread-safe, hence a new one for every call. */
    private static String format(String pattern, BigDecimal value) {
        DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.ROOT);
        symbols.setDecimalSeparator(',');
        symbols.setGroupingSeparator('.');
        return new DecimalFormat(pattern, symbols).format(value);
    }
}
