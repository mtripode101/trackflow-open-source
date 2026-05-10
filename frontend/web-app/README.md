# web-app

This project contains the first TrackFlow web frontend baseline.

## Stack

- React
- TypeScript
- Vite
- TanStack Query

## Requirements

- Node.js 20+
- npm 10+

## Install

```powershell
npm install
```

## Run

### Local development

```powershell
npm run dev
```

Default local URL:

```text
http://localhost:5173
```

## Build

```powershell
npm run build
```

## Environment Files

- `.env.example`
- `.env.local`
- `.env.local.example`
- `.env.development`
- `.env.qa`
- `.env.qa.example`
- `.env.production.example`

Use Vite-compatible `VITE_*` variables only.

Default local development expects:

```text
VITE_API_BASE_URL=http://localhost:8095
```

Recommended mode baseline:

- local:
  - `.env.local`
  - `VITE_API_BASE_URL=http://localhost:8095`
- dev:
  - `.env.development`
  - `VITE_API_BASE_URL=http://localhost:8095` unless a shared dev BFF is used
- qa:
  - `.env.qa` or `.env.qa.example`
- prod:
  - `.env.production.example`

Note:

- `.env.dev` and `.env.prod` are legacy files from an earlier naming pass.
- Wave B keeps working local defaults and adds a clearer Vite baseline without introducing secrets.

## Notes

- The frontend is a React/Vite MVP application.
- It consumes only the BFF, not backend internal endpoints.
- Current supported flow:
  - register
  - login
  - restore session
  - logout
  - create application
  - list applications
  - change status
  - add note
  - view timeline
- Status options are loaded from the BFF.
- Timeline data is displayed from the MVP hybrid timeline: domain events plus note content.
- Frontend automated tests are configured with Vitest + Testing Library.

## Suggested Branch Names

- `post-mvp/sprint-4-auth-frontend-wave-b`
- `post-mvp/sprint-4-auth-frontend-wave-b-fixes`
- `post-mvp/sprint-4-auth-frontend-validation`
- `post-mvp/sprint-4-auth-backend-followups`
- `post-mvp/sprint-4-prod-readiness-followups`
