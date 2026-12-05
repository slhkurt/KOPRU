# RouteNote Android assisted-upload implementation plan

Status date: 2026-12-05
Target device: Samsung Android
Repository: slhkurt/KOPRU
Base: main at 38936a1873195d34597b2cc1260c0175f074f2ad

## User goal
Prepare a KÖPRÜ release on-device and reduce repetitive RouteNote work without using a RouteNote API, credentials, session cookies, OTPs, paid automation services, or a cloud backend.

## Verified current implementation
- Kotlin + Jetpack Compose Android app.
- Room-backed release and track catalog; up to 1–6 tracks.
- Local audio URI selection and artwork selection.
- Local readiness checks and ZIP staging package.
- Short-lived metadata handoff (30 minutes).
- Opt-in AccessibilityService currently responds to a focused, labelled editable field and inserts a matching metadata value.
- RouteNote launch helper and assistant dialog exist.
- The current accessibility service explicitly avoids credentials, payment, legal declarations, media uploads and submission.

## Compliance and safety boundary
RouteNote's published Terms and Conditions prohibit collecting information from its site using bots or other automated data-gathering methods. Google Play's AccessibilityService policy also restricts autonomous automation and limits accessibility-tool declarations to apps whose primary purpose is disability assistance.

Therefore this implementation must NOT:
- crawl/scrape RouteNote screens or extract account data;
- automatically navigate through RouteNote, click arbitrary controls, or run unattended scripts;
- automate rights/ownership declarations, acceptance of terms, payment choices, or final distribution submission;
- store or read RouteNote passwords, OTPs, cookies, or session tokens;
- claim that a file is uploaded unless RouteNote itself visibly confirms completion.

KÖPRÜ should remain a user-directed, deterministic assistant: the user opens RouteNote, chooses/focuses the intended field, and explicitly invokes the metadata-fill action. File preparation, local validation, checksums, and handoff can be automated entirely on-device. File selection and the final upload action remain user-controlled unless RouteNote provides a documented, permitted handoff method or gives written permission for deeper automation.

## Work packages

### RNU-01 — Baseline and regression protection
- Keep the existing main branch untouched.
- Run existing unit tests and debug build before changes.
- Record existing app behavior and current AccessibilityService scope.
- Add tests for expiry and cleanup of handoff data.

### RNU-02 — Local media validation
- Validate selected audio exists and can be opened through its persisted content URI.
- Inspect actual container/codec metadata where Android APIs permit; do not infer codec compliance from filename or MIME alone.
- Check duration, channel count, sample rate, bit depth/bitrate where available, and file size.
- Validate artwork as JPG/JPEG, exactly 3000×3000 px, and strictly below 25 MB; RGB profile and visual quality still require separate verification.
- Restrict selected audio to MP3/FLAC; verify 44.1 kHz and stereo. Apply the minimum 320 kbps bitrate check to MP3 only; do not apply an MP3 bitrate threshold to lossless FLAC. Unknown values remain warnings requiring manual review.
- Report unsupported/unknown metadata as "needs manual verification", not as passed.

### RNU-03 — Upload-ready package and file handoff
- Keep original files unchanged.
- Build a release manifest and checksum report locally.
- Add explicit "Open in RouteNote" and "Choose audio/artwork" handoff actions.
- Use Android Storage Access Framework / content URIs and grant only temporary or persisted read access required by the user.
- Do not simulate taps in RouteNote's file picker or upload controls.
- Verify file readability before handoff; after handoff, show "RouteNote upload not verified" until the user confirms the app's own completion state.

### RNU-04 — Metadata assist reliability
- Keep focused-field-only behavior.
- Add a visible per-field preview/confirmation before insertion where feasible.
- Do not guess ambiguous field labels.
- Never auto-fill legal declarations, account credentials, payment fields, or submit controls.
- Add localized Turkish/English label tests and regression tests.

### RNU-05 — Samsung device test
- Test on the user's Samsung Android device with the user logged into RouteNote.
- Capture only non-sensitive test observations; never request passwords or OTPs.
- Test app switching, file provider compatibility, URI permissions, large files, interruption/recovery, and handoff expiry.
- Record each result as passed / failed / not tested.

### RNU-06 — Release
- Run unit tests and assembleDebug in GitHub Actions.
- Publish the APK artifact only after CI passes.
- Provide a test checklist and explicit known limitations.

## Acceptance criteria
1. A release with 1–6 tracks can be prepared and validated offline.
2. Every selected file is readable and its technical properties are reported accurately or marked unknown.
3. KÖPRÜ can open RouteNote and stage metadata without handling credentials or session data.
4. Metadata insertion is user-directed and limited to an explicitly focused field.
5. KÖPRÜ never claims that RouteNote received a file without positive confirmation from RouteNote.
6. Legal declarations, payment, and final distribution submission remain under the user's direct control.
7. No RouteNote API, paid API, cloud backend, or external automation subscription is introduced.

## Official policy references checked 2026-12-05
- RouteNote Terms and Conditions: https://www.routenote.com/termsandconditions
- Google Play AccessibilityService policy: https://support.google.com/googleplay/android-developer/answer/10964491
- Android AccessibilityService developer guide: https://developer.android.com/guide/topics/ui/accessibility/service
- RouteNote Android release creation announcement (20 Nov 2026): https://routenote.com/blog/create-releases-directly-in-routenote-app/
- RouteNote current artwork requirements: https://support.routenote.com/kb-article/what-are-the-album-artwork-requirements/
- RouteNote current upload requirements: https://support.routenote.com/kb-article/how-do-i-create-a-release-on-routenote/

## Important distinction
This plan targets the maximum safe, user-directed on-device assistance. It does not promise unattended end-to-end RouteNote upload automation. Deeper UI automation requires confirmation from RouteNote that the intended automation is permitted, and must also comply with Android distribution policy.
