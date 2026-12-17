package de.zettsystems.einvoice;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static de.zettsystems.einvoice.Invoices.invoice;
import static de.zettsystems.einvoice.Invoices.item;
import static org.assertj.core.api.Assertions.assertThat;

class InvoiceTest {

    @Test
    void totalsFollowFromTheItems() {
        Invoice invoice = invoice(item("8", "75", Vat.percent(19)), item("2", "10.50", Vat.percent(7)),
                item("1", "100", Vat.percent(new BigDecimal("19.0"))));

        assertThat(invoice.vatSubtotals()).containsExactly(
                new VatSubtotal(Vat.percent(19), new BigDecimal("700.00"), new BigDecimal("133.00")),
                new VatSubtotal(Vat.percent(7), new BigDecimal("21.00"), new BigDecimal("1.47")));
        assertThat(invoice.netTotal()).isEqualTo("721.00");
        assertThat(invoice.vatTotal()).isEqualTo("134.47");
        assertThat(invoice.grossTotal()).isEqualTo("855.47");
    }

    @Test
    void netIsRoundedPerItemAndVatPerRate() {
        // Each 0.125 -> 0.13; 19 % of 0.39 = 0.0741 -> 0.07 (rounded per item it would be 0.06)
        LineItem item = item("1", "0.125", Vat.percent(19));

        Invoice invoice = invoice(item, item, item);

        assertThat(invoice.netTotal()).isEqualTo("0.39");
        assertThat(invoice.vatTotal()).isEqualTo("0.07");
    }

    @Test
    void exemptItemsCarryNoVat() {
        Invoice invoice = invoice(item("1", "100", Vat.smallBusiness()));

        assertThat(invoice.vatTotal()).isEqualTo("0.00");
        assertThat(invoice.grossTotal()).isEqualTo("100.00");
    }

    @Test
    void totalsOfAnInvoiceWithoutItemsAreZero() {
        assertThat(invoice(new LineItem[0]).grossTotal()).isEqualTo("0.00");
    }

    @Test
    void textsAreTidiedUp() {
        Invoice invoice = new Invoice(Invoices.SELLER, Invoices.BUYER, " 2026 \n 017 ", Invoices.ISSUE_DATE,
                Invoices.ISSUE_DATE, Invoices.JANUARY, List.of(), List.of(" ", "Erste\n\n zweite  Zeile "), " a\tb ");

        assertThat(invoice.number()).isEqualTo("2026 017");
        assertThat(invoice.notes()).containsExactly("Erste\nzweite Zeile");
        assertThat(invoice.paymentReference()).isEqualTo("a b");
    }

    @Test
    void paymentReferenceDefaultsToTheNumber() {
        assertThat(invoice().paymentReference()).isEqualTo("Rechnung 2026-017");
    }
}
