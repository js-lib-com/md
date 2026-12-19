<!--
Use when: a service outage or serious defect is over, to record what happened and stop it happening again.
Value: learning without blame: a shared timeline, the root cause and actions with owners, so the next incident is
  shorter or never happens.
Structure: Facts, impact box and tiles come from properties; a fact, the box and a tile keep their label when a value
  is not set. Sections are top level headings, numbered by the generator, that follow each other without page breaks;
  the timeline and actions are tables.
-->

# Summary

On 2027-12-20 the shipment tracking page showed an error for all shipments of carrier B, then for all carriers. Carrier
B had changed its tracking interface without notice; the portal treated the new date format as an error and stopped
the whole tracking update.

# Timeline

| Time  | Event                                                                    |
|-------|--------------------------------------------------------------------------|
| 09:10 | Carrier B releases a new version of its tracking interface               |
| 09:12 | Tracking updates start failing; the portal shows an error page           |
| 09:37 | Service desk reports a spike in tracking calls; incident opened          |
| 10:05 | Cause found: new date format in carrier B messages                       |
| 10:40 | Carrier B messages skipped; other carriers' tracking back                |
| 11:52 | Fix for the new date format deployed; all tracking back, incident closed |

# Root cause

The tracking update parsed all carrier messages in one batch, so one bad message stopped every carrier. No alert
watched failed updates; the service desk noticed first.

# Resolution

The parser accepts both date formats, and a message that cannot be read is logged and skipped instead of stopping the
batch.

# Actions

| ID | Action                                            | Owner      | Due        | Status |
|----|---------------------------------------------------|------------|------------|--------|
| A1 | Accept both carrier B date formats                | Paul Brown | 2027-12-20 | Done   |
| A2 | Skip and log unreadable messages                  | Paul Brown | 2027-12-20 | Done   |
| A3 | Alert within 5 minutes of failed tracking updates | Paul Brown | 2028-01-14 | Open   |
| A4 | Agree interface change notice with all carriers   | John Smith | 2028-01-31 | Open   |

# Lessons

Treat every external interface as able to change without notice: validate each message on its own, and alert on
failures before customers notice.
