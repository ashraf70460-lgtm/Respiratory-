# COPD GOLD for Android (APK)

A small Android app that opens https://copd-gold2026.vercel.app full screen, with its own icon.

- **Download:** https://github.com/ashraf70460-lgtm/Respiratory-/releases/latest/download/COPD-GOLD.apk
- **Install:** open the link on the phone, open the downloaded file, allow "Install unknown apps" for the browser or Files app if asked, tap Install.
- **Updates:** GOLD content and app changes published on Vercel reach the app automatically (the site's version check).
  A new APK is only needed when this `android/` folder changes; install it over the old one and patients are kept.
- **Offline:** works offline after the first opening (the site's service worker).
- **Patients:** stored privately on the phone in the app's own storage (separate from Chrome), excluded from cloud backup.
- **Reports:** "Print / Save as PDF" opens Android's print dialog (choose *Save as PDF*). Saved files go to `Downloads/COPD GOLD`.

## How the APK is built
`.github/workflows/android-apk.yml` builds and signs it on GitHub whenever `android/` changes (or from the Actions tab:
*Android app (APK)* > *Run workflow*) and publishes it on the Releases page.

It needs four repository secrets (Settings > Secrets and variables > Actions):
`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`.
Keep the key and its backup safe: every version must be signed with the same key or phones cannot update.
