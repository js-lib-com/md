<!--
Use when: a provider runs a service for a customer, e.g. hosting, support or maintenance, and both must agree how
  good the service has to be and what happens when it is not.
Value: clear expectations: measurable targets, response times and service credits instead of disputes.
Structure: Parties and terms come from properties; clauses are top level headings, numbered by the generator, that
  follow each other without page breaks; service levels and credits are tables. Signatures are the last clause, since
  nothing can follow generated content.
-->

# Service

The Provider hosts, monitors and supports the customer portal described in statement of work SOW-014, in production
and test environments, from its two data centers.

# Service levels

| Measure      | Target                                         |
|--------------|------------------------------------------------|
| Availability | 99.5% of each calendar month                   |
| Maintenance  | Sundays 02:00 to 06:00, announced 5 days ahead |
| Backup       | Daily, kept 30 days, restore tested quarterly  |

| Priority | Example                                | Response   | Resolution   |
|----------|----------------------------------------|------------|--------------|
| 1        | Portal down for all customers          | 30 minutes | 4 hours      |
| 2        | Tracking or invoices down              | 2 hours    | 1 day        |
| 3        | Feature not working for some customers | 1 day      | 5 days       |
| 4        | Question or minor defect               | 2 days     | Next release |

Availability excludes maintenance and outages caused by the Customer or its carriers.

# Service credits

| Availability in the month | Credit on the monthly fee |
|---------------------------|---------------------------|
| 99.0% to under 99.5%      | 5%                        |
| 98.0% to under 99.0%      | 10%                       |
| Under 98.0%               | 20%                       |

Credits are the Customer's sole remedy for missed service levels and are deducted from the next invoice.

# Reporting

The Provider sends a monthly service report with availability, incidents by priority and response times, and meets
the Customer every quarter to review it.

# Term and termination

This agreement runs for the term stated above. Either party may terminate it with three months' written notice, or at
once if availability is under 98.0% for three months in a row.

# Signatures

| For the Provider            | For the Customer                    |
|-----------------------------|-------------------------------------|
| Jane Doe, Managing Director | John Smith, Chief Operating Officer |
| Signature: ________________ | Signature: ________________         |
| Date: _____________________ | Date: _____________________         |
