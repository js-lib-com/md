<!--
Use when: a sprint or iteration ends and the team reviews how it worked.
Value: continuous improvement: a few owned actions per sprint, with delivery and team mood tracked over time.
Structure: Details, sprint goal and delivery tiles come from properties; every detail line is hidden when its value
  is not set, while the goal box and tiles keep their label. Sections are top level headings, numbered by the
  generator, that follow each other without page breaks.
-->

# Sprint review

The sprint goal was partly met: card payment works in the test environment, but only with the provider's sandbox
cards; issue I-014 blocks real test cards. Two stories, 5 points, move to sprint 10.

# What went well

- Pairing on the payment flow spread provider knowledge across the team.
- Daily demo to the service desk found two usability problems early.
- Build time down from 14 to 6 minutes after the pipeline cache fix.

# What to improve

- Provider sandbox problems were escalated after four days, not on the first day.
- Stories entered the sprint without acceptance criteria for error cases.
- Code reviews waited up to a day when the lead developer was in workshops.

# Actions

| Action                                                        | Owner        | Due        |
|---------------------------------------------------------------|--------------|------------|
| Escalate external blockers at the next stand-up               | Paul Brown   | Ongoing    |
| Add error cases to the definition of ready                    | Mary Johnson | 2027-10-25 |
| Any two developers can approve a review                       | Paul Brown   | 2027-10-25 |
