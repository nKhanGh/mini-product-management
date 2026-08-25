# Mini Product Management Frontend

Angular standalone application for the Mini Product Management System.

## Prerequisites

- Node.js 20.19+ or 22.12+
- npm
- API Gateway running at `http://localhost:8080`

## Run locally

```powershell
cd frontend
npm install
npm start
```

Open `http://localhost:4200`.

The development server proxies requests from `/api/**` to the API Gateway and
removes the `/api` prefix. Production builds use the URL configured in
`src/environments/environment.ts`.

## Routes

| Route       | Access    | Purpose                     |
| ----------- | --------- | --------------------------- |
| `/login`    | Public    | Login feature entry point   |
| `/products` | Protected | Product feature entry point |
| `/**`       | Public    | Not-found page              |

`AuthGuard` redirects unauthenticated navigation to
`/login?returnUrl=<requested-url>`. For this setup milestone it detects the
`accessToken` local-storage key. Login, token persistence and the HTTP
interceptor are implemented in the following frontend tasks.

## Verify

```powershell
npm test -- --watch=false
npm run build
```

The HTTP client and router providers are configured in
`src/app/app.config.ts`. The API base URL is available through the
`API_BASE_URL` injection token for feature services.
