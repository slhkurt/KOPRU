# RouteNote integration status

Last reviewed: 2026-12-04

## Current KÖPRÜ workflow

KÖPRÜ is a user-operated assistant for the user's existing RouteNote account. It does not need a third-party RouteNote API to prepare metadata and assist with fields in the user's own mobile browser.

- Keeps the NOKTASIZ artist profile and legal/contact defaults locally in Android DataStore.
- Prepares release-level fields and track-level credits from the local Room catalogue.
- Offers an opt-in Android AccessibilityService. After the user enables it in Android Accessibility settings, it watches supported mobile browsers and fills a focused, editable, labelled field only when the active page visibly contains RouteNote.
- The current field assistant maps release title/artist/date, email, UPC, label, P-line, C-line, genre, language, explicit status and track title/artist/ISRC/featuring/composer/lyricist/producer fields where the page exposes a matching label and track context.
- Handoff data is held locally for up to 30 minutes. It contains release and track metadata only.
- Exports a RouteNote-oriented ZIP package with audio assets, artwork, metadata and a checklist.

## What remains user-operated

- The user signs in to RouteNote themselves. KÖPRÜ never collects passwords, OTPs, cookies or browser sessions.
- The user chooses the audio and artwork files in RouteNote's file picker. This build does not set a browser file input or upload media bytes.
- The user reviews store/territory choices, Free/Premium plan, terms, rights declarations and all legal statements.
- The user reviews the complete release and presses the final submission button themselves.
- The user checks RouteNote's moderation and delivery status in their account. KÖPRÜ does not claim that a draft or local package is a submitted release.

## Automation compatibility and verification

The accessibility helper is opt-in and depends on RouteNote's current browser DOM/accessibility labels. It supports Chrome, Samsung Internet, Firefox and Edge package IDs. If RouteNote renders a field without an accessible label, if the browser does not expose the page text, or if the current screen does not expose track context, KÖPRÜ deliberately leaves the field unchanged.

The code is compiled and unit-tested in GitHub Actions. This repository cannot claim an end-to-end RouteNote screen test until the APK is installed on a real device, the accessibility service is enabled by the user, and the live RouteNote page is exercised. Do not describe this as a verified fully automated upload.

## RouteNote workflow facts

RouteNote's own create-release workflow includes release metadata, audio, track metadata, artwork, store/territory selection, plan selection and final submission. RouteNote's own Android app does not imply a public third-party API or a documented intent contract for KÖPRÜ.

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

## Future scope

A fully supported direct upload and release-status integration requires RouteNote to publish or approve a supported authorization and upload interface. That is separate from the user-authorized browser field assistant described above.
