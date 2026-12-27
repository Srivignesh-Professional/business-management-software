# Business Management Software (v1)

A multi-tenant web app where several small businesses manage clients, projects, tasks, employees, services, payments, spendings and schedules. Each business's data is private. Web only, responsive, built to run on one small server (2 GB RAM).

> **Status:** all seven build phases are written. The code has **not yet been compiled or run**; run `mvn test` and click through every role before relying on it. See "Known gaps".

## 1. Tech stack
Java 25, Spring Boot 4.0.0 (MVC, Security, Data JPA, Validation, Actuator, Flyway), Thymeleaf, HTMX 2 and Chart.js 4 and FullCalendar 6 (all served locally from `static/js`), PostgreSQL, Maven, JUnit and Testcontainers. Styling is a hand-written stylesheet (`static/css/app.css`) built on design tokens (CSS variables), with self-hosted Inter (variable woff2, OFL licence) and a Lucide icon sprite (ISC licence) in `static/`. No frontend framework, no CDN.

## 2. Roles and what they can do
| Role | Routes | Can do |
|---|---|---|
| SuperAdmin | `/super` | Create businesses with their first Admin, set business Active/Suspended, close or reopen an Admin, reset an Admin's password, manage logos. Cannot see business data. |
| Admin (business owner, one per business) | `/admin` | Everything inside their business: services, clients, projects, tasks (assign, approve, reject, close, cancel), employees and roles, payments, spendings and analysis, CSV export, schedules, dashboard, calendar. |
| Employee | `/me` | See assigned projects (read only) and own tasks, start tasks, comment, submit for review, view own profile (no salary), change password, own calendar. |

## 3. Sign in and accounts
- **Login ID is numeric**: business code (1001 for the first business, then 1002, ...) followed by the user number inside that business (10001 for its first user, then 10002, ...). Examples: `100110001` (business 1, user 1), `100210003` (business 2, user 3). Numbers are issued atomically by the database and never change. The SuperAdmin keeps the Login ID set in the environment. Email is contact info only and is unique per business.
- New accounts get a temporary password shown **once** to the creator; the user must change it at first sign in (the filter redirects until they do).
- 5 failed attempts lock that Login ID for 15 minutes. Sign-in errors never reveal whether a Login ID exists.
- The first SuperAdmin is created at startup from environment variables, only if none exists.
- On **every request** the user's status, deleted flag and business status are re-checked, so closing, suspending, inactivating or deleting takes effect immediately.

## 4. Business rules (all enforced in service classes)
- **Services**: business-wide catalog, no price, Active/Closed. Closing is blocked while an Ongoing project uses it.
- **Clients**: Pending, Ongoing, Closed. Pending to Ongoing/Closed, Ongoing to Closed (blocked while the client has Ongoing projects), Closed back to Ongoing. A service cannot be removed from a client while an Ongoing project of that client uses it.
- **Projects**: only under Ongoing clients; service type must be one of the client's Active services; quantity 1-500; approximate amount optional and above zero; end date not before start date. **Creating a project creates one task per unit** ("Name - Task N", To do, Normal, unassigned, due on the project end date). Quantity can grow (new tasks numbered on) or shrink only by cancelling unassigned Created tasks, highest number first. A project cannot close while tasks are open. Project page shows total received (excluding voids) and the **approximate** pending balance.
- **Tasks**: Created (no assignee), Assigned (has an assignee, not started), In progress, Pending approval, Closed, Cancelled. Employees may start (Assigned to In progress) and submit (In progress to Pending approval) only. The Admin approves (to Closed), rejects (back to In progress, comment required, task flagged Rejected until resubmitted), closes or cancels any open task. Only employees assigned to the project can receive its tasks. Tasks of inactive or deleted employees are flagged for reassignment.
- **Employees**: name, role, monthly salary (> 0, Admin only), joining date, date of birth (in the past), email, mobile (10-15 digits, optional +). Inactivate (reversible) or soft delete. Unassigning from a project is blocked while they have open tasks in it. Employee roles are labels only and are soft-deleted (blocked while in use).
- **Payments / spendings**: amount > 0, date defaults to today in the business time zone (payments cannot be in the future), optional project (payments need an Ongoing one), no project shows as **Others**. "Delete" is a **void with a required reason**: the row stays visible, marked voided, and is excluded from every total.
- **Schedules**: standalone named date ranges (Admin only); soft delete with a reason; "Show deleted" toggle.

## 4a. UI behaviour
- Lists show 20 rows per page with a pager that keeps filters. Destructive actions (void, delete, close, cancel, reject, status changes, resets) ask for confirmation in a native dialog; reasons are still typed inline. Success and error messages appear as toasts. Buttons show a spinner and disable themselves while submitting. The dashboard figures shimmer while the period changes. 403/404/500 have friendly pages.
- Logo: a business logo appears for its users; with no logo (and for the SuperAdmin and the sign-in page) the product logo is shown.

## 4b. Design system
- **Palette:** Cloud Dancer `#F0EEE9` surfaces, one accent (Aqua Splash `#7BC4C4`, hover `#62B1B1`), ink `#14282B` text, muted `#5B6B6D`, aqua-deep `#1F6F72` for links and small accents, success/warning/danger only for meaning. Text on aqua is always ink. Input borders use `#7F9092` so form fields meet the 3:1 boundary contrast; focus uses a 2px aqua-deep outline plus a soft aqua halo.
- **Forms:** floating-label inputs (added by `ui.js`, so templates stay plain HTML). "New ..." / "Add ..." / "Record ..." forms are marked `data-popup` and open as modal dialogs from a "+" button in the page header; without JavaScript they stay inline on the page.
- **Navigation:** the Admin sidebar is grouped Work / People / Finance / Planning with icons and the business logo and name; the active item has an aqua-tint background and an aqua bar.
- **Tables:** uppercase muted headers, row hover, status badges (always carry a word), compact action buttons; tables become cards on phones.

## 4c. Business theme
The SuperAdmin picks Primary (buttons, highlights), Secondary (links, small text) and Tertiary (page background) when creating a business; the Admin can change them later under **Profile & theme**. Colours are validated for readable contrast (button text, link text on white and on the tint, ink on the background) and served per business as `/theme.css`. The sign-in page and SuperAdmin pages use the product palette. Tasks show an "Assigned on" date (business time zone).

## 5. Dashboards and calendar
- **Admin dashboard**: period selector (HTMX), income, spent, net profit/Net loss, change vs previous period, ongoing projects, 6-month income vs spending chart, upcoming schedules, awaiting-approval and overdue tasks.
- **Employee dashboard**: open, overdue, rejected tasks and an Up next list. **SuperAdmin dashboard**: business counts and recent businesses.
- **Calendar (Phase 7)**: `/admin/calendar` shows task due dates and schedules; `/me/calendar` shows the employee's own task due dates only (employees do not see schedules). Overdue tasks carry a warning mark, schedules are prefixed "Schedule:". It loads all events from `/…/calendar/events` (JSON built by hand, tenant-scoped).

## 6. Security model
- `business_id` always comes from the signed-in user, never from a request. Business data is loaded with `findByIdAndBusinessId`-style queries; other businesses' records return **404**.
- Database foreign keys include `business_id`, so a row cannot point into another business.
- Role checks on routes (`/super`, `/admin`, `/me`) plus ownership checks in services. CSRF on. BCrypt passwords. HTTP-only, same-site session cookies (`COOKIE_SECURE=true` in production).
- CSP: scripts only from the app itself. **Styles allow `'unsafe-inline'`** because FullCalendar injects a style tag; remove it if you replace the calendar.
- Logo upload: checked by content (PNG/JPEG magic bytes and decodable), max 1 MB, re-encoded (metadata dropped) and scaled to fit 256x256, served from one route with caching and `nosniff` headers.
- CSV export neutralises cells starting with `= + - @ tab CR`, UTF-8 with BOM, excludes voided rows.
- Audit entries (`audit_log`, actor taken from the signed-in user) cover: business creation, business and Admin status changes, Admin password resets, logo changes, employee create/update/inactivate/reactivate/delete/password reset, employee role create/rename/delete, client/project/service status changes, task approve/reject/close/cancel, payments and spendings (add and void), schedule deletions and password changes. Passwords are never logged.

## 7. Code layout (`com.bms`, package by feature)
`config` (security, SuperAdmin bootstrap) · `common` (tenant helper, error advice, audit, business clock, money format) · `auth` · `business` (businesses, logo) · `client` · `servicecatalog` (entity `CatalogService`, logic `CatalogServiceManager`) · `project` · `task` · `employee` (employees and roles) · `payment` · `spending` · `schedule` (schedules and calendar) · `dashboard`. Flow: controller → service → repository. Open Session in View is off. Schema is in `db/migration/V1__init.sql` (Flyway). Templates: `layouts/shell.html` (head, Admin sidebar, Employee sidebar fragments) plus one template per page.

## 8. Run locally
1. PostgreSQL: `createdb bms` with user/password `bms` (or set `DB_URL`, `DB_USER`, `DB_PASSWORD`).
2. Set `SUPERADMIN_LOGIN_ID` (8 chars), `SUPERADMIN_NAME`, `SUPERADMIN_EMAIL`, `SUPERADMIN_PASSWORD`.
3. `mvn spring-boot:run`, open http://localhost:8080 and sign in as the SuperAdmin. Create a business; copy the Admin's Login ID and temporary password from the one-time screen.
4. Typical first run as Admin: add a service, a client (set it Ongoing), a project, an employee role, an employee, assign the employee to the project, then assign tasks.

## 9. Deployment
One JAR under systemd, PostgreSQL on the same server, Caddy for HTTPS. Files are in `deploy/`.
1. `mvn -DskipTests package`; copy `target/bms-1.0.0.jar` to `/opt/bms/bms.jar`.
2. `/etc/bms.env`: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `SUPERADMIN_*`, `COOKIE_SECURE=true`.
3. `cp deploy/bms.service /etc/systemd/system/ && systemctl enable --now bms`; add 2 GB swap; Caddy uses `deploy/Caddyfile`.
4. Health: `GET /actuator/health`. Logs: `journalctl -u bms` (set `SystemMaxUse=500M`).
5. Nightly backup: `deploy/backup.sh` via cron (needs `BACKUP_REMOTE`, an rclone remote).
6. **Restore (test once):** `systemctl stop bms; dropdb bms; createdb -O bms bms; gunzip -c bms-DATE.sql.gz | psql -U bms bms; systemctl start bms`.
7. **Update:** replace the jar and `systemctl restart bms` (Flyway migrates on start).

## 10. Testing
`mvn test`. Included: Login ID format, Indian money format, CSV cell escaping, and a Testcontainers (real PostgreSQL, needs Docker) tenant-isolation test. Testcontainers 2 artifact and package names are used; adjust if your resolved version differs.

## 11. Known gaps (be aware before going live)
- **Never compiled or run**; expect small fixes.
- Remaining spec tests: role-route refusal, logo and CSV isolation, task ownership, every status transition, lockout, voided totals, deleted/suspended access.
- **Tailwind is not used.** Styling is a hand-written token stylesheet (`app.css`). Adopting Tailwind means rewriting every template's classes plus wiring the standalone CLI into Maven; not done, and untested here.
- Native dialogs exist only for confirmations; create/edit forms are still inline on the page, and the mobile menu is a scrollable bar rather than a slide-out sidebar.
- Pagination is done in memory after loading the list (fine at small scale).
- Audit entries do not cover project/task field edits, client edits or service edits (only the actions listed in section 6 plus statuses).
- Currency: **INR only** for now. The business form no longer asks for currency, and all money shows as rupees with Indian grouping.
- Change-password does not ask for the current password. Calendar returns all events rather than the visible range. The project service dropdown is not filtered by client (the server validates it).

## 12. Possible future upgrades
Multiple Admins per business and finer permissions · email/SMS notifications and password-reset by email · invoices, PDF receipts and online payments · payroll and attendance · task board (kanban), file attachments and time tracking · recurring schedules, linking schedules to tasks/employees, drag-to-reschedule calendar · reports (profit by project/client, exports to Excel/PDF), budgets vs actuals · multi-currency and multi-language · two-factor sign-in and session management screen · client portal · public API and webhooks · native mobile apps · dark mode and per-business branding colours · full-text search and saved filters.
