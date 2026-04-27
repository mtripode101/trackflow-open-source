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
VITE_API_BASE_URL=http://localhost:8090
```

## Notes

- The frontend is still a baseline shell.
- Implemented now: create application backend support is ready through the BFF.
- Not implemented yet: status change, notes, timeline, and pipeline UI flows.
