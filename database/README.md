# Database Notes

## Current Baseline

- `schema.sql` now follows the new `backend/` model instead of the legacy `server/` schema.
- `students.guardian_id` references `parents.id`, not `users.id`.
- `psychological_assessments.assessor_id` should store `users.id`.
- `resource_shares.shared_by` should store `users.id`.
- Added performance indexes for hot paths:
  - `messages(receiver_id, created_at)` as `idx_messages_receiver_created`
  - `ai_recommendations(recommended_teacher_id)` as `idx_ai_teacher`
  - `teacher_student_matches(student_id, status)` as `idx_matches_student_status`

## Migration Guidance

- Old test data that wrote `students.guardian_id = users.id` must be converted to the corresponding `parents.id`.
- Existing teacher-created psychological assessments must rewrite `assessor_id` from `teachers.id` to the teacher's `users.id`.
- Existing shared-resource records must rewrite `shared_by` to the sharing user's `users.id`.

## Initialization Order

1. Run `reset-local.ps1`, or manually execute `schema.sql` and `seed.sql`.
2. `reset-local.ps1` will also copy `seed-assets/` into the runtime upload directory so seeded downloads can work immediately.
3. Start `backend/` and connect the frontend to the new routes directly.
