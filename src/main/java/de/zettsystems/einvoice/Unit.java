package de.zettsystems.einvoice;

/** Unit in which the quantity of an item is measured. */
public enum Unit {
    /** Hours. */
    HOUR("HUR", "Stunde", "Stunden"),
    /** Days. */
    DAY("DAY", "Tag", "Tage"),
    /** Months. */
    MONTH("MON", "Monat", "Monate"),
    /** Pieces. */
    PIECE("H87", "Stück", "Stück"),
    /** Lump sums. */
    LUMP_SUM("LS", "Pauschale", "Pauschalen"),
    /** Kilometres. */
    KILOMETRE("KMT", "km", "km");

    /** Code from UN/ECE Recommendation 20, used in the XML. */
    private final String code;
    private final String singular;
    private final String plural;

    Unit(String code, String singular, String plural) {
        this.code = code;
        this.singular = singular;
        this.plural = plural;
    }

    String code() {
        return code;
    }

    String germanName(boolean one) {
        return one ? singular : plural;
    }
}
