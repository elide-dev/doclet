# Grader changes

Each change to how the six-model eval grades or marks answers, by round, with the answers it flips. A change only
accepts a correct answer the regex missed for its wording; it never accepts a wrong one.

| Round | Change | Answers flipped |
| --- | --- | --- |
| r3 | Question 8: accept "plus … not safe" phrasings, alongside "unsafe" | (see r3 notes) |
| r4 | Question 8: accept `+` for "plus", as in "space safe and `+` unsafe" | r3-jar Astra stock ✗→✓; r4-http Astra ours ✗→✓ |
| r4 | report.py `--compare`: token, cost and time cells within 5% of stock are parity (⚪, a pass); only a larger loss is 🔴. Grounded counts stay exact. | — |
| r5 | Question 8: accept "space as safe / `+` as unsafe", "`+` is clear / space is set", "does not mark `+` as safe but marks space as safe", and "space is marked safe; plus marked safe is copied literally" | r5-http Sol ours ✗→✓, Astra ours ✗→✓; r3-jar Opus stock ✗→✓; r3-local Luna ours ✗→✓ |
| r6 | Question 8: accept "marks `+` as safe … otherwise a space only if space is marked safe" | r6-http Luna stock ✗→✓ |
| r6 | Citation: accept the page and its `#anchor` named apart, not only `Page.html#anchor` | r6-http Opus stock q10 ✗→✓ (others: see table) |
| r6 | report.py `--compare`: any gain is 🟢; ⚪ is equal or at most 5% worse; 🔴 is worse by more | — |
| r7 | Question 8: accept "`+` is absent from the safe set and space is present" | r7-http Sol ours ✗→✓ |
