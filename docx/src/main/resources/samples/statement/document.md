<!--
Use when: sending a customer an overview of invoices, payments and balance for a period.
Value: faster collection and reconciliation: customers see everything that is open in one document.
Structure: The heading block comes from properties; line items and totals are tables in this file, with right
  aligned amount columns, |---:|. The generator does not compute amounts.
-->

| Date       | Document         | Description               |   Debit |   Credit |  Balance |
|------------|------------------|---------------------------|--------:|---------:|---------:|
| 2026-12-01 |                  | Opening balance           |         |          | 1,200.00 |
| 2026-12-05 | Payment          | Invoice 2026-044          |         | 1,200.00 |     0.00 |
| 2026-12-18 | Invoice 2026-051 | Documentation services    | 6,426.00 |         | 6,426.00 |
| 2026-12-22 | CN-2026-006      | Credit for invoice 2026-051 |       |   666.40 | 5,759.60 |
| **2026-12-31** |              | **Balance due**           |         |          | **5,759.60** |

Please pay the balance due by 17 January 2027.
