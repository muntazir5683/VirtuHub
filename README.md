# VirtuHub

Project workspace for **Project Managers** and **Developers**.

**Stack:** Java Spring Boot · React.js (Vite) · MySQL

## Features

1. **PM-only developer accounts** — Developers cannot self-register; only the PM creates/manages them.
2. **Developer status & leave** — Active / Inactive / On Leave; developers apply for leave; PM approves/rejects (approval → On Leave).
3. **Projects, tasks & deadlines** — PM creates projects/tasks, assigns developers, sets deadlines.
4. **Daily progress** — Developers log today’s work; PM views today’s work and overall progress.
5. **Flagging** — PM flags delayed / stuck / issue-prone tasks or developers with a reason (visible to both).
6. **Notifications** — Deadline and flag alerts only.
7. **Team chat** — Per-project chat room for PM and developers.
8. **Report chatbot** — Daily / Weekly / Monthly progress reports from the database.
9. **PM Leave Query Bot** — While PM is On Leave, developers submit queries; PM handles them in a separate Leave queries inbox when back.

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
