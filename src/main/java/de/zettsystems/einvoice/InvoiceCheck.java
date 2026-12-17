package de.zettsystems.einvoice;

import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/** Collects everything that keeps an invoice from being created. */
final class InvoiceCheck {
    private final Set<InvoiceProblem> problems = EnumSet.noneOf(InvoiceProblem.class);

    private InvoiceCheck() {
    }

    static Set<InvoiceProblem> problems(Invoice invoice) {
        InvoiceCheck check = new InvoiceCheck();
        check.checkHeader(invoice);
        check.checkSeller(invoice.seller());
        check.checkBuyer(invoice.buyer());
        check.checkItems(invoice);
        check.checkReverseCharge(invoice);
        check.addIf(!PdfFonts.canPrint(texts(invoice)), InvoiceProblem.CHARACTER_NOT_PRINTABLE);
        return Collections.unmodifiableSet(check.problems);
    }

    private void checkHeader(Invoice invoice) {
        addIf(invoice.number().isEmpty(), InvoiceProblem.NUMBER_MISSING);
        addIf(invoice.dueDate().isBefore(invoice.issueDate()), InvoiceProblem.DUE_DATE_BEFORE_ISSUE_DATE);
        addIf(invoice.period().end().isBefore(invoice.period().start()), InvoiceProblem.PERIOD_END_BEFORE_START);
    }

    private void checkSeller(Seller seller) {
        Address address = seller.address();
        addIf(!address.isComplete(), InvoiceProblem.SELLER_ADDRESS_INCOMPLETE);
        addIf(!address.hasValidCountry(), InvoiceProblem.SELLER_COUNTRY_INVALID);
        addIf(!address.hasValidPostalCode(), InvoiceProblem.SELLER_POSTAL_CODE_INVALID);
        addIf(seller.taxNumber().isEmpty() && seller.vatId().isEmpty(), InvoiceProblem.SELLER_TAX_ID_MISSING);
        addIf(isMalformed(seller.vatId()), InvoiceProblem.SELLER_VAT_ID_INVALID);
        addIf(!seller.bankAccount().hasValidIban(), InvoiceProblem.IBAN_INVALID);
        addIf(!seller.bankAccount().hasValidBic(), InvoiceProblem.BIC_INVALID);
    }

    private void checkBuyer(Buyer buyer) {
        Address address = buyer.address();
        addIf(!address.isComplete(), InvoiceProblem.BUYER_ADDRESS_INCOMPLETE);
        addIf(!address.hasValidCountry(), InvoiceProblem.BUYER_COUNTRY_INVALID);
        addIf(!address.hasValidPostalCode(), InvoiceProblem.BUYER_POSTAL_CODE_INVALID);
        addIf(isMalformed(buyer.vatId()), InvoiceProblem.BUYER_VAT_ID_INVALID);
    }

    private void checkItems(Invoice invoice) {
        List<LineItem> items = invoice.items();
        items.forEach(item -> problems.addAll(item.problems()));
        addIf(items.isEmpty(), InvoiceProblem.ITEMS_MISSING);
        addIf(invoice.grossTotal().signum() < 0, InvoiceProblem.TOTAL_NEGATIVE);
        for (Vat.Category category : Vat.Category.values()) {
            long reasons = items.stream().map(LineItem::vat).filter(vat -> vat.category() == category)
                    .map(Vat::exemptionReason).distinct().count();
            addIf(reasons > 1, InvoiceProblem.EXEMPTION_REASONS_DIFFER);
        }
    }

    private void checkReverseCharge(Invoice invoice) {
        if (invoice.items().stream().noneMatch(item -> item.vat().category() == Vat.Category.REVERSE_CHARGE)) {
            return;
        }
        boolean abroad = !invoice.buyer().address().country().equals(invoice.seller().address().country());
        addIf(invoice.buyer().vatId().isEmpty(), InvoiceProblem.BUYER_VAT_ID_MISSING);
        addIf(abroad && invoice.seller().vatId().isEmpty(), InvoiceProblem.SELLER_VAT_ID_MISSING);
    }

    private static boolean isMalformed(String vatId) {
        return !vatId.isEmpty() && !VatIds.isValid(vatId);
    }

    /** Everything on the invoice that can hold arbitrary characters. */
    private static Stream<String> texts(Invoice invoice) {
        Stream<String> header = Stream.of(invoice.number(), invoice.paymentReference(), invoice.seller().taxNumber());
        Stream<String> addresses = Stream.of(invoice.seller().address(), invoice.buyer().address())
                .flatMap(a -> Stream.of(a.name(), a.additionalLine(), a.street(), a.postalCode(), a.city()));
        Stream<String> items = invoice.items().stream()
                .flatMap(item -> Stream.of(item.name(), item.description(), item.vat().exemptionReason()));
        return Stream.of(header, addresses, items, invoice.notes().stream()).flatMap(texts -> texts);
    }

    private void addIf(boolean found, InvoiceProblem problem) {
        if (found) {
            problems.add(problem);
        }
    }
}
