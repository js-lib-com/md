<!--
Use when: a team or a person tells a manager or stakeholders, every week, how the work is going.
Value: a two minute read that shows progress, what comes next and where help is needed, before it becomes a problem.
Structure: Period, details and in short box come from properties. Headings are not numbered; done, next, blockers and
  help needed are short lists under top level headings.
-->

# Done

- Slot list and booking confirmation work end to end in the test environment.
- Bookings can be changed or cancelled up to 24 hours before the slot.
- Accessibility review of the booking pages: two minor findings, both fixed.

# Next

- Customer tests with eight customers, Monday to Wednesday.
- Reminder emails the day before a slot.
- Load test of the slot API at peak season volume.

# Blockers

- The carrier API allows 10 requests a second; peak season needs about 25. Bluefield IT is asking the carrier for a
  higher limit; we cache slots for one minute meanwhile.

# Help needed

- Jane: please raise the rate limit at the Bluefield steering meeting on Thursday if IT has no answer by then.
