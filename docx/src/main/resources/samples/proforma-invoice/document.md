<!--
Use when: a customer needs a binding price before ordering, e.g. for prepayment, import or budget approval.
Value: faster orders and prepayment: the customer sees the final invoice amounts in advance.
Structure: The heading block comes from properties; line items and totals are tables in this file, with right
  aligned amount columns, |---:|. The generator does not compute amounts.
-->

| Description                    | Quantity |  Unit | Unit price |   Amount |
|--------------------------------|---------:|-------|-----------:|---------:|
| Technical writing, user guide  |       40 | h     |      85.00 | 3,400.00 |
| Translation, English to German |   12,000 | words |       0.12 | 1,440.00 |
| Review and layout              |        8 | h     |      70.00 |   560.00 |

|                   |          |
|-------------------|---------:|
| Subtotal          | 5,400.00 |
| VAT 19%           | 1,026.00 |
| **Total, USD**    | **6,426.00** |

Work starts when the payment is received. The tax invoice is issued on delivery.
