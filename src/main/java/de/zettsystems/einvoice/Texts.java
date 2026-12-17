package de.zettsystems.einvoice;

import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** Tidies texts up the same way for the printed invoice and its XML. */
final class Texts {
    private static final Pattern BLANKS = Pattern.compile("[\\s\\p{Z}\\p{Cntrl}]+");

    private Texts() {
    }

    /** Line breaks and repeated spaces become one space. */
    static String singleLine(String value) {
        return BLANKS.matcher(value).replaceAll(" ").trim();
    }

    /** Keeps line breaks, but drops empty lines. */
    static String multiLine(String value) {
        return value.lines().map(Texts::singleLine).filter(line -> !line.isEmpty()).collect(Collectors.joining("\n"));
    }

    /** For identifiers: no spaces, upper case. */
    static String compact(String value) {
        return BLANKS.matcher(value).replaceAll("").toUpperCase(Locale.ROOT);
    }
}
