package de.zettsystems.einvoice;

import java.time.LocalDate;
import java.util.Objects;

/**
 * When the services were rendered or the goods delivered.
 *
 * @param start first day
 * @param end   last day, the same as {@code start} for a single day
 */
public record ServicePeriod(LocalDate start, LocalDate end) {
    /** Both days are required. */
    public ServicePeriod {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
    }

    /**
     * A period of one day.
     *
     * @param day the day
     * @return the period
     */
    public static ServicePeriod on(LocalDate day) {
        return new ServicePeriod(day, day);
    }

    boolean isSingleDay() {
        return start.equals(end);
    }
}
