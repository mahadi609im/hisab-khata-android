# হিসাব খাতা (Android app)

The app opens your live site (Cloudflare) inside a WebView. The app only loads the website, so a new
version of the website shows up in the app the next time it is opened: no new APK needed.

The app also lets the website save your data to Cloudflare (so it survives uninstall / new phone) and makes the
✉️ and 💾 backup buttons work inside Androids.

## Build
1. Repo → Settings → Secrets and variables → Actions → New secret: `APP_KEY` = the **same value** as in the website repo.
2. Push this folder, open the Actions tab, run "Build APK", download `hisab-khata-apk`, install `app-debug.apk`.

Site address: `MainActivity.java`, constant `SITE` (default `https://hisab-khata.maha609im.workers.dev/`).

Note: every GitHub build is signed with a new debug key, so uninstall the old app before installing a new APK.
Your data comes back from Cloudflare when you open the new app.
