# PROJECT MEMORY & STATUS — Imanpdf

## 1. Project Overview
- **App Name:** Imanpdf
- **Repository:** `suryasekherr-iman/Imanpdf`
- **Tech Stack:** Android (Kotlin + Jetpack Compose, Gradle Kotlin DSL `build.gradle.kts`)
- **Project Structure:**
  - `app/` — Main Android application source code, UI screens, and PDF features
  - `docs/` — Project documentation and notes
  - `scripts/` — Automation/build helper scripts
  - `.github/workflows/` — GitHub Actions CI/CD workflows
- **License:** AGPL-3.0

## 2. Strict Rules for All AI Agents (ChatGPT & Claude)
1. **Sync First:** Before writing any code, always read this `STATUS.md` file and inspect the latest files inside `app/` and `docs/`.
2. **Preserve Existing Work:** This repository already has **621+ commits** of active development. Never delete, overwrite, or break existing working screens, PDF logic, or Gradle configurations unless explicitly instructed.
3. **Architecture & UI:** Follow clean Kotlin + Jetpack Compose best practices consistent with the existing codebase in `app/`.
4. **Update Before Commit:** Whenever any code, UI, feature, setting, asset, or documentation is changed, edited, added, or removed, record the change in this `STATUS.md`. Before finishing the session or committing changes, update Sections 3, 4, and 5 so the next AI agent knows the exact project state. This is mandatory for every change, however small.

## 3. Completed Features (Current State)
Audit on 2026-12-02 (main; latest verified source commit before this status update: `31622b3`). Engine: MuPDF 1.23.4 (render/edit/forms), PdfBox-Android (text/search/organize helpers), ML Kit OCR (Latin + Devanagari). minSdk 29, no INTERNET permission, AGPL-3.0.
- **Launch/Home:** video splash, Home (Recent/Starred/On device pager, grid/list, select mode, search + history + voice, profile photo, hide recent), Add-file sheet, Files tab, Create tab, Tools tab (All/Read/Edit/Create categories with synchronized swipeable horizontal pager), Student Spaces. Brand color standardized to exact electric blue `#0233FF` (RGB 2, 51, 255) in Material light/dark primary theme, Home/Create quick-action accents, Tools cards, Images-to-PDF accent, Edit PDF selection overlay, and Android status/navigation bars (all resource variants).
- **Viewer:** continuous/page-by-page scroll, focal pinch/double-tap zoom, page pill, search with match highlight, bookmarks + TOC, comment list, last page/zoom restore, night/sepia modes, customizable bottom bar, Adobe-style menu.
- **Annotate/Sign:** highlight, underline, strikethrough, draw, eraser, text, note, sign, tick, cross, date, undo/redo, long-press text selection, new blue annotation panel + Color Studio (Cancel/Apply pinned to bottom inside safe drawing area; editor content scrolls independently), AcroForm fill, typed/imported signatures.
- **PDF tools:** combine, split, organize (rotate/delete/reorder/duplicate/extract/insert), crop, compress, password set/remove, create PDF from images, scan, Edit PDF (text/image overlay), export (txt/JPG), print, share, save a copy.
- **Read/Study:** Liquid mode, Read aloud (speed 0.5-3x, voices, background service), OCR, flashcard/Student Spaces.
- **Settings:** App Lock removed completely on 2026-12-04 by user order. Theme, language (en/hi/bn), reading mode, page transition, clear cache.
- **CI / Build:** Latest source commit `3f7f550f139d8c134a228840299b8bd735e76401` passed GitHub Actions run `49225276088` on 2026-12-14. The `Build, lint and unit tests` job, lint/unit tests/APK build step, APK artifact upload, and nightly release publication all succeeded. Artifact `Iman-APK` is available until 2027-03-14. Physical-device verification remains pending.
- **Device feedback (2026-12-04):** User reports PDF opens correctly; scrolling is not smooth; fingerprint unlock passes; face unlock fails; Color Studio Cancel/Apply buttons are only partly visible. User's overall score: 6/9. Hindi OCR has not yet been user-tested; user requested a simple test walkthrough.
- **Maintenance fixes applied (2026-12-04; pending CI/device verification):** PDF page raster target reduced from 1.2x to 1.0x screen width at the same zoom render multiplier to reduce raster workload while scrolling. App Lock capability check and BiometricPrompt changed from `BIOMETRIC_STRONG` to `BIOMETRIC_WEAK`, so supported Class 2 face biometrics can be offered as well as fingerprint; Class 1 face-only devices remain unsupported by Android BiometricPrompt. The earlier Color Studio IME-inset adjustment did not fully resolve the footer clipping; the overlay footer was replaced with a measured footer. That alone still did not resolve the user's report. Latest follow-up configures the Dialog for edge-to-edge insets, explicitly forces its platform Window to MATCH_PARENT width/height, and sets SOFT_INPUT_ADJUST_RESIZE; the Compose content continues to apply safe-drawing and IME insets.

## 4. Remaining / Next Tasks (To-Do)
- [x] Task 1: Audit done (Section 3).
- [x] Task 2A: Verify latest source commit `3f7f550` in GitHub Actions run `49225276088` (2026-12-14). Build/lint/unit-test step, APK artifact upload, and nightly release publication all succeeded.
- [ ] Task 2B: Phone-test newest work (blue annotation panel/Color Studio, highlight, background read aloud, OCR, and Tools category swipe transitions) and verify brand-blue UI in light/dark themes, including system bars and Edit PDF selection. This requires a physical/emulated Android device; CI cannot verify touch behavior or device biometric availability.
- [ ] Task 2C: Verify 2026-12-04 fixes on a phone: compare PDF scrolling before/after raster-width reduction; verify Color Studio Cancel/Apply remain fully visible with keyboard hidden and shown, on small-screen device and gesture/3-button navigation; test fingerprint and face unlock. Face support depends on device biometric class (Class 2 or stronger). Run Hindi OCR on a clear scanned Hindi page and verify extracted Devanagari text.
- [ ] Task 2D: Phone-test Student Spaces: add a viewer bookmark and save a highlight, then check both appear with the correct page number and open on tap (2026-12-14 change).
- [ ] Task 3: Known gaps from PRD: Split/extract polish (OCR low-quality feedback done 2026-12-20, pending test). Pick the next feature with the user after device testing.

## 5. Handoff Log
- **OCR line merge fix (Claude, 2026-12-20):** `OcrEngine.mergeLines` no longer joins the Latin and Devanagari readings of the same line; it keeps the cleaner one (more letters/digits, weighted by letter ratio) and uses the union of both boxes. Only `core/ocr/OcrEngine.kt` changed. CI and phone test (Hindi + English mixed page) pending.
- **OCR low-quality feedback (Claude, 2026-12-20, PRD FR-61):** `ViewerOcr.recognizeAndStorePage` now rejects pages whose recognized text is under 8 visible characters or under 50% letters/digits (blurry-scan noise): not saved, counted as low-quality, so the existing toast says "low-quality text or failed" instead of storing garbage. Only `ui/ViewerOcr.kt` changed. CI and phone test pending. Known remaining OCR issue: `OcrEngine.mergeLines` joins Latin + Devanagari text of the same line (can duplicate/garble); not changed.
- **Student Spaces links (Claude, 2026-12-14):** Viewer bookmarks were never written to Student Spaces; add/remove in the viewer now syncs them (re-adding an old bookmark copies it across). Saved highlights now show 1-based page numbers (were off by one) and open their page on tap. Highlights saved earlier keep the old number until that PDF is saved again. Deleting a bookmark inside Student Spaces does not remove the viewer bookmark. CI and phone test pending.
- **Face unlock fix (Claude, 2026-12-04):** App lock now allows `BIOMETRIC_WEAK` (covers strong) via `AppLock.AUTHENTICATORS`, used by LockScreen and Settings, so face unlock can work where the phone exposes it to apps. Build and phone test pending.
- **App Lock removed (Claude, 2026-12-04):** By the user's final order, PIN, pattern, fingerprint and face lock code was deleted (AppLock.kt, LockScreen.kt, PatternPad.kt, AppLockSection.kt, Settings card, MainActivity re-lock and secure-window flag, biometric dependency). **Do not re-add** unless the user asks. This overrides PRD FR-69; ignore older App Lock test items below. CI and phone test pending.
- **Last AI Account Used:** Claude project session
- **Last Verified Build:** GitHub Actions run `49225276088`, commit `3f7f550f139d8c134a228840299b8bd735e76401`, completed 2026-12-14 with conclusion `success`. Build/lint/unit tests, APK artifact upload, and nightly release publication passed.
- **Last APK:** Workflow artifact `Iman-APK` (artifact ID `16721854409`, created 2026-12-14; expires 2027-03-14).
- **This Session:** Updated Tools screen with a swipeable HorizontalPager; swipe left/right moves between All, Read, Edit, and Create, and tapping category tabs animates to the matching page. The tab selection follows the active swipe page. Existing tool cards and click actions are preserved. Updated project status and phone-test checklist; Android build/device gesture verification is pending.
- **2026-12-04 maintenance:** Recorded user's 6/9 feedback and reported test results (PDF opening PASS; fingerprint PASS; scroll smoothness FAIL; face unlock FAIL; Color Studio footer visibility FAIL; Hindi OCR not yet tested). Applied three code adjustments: lower default PDF raster width, allow BIOMETRIC_WEAK for supported face/fingerprint biometric prompts, and add IME insets to Color Studio. No physical device is attached to this session, so these are code-level fixes only; CI and phone verification are pending.
- **2026-12-04 Color Studio footer follow-up:** User supplied a screenshot showing the Cancel/Apply row still clipped at the bottom despite the prior IME-padding adjustment. Root cause in the current Compose layout: actions were overlaid with `Box.align(Alignment.BottomCenter)` rather than measured as a sibling of the scrollable body. Changed `PremiumColorPickerDialog` to a `Column` with header, weighted/independently scrollable editor content, and a separate non-scrolling `StudioActions` footer. Removed the manual 76dp scroll-content spacer because the footer now reserves its own layout height. This makes the action row part of the safe-drawing/IME-adjusted layout rather than an overlay. Source commit: `a27ddc425b74466dae406ad8f40f76e58818ea72`. Build/CI and physical-device verification are still pending; do not mark the visual issue PASS until tested on the phone.
- **2026-12-04 Color Studio full-window follow-up:** User reports the measured-footer fix still left Cancel/Apply partly clipped. Re-inspection showed that making the Compose `Surface` fill its parent and separating the footer does not guarantee the Android Dialog *Window* itself is full-screen. Updated `PremiumColorPickerDialog` with `DialogProperties(decorFitsSystemWindows = false)`, explicitly set the underlying `DialogWindowProvider.window` to `MATCH_PARENT × MATCH_PARENT`, and set `SOFT_INPUT_ADJUST_RESIZE`. Safe-drawing and IME padding remain inside the content so status/navigation bars and keyboard are accounted for. Source commit: `6f97f2a9cfe9df64c051de8f8f42d6dd9f791c99`. CI and physical-device verification pending.
- **Exact Next Step for Next AI:** Run lint, unit tests, and assembleDebug for latest maintenance commits; then phone-test Task 2B and Task 2C. For Hindi OCR: open a scanned Hindi page PDF > viewer OCR action > run current page/document > wait for completion > confirm Devanagari text is searchable/selectable. Record exact device model, Android version, biometric support class/result, scrolling comparison, and button visibility outcome here. Then address PRD gaps in Task 3.
- **Standing User Instruction:** Every future change/edit/addition/deletion must be documented in this `STATUS.md` during the same task. Always update Sections 3, 4, and 5 before handing work back.

## 6. Latest User Device Test Feedback (2026-12-04)
- PDF scrolling after raster-width adjustment: PASS (user confirmed).
- Biometric unlock: PASS (user confirmed fingerprint and face; exact device biometric class not recorded).
- Color Studio Cancel/Apply footer: FAIL — user reports unchanged; previous IME-inset adjustment did not solve the issue. Re-open layout/inset/scroll ownership and reproduce before changing more code.
- Hindi OCR: NOT TESTED — user needs a simple guided test using a clear Hindi PDF page; record extracted text result.
- Tools category swipe: FUNCTIONAL but animation is not smooth; investigate pager gesture/animation, nested scrolling, and recomposition before tuning.
- Next priority: fix Color Studio footer visibility first, then improve Tools pager swipe smoothness; provide guided Hindi OCR test. Do not mark these complete until user verifies on device.


## 7. Latest UI Fix Session (2026-12-04)
- **Color Studio footer:** Revisited full-screen Dialog window behavior after the user reported Cancel/Apply still clipped. Kept the editor body independently scrollable and the action row outside it; changed Dialog to `decorFitsSystemWindows = false` so the full-screen Compose content can explicitly apply its existing `safeDrawingPadding()` and `imePadding()` before measuring the footer. This is a code-level correction; physical device confirmation is still required.
- **Tools swipe:** Configured HorizontalPager with a medium-low spring snap animation, one adjacent page composed beyond bounds, and 8dp page spacing. Tab selection and category filtering remain linked to pagerState; existing tools and click handlers are unchanged.
- **Source commits:** Tools pager `b63c8ab`; Color Studio insets `4e38457`.
- **Verification:** No device is attached to this session. Build/lint/unit-test status must be checked from the new GitHub Actions run before distributing the APK. User must confirm both footer visibility and swipe smoothness on-device.
- **Next action:** Check CI for latest commit; if CI passes, share the new APK and ask user to test Color Studio with keyboard hidden/shown and swipe All → Read → Edit → Create. Hindi OCR remains unverified; guide user through opening a Hindi PDF and running OCR rather than marking it passed.


## 8. Combined UI Smoothness Follow-up (2026-12-04)
- **Color Studio footer investigation:** The Dialog window was being reconfigured with `setLayout(MATCH_PARENT, MATCH_PARENT)` from `SideEffect`, which runs after every recomposition. Color-wheel and slider changes trigger frequent recompositions; repeatedly forcing a platform-window relayout can make the measured footer jump or clip. Moved the one-time window sizing and soft-input configuration into `DisposableEffect(dialogView)`. The editor remains independently scrollable and the Cancel/Apply row remains a separate fixed footer inside safe-drawing and IME insets. This is a targeted code-level fix; device confirmation is still required.
- **Tools swipe performance:** Removed adjacent-page precomposition of multiple heavy LazyVerticalGrid pages, removed artificial page spacing, restored Compose Pager's standard tuned fling/snap behavior instead of the slower custom medium-low spring, and use `settledPage` for tab selection so the tab indicator does not switch mid-drag. Category tabs still animate to their selected page.
- **Verification:** No physical Android device is attached here. Build/lint/unit tests and device-level visibility/gesture smoothness must be verified after CI.
- **Next device check:** Open Annotate > Color Studio; verify the complete Cancel/Apply buttons are visible at rest and while editing opacity/hex, with keyboard hidden and shown. Then swipe Tools All → Read → Edit → Create repeatedly; confirm the page follows the finger without stutter. Hindi OCR remains NOT TESTED.


## 9. Latest CI Audit (2026-12-14)
- Audited repository `suryasekherr-iman/Imanpdf` on default branch `main`; latest commit checked: `3f7f550f139d8c134a228840299b8bd735e76401`.
- GitHub Actions run `49225276088` (Build and Test APK) completed with conclusion `success`. Job `Build, lint and unit tests` passed; the combined lint, unit-test and APK build step passed; APK upload and nightly release publication passed.
- Workflow artifact: `Iman-APK`, artifact ID `16721854409`, 55,883,868 bytes, expires 2027-03-14. This confirms CI only; it does not confirm real-device UI/touch behavior.
- Device checks still required: Color Studio footer visibility (keyboard hidden/shown), Tools All/Read/Edit/Create swipe smoothness, Hindi OCR output, Student Spaces bookmark/highlight links, and brand-blue theme/system-bar appearance.
- **Updated next step:** Install the latest `Iman-APK` on the user's Android phone and complete the pending device checklist in Sections 4, 6, 7 and 8. Record actual results and device model; do not mark any device-only check PASS without user/device evidence.
