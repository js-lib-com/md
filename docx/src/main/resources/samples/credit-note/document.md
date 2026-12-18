<!--
Use when: an invoice must be reduced or cancelled, e.g. for returned goods, a pricing error or a goodwill discount.
Value: correct accounts on both sides, with a document that refers to the original invoice for auditors.
Structure: The heading block comes from properties; line items and totals are tables in this file, with right
  aligned amount columns, |---:|. The generator does not compute amounts.
-->

| Description                    | Quantity | Unit | Unit price |  Amount |
|--------------------------------|---------:|------|-----------:|--------:|
| Review and layout, not used    |        8 | h    |      70.00 |  560.00 |

|                |            |
|----------------|-----------:|
| Subtotal       |     560.00 |
| VAT 19%        |     106.40 |
| **Credit, USD**| **666.40** |

The amount is refunded to the account above within 10 days.
