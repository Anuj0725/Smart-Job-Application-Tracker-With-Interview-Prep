# Deploying Cohort (Supabase + Render + Vercel, all free)

| Part | Where | What it is |
| --- | --- | --- |
| Database | Supabase | PostgreSQL. The API creates all tables itself (Flyway) on first start. |
| API | Render (`cohort-api`) | Spring Boot API, built from `api/Dockerfile` by `render.yaml` |
| Website | Vercel | The React site in `frontend/` (`frontend/vercel.json` sends every page to `index.html`) |

The federated-learning service (`fl-service`) is not deployed. The app keeps working without it and only the
federated-learning extras stay idle.

Order matters: database first, then the API, then the website, then connect them.

## 1. Supabase: the database

1. <https://supabase.com/dashboard> → **New project**. Pick a region near you, set a strong **database password**
   and save it somewhere safe. Leave the tables empty; the API builds them.
2. When the project is ready, click **Connect** (top of the project page) and choose **Session pooler**.
   From the connection details, note:
   - **host**, e.g. `aws-0-ap-south-1.pooler.supabase.com`
   - **port** `5432`, **database** `postgres`
   - **user**, e.g. `postgres.abcdefghijklmno` (it includes the project ref)

   Use the **Session pooler**, not the direct connection (`db.<ref>.supabase.co`, IPv6 only, which Render cannot
   reach) and not the transaction pooler on port 6543.

## 2. Render: the API

1. <https://dashboard.render.com> → connect your GitHub account.
2. **New → Blueprint**, pick this repository and the `main` branch. Render reads `render.yaml` and shows
   `cohort-api` with the values marked `sync: false`. Fill in:

   | Key | Value |
   | --- | --- |
   | `POSTGRES_HOST` | Supabase session pooler host |
   | `POSTGRES_USER` | Supabase session pooler user (`postgres.<ref>`) |
   | `POSTGRES_PASSWORD` | Supabase database password |

   Leave the rest empty for now and click **Apply**. `POSTGRES_PORT` (5432), `POSTGRES_DB` (postgres) and the
   secrets `JWT_SECRET`, `FL_POSTGRES_PASSWORD` and `CONTRIBUTION_SALT` are filled in automatically.
3. The first build takes several minutes. When the service shows **Live**, copy its address from the top of the
   page, e.g. `https://cohort-api.onrender.com`, and open `https://<api address>/health`. It should show
   `{"status":"UP"}`. In Supabase → **Table Editor** the tables now exist.

If the deploy fails, open **Logs**. A `Connection refused` / `UnknownHost` / timeout error means the host, user or
password is wrong, or the direct connection was used instead of the session pooler.

## 3. Vercel: the website

1. <https://vercel.com/new> → import this GitHub repository.
2. **Root Directory**: `frontend`. Framework preset: **Vite** (build `npm run build`, output `dist`, both automatic).
3. **Environment Variables**: add `VITE_API_BASE_URL` = the API address plus `/api/v1`,
   e.g. `https://cohort-api.onrender.com/api/v1`.
4. **Deploy**. Copy the production address, e.g. `https://cohort.vercel.app`.

If you change `VITE_API_BASE_URL` later, redeploy on Vercel (**Deployments → ⋯ → Redeploy**): the address is built
into the site.

## 4. Connect the API to the website

Render → `cohort-api` → **Environment**: set both of these to the Vercel production address, with no slash at the end:

```
APP_FRONTEND_BASE_URL=https://cohort.vercel.app
APP_CORS_ALLOWED_ORIGINS=https://cohort.vercel.app
```

Save; the API restarts. Open the website and register. With `EMAIL_VERIFICATION_REQUIRED=false` (the default in
`render.yaml`) a new account goes straight to the dashboard.

Only the production address is allowed. Vercel preview addresses (`cohort-git-…vercel.app`) are blocked unless you add
them to `APP_CORS_ALLOWED_ORIGINS`, separated by commas.

## 5. Sign in with Google, GitHub and LinkedIn

The redirect (callback) address for every provider is on the **Render API**, not on Vercel:

```
https://<api address>/login/oauth2/code/google
https://<api address>/login/oauth2/code/github
https://<api address>/login/oauth2/code/linkedin
```

- **Google**: <https://console.cloud.google.com> → create a project → **APIs & Services → OAuth consent screen**
  (External; add your email as a test user, or publish the app) → **Credentials → Create credentials → OAuth
  client ID** → Web application → under **Authorized redirect URIs** add the Google address above.
- **GitHub**: **Settings → Developer settings → OAuth Apps → New OAuth App**. Homepage URL is the Vercel address,
  Authorization callback URL is the GitHub address above. Then **Generate a new client secret**.
- **LinkedIn**: <https://www.linkedin.com/developers/apps> → **Create app** → **Products** → add
  **Sign In with LinkedIn using OpenID Connect** → **Auth** tab → add the LinkedIn address above.

Put each pair into Render → `cohort-api` → **Environment**:

```
GOOGLE_CLIENT_ID / GOOGLE_CLIENT_SECRET
GITHUB_CLIENT_ID / GITHUB_CLIENT_SECRET
LINKEDIN_CLIENT_ID / LINKEDIN_CLIENT_SECRET
```

Save. `https://<api address>/api/v1/auth/oauth/providers` then lists the providers, and the
"Continue with …" buttons appear on the login and register pages. After signing in, the provider sends you back to
the API, which forwards you to `<Vercel address>/oauth/callback` and on to the dashboard.

Keep every secret in Render only, never in Git or in Vercel.

## 6. Email codes (optional)

With `APP_MAIL_SENDER=log` the 6-digit codes (password reset, email confirmation) are only written to the
`cohort-api` log. To really send them, set in Render → `cohort-api` → **Environment**:

```
APP_MAIL_SENDER=smtp
MAIL_HOST=<your SMTP server>
MAIL_PORT=<port>
MAIL_USERNAME=<SMTP login>
MAIL_PASSWORD=<SMTP password or app password>
EMAIL_VERIFICATION_REQUIRED=true      # only once mail really arrives
```

Render's free web services may not be allowed to send mail on the usual ports (25, 465, 587). If codes do not
arrive, use a provider that also listens on port 2525 (for example Brevo's free SMTP relay), or keep
`EMAIL_VERIFICATION_REQUIRED=false`.

## 7. AI features (optional)

Get a free key at <https://aistudio.google.com/apikey> and set `GEMINI_API_KEY` on `cohort-api`. Without a key the
app uses its built-in templates instead.

## Things to know about the free plans

- The Render API sleeps after about 15 minutes without traffic; the first request after that takes up to a minute,
  so open the site a minute before a demo.
- Supabase pauses a free project after a week without activity; resume it from the Supabase dashboard.
- Render's free services have no persistent disk, so uploaded resume files and generated reports are lost when the
  API restarts or redeploys. Everything in the database stays.
