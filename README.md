# einvoice

[![ci](https://github.com/MichaelZett/einvoice/actions/workflows/ci.yml/badge.svg)](https://github.com/MichaelZett/einvoice/actions/workflows/ci.yml)
[![Quality Gate](https://sonarcloud.io/api/project_badges/measure?project=MichaelZett_einvoice&metric=alert_status)](https://sonarcloud.io/project/overview?id=MichaelZett_einvoice)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=MichaelZett_einvoice&metric=coverage)](https://sonarcloud.io/component_measures?id=MichaelZett_einvoice&metric=coverage)
[![Maven Central](https://img.shields.io/maven-central/v/de.zettsystems/einvoice)](https://central.sonatype.com/artifact/de.zettsystems/einvoice)

Creates German invoices as PDF with embedded XML: ZUGFeRD / Factur-X in the profile EN 16931, which counts as an
e-invoice (E-Rechnung) in Germany. Java 25 or newer.

- PDF/A-3 in German with items, VAT per rate, payment details and a GiroCode that banking apps read
- Several items in hours, days, months, pieces, lump sums or kilometres
- VAT per item, small businesses (§ 19 UStG), other exemptions and reverse charge (§ 13b UStG)
- Companies and private persons, in Germany and abroad
- Amounts are calculated once, so paper, XML and GiroCode always agree

## Usage

```groovy
implementation 'de.zettsystems:einvoice:1.0.0'
```

```java
Seller seller = new Seller(
        Address.german("Max Mustermann", "Musterstraße 1", "10115", "Berlin"),
        "12/345/67890", "DE123456789",
        new BankAccount("DE89 3704 0044 0532 0130 00", ""));
Buyer buyer = new Buyer(Address.german("Beispiel GmbH", "Beispielweg 2", "20095", "Hamburg"));
LineItem item = new LineItem("Softwareentwicklung", "Auswertung der Messdaten",
        new BigDecimal("8"), Unit.HOUR, new BigDecimal("75"), Vat.percent(19));

LocalDate today = LocalDate.now();
Invoice invoice = new Invoice(seller, buyer, "2026-017", today, today.plusDays(30), ServicePeriod.on(today), List.of(item));

if (invoice.problems().isEmpty()) {
    Files.write(Path.of("2026-017.pdf"), InvoicePdf.create(invoice));
}
```

`problems()` returns every violation as an enum constant, so an application can show its own texts in its own language.
`LineItem.problems()` does the same for a single item. `InvoicePdf.create` throws an `IllegalStateException` if there
are any.

| Taxation | |
|---|---|
| `Vat.percent(19)` | VAT at this rate |
| `Vat.smallBusiness()` | no VAT for small businesses, § 19 UStG |
| `Vat.exempt("…")` | exempt, with the reason to print |
| `Vat.reverseCharge()` | the buyer owes the VAT, both sides need a VAT ID if the buyer is abroad |

## Validating

`EInvoiceValidator.findings(pdf)` checks a file against PDF/A-3 and EN 16931. It needs one more dependency, which is not
included because creating invoices works without it:

```groovy
implementation 'org.mustangproject:validator:2.27.0'
```

## Not supported

Credit notes and corrections, currencies other than the euro, partial payments, cash discounts, tax-free deliveries of
goods to other EU countries, and XRechnung for public authorities.

The library checks the format of an invoice. Whether the chosen taxation is right is up to you or your tax adviser.

## Build

`./gradlew build` runs the tests including the validation of every kind of invoice, ErrorProne, NullAway, SpotBugs and
the coverage limits. `./gradlew publishToMavenLocal` installs the working copy for other projects on the same machine.

## License

[Apache-2.0](LICENSE). The PDF is written with [OpenPDF](https://github.com/LibrePDF/OpenPDF), the XML with
[Mustang](https://www.mustangproject.org/), the QR code with [ZXing](https://github.com/zxing/zxing).
Together with their dependencies they take about 47 MB, most of it for Mustang.
