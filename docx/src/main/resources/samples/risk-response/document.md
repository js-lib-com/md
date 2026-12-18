<!--
Use when: the risk register shows risks that need more than a line, a planned response with owner, trigger and budget.
Value: the project is ready before a risk happens: who acts, on which signal, and what reserve pays for it.
Structure: Details and strategy tiles come from properties; every detail line is hidden when its value is not set,
  while tiles keep their label. Sections are top level headings, numbered by the generator, that follow each other
  without page breaks; responses and triggers are tables. Risk IDs match the risk register.
-->

# Responses

| ID  | Risk                     | Strategy | Response                    | Owner        |
|-----|--------------------------|----------|-----------------------------|--------------|
| R01 | No Carrier C interface   | Mitigate | Agree date, daily file      | John Smith   |
| R02 | Launch in peak season    | Avoid    | Go live by 2027-12-10       | Jane Doe     |
| R03 | Calls stay high          | Accept   | Desk redirects callers      | Mary Johnson |
| R04 | Billing overload         | Mitigate | Nightly invoice copy        | Paul Brown   |

# Triggers and contingency

| ID  | Trigger                       | Contingency plan            | Reserve (EUR) |
|-----|-------------------------------|-----------------------------|--------------:|
| R01 | No date by 2027-10-01         | Daily file import           |        12,000 |
| R02 | Pilot late on 2027-11-26      | Go live on 2028-02-07       |         8,000 |
| R03 | Over 5,500 calls a month      | Two weeks of extra desk staff |       5,000 |
| R04 | Billing above 2 s in test     | Separate invoice database   |             0 |

# Residual risk

No open risk scores 12 or more after these responses; R02 stays at 9 until go-live is confirmed.
