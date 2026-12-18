<!--
Use when: describing how a system or component is designed or must be built, for developers or suppliers.
Value: fewer misunderstandings: a controlled, versioned reference that development and testing agree on.
Structure: Cover page and document control table come from properties, revisions from revisions.md; the table of
  contents is filled when Word updates fields, e.g. by update-fields.ps1 or Update Table. Chapters are top level
  headings, each on a new page.
-->

# Introduction

## Purpose

This specification defines the Telemetry Ingestion Service, which receives position and engine data from Fleet 3
vehicles and stores it for the dashboard and reports modules.

## Scope

In scope are message reception, validation, storage and retention. Dashboard and reports are specified separately in
SPEC-DSH-001 and SPEC-RPT-001.

## Definitions

| Term      | Meaning                                                     |
|-----------|-------------------------------------------------------------|
| Unit      | Telematics device installed in a vehicle                    |
| Message   | One telemetry record sent by a unit                         |
| Ingestion | Reception, validation and storage of a message              |

# Requirements

## Functional requirements

| ID     | Requirement                                                        | Priority |
|--------|--------------------------------------------------------------------|----------|
| FR-01  | Accept messages over HTTPS from authenticated units.               | Must     |
| FR-02  | Reject messages with invalid schema and log the reason.            | Must     |
| FR-03  | Discard duplicate messages, identified by unit and sequence number. | Must     |
| FR-04  | Store messages in time order per unit.                             | Must     |
| FR-05  | Publish an event for every stored message.                         | Should   |

## Non-functional requirements

| ID     | Requirement                                                   | Target          |
|--------|---------------------------------------------------------------|-----------------|
| NFR-01 | Sustained ingestion rate                                      | 5,000 msg/s     |
| NFR-02 | Latency from reception to storage, 99th percentile            | 500 ms          |
| NFR-03 | Availability per calendar month                               | 99.9%           |
| NFR-04 | Retention of raw messages                                     | 13 months       |

# Design

## Architecture

Units send messages to a load balanced pool of stateless ingestion nodes. Nodes validate messages, write them to
the time series store and publish events to the message bus. Nodes scale horizontally on CPU load.

## Message format

Messages are JSON documents:

```json
{
  "unit": "FL3-00412",
  "seq": 18233,
  "time": "2027-04-20T08:15:02Z",
  "lat": 44.4268,
  "lon": 26.1025,
  "speed": 62.5,
  "engine": { "rpm": 1850, "temp": 88 }
}
```

## Interfaces

| Interface         | Direction | Protocol         |
|-------------------|-----------|------------------|
| Unit messages     | In        | HTTPS, JSON      |
| Stored messages   | Out       | SQL, read only   |
| Message events    | Out       | AMQP             |

> Units authenticate with client certificates issued by the fleet certificate authority.

# Verification

Every requirement is verified by an automated test in the service pipeline; NFR-01 and NFR-02 by a load test of
30 minutes at 6,000 messages per second before each release.
