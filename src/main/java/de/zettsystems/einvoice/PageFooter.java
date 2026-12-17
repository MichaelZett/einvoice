package de.zettsystems.einvoice;

import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Phrase;
import org.openpdf.text.pdf.ColumnText;
import org.openpdf.text.pdf.PdfPageEventHelper;
import org.openpdf.text.pdf.PdfWriter;

/** Prints invoice number and page number on every page of an invoice with several pages. */
final class PageFooter extends PdfPageEventHelper {
    private static final float BOTTOM = 28f;

    private final String number;
    private final int pages;

    PageFooter(String number, int pages) {
        this.number = number;
        this.pages = pages;
    }

    @Override
    public void onEndPage(PdfWriter writer, Document document) {
        Phrase text = new Phrase("Rechnung " + number + " · Seite " + writer.getPageNumber() + " von " + pages,
                PdfFonts.caption());
        ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_RIGHT, text, document.right(), BOTTOM, 0f);
    }
}
