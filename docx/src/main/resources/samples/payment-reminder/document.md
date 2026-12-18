<!--
Use when: an invoice is past its due date and the customer has not paid.
Value: better cash flow: a polite, precise reminder with amount and new deadline gets most invoices paid.
Structure: The heading block comes from properties; line items and totals are tables in this file, with right
  aligned amount columns, |---:|. The generator does not compute amounts.
-->

Dear Mr Smith,

According to our records, the following invoice is still unpaid. Perhaps it has been overlooked.

| Invoice  | Date       | Due date   | Days overdue |   Amount |
|----------|------------|------------|-------------:|---------:|
| 2026-051 | 2026-12-18 | 2027-01-17 |           10 | 5,759.60 |
| **Total due** |       |            |              | **5,759.60** |

Please transfer the amount due by the date above, quoting the invoice number.

Kind regards,

**Accounts Receivable**, Acme Corp
