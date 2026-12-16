# COPD GOLD 2027 Assistant

GOLD 2027 COPD clinical decision support and consultant learning hub by Dr. Ashraf Ahmed.
Live: https://copd-gold2026.vercel.app

- Static single-page app: `index.html` (no server, no build step on Vercel).
- Patient data stays in each visitor's own browser. Nothing is sent to a server.
- Patient records are encrypted in the browser (AES-GCM, key made from the user's passcode with PBKDF2). The app asks
  for the passcode when it opens and locks itself after 10 minutes away (15 minutes without use while open).
  Emergency quick mode, calculators and learning work without the passcode, with no access to patient records.
- A forgotten passcode cannot be recovered: only a backup file (Settings > Your data & backups) brings records back.
  Backup files are not encrypted, so keep them somewhere safe. The app reminds you when no backup is 7 days old.
- Every recommendation needs clinician confirmation; sources carry GOLD 2027 v1.1 page references.

## Install as an app
The site is an installable web app (PWA): `manifest.webmanifest`, `sw.js` (offline, network-first so updates arrive at once) and `icons/`.
- Windows / Mac / Chromebook (Chrome or Edge): click the install icon in the address bar, or the **Install app** button in the app.
- Android (Chrome): menu ⋮ > Add to Home screen > Install.
- iPhone / iPad (Safari): Share > Add to Home Screen.
- Android app file (APK): not published yet. It is built on GitHub once the signing key is set up (steps in
  `android/README.md`); then it downloads from the repository's Releases page. Until then, use Add to Home screen above.

## Patient summary, care plan and PDF
Each patient chart has **Summary & PDF**: a GOLD 2027 file-completeness check, clinical summary,
prioritised recommendations, follow-up plan and a printable report (Print > Save as PDF, also on phones).

## Automatic updates
- `version.json` holds the published build. Open copies of the app check it on opening, every 6 hours and when
  you return to the app, and reload themselves (saved patients are kept).
- `.github/workflows/guideline-watch.yml` checks goldcopd.org every Monday. If a newer GOLD report appears it records
  it in `version.json` (the app shows a banner) and opens a GitHub issue. The clinical rules change only after
  clinician review: give the new PDF to Claude, review, merge; Vercel republishes automatically.

## Publish on Vercel
Project `copd-gold2026` is linked to this repo; every push to `main` deploys. Framework preset: Other.
`vercel.json` adds security headers (CSP, no framing) and no-cache for `version.json`.
