# Database Documentation

## Tables (see `schema.sql` for full definitions)

| Table | Purpose |
|---|---|
| `roles` | User role lookup (ADMIN, HR, MANAGER, EMPLOYEE, TEAM_LEAD, INTERN) |
| `users` | Login credentials, linked 1:1 to an `employees` row optionally |
| `departments` | Department name, head, self-referencing head_employee_id |
| `employees` | Core employee record (used by Phase 1) |
| `attendance` | Daily check-in/out per employee (pending backend) |
| `leave_requests` | Leave applications and approval status (pending backend) |
| `payroll` | Generated payslips per employee per period (pending backend) |
| `job_postings` / `applicants` | Recruitment pipeline (pending backend) |
| `policy_documents` | Uploaded HR policy PDFs (pending backend) |
| `notifications` | In-app notifications (pending backend) |
| `employee_requests` | Misc employee requests to HR/admin (pending backend) |

## Load order
`schema.sql` → `constraints.sql` → `indexes.sql` → `triggers.sql` → `views.sql` →
`procedures.sql` → `sample_data.sql`

## Notable trigger
`trg_leave_status_sync` (in `triggers.sql`): when a `leave_requests.status` changes to
`APPROVED`/`APPROVED_BY_TL`, the linked employee's `status` flips to `ON_LEAVE`
automatically; on `REJECTED`, it flips back to `ACTIVE`.

## Notable views
- `v_dashboard_summary` — powers the admin dashboard's four stat cards
- `v_department_headcount` — department employee counts
- `v_payroll_summary` — flattened payroll + employee join
- `v_recruitment_pipeline` — job postings joined with applicants

## Notable procedures
- `generate_payroll(employee_id, pay_period, bonus, deduction)` — upserts a payroll row
- `mark_attendance(employee_id, date, status, check_in, check_out)` — upserts attendance
