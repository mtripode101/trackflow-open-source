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

- `.env.local`
- `.env.dev`
- `.env.qa`
- `.env.prod`

The current MVP frontend expects:

```text
VITE_API_BASE_URL=http://localhost:8095
```

## Notes

- The frontend is a React/Vite MVP application.
- It consumes only the BFF, not backend internal endpoints.
- Current supported flow:
  - create application
  - list applications
  - change status
  - add note
  - view timeline
- Status options are loaded from the BFF.
- Timeline data is displayed from the MVP hybrid timeline: domain events plus note content.
- Frontend automated tests are not configured yet.
