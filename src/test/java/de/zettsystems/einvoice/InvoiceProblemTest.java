package de.zettsystems.einvoice;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import static de.zettsystems.einvoice.InvoiceProblem.*;
import static de.zettsystems.einvoice.Invoices.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class InvoiceProblemTest {
    private static final Vat VAT = Vat.percent(19);
    private static final LineItem ITEM = item("1", "10", VAT);

    @Test
    void validInvoicesHaveNoProblems() {
        assertThat(invoice().problems()).isEmpty();
        assertThat(invoice(SELLER, AUSTRIAN_BUYER, item("1", "10", Vat.reverseCharge())).problems()).isEmpty();
    }

    @ParameterizedTest
    @MethodSource
    void everyProblemIsFound(InvoiceProblem expected, Invoice invoice) {
        assertThat(invoice.problems()).containsExactly(expected);
        assertThatIllegalStateException().isThrownBy(() -> InvoicePdf.create(invoice)).withMessageContaining(expected.name());
    }

    static Stream<Arguments> everyProblemIsFound() {
        Address address = SELLER_ADDRESS;
        String taxNumber = SELLER.taxNumber();
        return Stream.of(
                arguments(NUMBER_MISSING, header(" ", ISSUE_DATE, JANUARY)),
                arguments(DUE_DATE_BEFORE_ISSUE_DATE, header("1", ISSUE_DATE.minusDays(1), JANUARY)),
                arguments(PERIOD_END_BEFORE_START, header("1", ISSUE_DATE, new ServicePeriod(ISSUE_DATE, ISSUE_DATE.minusDays(1)))),
                arguments(ITEMS_MISSING, invoice(new LineItem[0])),
                arguments(TOTAL_NEGATIVE, invoice(ITEM, item("-2", "10", VAT))),
                arguments(EXEMPTION_REASONS_DIFFER, invoice(item("1", "10", Vat.exempt("a")), item("1", "10", Vat.exempt("b")))),
                arguments(CHARACTER_NOT_PRINTABLE, invoice(named("Party 🎉"))),
                arguments(CHARACTER_NOT_PRINTABLE, to(new Buyer(Address.german("Café 🎉", "Weg 1", "10115", "Berlin")))),
                arguments(SELLER_ADDRESS_INCOMPLETE, from(sellerWith(Address.german("", "Weg 1", "10115", "Berlin")))),
                arguments(SELLER_ADDRESS_INCOMPLETE, from(sellerWith(Address.german("Max", "", "10115", "Berlin")))),
                arguments(SELLER_ADDRESS_INCOMPLETE, from(sellerWith(Address.german("Max", "Weg 1", "10115", "")))),
                arguments(SELLER_COUNTRY_INVALID, from(sellerWith(new Address("Max", "", "Weg 1", "1", "Ort", "XX")))),
                arguments(SELLER_POSTAL_CODE_INVALID, from(sellerWith(Address.german("Max", "Weg 1", "1011", "Berlin")))),
                arguments(SELLER_TAX_ID_MISSING, from(new Seller(address, "", "", ACCOUNT))),
                arguments(SELLER_VAT_ID_INVALID, from(new Seller(address, taxNumber, "DE12345678", ACCOUNT))),
                arguments(SELLER_VAT_ID_MISSING, invoice(new Seller(address, taxNumber, "", ACCOUNT), AUSTRIAN_BUYER,
                        item("1", "10", Vat.reverseCharge()))),
                arguments(IBAN_INVALID, from(new Seller(address, taxNumber, "", new BankAccount("DE88370400440532013000", "")))),
                arguments(BIC_INVALID, from(new Seller(address, taxNumber, "", new BankAccount(ACCOUNT.iban(), "ABC")))),
                arguments(BUYER_ADDRESS_INCOMPLETE, to(new Buyer(Address.german("", "Weg 1", "10115", "Berlin")))),
                arguments(BUYER_COUNTRY_INVALID, to(new Buyer(new Address("Max", "", "Weg 1", "1", "Ort", "")))),
                arguments(BUYER_POSTAL_CODE_INVALID, to(new Buyer(Address.german("Max", "Weg 1", "", "Berlin")))),
                arguments(BUYER_VAT_ID_INVALID, to(new Buyer(BUYER.address(), "XX123"))),
                arguments(BUYER_VAT_ID_MISSING, invoice(item("1", "10", Vat.reverseCharge()))),
                arguments(ITEM_NAME_MISSING, invoice(named(" "))),
                arguments(ITEM_QUANTITY_INVALID, invoice(ITEM, item("0", "10", VAT))),
                arguments(ITEM_QUANTITY_INVALID, invoice(item("1.00001", "10", VAT))),
                arguments(ITEM_PRICE_INVALID, invoice(ITEM, item("1", "-0.01", VAT))),
                arguments(ITEM_PRICE_INVALID, invoice(item("1", "10.00001", VAT))),
                arguments(ITEM_VAT_RATE_INVALID, invoice(item("1", "10", Vat.percent(0)))),
                arguments(ITEM_VAT_RATE_INVALID, invoice(item("1", "10", Vat.percent(101)))),
                arguments(ITEM_VAT_RATE_INVALID, invoice(item("1", "10", Vat.percent(new BigDecimal("5.555"))))),
                arguments(ITEM_VAT_RATE_INVALID, invoice(item("1", "10", new Vat(Vat.Category.EXEMPT, BigDecimal.TEN, "x")))),
                arguments(ITEM_EXEMPTION_REASON_MISSING, invoice(item("1", "10", Vat.exempt(" ")))));
    }

    @Test
    void limitsAreAllowed() {
        assertThat(header("1", ISSUE_DATE, ServicePeriod.on(ISSUE_DATE)).problems()).isEmpty();
        assertThat(invoice(ITEM, item("-1", "10", VAT)).problems()).isEmpty();
        assertThat(invoice(item("0.0001", "0.1234", Vat.percent(100))).problems()).isEmpty();
        assertThat(invoice(item("1", "0", Vat.percent(new BigDecimal("0.01")))).problems()).isEmpty();
        assertThat(to(new Buyer(new Address("Max", "", "Weg 1", "", "Dublin", "IE"))).problems()).isEmpty();
    }

    @Test
    void exemptionAndReverseChargeMayBeCombined() {
        assertThat(invoice(SELLER, AUSTRIAN_BUYER, item("1", "10", Vat.reverseCharge()), item("1", "10", Vat.exempt("a")),
                item("1", "10", Vat.exempt("a")), ITEM).problems()).isEmpty();
    }

    @ParameterizedTest
    @CsvSource({"DE123456789,true", "ATU12345678,true", "EL123456789,true", "XI123456789,true", "DE1234567890,false",
            "ZZ123456789,false", "123456789,false", "AT,false"})
    void vatIdsAreCheckedByFormat(String vatId, boolean valid) {
        assertThat(VatIds.isValid(vatId)).isEqualTo(valid);
    }

    @Test
    void problemsOfSeveralPartsAreReportedTogether() {
        Invoice invoice = invoice(new Seller(SELLER_ADDRESS, "", "", new BankAccount("", "")), BUYER, named(""));

        assertThat(invoice.problems()).containsExactlyInAnyOrder(SELLER_TAX_ID_MISSING, IBAN_INVALID, ITEM_NAME_MISSING);
    }

    private static Invoice header(String number, LocalDate dueDate, ServicePeriod period) {
        return new Invoice(SELLER, BUYER, number, ISSUE_DATE, dueDate, period, List.of(ITEM));
    }

    private static Invoice from(Seller seller) {
        return invoice(seller, BUYER, ITEM);
    }

    private static Invoice to(Buyer buyer) {
        return invoice(SELLER, buyer, ITEM);
    }

    private static LineItem named(String name) {
        return new LineItem(name, "", BigDecimal.ONE, Unit.PIECE, BigDecimal.TEN, VAT);
    }
}
