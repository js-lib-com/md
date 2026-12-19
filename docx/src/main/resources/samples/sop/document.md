<!--
Use when: a task must be done the same way every time, by whoever is on duty, e.g. a deployment, a backup restore or
  an onboarding.
Value: fewer mistakes and faster training: the steps, who does them and what to record are written down and approved.
Structure: Facts, purpose box and tiles come from properties; a fact, the box and a tile keep their label when a value
  is not set. Sections are top level headings, numbered by the generator, that follow each other without page breaks;
  procedure steps are an ordered list, and responsibilities and records are tables.
-->

# Scope

This procedure covers releases of customer portals to production, including database changes. Emergency fixes follow
the same steps, with approval from the delivery manager by phone.

# Responsibilities

| Role             | Responsibility                                     |
|------------------|----------------------------------------------------|
| On-duty engineer | Runs the deployment and records the result         |
| Release owner    | Approves the release and confirms the smoke test   |
| Service desk     | Informs customers if the deployment is rolled back |

# Prerequisites

- Release approved in the change log, with test report and release notes.
- Deployment window agreed: Tuesday or Thursday, 07:00 to 08:00.
- Backup of the production database taken in the last hour.

# Procedure

1. Announce the deployment in the operations channel, with release number and window.
2. Put the portal status page on "Maintenance in progress".
3. Deploy the release to the standby servers and run the database migration.
4. Run the smoke test: log in, track a shipment, download an invoice, start a payment.
5. Switch traffic to the standby servers and watch errors and response times for 15 minutes.
6. If errors rise above 1% or a smoke test fails, switch traffic back and open an incident.
7. Set the status page back to "Operational" and announce the result in the operations channel.

# Records

| Record                        | Where           | Kept    |
|-------------------------------|-----------------|---------|
| Deployment log and smoke test | Release ticket  | 2 years |
| Rollbacks                     | Incident report | 5 years |

# Related documents

Release notes template, incident report template and service level agreement SLA-2027-004.
