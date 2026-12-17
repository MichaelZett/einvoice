package de.zettsystems.einvoice;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Format of VAT identification numbers. Whether a number has been issued only the tax authorities can tell. */
final class VatIds {
    private static final Pattern GERMAN = Pattern.compile("DE\\d{9}");
    private static final Pattern GENERAL = Pattern.compile("[A-Z]{2}[A-Z0-9+*]{2,13}");
    private static final Set<String> COUNTRIES = Set.of(Locale.getISOCountries());
    /** Greece and Northern Ireland do not use their ISO 3166 codes. */
    private static final Set<String> SPECIAL_PREFIXES = Set.of("EL", "XI");

    private VatIds() {
    }

    static boolean isValid(String vatId) {
        if (!GENERAL.matcher(vatId).matches()) {
            return false;
        }
        String prefix = vatId.substring(0, 2);
        return prefix.equals(Address.GERMANY)
                ? GERMAN.matcher(vatId).matches()
                : COUNTRIES.contains(prefix) || SPECIAL_PREFIXES.contains(prefix);
    }
}
