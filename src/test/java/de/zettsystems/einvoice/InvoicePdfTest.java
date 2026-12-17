package de.zettsystems.einvoice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static de.zettsystems.einvoice.Invoices.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class InvoicePdfTest {
    private static final Vat VAT = Vat.percent(19);

    /** Every kind of invoice passes the official validation, and paper and XML show the same amounts. */
    @ParameterizedTest(name = "{0}")
    @MethodSource
    void invoiceIsValidAndConsistent(String name, Invoice invoice) throws IOException {
        byte[] pdf = InvoicePdf.create(invoice);

        assertThat(EInvoiceValidator.findings(pdf)).isEmpty();
        assertThat(Pdfs.xml(pdf)).contains(
                "<ram:TaxBasisTotalAmount>" + invoice.netTotal() + "</ram:TaxBasisTotalAmount>",
                "currencyID=\"EUR\">" + invoice.vatTotal() + "</ram:TaxTotalAmount>",
                "<ram:DuePayableAmount>" + invoice.grossTotal() + "</ram:DuePayableAmount>");
        for (VatSubtotal subtotal : invoice.vatSubtotals()) {
            assertThat(Pdfs.xml(pdf)).contains("<ram:CalculatedAmount>" + subtotal.vatAmount() + "</ram:CalculatedAmount>",
                    "<ram:BasisAmount>" + subtotal.netAmount() + "</ram:BasisAmount>");
        }
        assertThat(Pdfs.text(pdf)).contains("Gesamtbetrag " + GermanFormat.money(invoice.grossTotal()));
    }

    static Stream<Arguments> invoiceIsValidAndConsistent() {
        Seller taxNumberOnly = new Seller(SELLER_ADDRESS, "12/345/67890", "", new BankAccount(ACCOUNT.iban(), ""));
        Seller vatIdOnly = new Seller(SELLER_ADDRESS, "", "DE123456789", ACCOUNT);
        return Stream.of(
                arguments("one rate", invoice()),
                arguments("several rates with rounding", invoice(item("3", "0.125", VAT), item("1.3333", "90.1256", VAT),
                        item("7", "1.005", Vat.percent(7)), item("1", "0.5", Vat.percent(new BigDecimal("5.5"))))),
                arguments("small business", invoice(taxNumberOnly, BUYER, item("1", "100", Vat.smallBusiness()))),
                arguments("VAT ID only", invoice(vatIdOnly, BUYER, item("1", "100", VAT))),
                arguments("exempt and taxed", invoice(item("1", "100", Vat.exempt("Umsatzsteuerfrei nach § 4 Nr. 21 UStG")),
                        item("1", "50", VAT))),
                arguments("reverse charge", invoice(SELLER, AUSTRIAN_BUYER, item("10", "120", Vat.reverseCharge()))),
                arguments("reduction", invoice(item("10", "100", VAT), item("-1", "100", VAT))),
                arguments("nothing to pay", invoice(item("1", "0", VAT))),
                arguments("foreign address without postal code", invoice(SELLER,
                        new Buyer(new Address("Jane Doe", "", "Main Street 1", "", "Dublin", "IE")), item("1", "10", VAT))));
    }

    @ParameterizedTest
    @EnumSource
    void everyUnitIsValidInTheXml(Unit unit) {
        byte[] pdf = InvoicePdf.create(invoice(
                new LineItem("Leistung", "", BigDecimal.TWO, unit, BigDecimal.TEN, VAT)));

        assertThat(EInvoiceValidator.findings(pdf)).isEmpty();
        assertThat(Pdfs.xml(pdf)).contains("<ram:BilledQuantity unitCode=\"" + unit.code() + "\">2.0000<");
    }

    @Test
    void xmlCarriesAllDetails() {
        Invoice invoice = new Invoice(SELLER, AUSTRIAN_BUYER, "2026-017", ISSUE_DATE, ISSUE_DATE.plusDays(30), JANUARY,
                List.of(item("8", "75", Vat.reverseCharge())), List.of("Vielen Dank für den Auftrag."), "Kunde 4711");

        assertThat(Pdfs.xml(InvoicePdf.create(invoice))).contains(
                "urn:cen.eu:en16931:2017</ram:ID>", "<ram:ID>2026-017</ram:ID>", ">20260203<", ">20260305<", ">20260101<", ">20260131<",
                "<ram:Name>Max Mustermann</ram:Name>", "<ram:ID schemeID=\"FC\">12/345/67890</ram:ID>",
                "<ram:ID schemeID=\"VA\">DE123456789</ram:ID>", "<ram:IBANID>DE89370400440532013000</ram:IBANID>",
                "<ram:BICID>COBADEFFXXX</ram:BICID>", "<ram:AccountName>Max Mustermann</ram:AccountName>",
                "<ram:Name>Beispiel AG</ram:Name>", "<ram:LineTwo>Einkauf</ram:LineTwo>", "<ram:CountryID>AT</ram:CountryID>",
                "<ram:ID schemeID=\"VA\">ATU12345678</ram:ID>", "<ram:PaymentReference>Kunde 4711</ram:PaymentReference>",
                "Zahlbar bis 05.03.2026", "Vielen Dank für den Auftrag.",
                "<ram:Name>Entwicklung</ram:Name>", "<ram:Description>Test und Einführung</ram:Description>",
                "<ram:CategoryCode>AE</ram:CategoryCode>",
                "<ram:ExemptionReason>Steuerschuldnerschaft des Leistungsempfängers</ram:ExemptionReason>");
    }

    @Test
    void paperShowsAllDetails() throws IOException {
        Invoice invoice = new Invoice(SELLER, AUSTRIAN_BUYER, "2026-017", ISSUE_DATE, ISSUE_DATE.plusDays(30), JANUARY,
                List.of(item("8", "75", Vat.reverseCharge())), List.of("Vielen Dank für den Auftrag."), "Kunde 4711");

        assertThat(Pdfs.text(InvoicePdf.create(invoice))).contains(
                "Max Mustermann", "Musterstraße 1", "10115 Berlin", "Steuernummer: 12/345/67890", "USt-IdNr.: DE123456789",
                "Beispiel AG\nEinkauf\nRingstraße 3\n1010 Wien\nÖSTERREICH\nUSt-IdNr.: ATU12345678",
                "Rechnung 2026-017", "Rechnungsdatum: 03.02.2026", "Leistungszeitraum: 01.01.2026 – 31.01.2026",
                "Entwicklung", "Test und Einführung", "8 Stunden", "75,00 €", "600,00 €",
                "zzgl. 0 % MwSt. auf 600,00 €", "Steuerschuldnerschaft des Leistungsempfängers", "Vielen Dank für den Auftrag.",
                "bis zum 05.03.2026", "IBAN: DE89 3704 0044 0532 0130 00", "BIC: COBADEFFXXX",
                "Verwendungszweck: Kunde 4711", "Mit freundlichen Grüßen")
                .doesNotContain("DEUTSCHLAND", "Seite");
    }

    @Test
    void emptyDetailsLeaveNoLabels() throws IOException {
        Seller seller = new Seller(SELLER_ADDRESS, "", "DE123456789", new BankAccount(ACCOUNT.iban(), ""));

        assertThat(Pdfs.text(InvoicePdf.draw(invoice(seller, BUYER, item("1", "10", VAT)))))
                .doesNotContain("Steuernummer", "BIC");
        assertThat(Pdfs.text(InvoicePdf.draw(invoice(new Seller(SELLER_ADDRESS, "1", "", ACCOUNT), BUYER, item("1", "10", VAT)))))
                .doesNotContain("USt-IdNr.");
    }

    @Test
    void giroCodeBelongsToTheInvoice() throws IOException {
        assertThat(Pdfs.qrCodes(InvoicePdf.create(invoice()))).containsExactly("""
                BCD
                002
                1
                SCT
                COBADEFFXXX
                Max Mustermann
                DE89370400440532013000
                EUR714.00


                Rechnung 2026-017""");
    }

    @Test
    void nothingToPayMeansNoGiroCode() throws IOException {
        byte[] pdf = InvoicePdf.create(invoice(item("1", "0", VAT)));

        assertThat(Pdfs.qrCodes(pdf)).isEmpty();
        assertThat(Pdfs.text(pdf)).contains("Gesamtbetrag 0,00 €").doesNotContain("GiroCode", "überweisen");
    }

    @Test
    void typicalInvoiceFitsOnOnePage() throws IOException {
        LineItem[] items = Collections.nCopies(6, item("8", "75", VAT)).toArray(LineItem[]::new);

        assertThat(Pdfs.pages(InvoicePdf.create(invoice(items)))).isEqualTo(1);
    }

    @Test
    void longInvoiceRepeatsTheTableHeaderAndNumbersItsPages() throws IOException {
        LineItem[] items = Collections.nCopies(60, item("8", "75", VAT)).toArray(LineItem[]::new);

        byte[] pdf = InvoicePdf.create(invoice(items));

        int pages = Pdfs.pages(pdf);
        String text = Pdfs.text(pdf);
        assertThat(pages).isGreaterThan(1);
        assertThat(EInvoiceValidator.findings(pdf)).isEmpty();
        assertThat(text).contains("Rechnung 2026-017 · Seite 1 von " + pages, "Seite " + pages + " von " + pages);
        assertThat(text.split("Pos\\. Leistung", -1)).hasSizeGreaterThan(2);
    }

    /** Covers every position of the page break, also directly before and after the last blocks. */
    @Test
    void footerKnowsTheNumberOfPagesWhereverThePageEnds() throws IOException {
        for (int count = 10; count <= 60; count++) {
            byte[] pdf = InvoicePdf.draw(invoice(Collections.nCopies(count, item("8", "75", VAT)).toArray(LineItem[]::new)));

            int pages = Pdfs.pages(pdf);
            if (pages == 1) {
                assertThat(Pdfs.text(pdf)).as("%d items", count).doesNotContain("Seite 1");
            } else {
                assertThat(Pdfs.text(pdf)).as("%d items", count).contains("Seite " + pages + " von " + pages);
            }
        }
    }

    @Test
    void validatorCriticisesPdfWithoutXml() throws IOException {
        assertThat(EInvoiceValidator.findings(InvoicePdf.draw(invoice())))
                .isNotEmpty().allMatch(finding -> finding.matches("<(error|exception|fatal).*"));
    }

    @Test
    void qrCodeKeepsUmlauts() throws IOException {
        byte[] png = QrCodeImage.png("Überweisung für Jörg Müßig", 320);

        assertThat(Pdfs.decode(ImageIO.read(new ByteArrayInputStream(png)))).isEqualTo("Überweisung für Jörg Müßig");
    }
}
