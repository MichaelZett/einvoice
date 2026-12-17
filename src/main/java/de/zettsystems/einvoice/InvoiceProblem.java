package de.zettsystems.einvoice;

/** Reasons why an invoice cannot be created. */
public enum InvoiceProblem {
    /** The invoice has no number. */
    NUMBER_MISSING,
    /** The due date lies before the issue date. */
    DUE_DATE_BEFORE_ISSUE_DATE,
    /** The service period ends before it starts. */
    PERIOD_END_BEFORE_START,
    /** The invoice has no items. */
    ITEMS_MISSING,
    /** The items add up to less than zero. Credit notes are not supported. */
    TOTAL_NEGATIVE,
    /** Exempt items give different reasons; EN 16931 allows only one per invoice. */
    EXEMPTION_REASONS_DIFFER,
    /** The text contains characters that the embedded font cannot print, such as emoji. */
    CHARACTER_NOT_PRINTABLE,

    /** Name, street or city of the seller is missing. */
    SELLER_ADDRESS_INCOMPLETE,
    /** The seller's country is not a two-letter ISO 3166 code. */
    SELLER_COUNTRY_INVALID,
    /** A German postal code needs five digits. */
    SELLER_POSTAL_CODE_INVALID,
    /** The seller has neither a tax number nor a VAT ID. */
    SELLER_TAX_ID_MISSING,
    /** The seller's VAT ID is malformed. */
    SELLER_VAT_ID_INVALID,
    /** Reverse charge for a customer abroad requires the seller's VAT ID. */
    SELLER_VAT_ID_MISSING,
    /** The IBAN is missing, malformed or has wrong check digits. */
    IBAN_INVALID,
    /** The BIC is given but malformed. */
    BIC_INVALID,

    /** Name, street or city of the buyer is missing. */
    BUYER_ADDRESS_INCOMPLETE,
    /** The buyer's country is not a two-letter ISO 3166 code. */
    BUYER_COUNTRY_INVALID,
    /** A German postal code needs five digits. */
    BUYER_POSTAL_CODE_INVALID,
    /** The buyer's VAT ID is malformed. */
    BUYER_VAT_ID_INVALID,
    /** Reverse charge requires the buyer's VAT ID. */
    BUYER_VAT_ID_MISSING,

    /** An item has no name. */
    ITEM_NAME_MISSING,
    /** An item's quantity is zero or has more than four decimals. */
    ITEM_QUANTITY_INVALID,
    /** An item's unit price is negative or has more than four decimals. Reductions need a negative quantity. */
    ITEM_PRICE_INVALID,
    /** An item's VAT rate is outside 0 to 100 percent, has more than two decimals or is zero without exemption. */
    ITEM_VAT_RATE_INVALID,
    /** An exempt item gives no reason for the exemption. */
    ITEM_EXEMPTION_REASON_MISSING
}
