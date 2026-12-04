# Data retention

## What it is

What is kept, archived or deleted, and for how long. Today's system keeps only recent work in its working database: every night it moves finished work older than 90 days, with the messages exchanged for it, to a separate archive database, and deletes old logs after a retention set per kind, without a copy. Support brings archived work back when needed, one order at a time; anyone analyzing past work finds about three months in the system, the rest in the archive, and no message with SAP, OMS or the tablets older than 15 days. In production about 6,500 to 8,100 tasks are archived a night, 6.74 million since 2023-09-29; 215,697 tasks were still open, 49,924 of them untouched for more than three years (production, 2026-10-23). About 15.2 million device movements are kept, every movement ever received (production, 2026). This page holds the business rules; the measurable targets (how far back and how fast, how long messages and positions are kept, legal periods) are in [Data retention and archiving](../03-quality-requirements/06-data-retention-and-archiving.md) (Q-RET-1 to Q-RET-6), and what happens to today's history at migration is [ADR-0011](../05-architecture-decisions/adr-0011-history-and-retention.md).

## Requirements

| ID | Requirement | Kind | Today | Related |
|---|---|---|---|---|
| REQ-RET-01 | Open work, and work finished less than 90 days ago, stays in Optima's working data, at full speed for every screen. | carried over | Finished work leaves the working database after 90 days. | Q-RET-1, ADR-0011 |
| REQ-RET-02 | Work leaves the working data only when every task of the same source order (SAP order, OMS ticket, SAP DM request) has been closed or canceled for more than 90 days (rule to agree: per order as today, or per task so that one open task no longer holds back the others). | carried over | One open task holds back the whole order. | Q-RET-2 |
| REQ-RET-03 | Finished work leaves the working data together with the messages exchanged for it with the source systems. | carried over | | ADR-0011 |
| REQ-RET-04 | Archiving keeps up with the work finished each day; what isn't reached one night is taken the next, without affecting users. | carried over | 6,500 to 8,100 tasks a night, nothing waiting (production, 2026-10-23). | |
| REQ-RET-05 | Finished work older than 90 days can be looked up from Optima, without asking support or opening another database. | changed | Only in the separate archive database. | Q-RET-1, ADR-0011 |
| REQ-RET-06 | Support can bring archived work back into the working data, by order or for a list of orders (rule to agree: whether this is a business need, and how often). | changed | Developers bring back one order at a time. | LB-W-05 |
| REQ-RET-07 | Counts and reports over a period longer than three months include the archived work, without the user combining two sources. | new | Counts and reports covering more than three months need the archive as well. | Q-RET-1 |
| REQ-RET-08 | Logs (messages with the other systems, server and tablet logs, positions, technical logs) are deleted automatically once they reach the retention set for their kind and, for server and tablet logs, their severity. | carried over | 1 to 30 days for server and tablet logs by severity; 30 days for most technical logs. | Q-RET-3 |
| REQ-RET-09 | The messages exchanged with SAP, OMS, SAP DM and the tablets are kept long enough to settle a dispute or an investigation (rule to agree: how long). | changed | 15 days; disputes rely on an unofficial copy outside the system. | LB-W-08, Q-RET-4 |
| REQ-RET-10 | Positions of crews and cars are kept for a period agreed with the data protection officer (rule to agree: how long). | carried over | 7 days. | Q-RET-5 |
| REQ-RET-11 | An SAP IS-U order already received is recognized when it is sent again, even after its work is archived, for a period agreed with the business; after that period the record is deleted (rule to agree: how long). | changed | The record is never deleted, so SAP IS-U can't resend an archived order, even years later. | LB-D-34 |
| REQ-RET-12 | Device movements are kept for a period agreed with the business, then deleted or archived (rule to agree: how long). | changed | Never deleted: about 15.2 million, every movement ever received (production, 2026). | LB-D-34 |
| REQ-RET-13 | The events of a task follow their work when it is archived, or have their own retention (rule to agree). | changed | Not archived: they stay in the working database. | LB-D-34 |
| REQ-RET-14 | Every kind of data Optima holds has a retention period agreed with the business, meeting the legal and audit periods, and nothing is kept beyond it. | new | No retention described for legal or audit reasons; some data is never cleaned. | Q-RET-3, Q-RET-6, ADR-0011 |
| REQ-RET-15 | Work open and untouched for a long time is reported to its owner, who closes or keeps it by decision. | new | 49,924 tasks untouched for more than three years (production, 2026-10-23). | Q-RET-2 |

## Decisions needed

1. **Long-open work:** close or cancel the old open orders before the migration (REQ-RET-15; [Q-RET-2](../03-quality-requirements/06-data-retention-and-archiving.md))?
2. **Message history:** keep an official log of the messages with SAP and OMS for longer than 15 days, and for how long (REQ-RET-09; [LB-W-08](../04-legacy-behavior/06-workarounds-in-use.md), Q-RET-4)?
3. **The archive:** is looking up and bringing back archived work a business need, and how often (REQ-RET-05, REQ-RET-06; LB-W-05)?
4. **Retention per kind of data:** what must be kept for legal or audit reasons, and for how long (REQ-RET-14; Q-RET-6)?
5. **History that grows without limit:** device movements, the records of orders already received, and the events left behind: keep forever, or for a set period (REQ-RET-11 to REQ-RET-13; [LB-D-34](../04-legacy-behavior/02-defects.md))?
6. **Archiving per order or per task:** should one open task keep holding back the other tasks of its order (REQ-RET-02)?
7. **Positions:** how long are positions kept, with the data protection officer (REQ-RET-10; Q-RET-5)?
8. **Today's archive database:** migrated, kept read-only and searchable, or retired after a period ([ADR-0011](../05-architecture-decisions/adr-0011-history-and-retention.md))?

<!-- sources (docs @ 8a8e37d):
     functional-description/14-data-retention.md
     database-model/03-data-lifecycle-and-archiving.md
     business-use-cases/08-administration-and-data-lifecycle.md
-->
