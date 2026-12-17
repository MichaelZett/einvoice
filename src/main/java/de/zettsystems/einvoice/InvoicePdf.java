package de.zettsystems.einvoice;

import de.zettsystems.girocode.GiroCode;
import org.openpdf.text.Document;
import org.openpdf.text.DocumentException;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.Image;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.PdfWriter;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Draws an invoice in German as PDF. */
public final class InvoicePdf {
    private static final float MARGIN = 62f;
    private static final float MARGIN_BOTTOM = 48f;
    private static final float FULL_WIDTH = 100f;
    private static final float GAP = 20f;
    private static final float SMALL_GAP = 8f;
    private static final float SIGNATURE_GAP = 30f;
    private static final float LINE_SPACING = 1.3f;
    private static final float CELL_PADDING = 4f;
    private static final float LINE_WIDTH = 0.5f;
    /** Edge length of the QR code on paper in points (about 3.2 cm). */
    private static final float QR_CODE_POINTS = 92f;
    /** Edge length of the QR code image, generous for a sharp print. */
    private static final int QR_CODE_PIXELS = 320;

    private final Invoice invoice;
    private final Document document;

    private InvoicePdf(Invoice invoice, Document document) {
        this.invoice = invoice;
        this.document = document;
    }

    /**
     * Creates the e-invoice: a PDF/A-3 with the invoice as embedded XML (ZUGFeRD / Factur-X, profile EN 16931).
     *
     * @param invoice the invoice
     * @return the PDF file
     * @throws IllegalStateException if there are {@link Invoice#problems()}
     */
    public static byte[] create(Invoice invoice) {
        Set<InvoiceProblem> problems = invoice.problems();
        if (!problems.isEmpty()) {
            throw new IllegalStateException("Not a valid invoice: " + problems);
        }
        try {
            return Zugferd.embed(draw(invoice), invoice);
        } catch (IOException e) {
            throw new UncheckedIOException("Invoice could not be created", e);
        }
    }

    /** Draws the bare PDF without XML. Only a second run knows the number of pages for the footer. */
    static byte[] draw(Invoice invoice) throws IOException {
        byte[] pdf = draw(invoice, Optional.empty());
        int pages = countPages(pdf);
        return pages == 1 ? pdf : draw(invoice, Optional.of(new PageFooter(invoice.number(), pages)));
    }

    /** The writer itself cannot tell: it also counts a last page that stays empty and is dropped. */
    private static int countPages(byte[] pdf) throws IOException {
        try (PdfReader reader = new PdfReader(pdf)) {
            return reader.getNumberOfPages();
        }
    }

    private static byte[] draw(Invoice invoice, Optional<PageFooter> footer) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (Document document = new Document(PageSize.A4, MARGIN, MARGIN, MARGIN, MARGIN_BOTTOM)) {
            PdfWriter writer = PdfWriter.getInstance(document, out);
            footer.ifPresent(writer::setPageEvent);
            document.open();
            new InvoicePdf(invoice, document).addContent();
        } catch (DocumentException e) {
            throw new IOException("PDF could not be written", e);
        }
        return out.toByteArray();
    }

    /** Content of the GiroCode or empty if there is nothing to transfer, e.g. for 0 €. */
    static Optional<String> giroCode(Invoice invoice) {
        BankAccount bank = invoice.seller().bankAccount();
        GiroCode giroCode = new GiroCode(invoice.seller().address().name(), bank.iban(), bank.bic(),
                invoice.grossTotal(), invoice.paymentReference());
        return giroCode.problems().isEmpty() ? Optional.of(giroCode.payload()) : Optional.empty();
    }

    private void addContent() throws IOException {
        addSeller();
        addBuyer();
        addTitle();
        addItems();
        addTotals();
        addNotes();
        addPayment();
        addClosing();
    }

    private void addSeller() {
        Seller seller = invoice.seller();
        PdfPTable header = table(GAP, 1.6f, 1f);
        header.addCell(cell(String.join("\n", seller.address().linesSeenFrom(seller.address().country())), Element.ALIGN_LEFT));
        StringBuilder taxIds = new StringBuilder();
        if (!seller.taxNumber().isEmpty()) {
            taxIds.append("Steuernummer: ").append(seller.taxNumber()).append('\n');
        }
        if (!seller.vatId().isEmpty()) {
            taxIds.append("USt-IdNr.: ").append(seller.vatId());
        }
        header.addCell(cell(taxIds.toString().trim(), Element.ALIGN_RIGHT));
        document.add(header);
    }

    private void addBuyer() {
        Buyer buyer = invoice.buyer();
        String address = String.join("\n", buyer.address().linesSeenFrom(invoice.seller().address().country()));
        String vatId = buyer.vatId().isEmpty() ? "" : "\nUSt-IdNr.: " + buyer.vatId();
        Paragraph paragraph = paragraph(address + vatId);
        paragraph.setSpacingBefore(GAP);
        paragraph.setSpacingAfter(GAP);
        document.add(paragraph);
    }

    private void addTitle() {
        Paragraph title = new Paragraph("Rechnung " + invoice.number(), PdfFonts.title());
        title.setSpacingBefore(GAP);
        title.setSpacingAfter(SMALL_GAP);
        document.add(title);

        Paragraph dates = paragraph("Rechnungsdatum: " + GermanFormat.date(invoice.issueDate()) + "\n"
                + GermanFormat.period(invoice.period()));
        dates.setSpacingAfter(SMALL_GAP);
        document.add(dates);
    }

    private void addItems() {
        PdfPTable table = table(SMALL_GAP, 0.5f, 3.3f, 1.35f, 1.35f, 0.75f, 1.35f);
        table.setHeaderRows(1);
        table.setSplitLate(true);
        table.addCell(headerCell("Pos.", Element.ALIGN_LEFT));
        table.addCell(headerCell("Leistung", Element.ALIGN_LEFT));
        for (String heading : List.of("Menge", "Einzelpreis", "MwSt.", "Betrag")) {
            table.addCell(headerCell(heading, Element.ALIGN_RIGHT));
        }
        int position = 1;
        for (LineItem item : invoice.items()) {
            table.addCell(itemCell(new Phrase(String.valueOf(position++), PdfFonts.text()), Element.ALIGN_LEFT));
            table.addCell(itemCell(nameAndDescription(item), Element.ALIGN_LEFT));
            for (String value : List.of(GermanFormat.quantity(item.quantity(), item.unit()), GermanFormat.price(item.unitPrice()),
                    GermanFormat.percent(item.vat().percent()), GermanFormat.money(item.netAmount()))) {
                table.addCell(itemCell(new Phrase(value, PdfFonts.text()), Element.ALIGN_RIGHT));
            }
        }
        document.add(table);
    }

    private static Phrase nameAndDescription(LineItem item) {
        Phrase text = new Phrase(item.name(), PdfFonts.text());
        if (!item.description().isEmpty()) {
            text.add(new Phrase("\n" + item.description(), PdfFonts.caption()));
        }
        return text;
    }

    private void addTotals() {
        PdfPTable table = table(GAP, 3f, 1f);
        table.setKeepTogether(true);
        addTotal(table, "Nettobetrag", GermanFormat.money(invoice.netTotal()), PdfFonts.text());
        for (VatSubtotal subtotal : invoice.vatSubtotals()) {
            addTotal(table, "zzgl. " + GermanFormat.percent(subtotal.vat().percent()) + " MwSt. auf "
                    + GermanFormat.money(subtotal.netAmount()), GermanFormat.money(subtotal.vatAmount()), PdfFonts.text());
        }
        addTotal(table, "Gesamtbetrag", GermanFormat.money(invoice.grossTotal()), PdfFonts.bold());
        document.add(table);
    }

    private static void addTotal(PdfPTable table, String label, String amount, Font font) {
        for (String text : List.of(label, amount)) {
            PdfPCell cell = itemCell(new Phrase(text, font), Element.ALIGN_RIGHT);
            cell.setBorder(Rectangle.NO_BORDER);
            table.addCell(cell);
        }
    }

    private void addNotes() {
        List<String> reasons = invoice.vatSubtotals().stream().map(subtotal -> subtotal.vat().exemptionReason())
                .filter(reason -> !reason.isEmpty()).toList();
        for (List<String> texts : List.of(reasons, invoice.notes())) {
            for (String text : texts) {
                Paragraph paragraph = paragraph(text);
                paragraph.setSpacingAfter(SMALL_GAP);
                document.add(paragraph);
            }
        }
    }

    private void addPayment() throws IOException {
        if (invoice.grossTotal().signum() == 0) {
            return;
        }
        BankAccount bank = invoice.seller().bankAccount();
        String bic = bank.bic().isEmpty() ? "" : "BIC: " + bank.bic() + "\n";
        String text = "Bitte überweisen Sie " + GermanFormat.money(invoice.grossTotal())
                + " bis zum " + GermanFormat.date(invoice.dueDate()) + " auf folgendes Konto:\n\n"
                + "Empfänger: " + invoice.seller().address().name() + "\n"
                + "IBAN: " + bank.printedIban() + "\n"
                + bic
                + "Verwendungszweck: " + invoice.paymentReference();

        PdfPTable table = table(GAP, 2.4f, 1f);
        table.setSpacingBefore(SMALL_GAP);
        table.setKeepTogether(true);
        table.addCell(cell(text, Element.ALIGN_LEFT));
        Optional<String> giroCode = giroCode(invoice);
        table.addCell(giroCode.isPresent() ? qrCodeCell(giroCode.get()) : cell("", Element.ALIGN_LEFT));
        document.add(table);
    }

    private static PdfPCell qrCodeCell(String giroCode) throws IOException {
        Image qrCode = Image.getInstance(QrCodeImage.png(giroCode, QR_CODE_PIXELS));
        qrCode.scaleToFit(QR_CODE_POINTS, QR_CODE_POINTS);
        qrCode.setAlignment(Element.ALIGN_RIGHT);
        Paragraph caption = new Paragraph("GiroCode für die Banking-App", PdfFonts.caption());
        caption.setAlignment(Element.ALIGN_RIGHT);

        PdfPCell cell = cell("", Element.ALIGN_RIGHT);
        cell.addElement(qrCode);
        cell.addElement(caption);
        return cell;
    }

    private void addClosing() {
        PdfPTable table = table(0f, 1f);
        table.setKeepTogether(true);
        table.addCell(cell("Mit freundlichen Grüßen", Element.ALIGN_LEFT));
        PdfPCell name = cell(invoice.seller().address().name(), Element.ALIGN_LEFT);
        name.setPaddingTop(SIGNATURE_GAP);
        table.addCell(name);
        document.add(table);
    }

    private static Paragraph paragraph(String text) {
        Paragraph paragraph = new Paragraph(text, PdfFonts.text());
        paragraph.setLeading(0f, LINE_SPACING);
        return paragraph;
    }

    private static PdfPTable table(float spacingAfter, float... widths) {
        PdfPTable table = new PdfPTable(widths);
        table.setWidthPercentage(FULL_WIDTH);
        table.setSpacingAfter(spacingAfter);
        return table;
    }

    private static PdfPCell cell(String text, int alignment) {
        PdfPCell cell = new PdfPCell(new Phrase(text, PdfFonts.text()));
        cell.setBorder(Rectangle.NO_BORDER);
        cell.setPadding(0f);
        cell.setLeading(0f, LINE_SPACING);
        cell.setHorizontalAlignment(alignment);
        return cell;
    }

    private static PdfPCell headerCell(String text, int alignment) {
        PdfPCell cell = itemCell(new Phrase(text, PdfFonts.bold()), alignment);
        cell.setBorderWidthBottom(LINE_WIDTH * 2);
        return cell;
    }

    private static PdfPCell itemCell(Phrase text, int alignment) {
        PdfPCell cell = new PdfPCell(text);
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderWidth(LINE_WIDTH);
        cell.setLeading(0f, LINE_SPACING);
        cell.setPaddingLeft(0f);
        cell.setPaddingRight(alignment == Element.ALIGN_LEFT ? CELL_PADDING : 0f);
        cell.setPaddingTop(CELL_PADDING);
        cell.setPaddingBottom(CELL_PADDING);
        cell.setHorizontalAlignment(alignment);
        return cell;
    }
}
