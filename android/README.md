# COPD GOLD for Android (APK)

A small Android app that opens https://copd-gold2026.vercel.app full screen, with its own icon.

- **Download:** https://github.com/ashraf70460-lgtm/Respiratory-/releases/latest/download/COPD-GOLD.apk
  (works only after the first successful build; see *Set up the signing key* below)
- **Install:** open the link on the phone, open the downloaded file, allow "Install unknown apps" for the browser or Files app if asked, tap Install.
- **Updates:** GOLD content and app changes published on Vercel reach the app automatically (the site's version check).
  A new APK is only needed when this `android/` folder changes; install it over the old one and patients are kept.
- **Offline:** works offline after the first opening (the site's service worker).
- **Patients:** stored privately on the phone in the app's own storage (separate from Chrome), encrypted with your
  passcode and excluded from cloud backup.
- **Reports:** "Print / Save as PDF" opens Android's print dialog (choose *Save as PDF*). Saved files go to `Downloads/COPD GOLD`.

## How the APK is built
`.github/workflows/android-apk.yml` builds and signs it on GitHub whenever `android/` changes (or from the Actions tab:
*Android app (APK)* > *Run workflow*) and publishes it on the Releases page.

It needs four repository secrets (Settings > Secrets and variables > Actions):
`ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD`.
Keep the key and its backup safe: every version must be signed with the same key or phones cannot update.

## Set up the signing key (once)
The build fails until these secrets exist. On a computer with Java installed (Android Studio includes it):

1. Make the key. In a terminal, run the command below and answer the questions. Choose a strong password and keep it.
   ```
   keytool -genkeypair -v -keystore copd-gold.keystore -alias copdgold -keyalg RSA -keysize 2048 -validity 10000
   ```
2. Turn the key file into text.
   - Windows PowerShell:
     ```
     [Convert]::ToBase64String([IO.File]::ReadAllBytes("copd-gold.keystore")) | Set-Clipboard
     ```
   - Mac or Linux:
     ```
     base64 -i copd-gold.keystore | pbcopy
     ```
     (on Linux: `base64 -w0 copd-gold.keystore`, then copy the output)
3. On GitHub open the repository's Settings > Secrets and variables > Actions > New repository secret, and add:
   - `ANDROID_KEYSTORE_BASE64`: the text from step 2
   - `ANDROID_KEYSTORE_PASSWORD`: the keystore password from step 1
   - `ANDROID_KEY_ALIAS`: `copdgold`
   - `ANDROID_KEY_PASSWORD`: the key password from step 1 (the same one if you pressed Enter at that question)
4. Open Actions > *Android app (APK)* > *Run workflow*. When it finishes, the APK is on the Releases page.
5. Copy `copd-gold.keystore` and its passwords to a safe place outside this computer. Never commit it to the repository.

