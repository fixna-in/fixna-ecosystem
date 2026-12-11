# website-audit-web

Website Audit frontend — Next.js 16 (App Router), React 19, TypeScript.

## Development

```bash
npm run dev          # runs on http://localhost:3003
npm run build        # production build
npm run lint         # lint
```

## Environment

Copy `.env.example` to `.env.local` and adjust:

```
NEXT_PUBLIC_API_BASE_URL=http://localhost:8080/api/v1/website-audit
NEXT_PUBLIC_APP_ENV=local
```

## Deployment

Vercel: root directory `frontend/website-audit-web`, framework preset Next.js. Production API base: `https://<api-host>/api/v1/website-audit` (shared `platform-api` host). See [`docs/deployment/website-audit.md`](../../docs/deployment/website-audit.md).
