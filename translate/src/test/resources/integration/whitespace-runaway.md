# Getting started

The language, the frameworks, the database and the number of repositories wait for decisions ([ADR-0004](../05-architecture-decisions/adr-0004-service-size.md) service size, [ADR-0009](../05-architecture-decisions/adr-0009-database-technology.md) database technology, [ADR-0012](../05-architecture-decisions/adr-0012-event-broker-and-integration-platform.md) event broker). The page is updated when they are taken.

What a new developer needs in the first days: what to read, which repositories exist, which tools to install, and how to build and run Optima on their own machine. The goal is a first safe change within two weeks of joining (Q-MNT-5 in [Maintainability](../03-quality-requirements/10-maintainability.md)).

## Read first

In this order, about one day of reading:

1. [Vision, scope and goals](../01-vision-scope-and-goals/README.md): why Optima is built and what is in scope.
2. [Solution strategy](../06-architecture-description/04-solution-strategy.md) and [Building blocks](../06-architecture-description/05-building-blocks.md): the parts of Optima and what each owns.
3. [Vocabulary](../07-domain-model/07-vocabulary.md): the words Optima uses, and the legacy words they replace. Use these words in code, tests and talk.
4. [Index of decisions](../05-architecture-decisions/02-index.md): what is decided and what is still open.
5. The functional requirements of the release you work on (for example [Work intake](../02-functional-requirements/02-work-intake.md)) and the [Legacy behavior register](../04-legacy-behavior/README.md) entries it names.
6. The rest of this guide, above all [Module rules](03-module-rules.md) and [Adding a business rule end to end](06-adding-a-business-rule.md).

## The repositories

All repositories are in the company GitLab, group `optima`, on the company private network.

| Repository | What it holds | Who changes it |
|---|---|---|
| Optima code (one or more, *to create*) | The modules, the assemblies that build the packages, the machine-readable contracts, the tests below acceptance level, the database migrations | Developers |
| Optima deployment (*to create*) | Packaging, configuration per environment (without secrets), deployment scripts | The deploy team ([Deployment](../06-architecture-description/07-deployment.md)) |
| `specs` | These specifications | The team; decisions as described in each document |
| `acceptance` | The acceptance scenarios, run against today's system and against Optima | Developers and testers; a change to an existing scenario needs approval ([Branching, review and commits](05-branching-review-and-commits.md)) |
| `docs` | The study documentation of today's system | The team, when a fact about today's system is missing |
| `vxfield`, `soap`, `ldap` | The legacy reference: decompiled sources, the interface contracts and samples, the mock directory for logins | Rarely; see [Using the legacy workspace](07-using-the-legacy-workspace.md) |

Whether Optima's code lives in one repository or in one per deployable is an open question of this guide.

## Tools

| Tool | Use | Status |
|---|---|---|
| Java 21 (a long-term support version) | Server code | Suggested by the architecture proposal; to confirm |
| Spring Boot or Quarkus | Application framework | To decide |
| Maven | Build; the module layout is a Maven multi-module build | Suggested; the legacy reference is built the same way |
| Git and the company GitLab | Code, review, continuous integration | Given |
| A container runtime (Docker or similar) | Local database, broker and stubs | Planned |
| PostgreSQL | Main database | Candidate in [ADR-0009](../05-architecture-decisions/adr-0009-database-technology.md) |
| An IDE of the developer's choice | Code formatting comes from the build, not from the IDE | Planned |

## Build and run on your machine

- **One command builds everything and runs the fast tests** (unit and module tests, the module rule checks). A second command also runs the contract and acceptance tests.
- **Locally, Optima runs in the all-in-one profile**: one process with every module and one database with both divisions ([Runtime profiles](../06-architecture-description/07-deployment.md#runtime-profiles)). It is the same package that the other environments run, with local configuration.
- **What runs next to it in containers:** the database, the broker if one is chosen, an identity provider with test accounts, and stubs for the systems Optima calls (SAP through its company platforms, OMS). The stubs record what Optima sends, so tests can check it.
- **Nothing local reaches a real system.** Outbound addresses point at the stubs, notifications are redirected, and the local data is synthetic ([Cross-cutting concepts](../06-architecture-description/08-cross-cutting-concepts.md#outside-production)).
- **Reference data for local work** comes from a versioned seed set kept with the code, not from a copy of production.

## The first week

1. Get access to the GitLab group, the test environments and the identity provider's test accounts.
2. Build the code and run Optima locally; run one acceptance scenario against it.
3. Read the pages listed above; ask about every word in the vocabulary you don't know.
4. Run the same acceptance scenario against today's system in the legacy workspace ([Using the legacy workspace](07-using-the-legacy-workspace.md)).
5. Take a small story with a team member: one business rule, from its scenario to the code ([Adding a business rule end to end](06-adding-a-business-rule.md)).

<!-- sources (docs @ a8aa5d8):
     target-architecture/02-target-architecture.md#technology-suggested-to-confirm
     target-architecture/02-target-architecture.md#code-modules-vs-deployment-units
     target-architecture-drafts/02-runtime-profiles-and-ownership.md
     acceptance-testing/02-the-rewrite.md
     README.md
-->
