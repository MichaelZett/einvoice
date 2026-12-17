package de.zettsystems.einvoice;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * An invoice in euros. All amounts follow from the items: net amounts are rounded per item, VAT per rate.
 *
 * <p>The constructor only tidies the values up. Call {@link #problems()} to find out whether the invoice is valid;
 * {@link InvoicePdf#create(Invoice)} then delivers the document.
 *
 * @param seller           business issuing the invoice
 * @param buyer            recipient
 * @param number           unique invoice number
 * @param issueDate        date of the invoice
 * @param dueDate          last day for the payment
 * @param period           when the services were rendered
 * @param items            items, at least one
 * @param notes            further texts printed below the total, may be empty
 * @param paymentReference text for the bank transfer
 */
public record Invoice(
        Seller seller,
        Buyer buyer,
        String number,
        LocalDate issueDate,
        LocalDate dueDate,
        ServicePeriod period,
        List<LineItem> items,
        List<String> notes,
        String paymentReference
) {
    static final int MONEY_SCALE = 2;
    private static final int PERCENT_SHIFT = 2;

    /** Tidies the values up, see the class description. */
    public Invoice {
        Objects.requireNonNull(seller, "seller");
        Objects.requireNonNull(buyer, "buyer");
        number = Texts.singleLine(number);
        Objects.requireNonNull(issueDate, "issueDate");
        Objects.requireNonNull(dueDate, "dueDate");
        Objects.requireNonNull(period, "period");
        items = List.copyOf(items);
        notes = List.copyOf(notes.stream().map(Texts::multiLine).filter(note -> !note.isEmpty()).toList());
        paymentReference = Texts.singleLine(paymentReference);
    }

    /**
     * An invoice without notes whose payment reference is {@code Rechnung} and the number.
     *
     * @param seller    business issuing the invoice
     * @param buyer     recipient
     * @param number    unique invoice number
     * @param issueDate date of the invoice
     * @param dueDate   last day for the payment
     * @param period    when the services were rendered
     * @param items     items, at least one
     */
    public Invoice(Seller seller, Buyer buyer, String number, LocalDate issueDate, LocalDate dueDate,
                   ServicePeriod period, List<LineItem> items) {
        this(seller, buyer, number, issueDate, dueDate, period, items, List.of(), "Rechnung " + number);
    }

    /**
     * Checks the invoice against EN 16931 and the mandatory details of a German invoice (§ 14 UStG).
     *
     * @return all problems found, empty if the invoice is valid
     */
    public Set<InvoiceProblem> problems() {
        return InvoiceCheck.problems(this);
    }

    /**
     * Sums per taxation in the order of the items.
     *
     * @return one entry for every VAT rate and exemption
     */
    public List<VatSubtotal> vatSubtotals() {
        Map<Vat, BigDecimal> netAmounts = new LinkedHashMap<>();
        for (LineItem item : items) {
            netAmounts.merge(item.vat(), item.netAmount(), BigDecimal::add);
        }
        return netAmounts.entrySet().stream()
                .map(entry -> new VatSubtotal(entry.getKey(), entry.getValue(), vatOn(entry.getValue(), entry.getKey())))
                .toList();
    }

    /**
     * Sum without VAT.
     *
     * @return net total in euros with two decimals
     */
    public BigDecimal netTotal() {
        return items.stream().map(LineItem::netAmount).reduce(zero(), BigDecimal::add);
    }

    /**
     * Sum of the VAT.
     *
     * @return VAT total in euros with two decimals
     */
    public BigDecimal vatTotal() {
        return vatSubtotals().stream().map(VatSubtotal::vatAmount).reduce(zero(), BigDecimal::add);
    }

    /**
     * Amount to pay.
     *
     * @return gross total in euros with two decimals
     */
    public BigDecimal grossTotal() {
        return netTotal().add(vatTotal());
    }

    private static BigDecimal vatOn(BigDecimal netAmount, Vat vat) {
        return netAmount.multiply(vat.percent()).movePointLeft(PERCENT_SHIFT).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private static BigDecimal zero() {
        return BigDecimal.ZERO.setScale(MONEY_SCALE);
    }
}
