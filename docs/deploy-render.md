# Deploying Cohort on Render (free plan)

`render.yaml` in the repository root creates three things on Render's free plan:

| Name | What it is |
| --- | --- |
| `cohort-db` | PostgreSQL database |
| `cohort-api` | Spring Boot API, built from `api/Dockerfile` |
| `cohort-web` | The React website, served as a static site |

The federated-learning service (`fl-service`) is not deployed. The app keeps working without it and only the
federated-learning extras stay idle.

## 1. Create everything from the Blueprint

1. Sign in at <https://dashboard.render.com> and connect your GitHub account.
2. **New → Blueprint**, pick this repository and the `main` branch.
3. Render lists the database and the two services and asks for the values marked `sync: false`.
   Leave them all empty for now and click **Apply**.
4. Wait for `cohort-db` and `cohort-api` to go live. The first API build takes several minutes.

## 2. Connect the website and the API

Open each service and copy its address from the top of its page, for example
`https://cohort-api.onrender.com` and `https://cohort-web.onrender.com` (yours may have a suffix).

1. `cohort-web` → **Environment**: set `VITE_API_BASE_URL` to the API address plus `/api/v1`,
   e.g. `https://cohort-api.onrender.com/api/v1`. Save, then **Manual Deploy → Deploy latest commit**
   (the address is built into the website, so it needs a rebuild).
2. `cohort-api` → **Environment**: set both `APP_FRONTEND_BASE_URL` and `APP_CORS_ALLOWED_ORIGINS` to the website
   address, with no slash at the end. Save; the API restarts.
3. Check `https://<api address>/health` shows `{"status":"UP"}`, then open the website and register.

With `EMAIL_VERIFICATION_REQUIRED=false` (the Blueprint's default) a new account goes straight to the dashboard.

## 3. Sign in with Google, GitHub and LinkedIn

For each provider, the redirect (callback) address is the **API** address, not the website:

```
https://<api address>/login/oauth2/code/google
https://<api address>/login/oauth2/code/github
https://<api address>/login/oauth2/code/linkedin
```

- **Google**: <https://console.cloud.google.com> → create a project → **APIs & Services → OAuth consent screen**
  (External, add your email as a test user) → **Credentials → Create credentials → OAuth client ID** →
  Web application → add the Google redirect address above.
- **GitHub**: **Settings → Developer settings → OAuth Apps → New OAuth App**. Homepage URL is the website address,
  Authorization callback URL is the GitHub redirect address above. Then **Generate a new client secret**.
- **LinkedIn**: <https://www.linkedin.com/developers/apps> → **Create app** → **Products** → add
  **Sign In with LinkedIn using OpenID Connect** → **Auth** tab → add the LinkedIn redirect address above.

Put each pair into `cohort-api` → **Environment**:

```
GOOGLE_CLIENT_ID / GOOGLE_CLIENT_SECRET
GITHUB_CLIENT_ID / GITHUB_CLIENT_SECRET
LINKEDIN_CLIENT_ID / LINKEDIN_CLIENT_SECRET
```

Save. `https://<api address>/api/v1/auth/oauth/providers` then lists the providers, and the
"Continue with …" buttons appear on the login and register pages. Keep these secrets in Render only, never in Git.

## 4. Email codes (optional)

With `APP_MAIL_SENDER=log` the 6-digit codes (password reset, email confirmation) are only written to the
`cohort-api` log. To really send them, set in `cohort-api` → **Environment**:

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

## 5. AI features (optional)

Get a free key at <https://aistudio.google.com/apikey> and set `GEMINI_API_KEY` on `cohort-api`. Without a key the
app uses its built-in templates instead.

## Things to know about the free plan

- The API sleeps after about 15 minutes without traffic; the first request after that takes up to a minute.
- Free PostgreSQL databases expire after 30 days unless upgraded.
- Free services have no persistent disk, so uploaded resume files and generated reports are lost when the API
  restarts or redeploys. Everything in the database stays.
