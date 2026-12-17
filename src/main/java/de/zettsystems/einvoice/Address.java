package de.zettsystems.einvoice;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Name and postal address. Line breaks and repeated spaces become one space.
 *
 * @param name           name of the person or company
 * @param additionalLine second line such as a department or contact person, may be empty
 * @param street         street and number
 * @param postalCode     postal code, five digits in Germany, may be empty elsewhere
 * @param city           city
 * @param country        two-letter ISO 3166 code such as {@code DE}
 */
public record Address(String name, String additionalLine, String street, String postalCode, String city, String country) {
    static final String GERMANY = "DE";
    private static final Pattern GERMAN_POSTAL_CODE = Pattern.compile("\\d{5}");
    private static final Set<String> COUNTRIES = Set.of(Locale.getISOCountries());

    /** Tidies the values up, see the class description. */
    public Address {
        name = Texts.singleLine(name);
        additionalLine = Texts.singleLine(additionalLine);
        street = Texts.singleLine(street);
        postalCode = Texts.singleLine(postalCode);
        city = Texts.singleLine(city);
        country = Texts.compact(country);
    }

    /**
     * An address in Germany without an additional line.
     *
     * @param name       name of the person or company
     * @param street     street and number
     * @param postalCode postal code, five digits
     * @param city       city
     * @return the address
     */
    public static Address german(String name, String street, String postalCode, String city) {
        return new Address(name, "", street, postalCode, city, GERMANY);
    }

    boolean isComplete() {
        return !name.isEmpty() && !street.isEmpty() && !city.isEmpty();
    }

    boolean hasValidCountry() {
        return COUNTRIES.contains(country);
    }

    boolean hasValidPostalCode() {
        return !Objects.equals(country, GERMANY) || GERMAN_POSTAL_CODE.matcher(postalCode).matches();
    }

    /** Lines as printed on a letter; the country only appears on letters abroad. */
    List<String> linesSeenFrom(String otherCountry) {
        List<String> lines = new ArrayList<>(List.of(name, additionalLine, street, (postalCode + " " + city).trim()));
        if (!country.equals(otherCountry)) {
            lines.add(Locale.of("", country).getDisplayCountry(Locale.GERMANY).toUpperCase(Locale.GERMANY));
        }
        lines.removeIf(String::isEmpty);
        return List.copyOf(lines);
    }
}
