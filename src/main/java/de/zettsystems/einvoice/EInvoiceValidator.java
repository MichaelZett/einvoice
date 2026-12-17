package de.zettsystems.einvoice;

import org.mustangproject.validator.ZUGFeRDValidator;

import java.util.List;

/**
 * Validates an e-invoice against PDF/A-3 and EN 16931. Needs {@code org.mustangproject:validator} on the class path;
 * the rest of the library does without.
 */
public final class EInvoiceValidator {
    private EInvoiceValidator() {
    }

    /**
     * Validates a PDF with embedded XML.
     *
     * @param pdf the PDF file
     * @return everything the validation criticises, empty if the e-invoice is valid
     */
    public static List<String> findings(byte[] pdf) {
        ZUGFeRDValidator validator = new ZUGFeRDValidator();
        String report = validator.validate(pdf, "invoice.pdf");
        if (validator.wasCompletelyValid()) {
            return List.of();
        }
        List<String> findings = report.lines()
                .map(String::trim)
                .filter(line -> line.startsWith("<error") || line.startsWith("<exception") || line.startsWith("<fatal"))
                .toList();
        return findings.isEmpty() ? List.of(report) : findings;
    }
}
