# RouteNote integration status

Last reviewed: 2026-12-04

## What KÖPRÜ currently does

- Keeps artist profile defaults locally in Android DataStore.
- Defaults the artist to NOKTASIZ and the profile owner to Salih Kurt.
- Reuses configured composer, lyricist, label, P-line and C-line values when release-level or track-level values are blank.
- Exports a RouteNote-oriented CSV, audio assets, artwork and a checklist in a ZIP package.
- Checks known audio properties and RouteNote artwork requirements before handoff.
- Does not claim that a local export is an upload or a RouteNote submission.

## RouteNote workflow facts

RouteNote's current support guide describes the release workflow as release data, album details, audio, track metadata, artwork, store/territory selection, then finalisation and moderation submission.

RouteNote's current create-release guide states:
- Audio: stereo FLAC or MP3, minimum 320 kbps for MP3, 44.1 kHz.
- Artwork: 3000 × 3000 pixels and no larger than 25 MB.
- Stores and territories are selected in Manage Stores; leaving territory selection blank is the documented worldwide default.
- Users must select Free or Premium and accept the terms before submission.

RouteNote's November 20, 2026 blog announcement says users can now create releases and upload audio, metadata, artwork, stores and plan selection directly through the RouteNote Android app. This is a RouteNote-owned workflow; it does not establish a supported third-party app API or a documented Android intent contract for KÖPRÜ.

## What is still blocked

No public, documented third-party upload API, OAuth contract, status API or webhook has been verified for KÖPRÜ. A partner integration must not be inferred from the existence of RouteNote's own Android app.

GitHub issue #24 tracks the request for written RouteNote authorization and technical documentation.

## Security and compliance rules

- Never store RouteNote passwords, OTPs, cookies or browser sessions in KÖPRÜ, GitHub, logs or DataStore.
- Do not automate login by scraping the website or bypass CAPTCHA, access controls, terms acceptance, rights declarations or moderation.
- Keep legal rights declarations, contract acceptance, paid plan selection and final submission under explicit user control.
- Store any future access token only after an approved OAuth/scoped-token integration is documented and reviewed.
- AI content must be disclosed truthfully. Store exclusions and moderation rules must be enforced from current RouteNote guidance; never promise delivery to unsupported partners.

## Next implementation gate

Proceed with real upload and status synchronization only after RouteNote confirms in writing:
1. third-party integration permission;
2. supported authorization method;
3. upload/release endpoints and test environment;
4. status query/webhook support;
5. current AI and store/territory policy interface.

Until then, KÖPRÜ's truthful supported action is validated package preparation and opening RouteNote's official workflow for the user to complete.
