# Meganar Technologies — HRMS

A full-stack Human Resource Management System with three role-based panels that share
**one login, one backend, and one database**:

- **Admin / HR** → employees, attendance, leave, payroll, departments, recruitment,
  policy documents, reports, employee requests, notifications
- **Team Lead** → my team, team leave approvals, attendance, timesheets, project board,
  performance reviews, announcements & two-way team messages
- **Employee** → profile, attendance (check in/out), leaves, project/tasks, salary/payslips,
  requests (with attachment), notifications

**Tech stack:** React (Vite) + MUI · Spring Boot 3.3 (Java 21) · PostgreSQL

This repository contains three folders — `frontend/`, `backend/`, `database/` — and this
README has everything needed to run the project.

---

## Prerequisites

Install these before starting:

| Tool | Version | Notes |
|---|---|---|
| **Java (JDK)** | 21 | required for the Spring Boot backend |
| **Maven** | 3.9+ | to build/run the backend |
| **Node.js** | 18+ | with npm, for the frontend |
| **PostgreSQL** | 14+ | the database |
| A **Gmail account** | — | with an **App Password** (for welcome / password-reset emails) |

> Gmail App Password: enable 2-Step Verification on the Google account, then create an
> App Password under Google Account → Security → App Passwords. Use that 16-character value
> (not your normal Gmail password).

---

## Step 1 — Database

Create the database and run the scripts **in the exact order below**. The backend runs with
`ddl-auto=validate`, so **every** script must be applied or the backend will not start.

```bash
createdb hrms_db

# --- Core schema (run first, in this order) ---
psql -d hrms_db -f database/schema.sql
psql -d hrms_db -f database/constraints.sql
psql -d hrms_db -f database/indexes.sql
psql -d hrms_db -f database/views.sql
psql -d hrms_db -f database/procedures.sql
psql -d hrms_db -f database/triggers.sql

# IMPORTANT: seed the base roles (ADMIN, HR, etc.). Without this, the first
# signup fails with "Default role not configured".
psql -d hrms_db -f database/seed_roles.sql

# --- Migrations (run all, in this order) ---
psql -d hrms_db -f database/migration_admin_name.sql
psql -d hrms_db -f database/migration_admin_employee_backfill.sql
psql -d hrms_db -f database/migration_security.sql
psql -d hrms_db -f database/migration_user_provisioning.sql
psql -d hrms_db -f database/migration_policy_documents.sql
psql -d hrms_db -f database/migration_recruitment.sql
psql -d hrms_db -f database/migration_employee_requests.sql
psql -d hrms_db -f database/migration_employee_request_extras.sql
psql -d hrms_db -f database/migration_teamlead.sql
psql -d hrms_db -f database/migration_teamlead_flag.sql
psql -d hrms_db -f database/migration_teamlead_slice2.sql
psql -d hrms_db -f database/migration_leave_certificate.sql
psql -d hrms_db -f database/migration_team_messages.sql
psql -d hrms_db -f database/migration_request_date_needed.sql
psql -d hrms_db -f database/migration_fix_applicant_stage.sql
psql -d hrms_db -f database/migration_drop_leave_status_trigger.sql
```

Optional demo data (skip for a clean start): `sample_data.sql`, `sample_data_employee_demo.sql`.

---

## Step 2 — Backend configuration (secrets)

Secrets are kept in a local file that is **git-ignored and not included** in this repo.
Copy the template and fill in your own values:

```bash
cp backend/src/main/resources/application-local.properties.example \
   backend/src/main/resources/application-local.properties
```

Edit `backend/src/main/resources/application-local.properties` and set:

| Property | Value |
|---|---|
| `spring.datasource.username` | your PostgreSQL user (default `postgres`) |
| `spring.datasource.password` | your PostgreSQL password |
| `app.jwt.secret` | any random **32+ character** string |
| `spring.mail.username` | your Gmail address |
| `spring.mail.password` | your Gmail **App Password** |

> The backend refuses to start with a placeholder/empty JWT secret — use a real 32+ char value.

---

## Step 3 — Run the backend

```bash
cd backend
mvn clean install
mvn spring-boot:run
```

Runs on **http://localhost:8080**.

**First run:** the **first account you sign up becomes the ADMIN** (with a linked HR employee
record). Use it to log in and manage the system.

---

## Step 4 — Run the frontend

```bash
cd frontend
npm install
npm run dev
```

Runs on **http://localhost:5173**. Open it and log in with the admin account from Step 3.

---

## Roles & routing

| Role | Lands on | Panel |
|---|---|---|
| ADMIN / HR | `/dashboard` | Admin |
| TEAM_LEAD / MANAGER | `/tl/dashboard` | Team Lead |
| EMPLOYEE / INTERN | `/emp/profile` | Employee |

- Make someone a **Team Lead**: Employees → **Make TL**.
- Assign a team: set an employee's **manager** to that team lead.

---

## Key behaviours (how it works)

- **Leave routing:** leaves **under 5 days** → the team lead approves/rejects directly (HR
  gets an FYI). Leaves of **5 days or more** → the team lead can only **Move to HR**, and HR
  makes the final decision.
- **Employee requests** are **private** between the employee and HR — team leads cannot see them.
- **Notifications are targeted:** each user sees only notifications addressed to them, plus
  system-wide broadcasts.
- **Team messages are two-way:** a team lead *and* their team members can post in the team thread.

---

## Troubleshooting

- **Backend won't start / "schema validation failed"** → a migration wasn't run. Re-run all
  scripts in Step 1, in order.
- **Backend won't start / JWT error** → set a real 32+ character `app.jwt.secret`.
- **Frontend blank page / "does not provide an export named default"** → stale install; run
  `rm -rf node_modules package-lock.json && npm install` in `frontend/`.
- **Emails not sending** → use a Gmail **App Password**, not the normal password, and keep
  2-Step Verification enabled.
