# Database Notes

## Current Baseline

- `schema.sql` now follows the new `backend/` model instead of the legacy `server/` schema.
- `students.guardian_id` references `parents.id`, not `users.id`.
- `psychological_assessments.assessor_id` should store `users.id`.
- `resource_shares.shared_by` should store `users.id`.

## Migration Guidance

- Old test data that wrote `students.guardian_id = users.id` must be converted to the corresponding `parents.id`.
- Existing teacher-created psychological assessments must rewrite `assessor_id` from `teachers.id` to the teacher's `users.id`.
- Existing shared-resource records must rewrite `shared_by` to the sharing user's `users.id`.

## Initialization Order

1. Run `schema.sql`.
2. Run `seed.sql`.
3. Start `backend/` and connect the frontend to the new routes directly.
