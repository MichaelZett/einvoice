package de.zettsystems.einvoice;

import org.mustangproject.BankDetails;
import org.mustangproject.Item;
import org.mustangproject.Product;
import org.mustangproject.TradeParty;
import org.mustangproject.ZUGFeRD.Profiles;
import org.mustangproject.ZUGFeRD.ZUGFeRDExporterFromA3;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;

/** Embeds the invoice as XML into its PDF: ZUGFeRD / Factur-X, profile EN 16931. */
final class Zugferd {
    private static final String PROFILE = "EN16931";

    private Zugferd() {
    }

    /** Expects a PDF whose fonts are all embedded. */
    static byte[] embed(byte[] pdf, Invoice invoice) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZUGFeRDExporterFromA3 exporter = new ZUGFeRDExporterFromA3()) {
            exporter.load(pdf)
                    .setProfile(Profiles.getByName(PROFILE))
                    .setTitle("Rechnung " + invoice.number())
                    .setCreator(invoice.seller().address().name())
                    .setProducer("de.zettsystems:einvoice")
                    .setTransaction(transaction(invoice));
            exporter.export(out);
        }
        return out.toByteArray();
    }

    private static org.mustangproject.Invoice transaction(Invoice invoice) {
        org.mustangproject.Invoice transaction = new org.mustangproject.Invoice()
                .setNumber(invoice.number())
                .setIssueDate(date(invoice.issueDate()))
                .setDueDate(date(invoice.dueDate()))
                .setPaymentTermDescription("Zahlbar bis " + GermanFormat.date(invoice.dueDate()))
                .setDetailedDeliveryPeriod(date(invoice.period().start()), date(invoice.period().end()))
                .setPaymentReference(invoice.paymentReference())
                .setSender(seller(invoice.seller()))
                .setRecipient(buyer(invoice.buyer()));
        invoice.notes().forEach(transaction::addNote);
        invoice.items().forEach(item -> transaction.addItem(item(item)));
        return transaction;
    }

    private static TradeParty seller(Seller seller) {
        BankAccount bank = seller.bankAccount();
        BankDetails account = new BankDetails(bank.iban()).setAccountName(seller.address().name());
        if (!bank.bic().isEmpty()) {
            account.setBIC(bank.bic());
        }
        TradeParty party = party(seller.address(), seller.vatId()).addBankDetails(account);
        if (!seller.taxNumber().isEmpty()) {
            party.setTaxID(seller.taxNumber());
        }
        // Without a VAT ID, EN 16931 asks for another identifier of the seller (BR-CO-26).
        return seller.vatId().isEmpty() ? party.setID(seller.taxNumber()) : party;
    }

    private static TradeParty buyer(Buyer buyer) {
        return party(buyer.address(), buyer.vatId());
    }

    /** Leaves empty values out, because empty XML elements are invalid. */
    private static TradeParty party(Address address, String vatId) {
        TradeParty party = new TradeParty()
                .setName(address.name())
                .setStreet(address.street())
                .setLocation(address.city())
                .setCountry(address.country());
        if (!address.postalCode().isEmpty()) {
            party.setZIP(address.postalCode());
        }
        if (!address.additionalLine().isEmpty()) {
            party.setAdditionalAddress(address.additionalLine());
        }
        return vatId.isEmpty() ? party : party.setVATID(vatId);
    }

    private static Item item(LineItem item) {
        Vat vat = item.vat();
        Product product = new Product(item.name(), item.description(), item.unit().code(), vat.percent())
                .setTaxCategoryCode(vat.category().code());
        if (!vat.exemptionReason().isEmpty()) {
            product.setTaxExemptionReason(vat.exemptionReason());
        }
        return new Item(product, item.unitPrice(), item.quantity());
    }

    /** Mustang wants a java.util.Date and formats it in the default time zone. */
    private static Date date(LocalDate date) {
        return Date.from(date.atStartOfDay(ZoneId.systemDefault()).toInstant());
    }
}
