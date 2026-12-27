# Weight and workout tracker

A personal Android app for tracking daily weight, meals against a 7-day plan (or by calories), and workouts, with a suggested workout each day based on what you did recently. Everything is stored on the phone.

## Install on your phone

1. On your phone, open this repository's **Releases** page and tap **weight-tracker.apk** under "Latest build".
2. Open the downloaded file. Android asks you to allow installs from your browser the first time; allow it and tap Install.
3. To update later, download and open the newer APK the same way. Your data stays.

Every push to `main` rebuilds the APK automatically (see the Actions tab).

## Bring in your spreadsheet

Settings > Import from spreadsheet, then pick the Weight and Meal Tracker `.xlsx` file. The app reads the Dashboard, Daily Log, Meal Plan and Workouts sheets as they are. Entries are matched by date, so importing twice does not create duplicates.

## What is inside

- `app/src/main/java/com/tracker/app/core` - data model, calculations, suggestion rules, spreadsheet reader
- `app/src/main/java/com/tracker/app/data` - saving to a file on the phone
- `app/src/main/java/com/tracker/app/ui` - the screens (Jetpack Compose)

## Signing key

`app/debug.keystore` is a fixed debug signing key kept in the repository so that every build can update the previous one. It is not a secret. That is fine for an app you install yourself; do not use it to publish to an app store.
