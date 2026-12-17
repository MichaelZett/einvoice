package de.zettsystems.einvoice;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.util.List;

/** Sample invoices with invented data. */
final class Invoices {
    static final LocalDate ISSUE_DATE = LocalDate.of(2026, Month.FEBRUARY, 3);
    static final BankAccount ACCOUNT = new BankAccount("DE89 3704 0044 0532 0130 00", "COBADEFFXXX");
    static final Address SELLER_ADDRESS = Address.german("Max Mustermann", "Musterstraße 1", "10115", "Berlin");
    static final Seller SELLER = new Seller(SELLER_ADDRESS, "12/345/67890", "DE123456789", ACCOUNT);
    static final Buyer BUYER = new Buyer(Address.german("Beispiel GmbH & Co. KG", "Beispielweg 2", "20095", "Hamburg"));
    static final Buyer AUSTRIAN_BUYER = new Buyer(
            new Address("Beispiel AG", "Einkauf", "Ringstraße 3", "1010", "Wien", "AT"), "ATU12345678");
    static final ServicePeriod JANUARY =
            new ServicePeriod(LocalDate.of(2026, Month.JANUARY, 1), LocalDate.of(2026, Month.JANUARY, 31));

    private Invoices() {
    }

    static Invoice invoice() {
        return invoice(item("8", "75", Vat.percent(19)));
    }

    static Invoice invoice(LineItem... items) {
        return invoice(SELLER, BUYER, items);
    }

    static Invoice invoice(Seller seller, Buyer buyer, LineItem... items) {
        return new Invoice(seller, buyer, "2026-017", ISSUE_DATE, ISSUE_DATE.plusDays(30), JANUARY, List.of(items));
    }

    static Seller sellerWith(Address address) {
        return new Seller(address, SELLER.taxNumber(), SELLER.vatId(), ACCOUNT);
    }

    static LineItem item(String quantity, String unitPrice, Vat vat) {
        return new LineItem("Entwicklung", "Test und Einführung", new BigDecimal(quantity), Unit.HOUR,
                new BigDecimal(unitPrice), vat);
    }
}
