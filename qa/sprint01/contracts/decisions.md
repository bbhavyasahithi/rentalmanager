# Decision register — owner approval required
Do not turn these suggestions into approved product behavior. Original IDs remain blocked until a written decision plus tests.
| ID | Decision needed | Suggested safe interim guard |
|---|---|---|
| 059 | Can tenant occupy two rooms concurrently? | Always reject same-room overlap; leave cross-room rule pending. |
| 060 | Property/room archive with active or historic tenancies? | Prevent destructive removal until decision; preserve history. |
| 061 | Deposits in initial MVP? PRD says must-have; decision doc says open | Do not claim scope completion or mix deposits into rent. |
| 062 | Reversal actor, permissions, timestamps, duplicate reversal response | Authenticate actor, immutable reason, one effective reversal; error vs idempotent replay TBD. |
| 063 | Changing landlord timezone after payments exist | Preserve stored local date and timestamp; migration policy TBD. |
| 064 | Phone uniqueness per owner | Do not use phone as identity; uniqueness/normalization TBD. |
| 065 | Floors first-class entity or optional room metadata | Stable room ID and property association; floor model TBD. |
| 066 | Advances, overpayment, allocation, refunds | Do not generate negative outstanding or silently allocate; approve policy first. |
| 067 | Half-paise tie rounding, numeric bounds, zero rent | Exact paise; leave ties and limits unresolved. |
| 068 | Offline editing and multi-device conflict resolution | Never claim write succeeded if not confirmed; preserve unsent draft if approved. |
Additional: 081 contact format, 093 archive, 122 earliest acceptable backdate, 149/150/154 offline policies, 135 drilldown interaction and 050 draft dismissal. PO to approve separately. UI presentation is separate design workstream.
