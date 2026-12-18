<!--
Use when: plans and estimates rest on facts not yet confirmed, e.g. availability, volumes, supplier terms or dates.
Value: hidden risks surface early: each assumption is checked by a date, and a wrong one becomes a risk or a change.
Structure: Landscape pages. Details and summary tiles come from properties; every detail line is hidden when its
  value is not set, while tiles keep their label. Sections are top level headings, numbered by the generator, that
  follow each other without page breaks; assumptions are tables with the impact if wrong and how they are checked.
-->

# Open assumptions

| ID    | Assumption                                 | Impact if wrong                    | How to validate                  | Owner        | Due        |
|-------|--------------------------------------------|------------------------------------|----------------------------------|--------------|------------|
| A-006 | 30 pilot customers sign up in November     | Pilot results not representative   | Count sign-ups weekly            | Mary Johnson | 2027-11-19 |
| A-007 | Payment provider certifies in four weeks   | Card payment misses the release    | Written date from provider       | Paul Brown   | 2027-11-12 |
| A-008 | Service desk staff are free for training   | Slow answers after go-live         | Confirm with desk manager        | Jane Doe     | 2027-11-26 |

# Closed assumptions

| ID    | Assumption                                 | Closed     | Result    | Outcome                                                  |
|-------|--------------------------------------------|------------|-----------|----------------------------------------------------------|
| A-001 | Customers already have accounts for login  | 2027-07-22 | Validated | 92% of active customers have an account                  |
| A-002 | Cloud tenant meets security rules          | 2027-08-05 | Validated | Security review passed                                   |
| A-003 | Design agency delivers within six weeks    | 2027-08-19 | Invalid   | Two weeks late; pilot moved, see decision D-004          |
| A-004 | Tracking data is available by API          | 2027-09-02 | Validated | Logistics API documented and tested                      |
| A-005 | Peak load below 500 users at once          | 2027-10-08 | Validated | Load test at 800 users passed                            |
