<!--
Use when: a release is about to be tested and the team, users and sponsor must agree what is tested, how and when.
Value: release decisions rest on agreed evidence: scope, entry and exit criteria and defect rules are set in advance.
Structure: Details and tiles come from properties; every detail line is hidden when its value is not set, while
  tiles keep their label. Sections are top level headings, numbered by the generator, that follow each other without
  page breaks; test levels and schedule are tables.
-->

# Scope

- In scope: delivery tracking, invoices, card payment, single sign-on and the service desk view.
- Out of scope: the mobile app and the billing system itself, tested by Finance IT.

# Test levels

| Level             | Who                 | Cases | Focus                                          |
|-------------------|---------------------|------:|------------------------------------------------|
| System test       | Portal team         |   150 | Functions, security and integration            |
| Performance test  | Portal team         |    10 | 800 users at once, page time under 2 seconds   |
| Acceptance test   | Pilot customers     |    80 | Real tasks with real accounts                  |

# Entry and exit criteria

- Entry: features done in the sprint, test data loaded, no open blocking defects from the last cycle.
- Exit: all cases run, 95% passed, no critical or high defects open, known issues signed off.

# Schedule

| Cycle   | Start      | Finish     | Goal                                           |
|---------|------------|------------|------------------------------------------------|
| Cycle 1 | 2027-11-29 | 2027-12-17 | System and performance test                    |
| Cycle 2 | 2028-01-03 | 2028-01-14 | Retest fixes, acceptance test with pilot users |
| Cycle 3 | 2028-01-17 | 2028-01-28 | Regression test before go-live                 |

# Defects

Defects go to the team tracker; critical ones are fixed within a day, high ones within three days.
