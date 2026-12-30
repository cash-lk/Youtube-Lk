import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';
import express from 'express';
import rateLimit from 'express-rate-limit';

// Lightweight zero-dependency .env loader for local development (env vars take precedence)
function loadLocalEnv() {
  try {
    const envPath = path.resolve(process.cwd(), '.env');
    if (!fs.existsSync(envPath)) return;
    const lines = fs.readFileSync(envPath, 'utf8').split(/\r?\n/);
    for (const rawLine of lines) {
      const line = rawLine.trim();
      if (!line || line.startsWith('#')) continue;
      const eq = line.indexOf('=');
      if (eq <= 0) continue;
      const key = line.slice(0, eq).trim();
      let val = line.slice(eq + 1).trim();
      if ((val.startsWith('"') && val.endsWith('"')) || (val.startsWith("'") && val.endsWith("'"))) {
        val = val.slice(1, -1);
      }
      if (key && process.env[key] === undefined) {
        process.env[key] = val;
      }
    }
  } catch {
    // Ignore unreadable local .env in restricted cloud runtimes
  }
}
loadLocalEnv();

const app = express();
app.disable('x-powered-by');
// Required on Render, Railway, Fly.io, and Google Cloud Run so express-rate-limit reads X-Forwarded-For safely.
app.set('trust proxy', 1);
app.use(express.json({ limit: '64kb' }));

// Minimal CORS support for browser-based health checks and tools
app.use((req, res, next) => {
  res.setHeader('Access-Control-Allow-Origin', process.env.ALLOWED_ORIGIN || '*');
  res.setHeader('Access-Control-Allow-Methods', 'GET,POST,OPTIONS');
  res.setHeader('Access-Control-Allow-Headers', 'Content-Type,Authorization,X-Owner-Token,X-Webhook-Signature');
  if (req.method === 'OPTIONS') return res.sendStatus(204);
  next();
});

const limiter = rateLimit({
  windowMs: 60 * 1000,
  max: 40,
  standardHeaders: true,
  legacyHeaders: false,
});
app.use('/api/', limiter);

const ALLOWED_REDIRECT = process.env.OAUTH_REDIRECT_URI || 'com.aistudio.youtubelk.rtxkpm:/oauth2redirect';

// Short-lived in-memory OAuth session store so private YouTube Analytics works after PKCE exchange
// without sending raw Google client secrets to the Android APK.
const oauthSessions = new Map(); // sessionId -> { accessToken, expiresAt }
const SESSION_TTL_MS = 50 * 60 * 1000;

function saveOAuthSession(accessToken) {
  const now = Date.now();
  for (const [k, v] of oauthSessions.entries()) {
    if (v.expiresAt <= now) oauthSessions.delete(k);
  }
  const sessionId = crypto.randomBytes(24).toString('base64url');
  oauthSessions.set(sessionId, { accessToken, expiresAt: now + SESSION_TTL_MS });
  return sessionId;
}

function resolveOAuthToken(bearer) {
  if (!bearer) return null;
  const session = oauthSessions.get(bearer);
  if (session) {
    if (session.expiresAt > Date.now()) return session.accessToken;
    oauthSessions.delete(bearer);
    return null;
  }
  return bearer;
}

function requireEnv(name) {
  const val = (process.env[name] || '').trim();
  return val.length > 0 ? val : null;
}

// Optional single-owner access gate when OWNER_ACCESS_TOKEN is configured on the server.
function checkOwnerToken(req, res, next) {
  const required = requireEnv('OWNER_ACCESS_TOKEN');
  if (!required) return next();
  const headerToken = String(req.headers['x-owner-token'] || '').trim();
  const authHeader = String(req.headers.authorization || '').trim();
  const bearer = authHeader.toLowerCase().startsWith('bearer ') ? authHeader.slice(7).trim() : '';
  const supplied = headerToken || bearer;
  const valid =
    supplied.length === required.length &&
    crypto.timingSafeEqual(Buffer.from(supplied), Buffer.from(required));
  if (!valid) {
    return res.status(401).json({ error: 'Unauthorized: invalid or missing OWNER_ACCESS_TOKEN.' });
  }
  next();
}

const TOOL_PROMPTS = {
  title_generator: 'Generate 8 high-CTR YouTube titles numbered 1-8 with brief hook angle in parentheses.',
  description_generator: 'Write an SEO YouTube description with 2-line hook, takeaways, chapters, CTA, and 5 hashtags.',
  seo_tags: 'Return 25 YouTube SEO tags (comma-separated block under 500 chars first, then grouped themes).',
  viral_ideas: 'Generate 7 viral-potential YouTube concepts with Title, 5-second Hook, Emotion, and Why It Works.',
  hashtag_generator: 'Return 18 YouTube hashtags grouped into Broad (6), Niche (6), and Sri Lanka Discovery (6).',
  content_planner: 'Create a 4-week YouTube upload calendar mixing Long-form and Shorts with hooks and goals.',
  script_writer: 'Write a camera-ready YouTube script with [0:00 HOOK], [PATTERN INTERRUPT], [BODY], [OUTRO CTA].',
};

async function fetchYouTubeChannelWithVideos({ channelId, handle, accessToken }) {
  const apiKey = requireEnv('YOUTUBE_API_KEY');
  const headers = {};
  const baseParams = new URLSearchParams({ part: 'snippet,statistics,contentDetails' });

  if (accessToken) {
    baseParams.set('mine', 'true');
    headers.Authorization = `Bearer ${accessToken}`;
  } else {
    if (!apiKey) {
      return { status: 503, error: 'YOUTUBE_API_KEY is not configured on the backend server.' };
    }
    baseParams.set('key', apiKey);
    if (channelId) baseParams.set('id', channelId);
    else baseParams.set('forHandle', handle.startsWith('@') ? handle : `@${handle}`);
  }

  const chResp = await fetch(`https://www.googleapis.com/youtube/v3/channels?${baseParams}`, { headers });
  const chJson = await chResp.json();
  if (!chResp.ok) {
    return { status: chResp.status, error: chJson?.error?.message || 'YouTube channels API error' };
  }
  const item = chJson?.items?.[0];
  if (!item) {
    return { status: 404, error: 'No YouTube channel matched that request.' };
  }

  const uploadsId = item?.contentDetails?.relatedPlaylists?.uploads;
  let videos = [];
  if (uploadsId) {
    const pParams = new URLSearchParams({ part: 'contentDetails', playlistId: uploadsId, maxResults: '20' });
    if (!accessToken) pParams.set('key', apiKey);
    const pResp = await fetch(`https://www.googleapis.com/youtube/v3/playlistItems?${pParams}`, { headers });
    const pJson = await pResp.json();
    const ids = (pJson?.items || []).map((x) => x?.contentDetails?.videoId).filter(Boolean);
    if (ids.length > 0) {
      const vParams = new URLSearchParams({ part: 'snippet,statistics,contentDetails', id: ids.join(',') });
      if (!accessToken) vParams.set('key', apiKey);
      const vResp = await fetch(`https://www.googleapis.com/youtube/v3/videos?${vParams}`, { headers });
      const vJson = await vResp.json();
      videos = (vJson?.items || []).map((v) => ({
        videoId: v.id,
        title: v?.snippet?.title || '',
        description: v?.snippet?.description || '',
        thumbnailUrl: v?.snippet?.thumbnails?.high?.url || v?.snippet?.thumbnails?.medium?.url || null,
        publishedAt: v?.snippet?.publishedAt || '',
        durationIso: v?.contentDetails?.duration || null,
        viewCount: Number(v?.statistics?.viewCount || 0),
        likeCount: v?.statistics?.likeCount != null ? Number(v.statistics.likeCount) : null,
        commentCount: v?.statistics?.commentCount != null ? Number(v.statistics.commentCount) : null,
      }));
    }
  }

  return {
    status: 200,
    data: {
      channelId: item.id,
      title: item?.snippet?.title || 'Untitled Channel',
      handle: item?.snippet?.customUrl || null,
      description: item?.snippet?.description || '',
      thumbnailUrl: item?.snippet?.thumbnails?.high?.url || item?.snippet?.thumbnails?.medium?.url || null,
      country: item?.snippet?.country || null,
      publishedAt: item?.snippet?.publishedAt || null,
      subscriberCount: item?.statistics?.subscriberCount != null ? Number(item.statistics.subscriberCount) : null,
      hiddenSubscriberCount: Boolean(item?.statistics?.hiddenSubscriberCount),
      viewCount: Number(item?.statistics?.viewCount || 0),
      videoCount: Number(item?.statistics?.videoCount || 0),
      videos,
    },
  };
}

// Root endpoint so cloud health checks and browser visits succeed cleanly instead of 404
app.get('/', (_req, res) => {
  res.json({
    service: 'YouTube LK Backend Proxy',
    status: 'running',
    healthEndpoint: '/api/health',
    timestamp: new Date().toISOString(),
  });
});

app.get('/api/health', (_req, res) => {
  res.json({
    ok: true,
    service: 'youtubelk-backend',
    youtubeConfigured: Boolean(requireEnv('YOUTUBE_API_KEY')),
    oauthConfigured: Boolean(requireEnv('GOOGLE_OAUTH_CLIENT_ID')),
    geminiConfigured: Boolean(requireEnv('GEMINI_API_KEY')),
    paymentConfigured: Boolean(requireEnv('PAYHERE_MERCHANT_SECRET') || requireEnv('STRIPE_SECRET_KEY')),
    ownerTokenRequired: Boolean(requireEnv('OWNER_ACCESS_TOKEN')),
  });
});

app.get('/api/youtube/channel', async (req, res) => {
  try {
    const raw = String(req.query.q || '').trim();
    if (!raw || raw.length > 100) {
      return res.status(400).json({ error: 'Provide a valid @handle or channel ID.' });
    }
    const isChannelId = raw.startsWith('UC') && raw.length >= 20 && !raw.includes(' ');
    const result = await fetchYouTubeChannelWithVideos(
      isChannelId ? { channelId: raw } : { handle: raw },
    );
    if (result.error) return res.status(result.status).json({ error: result.error });
    res.json(result.data);
  } catch (err) {
    res.status(500).json({ error: err?.message || 'Unexpected YouTube proxy error.' });
  }
});

app.get('/api/oauth/google/start', (req, res) => {
  const clientId = requireEnv('GOOGLE_OAUTH_CLIENT_ID');
  if (!clientId) {
    return res.status(503).json({ error: 'GOOGLE_OAUTH_CLIENT_ID is not configured on the backend.' });
  }
  const state = String(req.query.state || '').trim();
  const codeChallenge = String(req.query.code_challenge || '').trim();
  const redirectUri = String(req.query.redirect_uri || '').trim();
  if (!state || !codeChallenge || redirectUri !== ALLOWED_REDIRECT) {
    return res.status(400).json({ error: 'Invalid OAuth request parameters.' });
  }
  const authUrl = new URL('https://accounts.google.com/o/oauth2/v2/auth');
  authUrl.searchParams.set('client_id', clientId);
  authUrl.searchParams.set('redirect_uri', ALLOWED_REDIRECT);
  authUrl.searchParams.set('response_type', 'code');
  authUrl.searchParams.set(
    'scope',
    'https://www.googleapis.com/auth/youtube.readonly https://www.googleapis.com/auth/yt-analytics.readonly',
  );
  authUrl.searchParams.set('code_challenge', codeChallenge);
  authUrl.searchParams.set('code_challenge_method', 'S256');
  authUrl.searchParams.set('state', state);
  authUrl.searchParams.set('access_type', 'offline');
  authUrl.searchParams.set('prompt', 'consent');
  res.json({ authorizationUrl: authUrl.toString() });
});

app.post('/api/oauth/google/exchange', async (req, res) => {
  try {
    const clientId = requireEnv('GOOGLE_OAUTH_CLIENT_ID');
    const clientSecret = requireEnv('GOOGLE_OAUTH_CLIENT_SECRET');
    if (!clientId) {
      return res.status(503).json({ error: 'GOOGLE_OAUTH_CLIENT_ID is not configured on the backend.' });
    }
    const { code, codeVerifier, redirectUri } = req.body || {};
    if (!code || !codeVerifier || redirectUri !== ALLOWED_REDIRECT) {
      return res.status(400).json({ error: 'Invalid OAuth exchange payload.' });
    }
    const form = new URLSearchParams({
      client_id: clientId,
      code: String(code),
      code_verifier: String(codeVerifier),
      redirect_uri: ALLOWED_REDIRECT,
      grant_type: 'authorization_code',
    });
    if (clientSecret) form.set('client_secret', clientSecret);

    const tokenResp = await fetch('https://oauth2.googleapis.com/token', {
      method: 'POST',
      headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
      body: form,
    });
    const tokenJson = await tokenResp.json();
    if (!tokenResp.ok || !tokenJson.access_token) {
      return res.status(tokenResp.status || 400).json({
        error: tokenJson?.error_description || tokenJson?.error || 'OAuth token exchange failed.',
      });
    }
    const result = await fetchYouTubeChannelWithVideos({ accessToken: tokenJson.access_token });
    if (result.error) return res.status(result.status).json({ error: result.error });

    const analyticsSessionToken = saveOAuthSession(tokenJson.access_token);
    res.json({ ...result.data, analyticsSessionToken });
  } catch (err) {
    res.status(500).json({ error: err?.message || 'Unexpected OAuth exchange error.' });
  }
});

app.post('/api/ai/generate', checkOwnerToken, async (req, res) => {
  try {
    const apiKey = requireEnv('GEMINI_API_KEY');
    if (!apiKey) {
      return res.status(503).json({ error: 'GEMINI_API_KEY is not configured on the backend server.' });
    }
    const { toolId, prompt, language } = req.body || {};
    const sys = TOOL_PROMPTS[String(toolId || '')];
    const cleanPrompt = String(prompt || '').trim();
    if (!sys || cleanPrompt.length < 3 || cleanPrompt.length > 2000) {
      return res.status(400).json({ error: 'Provide a valid toolId and prompt (3-2000 characters).' });
    }
    const langHint = language === 'si'
      ? 'Respond primarily in natural Sri Lankan Sinhala (සිංහල).'
      : 'Respond in clear, natural English.';
    const geminiResp = await fetch(
      'https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent',
      {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'x-goog-api-key': apiKey,
        },
        body: JSON.stringify({
          system_instruction: { parts: [{ text: `${sys}\n${langHint}` }] },
          contents: [{ parts: [{ text: cleanPrompt }] }],
          generationConfig: { temperature: 0.8, maxOutputTokens: 1400 },
        }),
      },
    );
    const json = await geminiResp.json();
    if (!geminiResp.ok) {
      return res.status(geminiResp.status).json({ error: json?.error?.message || 'Gemini API error' });
    }
    const output = (json?.candidates?.[0]?.content?.parts || []).map((p) => p.text || '').join('').trim();
    if (!output) return res.status(502).json({ error: 'Model returned empty output.' });
    res.json({ output });
  } catch (err) {
    res.status(500).json({ error: err?.message || 'Unexpected AI backend error.' });
  }
});

app.post('/api/ai/analyze-video', checkOwnerToken, async (req, res) => {
  try {
    const apiKey = requireEnv('GEMINI_API_KEY');
    if (!apiKey) {
      return res.status(503).json({ error: 'GEMINI_API_KEY is not configured on the backend server.' });
    }
    const {
      title,
      description,
      viewCount,
      likeCount,
      commentCount,
      scriptDraft,
      thumbnailNotes,
      language,
      deterministicWeakPoints,
    } = req.body || {};

    const cleanTitle = String(title || '').trim().slice(0, 200);
    const cleanDesc = String(description || '').trim().slice(0, 5000);
    const cleanScript = String(scriptDraft || '').trim().slice(0, 6000);
    const cleanThumb = String(thumbnailNotes || '').trim().slice(0, 1000);
    const weakList = Array.isArray(deterministicWeakPoints)
      ? deterministicWeakPoints.slice(0, 12).map((w) => String(w).slice(0, 240))
      : [];

    if (cleanTitle.length < 2) {
      return res.status(400).json({ error: 'Provide a valid video title (at least 2 characters).' });
    }

    const langHint = language === 'si'
      ? 'Write all generated values primarily in natural Sri Lankan Sinhala (සිංහල), keeping hashtags/SEO tags practical for YouTube search.'
      : 'Write all generated values in clear, high-converting English suitable for YouTube creators.';

    const systemPrompt = [
      'You are an expert YouTube growth strategist and SEO auditor for Sri Lankan & global creators.',
      'Return STRICT valid JSON only (no markdown fences) matching this exact schema:',
      '{',
      '  "betterTitles": ["string (5-7 viral SEO titles)"],',
      '  "improvedDescription": "string (hook first 2 lines, key takeaways, timestamp template, CTA, 5 hashtags)",',
      '  "recommendedTags": ["string (15-22 SEO tags, total < 500 chars)"],',
      '  "trendingHashtags": ["string (8-12 hashtags starting with #)"],',
      '  "hookRewrite": "string (tight first 15-second spoken hook)",',
      '  "thumbnailCritique": "string (concrete visual/contrast/text improvements)",',
      '  "scriptFeedback": "string (pacing, retention, B-roll, CTA critique)",',
      '  "growthRecommendations": ["string (4-6 practical actions)"]',
      '}',
      'Never invent fake analytics, retention percentages, or CTR numbers.',
      langHint,
    ].join('\n');

    const userPayload = JSON.stringify({
      title: cleanTitle,
      description: cleanDesc,
      realMetrics: {
        views: viewCount ?? null,
        likes: likeCount ?? null,
        comments: commentCount ?? null,
      },
      scriptDraft: cleanScript || null,
      thumbnailNotes: cleanThumb || null,
      detectedWeakPoints: weakList,
    });

    const geminiResp = await fetch(
      'https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent',
      {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'x-goog-api-key': apiKey,
        },
        body: JSON.stringify({
          system_instruction: { parts: [{ text: systemPrompt }] },
          contents: [{ parts: [{ text: userPayload }] }],
          generationConfig: {
            temperature: 0.65,
            maxOutputTokens: 2048,
            responseMimeType: 'application/json',
          },
        }),
      },
    );

    const json = await geminiResp.json();
    if (!geminiResp.ok) {
      return res.status(geminiResp.status).json({ error: json?.error?.message || 'Gemini API error' });
    }
    const rawText = (json?.candidates?.[0]?.content?.parts || []).map((p) => p.text || '').join('').trim();
    if (!rawText) {
      return res.status(502).json({ error: 'Model returned empty analysis output.' });
    }

    let parsed = null;
    try {
      parsed = JSON.parse(rawText);
    } catch {
      return res.json({
        betterTitles: [],
        improvedDescription: '',
        recommendedTags: [],
        trendingHashtags: [],
        hookRewrite: '',
        thumbnailCritique: '',
        scriptFeedback: '',
        growthRecommendations: [],
        rawText,
      });
    }

    res.json({
      betterTitles: Array.isArray(parsed.betterTitles) ? parsed.betterTitles.map(String).slice(0, 10) : [],
      improvedDescription: String(parsed.improvedDescription || ''),
      recommendedTags: Array.isArray(parsed.recommendedTags) ? parsed.recommendedTags.map(String).slice(0, 30) : [],
      trendingHashtags: Array.isArray(parsed.trendingHashtags) ? parsed.trendingHashtags.map(String).slice(0, 20) : [],
      hookRewrite: String(parsed.hookRewrite || ''),
      thumbnailCritique: String(parsed.thumbnailCritique || ''),
      scriptFeedback: String(parsed.scriptFeedback || ''),
      growthRecommendations: Array.isArray(parsed.growthRecommendations) ? parsed.growthRecommendations.map(String).slice(0, 10) : [],
      rawText,
    });
  } catch (err) {
    res.status(500).json({ error: err?.message || 'Unexpected AI video analyzer error.' });
  }
});

app.get('/api/youtube/analytics', async (req, res) => {
  try {
    const authHeader = String(req.headers.authorization || '').trim();
    const bearer = authHeader.toLowerCase().startsWith('bearer ') ? authHeader.slice(7).trim() : '';
    const accessToken = resolveOAuthToken(bearer) || requireEnv('YOUTUBE_ANALYTICS_ACCESS_TOKEN');
    if (!accessToken) {
      return res.status(401).json({
        error: 'Private YouTube Analytics requires connecting your channel via Google OAuth (scope yt-analytics.readonly).',
      });
    }

    const end = new Date();
    const start = new Date(Date.now() - 28 * 24 * 60 * 60 * 1000);
    const fmtDate = (d) => d.toISOString().slice(0, 10);
    const videoId = String(req.query.videoId || '').trim();

    const params = new URLSearchParams({
      ids: 'channel==MINE',
      startDate: fmtDate(start),
      endDate: fmtDate(end),
      metrics: 'views,estimatedMinutesWatched,averageViewDuration,averageViewPercentage,subscribersGained',
    });
    if (videoId && /^[a-zA-Z0-9_-]{6,20}$/.test(videoId)) {
      params.set('filters', `video==${videoId}`);
    }

    const ytResp = await fetch(`https://youtubeanalytics.googleapis.com/v2/reports?${params}`, {
      headers: { Authorization: `Bearer ${accessToken}` },
    });
    const ytJson = await ytResp.json();
    if (!ytResp.ok) {
      return res.status(ytResp.status).json({
        error: ytJson?.error?.message || 'YouTube Analytics API error.',
      });
    }

    const headers = (ytJson?.columnHeaders || []).map((h) => h.name);
    const row = ytJson?.rows?.[0] || null;
    if (!row) {
      return res.status(404).json({
        error: 'YouTube Analytics returned no rows for the last 28 days.',
      });
    }

    const pick = (name) => {
      const idx = headers.indexOf(name);
      return idx >= 0 && row[idx] != null ? Number(row[idx]) : null;
    };

    res.json({
      startDate: fmtDate(start),
      endDate: fmtDate(end),
      views: pick('views'),
      estimatedMinutesWatched: pick('estimatedMinutesWatched'),
      averageViewDurationSec: pick('averageViewDuration'),
      averageViewPercentage: pick('averageViewPercentage'),
      subscribersGained: pick('subscribersGained'),
    });
  } catch (err) {
    res.status(500).json({ error: err?.message || 'Unexpected YouTube Analytics proxy error.' });
  }
});

app.post('/api/payments/create-checkout', (_req, res) => {
  const provider = (process.env.PAYMENT_CHECKOUT_PROVIDER || 'payhere').toLowerCase();
  if (provider === 'payhere' && !requireEnv('PAYHERE_MERCHANT_SECRET')) {
    return res.status(503).json({ error: 'PAYHERE_MERCHANT_SECRET is not configured on the backend.' });
  }
  if (provider === 'stripe' && !requireEnv('STRIPE_SECRET_KEY')) {
    return res.status(503).json({ error: 'STRIPE_SECRET_KEY is not configured on the backend.' });
  }
  return res.status(501).json({
    error: 'Wire your live PayHere/Stripe SDK session creation here and activate PREMIUM exclusively inside /api/payments/webhook after verifying signatures.',
  });
});

app.post('/api/payments/webhook', (req, res) => {
  const secret = requireEnv('PAYHERE_MERCHANT_SECRET');
  if (!secret) return res.status(503).json({ error: 'Webhook secret not configured.' });
  const sig = String(req.headers['x-webhook-signature'] || '');
  const expected = crypto.createHmac('sha256', secret).update(JSON.stringify(req.body || {})).digest('hex');
  const valid = sig.length === expected.length &&
    crypto.timingSafeEqual(Buffer.from(sig), Buffer.from(expected));
  if (!valid) return res.status(401).json({ error: 'Invalid webhook signature.' });
  res.json({ received: true });
});

// Fallback JSON 404 handler for unknown routes
app.use((_req, res) => {
  res.status(404).json({ error: 'Endpoint not found. Check GET /api/health.' });
});

const port = Number(process.env.PORT || 8080);
app.listen(port, '0.0.0.0', () => {
  console.log(`YouTube LK backend proxy listening on http://0.0.0.0:${port}`);
});
