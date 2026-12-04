# RouteNote integration status

Last reviewed: 2026-12-04

## Current KÖPRÜ workflow

KÖPRÜ is a user-operated assistant for the user's existing RouteNote account. It does not need a third-party RouteNote API to prepare metadata and assist with fields in the user's own RouteNote app or mobile browser.

- Keeps the NOKTASIZ artist profile and legal/contact defaults locally in Android DataStore.
- Prepares release-level fields and track-level credits from the local Room catalogue.
- Offers an opt-in Android AccessibilityService. After the user enables it in Android Accessibility settings, it watches Chrome, Samsung Internet, Firefox, Edge and the official RouteNote Android app (package ID com.routenote.app).
- In a supported browser, it fills a focused, editable, labelled field only when the active page visibly contains RouteNote. In the official app, it fills only a focused, editable, labelled field while the RouteNote app is in the foreground.
- Maps release title/artist/date, contact email, UPC, label, P-line, C-line, genre, language and explicit status; track title/version/artist/ISRC/featuring/composer/lyricist/producer/explicit/language are filled when a matching label and track context are exposed.
- Handoff data is held locally for up to 30 minutes. It contains release and track metadata only.
- Exports a RouteNote-oriented ZIP package with audio assets, artwork, metadata and a checklist.

## What remains user-operated

- The user signs in to RouteNote themselves. KÖPRÜ never collects passwords, OTPs, cookies or browser sessions.
- The user initiates audio and artwork selection in RouteNote. The RouteNote file picker and upload process are controlled by RouteNote; KÖPRÜ does not inject bytes into a file input or claim that media upload succeeded.
- The user reviews store/territory choices, Free/Premium plan, terms, rights declarations and all legal statements.
- The user reviews the complete release and presses the final submission button themselves.
- The user checks RouteNote's moderation and delivery status in their account. KÖPRÜ does not claim that a draft or local package is a submitted release.

## Automation compatibility and verification

The accessibility helper depends on the current RouteNote app/browser accessibility labels. If a field has no accessible label, if the browser does not expose the page text, or if the current screen does not expose track context, KÖPRÜ deliberately leaves the field unchanged. Dropdowns, checkboxes, file inputs, stores and territory selectors are not automatically changed.

The code must pass GitHub Actions unit tests and APK build. End-to-end interaction still requires installing the APK on a real device, enabling the accessibility service, signing in manually and testing RouteNote's live screens. Do not describe this as a verified fully automated upload.

## RouteNote workflow facts

RouteNote's current help guide describes four main release sections: Album Details, Add Audio, Add Artwork and Manage Stores. Audio metadata is entered per track; artwork and audio are selected through RouteNote's upload UI. Store/territory choices and final distribution plan are reviewed before submission. RouteNote announced direct release creation and uploads in its Android app on 20 November 2026; this KÖPRÜ build adds opt-in field assistance for that app but does not depend on undocumented APIs or private session access.

Known media guidance in the current project notes:
- Audio: stereo FLAC or MP3, minimum 320 kbps for MP3, 44.1 kHz.
- Artwork: 3000 × 3000 pixels and no larger than 25 MB.
- Stores and territories must be reviewed before submission.
- Free/Premium selection and terms acceptance are user decisions.

## Security and compliance

- Never store RouteNote passwords, OTPs, cookies, tokens or browser sessions in KÖPRÜ, GitHub, logs or DataStore.
- Never automate or bypass CAPTCHA, access controls, terms acceptance, rights declarations, payment or final submission.
- Accessibility is disabled until the user explicitly enables it in Android Settings.
- Do not infer rights ownership or AI declarations. The user must make truthful declarations.
- Keep all legal, financial and final publication actions under explicit user control.
