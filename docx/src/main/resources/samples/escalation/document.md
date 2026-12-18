<!--
Use when: an issue cannot be solved within the project's authority, budget or time, and someone above must decide.
Value: fast, informed decisions: one clear question, the options with their cost, and a date by which to decide.
Structure: Facts, decision box and tiles come from properties; a fact, the decision box and a tile keep their label
  when a value is not set. Sections are top level headings, numbered by the generator, that follow each other without
  page breaks; options are a table and the decision a table with room for signatures.
-->

# Issue

The payment provider's test sandbox has rejected all test cards since 2027-10-12. Two support tickets and a call
with their account manager have not fixed it, and they give no date.

# Options

| Option                | Schedule  | Cost (EUR) | Effect                                       |
|-----------------------|-----------|-----------:|----------------------------------------------|
| Wait for provider     | Unknown   |          0 | Go-live at risk; no date from provider       |
| Use provider B        | +2 weeks  |      9,000 | Quote received; certified in four weeks      |
| Card payment later    | +4 weeks  |          0 | Go-live on time, without card payment        |

# Recommendation

Use provider B: card payment stays in the release, and the cost fits the contingency.

# Decision

| Role          | Name       | Decision         | Signature | Date       |
|---------------|------------|------------------|-----------|------------|
| Sponsor       | John Smith |                  | <br>      |            |
