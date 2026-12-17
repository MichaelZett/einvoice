package de.zettsystems.einvoice;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

class GermanFormatTest {

    @Test
    void numbersAreWrittenTheGermanWay() {
        assertThat(GermanFormat.money(new BigDecimal("1234567.5"))).isEqualTo("1.234.567,50 €");
        assertThat(GermanFormat.price(new BigDecimal("0.1234"))).isEqualTo("0,1234 €");
        assertThat(GermanFormat.price(new BigDecimal("75"))).isEqualTo("75,00 €");
        assertThat(GermanFormat.percent(new BigDecimal("5.5"))).isEqualTo("5,5 %");
        assertThat(GermanFormat.quantity(new BigDecimal("1.00"), Unit.HOUR)).isEqualTo("1 Stunde");
        assertThat(GermanFormat.quantity(new BigDecimal("-1"), Unit.DAY)).isEqualTo("-1 Tag");
        assertThat(GermanFormat.quantity(new BigDecimal("1.5"), Unit.HOUR)).isEqualTo("1,5 Stunden");
        assertThat(GermanFormat.period(Invoices.JANUARY)).isEqualTo("Leistungszeitraum: 01.01.2026 – 31.01.2026");
        assertThat(GermanFormat.period(ServicePeriod.on(Invoices.ISSUE_DATE))).isEqualTo("Leistungsdatum: 03.02.2026");
        assertThat(Arrays.stream(Unit.values()).map(unit -> unit.germanName(false))).doesNotHaveDuplicates();
    }
}
