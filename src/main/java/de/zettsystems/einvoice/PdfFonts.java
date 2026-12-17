package de.zettsystems.einvoice;

import org.openpdf.text.Font;
import org.openpdf.text.pdf.BaseFont;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.stream.Stream;

/** Fonts that come with the library. PDF/A demands embedded fonts, and this way they are the same everywhere. */
final class PdfFonts {
    private static final BaseFont REGULAR = embedded("liberation/LiberationSans-Regular.ttf");
    private static final BaseFont BOLD = embedded("liberation/LiberationSans-Bold.ttf");
    private static final float TEXT_SIZE = 10f;
    private static final float TITLE_SIZE = 14f;
    private static final float CAPTION_SIZE = 8f;

    private PdfFonts() {
    }

    static Font text() {
        return new Font(REGULAR, TEXT_SIZE);
    }

    static Font bold() {
        return new Font(BOLD, TEXT_SIZE);
    }

    static Font title() {
        return new Font(BOLD, TITLE_SIZE);
    }

    static Font caption() {
        return new Font(REGULAR, CAPTION_SIZE);
    }

    static boolean canPrint(Stream<String> texts) {
        return texts.flatMapToInt(String::codePoints)
                .allMatch(c -> c == '\n' || (REGULAR.charExists(c) && BOLD.charExists(c)));
    }

    private static BaseFont embedded(String resource) {
        try {
            return BaseFont.createFont(resource, BaseFont.IDENTITY_H, BaseFont.EMBEDDED);
        } catch (IOException e) {
            throw new UncheckedIOException("Font not readable: " + resource, e);
        }
    }
}
