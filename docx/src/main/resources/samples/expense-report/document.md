<!--
Use when: claiming back business expenses paid by an employee, e.g. travel, hotels and meals, with receipts.
Value: quick, correct reimbursement: every expense has a date, category and receipt, and an approver signs the total.
Structure: The heading block comes from properties; expense lines are a table in this file, with a right aligned
  amount column, |---:|, and approval signatures follow it. The generator does not compute totals.
-->

| Date       | Category | Description                              | Receipt |       Amount |
|------------|----------|------------------------------------------|---------|-------------:|
| 2027-10-18 | Travel   | Train Springfield to Shelbyville, return | R1      |       148.00 |
| 2027-10-18 | Hotel    | Harbour Hotel, 4 nights                  | R2      |       736.00 |
| 2027-10-19 | Meals    | Pilot team dinner, 6 people              | R3      |       212.40 |
| 2027-10-20 | Meals    | Lunch with carrier C                     | R4      |        64.20 |
| 2027-10-21 | Local    | Taxi to Bluefield depot and back         | R5      |        46.00 |
| 2027-10-22 | Supplies | Printed pilot guides, 50 copies          | R6      |        78.00 |
|            |          | **Total**                                |         | **1,284.60** |
|            |          | Advance paid on 2027-10-12               |         |      -500.00 |
|            |          | **Due to employee, EUR**                 |         |   **784.60** |

Amounts in EUR, VAT included. Receipts R1 to R6 are attached; the team dinner was approved in advance by the project
sponsor.

| Employee                    | Approved by                 |
|-----------------------------|-----------------------------|
| Jane Doe                    | John Smith, project sponsor |
| Signature: ________________ | Signature: ________________ |
| Date: _____________________ | Date: _____________________ |
