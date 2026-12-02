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
Audit on 2026-12-02 (main = 458988d). Engine: MuPDF 1.23.4 (render/edit/forms), PdfBox-Android (text/search/organize helpers), ML Kit OCR (Latin + Devanagari). minSdk 29, no INTERNET permission, AGPL-3.0.
- **Launch/Home:** video splash, Home (Recent/Starred/On device pager, grid/list, select mode, search + history + voice, profile photo, hide recent), Add-file sheet, Files tab, Create tab, Tools tab (filters), Student Spaces. Brand color standardized to exact electric blue `#0233FF` (RGB 2, 51, 255) in Material light/dark primary theme, Home/Create quick-action accents, Tools cards, Images-to-PDF accent, Edit PDF selection overlay, and Android status/navigation bars (all resource variants).
- **Viewer:** continuous/page-by-page scroll, focal pinch/double-tap zoom, page pill, search with match highlight, bookmarks + TOC, comment list, last page/zoom restore, night/sepia modes, customizable bottom bar, Adobe-style menu.
- **Annotate/Sign:** highlight, underline, strikethrough, draw, eraser, text, note, sign, tick, cross, date, undo/redo, long-press text selection, new blue annotation panel + Color Studio (Cancel/Apply pinned to bottom inside safe drawing area; editor content scrolls independently), AcroForm fill, typed/imported signatures.
- **PDF tools:** combine, split, organize (rotate/delete/reorder/duplicate/extract/insert), crop, compress, password set/remove, create PDF from images, scan, Edit PDF (text/image overlay), export (txt/JPG), print, share, save a copy.
- **Read/Study:** Liquid mode, Read aloud (speed 0.5-3x, voices, background service), OCR, flashcard/Student Spaces.
- **Security/Settings:** App Lock settings UI restored with PIN (4–8 digits, confirmation), pattern (minimum 4 dots, confirmation), and device biometric unlock (BIOMETRIC_STRONG; fingerprint/face where supported); authenticated lock removal; existing salted PIN hash, failed-attempt cooldown, secure-window protection and relock behavior retained. Theme, language (en/hi/bn), reading mode, page transition, clear cache.
- **CI:** .github/workflows/build.yml (lint, unit tests, APK).

## 4. Remaining / Next Tasks (To-Do)
- [x] Task 1: Audit done (Section 3).
- [ ] Task 2: Phone-test newest work (blue annotation panel/Color Studio, highlight, restored App Lock settings, background read aloud, OCR) and verify the brand-blue UI in light/dark themes, including system bars and Edit PDF selection. Brand-blue rollout now covers all audited app accent surfaces; CI for the latest commit pending.
- [ ] Task 3: Known gaps: PRD items: Split/extract polish, OCR quality UX. Pick with the user.

## 5. Handoff Log (Updated Automatically by AI After Every Commit)
- **Last AI Account Used:** ChatGPT project session
- **Last Commit Summary:** Continued brand-blue rollout: Edit PDF selection fill/outline now use `#0233FF`; added canonical `iman_brand_blue` resource; Android status and navigation bars use it across day/night and API 31+ theme resources. Added brand-color regression checks to `docs/FEATURE_TEST_PLAN.md`. Preserved semantic red/yellow indicators, PDF search/read-aloud highlights, annotation palette colors, and signature ink.
- **Exact Next Step for Next AI:** Check the GitHub Actions run for the latest commit and fix any compile/lint/test failures. Phone-test light/dark mode, system bars, Edit PDF selection, App Lock, and existing PDF annotation/search/read-aloud colors.
- **Standing User Instruction:** Every future change/edit/addition/deletion must be documented in this `STATUS.md` during the same task. Always update Sections 3, 4, and 5 before handing work back.
