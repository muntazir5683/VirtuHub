# VirtuHub

Project workspace for **Project Managers** and **Developers**.

**Stack:** Java Spring Boot · React.js (Vite) · MySQL

## Features

### 1. Authentication, Onboarding & Role Access
* **PM-only developer accounts:** Developers cannot self-register; only the Project Manager (PM) creates and manages developer accounts.
* **Automated credentials delivery & OTP reset:** Newly onboarded developers receive login credentials via email, and forgot-password flows use OTP verification.
* **Role-based workspace & visibility:** Separate PM and Developer workflows with role-based permissions and specialization tags (e.g., Backend, Frontend, SQA, Integration).

### 2. Attendance, Break Tracking & Date-Accurate Leave Status
* **Check-in, break & check-out flow:** Developers can check in, start/end breaks during working hours, check out, and review their attendance history with persistent state across reloads.
* **Date-accurate "On Leave" logic:** Developers apply for leave and PMs approve/reject requests; "On Leave" status and check-in restrictions apply strictly to dates covered by an approved leave rather than past or future dates.

### 3. Projects, Tasks, Deadlines & Team Management
* **Project lifecycle & filtering:** PMs create and manage projects with status tracking (`In Progress` / `Completed`) and filter views.
* **Task assignment & deadlines:** Assign tasks to team members with clear deadlines and track overdue or active items.
* **Team assignment & role badges:** Add or remove developers on project teams with specialization/role badges reflected in the UI and database.

### 4. Progress Tracking, Flagging & Alerts
* **Daily work logs:** Developers submit daily progress updates on what they worked on, while PMs monitor daily and overall team progress.
* **Task & developer flagging:** PMs can flag delayed, stuck, or issue-prone tasks or developers with an explicit reason visible to both PM and developer.
* **Focused notifications:** Real-time alerts centered on deadlines and flags so critical updates do not get buried.

### 5. Collaboration, Reporting & Leave Query Bot
* **Per-project team chat:** Dedicated project chat rooms for PMs and assigned developers to coordinate without losing context.
* **Report chatbot:** Interactive reporting assistant generating daily, weekly, and monthly progress summaries from database records.
* **PM Leave Query Bot:** When the PM is on leave, developers can log queries through the leave query bot, and the PM can review and resolve them in a dedicated inbox upon return.

## Repository layout

```
VirtuHub/
├── backend/          Spring Boot API
├── frontend/         React SPA
├── database/         MySQL schema
├── .env.example      Combined env template
└── README.md
```

## Prerequisites

- JDK 17+
- Maven Wrapper (included: `backend/mvnw`)
- Node.js 18+
- MySQL 8+

## Setup

### 1. Database

```bash
mysql -u root -p < database/schema.sql
```

### 2. Environment

Copy `.env.example` values into your environment (or IDE run config). At minimum set `DB_PASSWORD` and a strong `JWT_SECRET` for non-local use.

### 3. Backend

```bash
cd backend
./mvnw spring-boot:run
```

Windows: `.\mvnw.cmd spring-boot:run`

API: `http://localhost:8080`

### 4. Frontend

```bash
cd frontend
npm install
npm run dev
```

App: `http://localhost:5173`

Optional: `frontend/.env` with `VITE_API_URL=http://localhost:8080/api`

## Auth rules

| Action | Who | Endpoint |
|--------|-----|----------|
| Register | PM only | `POST /api/auth/register-pm` |
| Login | PM or Developer | `POST /api/auth/login` |
| Create developer | PM only | `POST /api/users/developers` |

There is **no** developer signup API or UI.

## First run checklist

1. Register a PM account.
2. Create a developer under **Developers**.
3. Create a project, assign the developer, add tasks with deadlines.
4. Log in as the developer → log today’s work, apply for leave.
5. As PM → review leave, raise a flag, open **Report bot** / **Team chat**.
6. Set PM to **On Leave** → developer uses **Leave query bot** → PM reviews under **Leave queries**.

## License

Private / use as agreed by the project owner.
