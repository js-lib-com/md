<!--
Use when: agreeing what a solution must do, before design, development or a supplier tender.
Value: building the right thing: prioritized, testable requirements limit scope creep and acceptance disputes.
Structure: Details and MoSCoW tiles come from properties; every detail line is hidden when its value is not set,
  while tiles keep their label. Sections are top level headings, numbered by the generator, that follow each other
  without page breaks; requirements are tables with ID, priority and acceptance criterion.
-->

# Purpose

Customers track shipments and pay invoices online, without calling the service desk. These requirements were
gathered in workshops with the service desk, finance and five pilot customers.

# Functional requirements

Each requirement is a capability for a signed-in customer.

| ID     | Requirement                              | Priority | Acceptance criterion                 |
|--------|------------------------------------------|----------|--------------------------------------|
| FR-01  | Sign in with company e-mail              | Must     | Works for all customer accounts      |
| FR-02  | See shipments of the last 12 months      | Must     | List matches the tracking system     |
| FR-03  | Download delivery documents as PDF       | Must     | Documents match the originals        |
| FR-04  | See open and paid invoices               | Must     | Totals match the billing system      |
| FR-05  | Pay an open invoice by card              | Must     | Shown as paid within one minute      |
| FR-06  | E-mail when a shipment is delayed        | Should   | Sent within 15 minutes of delay      |
| FR-07  | Export shipments to a spreadsheet        | Should   | Opens in spreadsheet apps            |
| FR-08  | Save favourite delivery addresses        | Could    | Offered when booking                 |
| FR-09  | Book a new shipment online               | Won't    | Planned for a later release          |

# Non-functional requirements

| ID     | Requirement                              | Priority | Acceptance criterion                 |
|--------|------------------------------------------|----------|--------------------------------------|
| NFR-01 | Portal meets WCAG 2.2 AA                 | Must     | Accessibility audit passed           |
| NFR-02 | 95% of pages load within 2 s            | Should   | Load test, 500 concurrent users      |
| NFR-03 | Available 99.5% of the time              | Could    | Monthly availability report          |

Priorities follow MoSCoW: must have, should have, could have and won't have this time.
