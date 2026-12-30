# YouTube LK — Private Owner Deployment, Free Hosting & APK Install Guide

## Why a "Server IP Address Could Not Be Found" Error Happens
1. **Preview Browser / Cloud Run DNS (`*.run.app`)**: YouTube LK is a **native Android APK** (`com.aistudio.youtubelk.rtxkpm`), not a web server. Opening the Streaming Emulator `*.run.app` preview URL in a restricted network or expired browser session shows `ERR_NAME_NOT_RESOLVED` ("server IP address could not be found").
2. **Unconfigured Backend URL**: By default `/.env.example` contains the non-resolvable placeholder `BACKEND_BASE_URL=MY_BACKEND_BASE_URL`. The Android app intentionally ignores placeholders so it never crashes trying to resolve them, and runs smoothly in **Offline Local Studio Mode**.

---

## 1. What Works Immediately Without Any Backend (Zero Fake Data)
- Private single-owner login (salted PBKDF2-HMAC-SHA256 + 5-attempt / 60s brute-force lockout)
- Public registration permanently disabled after the one-time owner initialization
- Multi-channel Room database vault
- Deterministic **Viral Video SEO Analyzer** (SEO score 0–100, weak points, missing keywords, hook & script pacing audit on drafts or synced videos)
- Full Content Planner CRUD, AI History, Owner Admin Console, and Bilingual English / Sinhala (`සිංහල`) UI

---

## 2. Free-Tier Backend Hosting (`/backend`)
`/backend` now includes `trust proxy`, `0.0.0.0` binding, CORS, a root `GET /` route, `GET /api/health`, a zero-dep `.env` loader, optional `OWNER_ACCESS_TOKEN` gate, `Dockerfile`, and `render.yaml`.

### Option A — Render (Free Web Service, No Credit Card Required for Free Plan)
1. Push this project to a private GitHub repository.
2. Open [render.com](https://render.com) → **New** → **Blueprint** and select your repo.
3. Render reads `backend/render.yaml` automatically (`rootDir: backend`, `healthCheckPath: /api/health`, `plan: free`).
4. In Render → **Environment**, fill these server-only secrets (never put these in the APK):
   - `YOUTUBE_API_KEY`
   - `GEMINI_API_KEY`
   - `GOOGLE_OAUTH_CLIENT_ID`
   - `GOOGLE_OAUTH_CLIENT_SECRET`
   - `OAUTH_REDIRECT_URI=com.aistudio.youtubelk.rtxkpm:/oauth2redirect`
   - *(Optional)* `OWNER_ACCESS_TOKEN` (long random string to restrict AI routes to the owner)
5. Deploy and copy your public HTTPS URL (for example: `https://youtubelk-backend.onrender.com`).
6. Open `https://youtubelk-backend.onrender.com/api/health` in a browser to confirm `{"ok":true,...}`.

### Option B — Google Cloud Run (Free Monthly Tier)
```bash
cd backend
gcloud run deploy youtubelk-backend \
  --source . \
  --region asia-southeast1 \
  --allow-unauthenticated
```
Add the same environment variables in **Cloud Run → Edit & Deploy New Revision → Variables & Secrets**.

---

## 3. Configure `BACKEND_BASE_URL` (Two Easy Ways)
1. **Instant (no rebuild needed)**: Inside the YouTube LK app, open **Profile → Setup Guide → Live Backend Connection**, paste your HTTPS URL (e.g. `https://youtubelk-backend.onrender.com`), and tap **Save & Test** to verify `/api/health`.
2. **Baked into future APKs**: Set `BACKEND_BASE_URL=https://youtubelk-backend.onrender.com` in **AI Studio → Settings → Secrets**, then rebuild the APK.

---

## 4. Google Cloud YouTube APIs & OAuth 2.0
1. In Google Cloud Console, enable **YouTube Data API v3** (10,000 free quota units/day) and **YouTube Analytics API**.
2. Create an API key restricted to YouTube Data API v3 → set as `YOUTUBE_API_KEY` on your backend host.
3. Configure OAuth consent screen scopes:
   - `https://www.googleapis.com/auth/youtube.readonly`
   - `https://www.googleapis.com/auth/yt-analytics.readonly`
4. Add authorized redirect URI: `com.aistudio.youtubelk.rtxkpm:/oauth2redirect`.

---

## 5. Install the Final Android APK on Your Phone
1. Export the APK from **AI Studio → Settings / Export → Build APK** (or locally run `./gradlew assembleDebug`, output: `app/build/outputs/apk/debug/app-debug.apk`).
2. Copy `app-debug.apk` to your Android phone (USB cable, Google Drive, or browser download).
3. Tap the APK file on your phone → when prompted, enable **Allow from this source** / **Install unknown apps**.
4. Tap **Install**, then open **YouTube LK**.
5. On first launch, complete the one-time **Private Owner Vault Setup** (name, email, strong password). Public registration immediately locks forever after this step.
