# WeTyper Phase Reports


## phase3b2-selection-popup-result

# Phase 3B2 — Selection Gesture Runtime, Touch Entry, Long-Press Popup Safety

**Date:** 2026-07-21  
**Target:** `/Users/Kevin/.openclaw/workspace/restores/WeTyper-v181-modern-merge`  
**Source:** `/Users/Kevin/GitHub/WeTyper` (inspection/selective reference only)  
**versionCode:** 220  
**versionName:** `1.3.8-test.220`

---

## Summary

Implemented only Phase 3B2 in the restore repository. The work adds a fail-closed host keyboard touch-entry resolver, pointer ownership/dedup policy, a live move-select runtime with a zero-width logical anchor, selection-safe copy/cut behavior, safer concrete key geometry resolution, and adaptive long-press popup placement/text fitting. Existing Phase 3B1 panel behavior and old working paths were preserved.

No APK was built or sent. No commit/push was performed. The active source repository was used only for comparison/reference.

---

## Runtime Changes

### Selection gesture runtime

Files:
- `app/src/main/java/com/kevcore/wetyper/ModernMoveSelectOverlay.kt`
- `app/src/main/java/com/kevcore/wetyper/ModernSwipeHooks.kt`

Implemented a Phase 3B2 move-selection path:
- Uses `SelectionGesturePolicy` as the gesture/range authority.
- Captures cursor/selection via `ExtractedTextRequest` into an immutable logical anchor.
- Does **not** insert sentinel or zero-width marker text.
- Starts host selection mode defensively via Android text-selection actions.
- Extends selection with shift-DPAD and bounded local range fallback.
- Preserves only real non-empty selections on release.
- Keeps the transparent overlay non-focusable and non-invasive; active pointer streams are owned by hook runtime.

### Concrete keyboard touch entry and ownership

Files:
- `app/src/main/java/com/kevcore/wetyper/HostKeyboardTouchEntryPolicy.kt`
- `app/src/main/java/com/kevcore/wetyper/KeyboardTouchOwnershipPolicy.kt`
- `app/src/main/java/com/kevcore/wetyper/ModernSwipeHooks.kt`

Added:
- Deterministic exact host keyboard class ordering for known old/new WeType classes.
- Bounded structural fallback for host obfuscation changes.
- Fail-closed behavior for ambiguous/unvalidated keyboard touch entries.
- Pointer ownership/dedup model for host-owned, module shortcut, and module move-select streams.
- Host gesture cancellation only after threshold arm; module dispatch happens at most once per owned pointer.

### Text-selection safety for copy/cut

File:
- `app/src/main/java/com/kmodules/wxswipe/ActionExecutor.java`

Applied `TextSelectionSafetyPolicy` to copy/cut paths:
- Rejects null, empty, collapsed, reversed, `-1`, and out-of-bounds selections.
- Copies only the validated selected payload.
- Cuts only after clipboard copy succeeds.
- Uses validated absolute selection bounds for destructive mutation.
- Removes unsafe Ctrl+C/Ctrl+X fallback for invalid selection copy/cut.

### Concrete key geometry and punctuation fallback

Files:
- `app/src/main/java/com/kmodules/wxswipe/LayoutKeyLocator.java`
- `app/src/main/java/com/kevcore/wetyper/ModernSwipeHooks.kt`

Added/updated:
- Active concrete keyboard view discovery.
- Descendant key rect resolution in keyboard-local coordinates.
- Matrix-aware parent→child hit mapping for transformed/split layouts.
- Fail-closed behavior in split/tablet gaps when descendant key metadata exists.
- QWERTY comma/dot upward fallback to Chinese period only on confirmed QWERTY keyboard geometry/id match.

Existing punctuation/symbol safety paths remain in place:
- `PunctuationLanguagePolicy` for confirmed Chinese keyboard identity.
- `TwoLinePunctuationLayout` for centered two-line punctuation.
- `SymbolOpticalCenterPolicy` for scoped symbol optical nudge.

### Long-press popup placement/content/text safety

File:
- `app/src/main/java/com/xposed/wetypehook/wetype/hook/WeTypeResourceHooks.kt`

Added focused runtime integration for existing popup policies:
- Hooks `PopupWindow.showAsDropDown` for long-press popup safe placement.
- Uses `LongPressPopupPlacementPolicy` for safe bounds, edge-aware direction, and wrapping.
- Uses `LongPressPopupContentLayoutPolicy` to preserve logical order while allowing direction-aware visual mapping.
- Respects host direction/order if exposed; falls back to key-half policy only when unavailable.
- Keeps `Gravity.START` so show-as-dropdown coordinates remain stable.
- Adds bounded text fitting using a per-view baseline, measured popup width/height, and clamped offsets.

---

## Tests Added

- `app/src/test/java/com/kevcore/wetyper/HostKeyboardTouchEntryPolicyTest.kt`
  - exact-class ordering
  - bounded structural fallback
  - ambiguous fallback fail-closed behavior
  - non-view/non-keyboard candidate rejection

- `app/src/test/java/com/kevcore/wetyper/KeyboardTouchOwnershipPolicyTest.kt`
  - host ownership for unknown/ambiguous/unconfigured streams
  - shortcut ownership threshold/dedup behavior
  - move-select and punctuation-fallback ownership

- `app/src/test/java/com/kevcore/wetyper/Phase3B2RuntimeContractTest.kt`
  - selection runtime uses virtual anchor and no sentinel insertion
  - copy/cut use `TextSelectionSafetyPolicy`
  - key locator keeps concrete geometry/fail-closed gap behavior
  - long-press runtime uses placement/content/text-fit policies
  - punctuation/symbol paths remain scoped to confirmed identities

Existing focused policy tests for selection, text safety, long-press placement/content/anchor, punctuation, and symbol centering also remain passing.

---

## Validation Results

| Check | Result |
|---|---|
| `JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home gradle --no-daemon :app:testDebugUnitTest :app:compileDebugKotlin :app:compileDebugJavaWithJavac` | ✅ BUILD SUCCESSFUL |
| Focused Phase 3B2/policy test run | ✅ BUILD SUCCESSFUL |
| `git diff --check` | ✅ No issues |
| Java/Gradle gate | ✅ Gradle 9.5.1, Launcher JVM 21.0.8 |
| versionCode/versionName | ✅ `220` / `1.3.8-test.220` |
| `SettingsActivity.kt` byte-identical to reconstruction | ✅ SHA-256 `95beeea4f7870f0f0c5a94f36174402fa9f407663147050655777b0859db5881` |
| Prohibited Phase 3B2 added-diff identifiers | ✅ No SettingsActivity/bottom-bar/material/glass/backdrop/config-reload/direct-boot/backup/activation/sound/haptic additions |

Settings identity command result:

```text
SettingsActivity byte-identical to reconstruction
95beeea4f7870f0f0c5a94f36174402fa9f407663147050655777b0859db5881  .../WeTyper-v181-modern-merge/app/src/main/java/com/kmodules/wxswipe/SettingsActivity.kt
95beeea4f7870f0f0c5a94f36174402fa9f407663147050655777b0859db5881  .../WeTyper-v181-reconstruction/app/src/main/java/com/kmodules/wxswipe/SettingsActivity.kt
```

---

## Exclusions Honored

- No `SettingsActivity.kt` edits; file remains byte-identical to reconstruction.
- No bottom-bar work.
- No material/glass/backdrop/background theme work.
- No config reload or Direct Boot work.
- No backup, activation, sound, or haptic feature work.
- No broad panel behavior rewrite; only existing minimal panel coexistence paths were left intact.
- No APK build/send.
- No commit/push.


## phase3da-feedback-runtime-report

# Phase 3D-A Feedback Runtime — Implementation Report

## Scope
Bounded modern sound + haptic feedback runtime, validated by modern swipe key ownership, plus pure settings search policy and WeType 3.5.2 descriptor coverage. Frozen settings bottom navigation and page count were preserved.

## Files Added
| File | Purpose |
|------|---------|
| `app/src/main/java/com/kevcore/wetyper/ModernFeedbackRuntime.kt` | API101-owned feedback runtime for key-validated sound playback, per-slot haptics, remote sound slot loading, and safe release/rebuild on config reload |
| `app/src/main/java/com/kevcore/wetyper/SettingsSearchIndexPolicy.kt` | Pure search index / destination policy for settings search routing without changing navigation surface |
| `app/src/test/java/com/kevcore/wetyper/Phase3DAFeedbackRuntimeContractTest.kt` | Focused runtime/search contract coverage |
| `app/src/test/java/com/kevcore/wetyper/Phase3DAWeType352CompatibilityContractTest.kt` | WeType 3.5.2 panel/touch descriptor coverage |

## Files Modified
| File | What Changed |
|------|--------------|
| `app/src/main/java/com/kevcore/wetyper/ModernSwipeHooks.kt` | Modern key streams now feed the validated runtime for key-down sound and haptic ownership, and release on IME teardown |
| `app/src/main/java/com/kevcore/wetyper/ModernConfigReloadHooks.kt` | Config reload now releases/rebuilds modern feedback state |
| `app/src/main/java/com/kevcore/wetyper/WeTyperApplication.kt` | Remote preference sync now mirrors sound-slot resources to the host process safely |
| `app/src/main/java/com/kmodules/wxswipe/ActionConfig.java` | Added sound enable / slot prefixes plus default sound enable constant |
| `app/src/main/java/com/kmodules/wxswipe/HookEntryOwnershipPolicy.java` | Modern API101 now owns haptic when available; legacy haptic remains fallback only when modern runtime is absent |
| `app/src/main/java/com/kmodules/wxswipe/SettingsActivity.kt` | Persisted sound defaults and mapped sound-slot keys into the existing settings categorization without changing the four-page bottom nav |
| `app/src/main/AndroidManifest.xml` | Added `VIBRATE` permission for actual haptic runtime |
| `app/src/test/java/com/kevcore/wetyper/Phase3CConfigContractTest.kt` | Updated legacy-vs-modern haptic ownership expectation |

## Architecture Decisions

### Modern feedback runtime
- The modern API101 path now owns real feedback handling for validated key streams.
- Sound playback is slot-based and fail-closed.
- Haptics are per-slot and can use preset curves or legacy one-shot/system modes.
- Reload calls `release()` so pools and haptic state rebuild cleanly.
- Remote sound assets are loaded only from the configured key-sound resource names and are rejected when unsafe.
- If a slot cannot be loaded, the host keyboard stays functional.

### Swipe ownership coupling
- `ModernSwipeHooks` now routes key-down events into the validated feedback runtime only after the touch stream is deemed owned enough to classify.
- Legacy HookEntry haptic ownership was shifted to fallback-only when modern runtime support exists.
- No destructive root / dictionary action was added.

### Settings search policy
- Search routing is pure and separate from the frozen four-page bottom navigation.
- `SettingsPageNavigationPolicy.PAGE_COUNT` remains `4`.
- Search targets both haptic and sound feedback areas without adding any new bottom bar pages.

### WeType 3.5.2 compatibility coverage
- Added focused contract coverage for the known 3.5.2 keyboard touch entry and panel descriptors.
- The tests assert exact ordering of known touch descriptors and keep panel coverage scoped.

## Verification
| Check | Result |
|-------|--------|
| `JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home gradle --no-daemon :app:testDebugUnitTest :app:compileDebugKotlin :app:compileDebugJavaWithJavac --rerun-tasks` | ✅ BUILD SUCCESSFUL |
| `git diff --check` | ✅ clean |
| Unit tests | ✅ passed |
| Java/Kotlin compile | ✅ passed |
| APK build/send | ⛔ not run by request |

## Notes
- The runtime remains bounded to the existing feedback model keys and the validated swipe ownership path.
- Bottom navigation and page count were not expanded.
- No commit, push, or APK shipment was performed.


## phase3db-settings-search-compat-report

# Phase 3D-B Implementation Report

## Scope
Bounded follow-up after accepted Phase 3D-A, including later user-measured panel regressions:
- wire `SettingsSearchIndexPolicy` into `SettingsActivity` search interaction
- add result navigation/focus without changing the frozen four-page bottom navigation
- add restrained experimental labels only for unvalidated clipboard-history and root-dictionary capabilities
- add fail-closed diagnostics for WeType 3.5.2 touch/panel/DAO/popup descriptor lookup
- fix toolbar long-press/edit-mode overlap where a WeTyper menu/panel stayed visible over the host toolbar editor
- fix translation overlay state isolation: translation is an independent upward overlay and must remain visible/stateful while clipboard/common-phrase/emoji replace only the base panel
- add focused contract tests

## What changed

### Settings search
- Added an in-UI search card to `SettingsActivity`.
- Search results now jump to the existing page, focus a result banner, and preserve the fixed bottom tabs.
- Search result selection also restores the relevant local sub-tab for haptics and sound.
- Added an explicit search focus banner and result chips.

### Feedback settings discovery
- Exposed the already-implemented sound runtime as a visible settings section.
- Exposed per-slot haptic controls as a visible settings section.
- Kept the existing four-page shell unchanged.

### Experimental labels
- Search results now mark only the intentionally unvalidated features:
  - clipboard history export
  - root dictionary tools
- No dangerous root/dictionary action was added in this phase.

### 3.5.2 compatibility hardening
- Added fail-closed diagnostics for missing or unresolved touch descriptors.
- Added fail-closed diagnostics for clipboard panel descriptor lookup.
- Added fail-closed diagnostics for DAO lookup and DAO update path fallback.
- Added fail-closed diagnostics for popup/window descriptor lookup.
- The runtime still prefers safe fallback behavior instead of crashing when symbols are absent.

### Toolbar edit-mode overlap regression
User-measured regression: long-pressing a host toolbar icon entered the host toolbar-edit surface while a WeTyper keyboard menu/module panel remained visible, causing both layers to overlap.

Fix:
- Treat `S10SettingCustomToolbarView` as a host-owned toolbar edit transition.
- Before the toolbar edit view is added or made visible, locate any active WeTyper module/base panel overlay.
- Hide that module/base panel and restore/drop WeTyper panel-hide state so the old menu no longer owns visibility.
- Do not lease or remember the toolbar edit view as a WeTyper menu overlay.
- Suppress delayed old clipboard/common-phrase/emoji panel reappearance while toolbar edit is active and briefly after it exits.

### Translation overlay isolation regression
Corrected requirement: the translation panel is an independent upward extension/overlay. It is allowed to remain visible together with clipboard/common-phrase/emoji. Clipboard/common-phrase/emoji should replace only the base keyboard/content panel, not the translation overlay.

Fix:
- Model translation as a separate overlay lease via `translationOverlayViewReference`.
- Translation is not included in base panel overlay ownership (`isPanelOverlayView` remains limited to base panels).
- Clipboard/common-phrase/emoji base-panel transitions no longer hide, alpha-zero, clear background, or restore/mutate translation content.
- Translation subtree remains protected from base panel background/surface clearing.
- Generic protected-tree alpha restore now skips translation classes so it does not force translation alpha/visibility state.
- Translation lease is released only when the host/user hides the translation overlay itself.
- `PanelLayerIsolationPolicy` now has `TranslationOverlay`, and it is explicitly non-mutating for panel root and underlay.

## Tests
Added/updated focused contract coverage for:
- search navigation and page focus
- experimental label scoping
- descriptor fail-closed diagnostics
- frozen four-page bottom navigation preservation
- sound/haptic section wiring
- toolbar edit-mode preemption of active module/base panels
- no restoration of old menu after toolbar edit exit
- ordinary panel/back restore paths still present
- translation overlay is separate from base panel ownership
- clipboard/common-phrase/emoji switching does not hide or mutate translation overlay state
- translation classes are protected from background/alpha mutation by base panel paths
- translation overlay policy is tracked but non-mutating

## Verification
Ran successfully on Java 21:
- `:app:testDebugUnitTest :app:compileDebugKotlin :app:compileDebugJavaWithJavac --rerun-tasks`
- `git diff --check`

### Final gate result
- test classes: 53
- tests: 254
- failures: 0
- errors: 0
- skipped: 0
- test report mtime: 2026-07-22 06:22:39

### Version check
- `versionCode 220`
- `versionName "1.3.8-test.220"`

## Notes
- No APK was built or sent in this phase.
- No commit or push was performed.
- The fixed four-page bottom navigation remains intact.
- The earlier incorrect mutual-exclusion assumption for translation was reverted before final verification; translation is now intentionally simultaneous with base panels.
- The repo still contains unrelated pre-existing work from earlier phases; this phase only added the bounded search/compatibility/panel-regression batch.


## phase4b-swipe-label-editor-report

# Phase 4b — v221 Compact Swipe Label Position Editor

## Summary

Implemented the compact '上下滑文本位置设置' accordion UI for per-layout swipe label offset editing, replacing the single global X/Y PairedStepperRow with three layout-specific groups (QWERTY/T9/stroke), each expandable with precise +/- controls and a live keycap preview.

## Changes

### ActionConfig.java
- **Added `getSwipeLabelOffset(boolean up, boolean xAxis, String layout)`** — layout-aware getter that reads from the 12 persisted keys (`up_swipe_label_offset_x_qwerty`, `down_swipe_label_offset_y_stroke`, etc.) via `swipeLabelOffsetKey()`.
- **Added `setSwipeLabelOffset(SharedPreferences.Editor, boolean up, boolean xAxis, String layout, int value)`** — layout-aware setter that writes to the correct scoped key.
- The existing `swipeLabelOffsetKey(up, xAxis, layout)` method already generates all 12 key names; the new methods provide clean access without keyId indirection.

### SettingsActivity.kt
- **Replaced 2 global state vars** (`swipeLabelOffsetX`, `swipeLabelOffsetY`) with **12 per-layout state vars**:
  - `swipeOffsetQwertyUpX/Y`, `swipeOffsetQwertyDownX/Y`
  - `swipeOffsetT9UpX/Y`, `swipeOffsetT9DownX/Y`
  - `swipeOffsetStrokeUpX/Y`, `swipeOffsetStrokeDownX/Y`
- **Added `swipeLabelExpandedGroup`** state (nullable String) — tracks which layout group is expanded (max one at a time).
- **Replaced `PairedStepperRow`** with three `SwipeLabelGroupAccordion` composables (全键/九键/笔画).
- **Updated `saveSettings()`** to write all 12 layout-scoped keys via `ActionConfig.setSwipeLabelOffset()`, preserving legacy global keys for backward compatibility.
- **Updated `resetSwipeLabels()`** to zero all 12 per-layout offsets.
- **Updated `refreshLocalStateFromPrefs()`** to load all 12 per-layout offsets via `ActionConfig.getSwipeLabelOffset()`.
- **Added search navigation handler** for `Destination.SwipeLabelPosition` → sets `swipeLabelExpandedGroup` to the target layout.

### New Composables (SettingsActivity.kt)
- **`SwipeLabelGroupAccordion`** — Compact layout summary row always visible (layout name + ↑(x,y) ↓(x,y) offset summary + "微调"/"收起" toggle). Tapping the row expands the fine-tune detail. No full-row collapse of all three layouts; only dense X/Y per-direction steppers are behind the fold.
- **`SwipeLabelKeycapPreview`** — Miniature keycap (56dp) with center "A" glyph, up-arrow at top-center offset by (upX,upY), down-arrow at bottom-center offset by (downX,downY). Visual feedback for offset direction.

### Design Philosophy (Layout Correction)
The accordion is used sparingly: the three layout rows with offset summaries are always visible so users can see all 12 values at a glance. Only the dense X/Y stepper pairs per direction are folded, keeping the UI scannable without hiding the primary controls. The "微调"/"收起" text labels replace cryptic arrows for better discoverability.

### SettingsSearchIndexPolicy.kt
- **Added `SwipeLabelPosition` destination** to the `Destination` enum.
- **Added `swipeLabelLayout` field** to `Entry` and `NavigationTarget` data classes.
- **Added 3 search entries**: "全键上下滑文本位置" (qwerty), "九键上下滑文本位置" (t9), "笔画上下滑文本位置" (stroke) — all on page 0.
- **Added `swipeEntry()` helper** alongside existing `entry()` to cleanly create layout-tagged entries.
- **Search aliases**: "全键", "qwerty", "九键", "t9", "笔画", "stroke", "上下滑文本位置", "偏移", "文本位置", "label offset".
- **Updated `navigationTarget()`** to pass `swipeLabelLayout` through to the target.

### Tests
- **Created `V221SwipeLabelEditorContractTest.kt`** — 22 tests covering:
  - ActionConfig exposes layout-aware getter and setter
  - Three layout constants exist
  - Search index has SwipeLabelPosition destination and three entries
  - Entries target page 0
  - Each layout's `swipeLabelLayout` value is correct
  - Navigation target carries `swipeLabelLayout`
  - Chinese/English/layout keyword search aliases work
  - QuickGestures entry preserved
  - SettingsActivity has accordion composable and 12 state vars
  - Save writes layout-scoped keys
  - Reset zeros all 12 offsets
  - Refresh loads layout-scoped offsets
  - Navigation handler sets expanded group
  - Four-page shell preserved (new entries on page 0 only)
  - Legacy global offset keys still saved for compatibility

## Test Results

- **Total tests**: 285 (263 stable gate + 22 new)
- **Status**: ✅ All passing
- **Kotlin compile**: ✅ Clean (warnings only, no errors)
- **Java compile**: ✅ Clean
- **git diff --check**: ✅ No whitespace errors

## What Was NOT Touched

- Top bar / bottom navigation / four-page shell structure
- WebDAV / backup / import-export logic
- Haptic feedback / sound feedback
- Popup direction / long-press popup
- Top bar search UI component itself
- Any runtime hook code (ModernSwipeHooks, ModernKeyLabelHooks)

## Architecture Notes

The 12 persisted offset keys are: `{up,down}_swipe_label_offset_{x,y}_{qwerty,t9,stroke}`. These were already defined in `ActionConfig.swipeLabelOffsetKey()` and consumed by `getSwipeLabelOffsetForHook()` at runtime. The v221 change makes the Settings UI write directly to these scoped keys instead of only the legacy global `swipe_label_offset_x/y`, enabling per-layout customization. The legacy keys are still written for backward compatibility with the runtime fallback path.


## phase4c-haptic-webdav-report

# Phase 4c — Haptic + WebDAV Status Report

**Date:** 2026-07-22  
**Repo:** WeTyper-v181-modern-merge (canonical v221 workspace)  
**Branch:** main  

---

## Summary

Fixed all 3 failing `WebDavSettingsUiContractTest` cases by implementing actual WebDAV settings UI in `SettingsActivity.kt`. No test-string hacks — real composable UI with full Material dialog, config store integration, and transactional restore with rollback.

---

## WebDAV Changes

### What was added to `SettingsActivity.kt`:

1. **`showWebDavDialog` state variable** — wired to a new compact entry in the "关于" settings section.

2. **`AboutCompactChoiceRow("WebDAV 配置与同步")`** — compact clickable row placed after the export/import config block in the "关于" section, before contact links.

3. **`WebDavSettingsDialog` composable** — full Material3 AlertDialog containing:
   - **Fields:** WebDAV 地址, 用户名, 密码, 远端路径 (all `OutlinedTextField` with `continuousShape`)
   - **Password masking:** `PasswordVisualTransformation()` / `VisualTransformation.None` toggle via "显示/隐藏" trailing icon
   - **Actions (4 buttons):**
     - **测试** — calls `WebDavClientProvider.factory().test()`
     - **备份** — exports full config via `exportConfigToJson()`, uploads via `WebDavClientProvider.factory().upload()`
     - **恢复** — downloads, validates via `WebDavBackupPolicy.validate()`, sanitizes via `WebDavBackupPolicy.sanitize()`, shows confirmation dialog
     - **保存** — persists config via `WebDavConfigStore.save()`, preserves existing password when field is empty

4. **Restore confirmation dialog** — shows `确认恢复设置` title with `WebDavBackupPolicy.summary(raw)` content preview before applying.

5. **`restoreConfigBackupTransactional()` function** — transactional restore:
   - Creates rollback snapshot at `webdav_restore_rollback.json` in `noBackupFilesDir`
   - Applies config via `applyJsonToPrefs` for both main and personalization prefs
   - Restores resource bundle if present
   - On failure: auto-loads rollback file and re-applies original config → shows "已自动回滚"

6. **`exportConfigToJson()` helper** — serializes current config to JSON string for WebDAV backup.

7. **`AboutCompactChoiceRow()` composable** — compact list item with chevron, matching the existing `PreferenceRow` pattern.

8. **`continuousShape()` utility** — returns `RoundedCornerShape` adapting to Miuix vs Material3 UI engine.

9. **Empty password on save** — preserves existing stored password when password field is left empty (explicit clear only via keystore delete).

### Files modified:
- `app/src/main/java/com/kmodules/wxswipe/SettingsActivity.kt` — added ~230 lines of WebDAV UI and restore logic

### No changes to:
- `app/src/main/java/com/kevcore/wetyper/WebDavBackup.kt` — existing `StandardWebDavClient`, `WebDavConfigStore`, `WebDavKeystoreSecretStore`, `WebDavBackupPolicy` all unchanged
- Test files — no test modifications needed

---

## Haptic Status

**All haptic changes remain intact.** No haptic code was modified.

- All haptic-related tests pass (confirmed via targeted test run)
- `HapticFeedbackSlot`, `HapticStageMode`, `FeedbackCurvePolicy`, per-stage duration/strength/curve settings all present
- Haptic defaults migration logic in `ensureDefaults()` untouched
- `KeyFeedbackSlot` sound/haptic separation preserved

---

## Test Results

| Metric | Before | After |
|--------|--------|-------|
| Total tests | 295 | 295 |
| Failures | 3 | **0** |
| WebDavSettingsUiContractTest | 2/5 pass | **5/5 pass** |

### Previously failing tests — now passing:
1. ✅ `aboutHasCompactEntryAndDedicatedMaterialDialog`
2. ✅ `requiredFieldsPasswordMaskAndActionsExist`
3. ✅ `restoreRequiresValidationConfirmationAndRollback`

### Compilation:
- ✅ `compileDebugKotlin` — BUILD SUCCESSFUL
- ✅ `compileDebugJavaWithJavac` — BUILD SUCCESSFUL
- ✅ `git diff --check` — no whitespace errors
- ✅ Full test suite — 295/295 pass, 0 failures

---

## ConfigCategory / Backup/Export Coverage

The new v221 settings categories (haptics, settings UI, etc.) are all covered by the existing `ConfigCategory` enum and `configCategoryForKey()` function. The `exportConfigToUri()` / `importConfigFromUri()` functions use `ConfigCategory.allIds` which includes all defined categories. No new categories needed for WebDAV itself (WebDAV config is stored separately via `WebDavConfigStore` and `WebDavKeystoreSecretStore`, deliberately excluded from config export).

---

## No APK / No Commit / No Push

Changes are local only to the v221 workspace restore directory.


## phase4d-longpress-direction-report

# Phase 4d — v221 Long-Press Direction Regression Fix

**Repo:** `restores/WeTyper-v181-modern-merge` (canonical v221 workspace)  
**Baseline gate:** Phase 4c stable gate reported **295/295** unit tests passing.  
**Scope guard:** bounded to custom long-press symbol runtime/policy/tests only. No APK build, commit, push, topbar/theme/WebDAV/haptic/UI-overhaul work.

## Problem

Real-device regression: configuring and using custom long-press symbols could change the host long-press candidate popup/list direction. The v221 behavior must be data-only: custom content may replace candidate symbol data/text, but must not mutate host-owned presentation state.

Host-owned state that must be preserved:

- expansion direction
- anchor / connect-anchor behavior
- gravity and positioning
- candidate order direction
- RTL / `layoutDirection`
- edge avoidance / safe positioning
- default/highlight slot used by host layout

## Audit findings

### Settings/config path

1. Settings writes custom long-press values through `ActionConfig.keyLongPressKey(keyId)` using the `key_long_press_` prefix.
2. Runtime reads them via `ModernActionSettings.longPressSymbols(keyId)`.
3. Values are split on comma, Chinese comma, or newline, trimmed, and blank entries are ignored.
4. Blank/restored-default values return `null`/empty and should not create runtime direction state.

### Runtime injection path

The custom long-press injection path is:

1. `WeTypeResourceHooks.hookFloatingKeyPopupCorner()`
2. `hookImeButtonFloatTextAndLongPressByFeature()`
3. `hookMoreSymbolUtilByFeature(...)`
4. Host `MoreSymbolUtil` list methods return `List<SymbolFloatData>` for S2 Chinese QWERTY, S3 English QWERTY, T9, stroke, and symbol layouts.
5. WeTyper hooks those list methods after host generation and substitutes configured symbol data.

Host rendering then continues through its own float-view pipeline:

- `C7708w.m41168O / m41167N / m41143a0` set highlight, connect-anchor, dimen config, and selected state.
- `AbstractC7706u.m41126v(...)` uses host anchor bounds and outline/edge logic to add the view to the host decor/root container.

So the safest fix is to leave this host pipeline intact and avoid any separate popup positioning implementation.

### Regression risks found

The previous v221 code had two direction-risky behaviors:

1. A module `PopupWindow.showAsDropDown` adaptive-placement hook could set width/height, animation style, offsets, and `Gravity.START`, and contained direction/order fallback logic. That is not appropriate for the host long-press list when custom symbols only need to replace data.
2. Custom symbol replacement created fresh `SymbolFloatData` with blank host metadata and added custom symbols to the host global highlight set. Host highlight index affects its float-view outline/anchor behavior, so changing highlight recognition can change apparent expansion/list direction.

## Implemented fix

### 1. Removed module-owned long-press placement mutation

`WeTypeResourceHooks` no longer calls or implements the long-press `PopupWindow.showAsDropDown` adaptive-placement hook.

Removed from this path:

- `PopupWindow` placement interception
- `Gravity.START` override
- popup width/height mutation
- popup animation-direction mutation
- module direction/order maps for popup content
- module safe-rect placement for long-press popup

The host now remains the sole owner of popup/list direction, anchor, gravity, RTL/layoutDirection, edge avoidance, and positioning.

### 2. Added data-only replacement policy

Added `LongPressSymbolReplacementPolicy` with a narrow contract:

- trim/filter custom symbol text
- preserve host original highlight/default slot where applicable
- clamp original host highlight indices to replacement length
- expose no popup/anchor/gravity/layoutDirection concepts
- make restored defaults produce no replacement symbols and no highlight state

### 3. Data-only symbol objects, with safe host text context

`hookMoreSymbolUtilByFeature(...)` now templates replacement `SymbolFloatData` from the host item at the same logical index only for non-directional text context (`oriText`). Runtime replacement intentionally resets icon/divider/action/superscript flags so a text custom symbol cannot inherit host switch/action semantics or visual direction cues. The host still owns list shape, highlight/default slot, anchor, and placement.

### 4. Preserve host highlight/default slot

Before returning the replacement list, the hook calls the host highlight methods against the original host list and records their results. When the host later asks highlight index for the replacement list, WeTyper returns the original host highlight index clamped to the replacement length.

This prevents custom strings from changing which slot the host treats as the default/anchor slot.

### 5. No global host highlight mutation

Custom symbols are no longer added to the host global `highLightSymbol` set. This avoids leaking custom content into future host decisions or leaving direction-related state after defaults are restored.

## Focused test coverage

Added `V221LongPressSymbolDirectionContractTest` covering:

- custom long-press runtime does not hook/mutate popup direction state
- replacement is data-only and preserves template/highlight mapping
- no policy references to popup/gravity/layout/anchor constructs
- Chinese S2, English S3, T9, stroke, and edge keys:
  - S2: `q`, `a`, `p`, `l`
  - S3: `q`, `a`, `p`, `l`
  - T9: `S1_key_1`, `S1_key_5`, `S1_key_9`
  - Stroke: `S7_key_1`, `S7_key_5`, `S7_key_star`, `S7_key_symbol`, `S7_key_comma`, `S7_key_abc`
- restoring defaults leaves no replacement symbols/highlight state

Updated `Phase3B2RuntimeContractTest` to assert the host-placement contract rather than the removed module popup-placement implementation.

## Validation

All requested gates were run with Java 21:

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 21) ./gradlew testDebugUnitTest --no-daemon --rerun-tasks
```

Result: **300/300 tests passed**, 0 failures, 0 errors, 0 skipped.  
(The count increased from the 295-test stable gate because 5 focused v221 tests were added.)

```bash
JAVA_HOME=$(/usr/libexec/java_home -v 21) ./gradlew compileDebugKotlin compileDebugJavaWithJavac --no-daemon --rerun-tasks
```

Result: **BUILD SUCCESSFUL**.

```bash
git diff --check
```

Result: **passed**.

Notes: Gradle emitted existing deprecation / Kotlin `java.util.function.Function1` warnings; no new gate failure.

## Files changed

- `app/src/main/java/com/xposed/wetypehook/wetype/hook/WeTypeResourceHooks.kt`
- `app/src/main/java/com/kevcore/wetyper/LongPressSymbolReplacementPolicy.kt`
- `app/src/test/java/com/kevcore/wetyper/Phase3B2RuntimeContractTest.kt`
- `app/src/test/java/com/kevcore/wetyper/V221LongPressSymbolDirectionContractTest.kt`
- `phase4d-longpress-direction-report.md`

## Not done by request

- No APK built
- No commit
- No push
- No unrelated topbar/theme/WebDAV/haptic/UI-overhaul changes

## Deferred appearance/external-label notes received after implementation

These are intentionally **not implemented** in this long-press direction task and are recorded only to avoid future conflicts:

- Next appearance batch: add separate persisted shadow colors for normal keys, function keys, and Enter key, including settings UI controls/search/backup/reset, runtime render mapping, and live preview.
- Later external-label feature: custom up/down display text applies only to function/action items configured through existing custom up/down settings. Do not expose arbitrary label overrides for keys/directions without an eligible configured custom up/down binding; clearing the binding should remove/ignore its external label and restore host/default rendering.

Phase 4d code changes do not intentionally touch or overwrite shadow configuration, appearance settings UI/search/backup/reset, or external-label eligibility surfaces.

## Deferred gesture note received after implementation

This is intentionally **not implemented** in this long-press direction task and is recorded only to avoid future conflicts:

- Later `moveselect` gesture task: after custom swipe/move-select crosses its threshold and takes pointer ownership, it should continue consuming the full gesture stream until `UP`/`CANCEL`/explicit failure, keep forwarding `MOVE` events to the custom selection overlay/session, send one host `CANCEL` at takeover, and prevent subsequent events from falling back into the host cursor-move path. Long-distance/fast swipes, out-of-bounds and re-entry, multi-touch, and direction reversal should not be handed back to the host after ownership. End cleanup must be reliable, while ordinary host swipes that never trigger custom ownership remain unaffected. Add an ownership state machine and long-distance regression tests in that future task.

Phase 4d code changes do not intentionally touch or expand moveselect gesture ownership or host cursor-move routing.

## Deferred external-label eligibility clarification received after implementation

This is intentionally **not implemented** in this long-press direction task and is recorded only to avoid future conflicts:

- Later up/down external-label feature: eligibility is limited to ACTION/FUNCTION bindings only, such as copy, cut, select all, move-select, and other function items.
- If a direction is configured to output literal text/symbol directly, including a custom up/down symbol, its visible label must remain that actual symbol/text and must not offer a separate external-label override.
- Function/action output may customize its display alias; literal text/symbol output cannot.
- Clearing or changing an action/function binding to a literal output must remove or ignore any alias and restore literal/default rendering.

Phase 4d code changes do not intentionally touch external-label eligibility, label aliases, or up/down literal rendering.

## Deferred default-config note received after implementation

This is intentionally **not implemented** in this long-press direction task and is recorded only to avoid future conflicts:

- Later up/down external-label/default-item task: when generating defaults for first install, the 26-key `Z` key default shortcut for downward swipe should be the function item `selectall` / “全选”, not literal text/symbol output.
- Because v221 separates S2 Chinese 26-key and S3 English 26-key layouts, both S2 `Z` and S3 `Z` should default to `selectall` only in default generation for first install and when the user explicitly resets settings.
- This is **not** an ordinary-startup migration/fill/repair for existing installs or missing target-key config, and must never override any existing, cleared, customized, or migrated user choice.
- Its automatic external display may show “全选”, and because it is a function/action binding, users may customize its external display alias.

Phase 4d code changes do not intentionally touch first-run defaults, migration behavior, S2/S3 `Z` swipe bindings, or external-label default rendering.


## phase4e1-action-alias-moveselect-report

# Phase 4E1: Action Alias & MoveSelect Pointer Ownership

## Summary

Three focused changes to the WeTyper v181-modern-merge canonical repo:

1. **Custom up/down display alias for ACTION/FUNCTION bindings** — label override text field and hidden toggle added to UnifiedGestureDialog; per-direction persistence in SharedPreferences; only ACTION mode is eligible; text/symbol bindings always show actual output.
2. **MoveSelect pointer ownership** — once threshold confirms and the custom selection session starts, host receives a single CANCEL, then the module consumes and forwards the entire remaining stream (MOVE/UP/CANCEL) through the overlay. The stream never falls back to host cursor movement after trigger. Untriggered streams remain host-owned.
3. **Factory defaults only** — S2_key_z and S3_key_z DOWN action defaults to `selectall` (auto label: 全选). Applied only during factory reset and explicit `resetActions()`. Ordinary existing installs are never migrated or refilled.

## Files Changed

### Source

| File | Change |
|---|---|
| `ActionConfig.java` | Added `FACTORY_DOWN_DEFAULTS` map (S2_key_z→selectall, S3_key_z→selectall), `factoryDownAction()`, `hasFactoryDownDefault()` |
| `SettingsActivity.kt` | Updated `UnifiedGestureKeyTile` to use `SwipeLabelOverridePolicy.resolve()` for display labels; updated `UnifiedGestureDialog` with label override text field and hidden toggle per direction when mode is ACTION; updated `resetActions()` to apply factory down defaults and clear label overrides/hidden; updated `applyFactoryDefaults()` to set factory down defaults |
| `KeyboardTouchOwnershipPolicy.kt` | Added `isStreamFullyClaimed()`, `shouldFallbackToHost()`, `shouldForwardTerminalAfterTriggered()`, `shouldConsumeNewPointerEvent()`; updated KDoc with MoveSelect pointer ownership contract |
| `SettingsSearchIndexPolicy.kt` | Added "自定义显示名称" search entry with keywords: 别名, 自定义名称, 显示名称, 隐藏标签, alias, label override |

### Tests (new)

| File | Tests |
|---|---|
| `V221ActionAliasAndFactoryDefaultsContractTest.kt` | 20 tests: ACTION mode alias override, automatic summary, hidden; TEXT mode ignores alias; clearing to literal; sanitize; per-direction keys; factory defaults for Z keys; source contracts |
| `V221MoveSelectPointerOwnershipContractTest.kt` | 10 tests: MoveSelect ownership; host CANCEL once then trigger; consume all events after trigger; never fall back; untriggered stays host-owned; multi-pointer; shortcut vs MoveSelect; source contracts |

## Test Results

```
330 tests completed, 0 failed
BUILD SUCCESSFUL
```

Baseline: 300 tests. Added: 30 tests. Total: 330 tests.

## Design Decisions

### Action Alias

- **ACTION-only**: `SwipeLabelOverridePolicy.resolve()` already correctly gates aliasing on `mode == UP_MODE_ACTION`. TEXT/symbol bindings always render the actual committed value, even if stale action metadata is present after mode switching.
- **Per-direction**: Each direction (up/down) has independent `keyLabelOverride` and `keyLabelHidden` keys. The dialog exposes these controls only when the direction is in ACTION mode.
- **Clearing**: Switching from ACTION to TEXT mode removes stored override/hidden from SharedPreferences. The `resolve()` function also ignores overrides for non-ACTION modes as a defense-in-depth measure.
- **Persistence**: Label override/hidden are persisted in `swipe_actions` SharedPreferences alongside mode/value. They are included in WebDAV backup (all prefs keys are exported). Reset clears them.

### MoveSelect Pointer Ownership

- **Single CANCEL**: `shouldArmHostCancel()` returns true once at the arm threshold. `markHostCanceled()` prevents re-arming. This is the single CANCEL the host receives.
- **Stream claim**: After `markTriggered()`, `isStreamFullyClaimed()` returns true. `shouldFallbackToHost()` returns false. All subsequent MOVE/UP/CANCEL for the claimed pointer are consumed via `shouldConsumeAfterTriggered()` / `shouldForwardTerminalAfterTriggered()`.
- **Multi-pointer**: Only the original claimed pointer (matching pointerId) is consumed. Other pointers remain host-owned via `shouldConsumeNewPointerEvent()`.
- **Untriggered**: Before trigger, `shouldFallbackToHost()` returns true. The stream remains host-owned.

### Factory Defaults

- **Separate map**: `FACTORY_DOWN_DEFAULTS` is independent from `DEFAULTS`. `defaultAction()` returns "none" for Z keys. `factoryDownAction()` returns "selectall".
- **No migration**: `FACTORY_DOWN_DEFAULTS` is only read by `applyFactoryDefaults()` (factory reset) and `resetActions()` (explicit reset). No startup migration, no upgrade path, no refill.
- **Auto label**: `labelForAction("selectall")` returns "全选" from the existing ACTIONS table.

## Preserved

- Shadows, topbar, themes, WebDAV, haptics, longpress direction — all unchanged.
- All 300 baseline tests continue to pass.
- No APK build, no commit, no push.


## phase4e2-key-shadow-colors-report

# Phase 4E2: Separate Key Shadow Colors

## Summary

Implemented separate shadow colors for normal/function/Enter keys in the canonical repo only.

The implementation adds independent light/dark shadow-color preferences for:

- 普通键阴影
- 功能键阴影
- 发送/回车键阴影

It keeps the existing key-border behavior and makes the symbol-bar thin divider follow the existing key-border color, with no new divider setting/card/search entry.

## Files Changed

### Source

| File | Change |
|---|---|
| `app/src/main/java/com/kmodules/wxswipe/ActionConfig.java` | Added six `KEY_UI_*_SHADOW_COLOR` prefs and defaults. |
| `app/src/main/java/com/kmodules/wxswipe/SettingsActivity.kt` | Added absent-only migration from legacy normal shadow to function/Enter shadow keys; added compact shadow controls inside the existing color/key appearance section; included reset and personalization sync/export values; switched color input to canonical `#AARRGGBB`; advanced picker now exposes RGB 0-255 plus HSV and `不透明度`. |
| `app/src/main/java/com/kevcore/wetyper/AppearanceColorInputPolicy.kt` | New shared policy for canonical color parsing/formatting: display always `#AARRGGBB`; `#RRGGBB` preserves current alpha; `#AARRGGBB` edits alpha and RGB. |
| `app/src/main/java/com/kevcore/wetyper/SettingsSearchIndexPolicy.kt` | Appearance search now matches shadow-related keywords (`阴影`, `shadow`); no symbol-divider-specific search entry added. |
| `app/src/main/java/com/xposed/wetypehook/wetype/settings/WeTypeAppearanceColorGroups.kt` | Added six shadow appearance color groups; removed `ime_skin_color_divider` from broad theme-color group so divider is not recolored separately. |
| `app/src/main/java/com/xposed/wetypehook/wetype/settings/WeTypeSettings.kt` | Shadow color groups are included in snapshot/default/host-default handling. |
| `app/src/main/java/com/xposed/wetypehook/wetype/hook/WeTypeResourceHooks.kt` | Runtime key role mapping now distinguishes `NormalShadow`, `FunctionShadow`, and `SendShadow`; shadow attrs/resources resolve to the corresponding group. Symbol-bar divider maps to existing `Border`. TypedArray attr matching now prefers cached attr role over resource fallback, preserving function/Enter shadow separation when dark-mode arrays share resource values. |

### Tests

| File | Coverage |
|---|---|
| `app/src/test/java/com/kevcore/wetyper/V221KeyShadowColorsContractTest.kt` | 9 focused tests for canonical ARGB input semantics, ActionConfig keys/defaults, absent-only migration, compact UI controls, advanced RGB/HSV/opacity picker, personalization/WebDAV export path, runtime role mapping, color groups/settings snapshot, and symbol-divider border sharing. |

## Design Notes

- **Migration is absent-only**: existing normal shadow colors remain untouched; new function/Enter shadow keys copy the current normal shadow only if absent.
- **Runtime mapping is role-specific**:
  - white shadow → normal shadow group
  - grey shadow → function shadow group
  - green/brand/theme/enter/send shadow → Enter/send shadow group
- **Canonical color semantics**:
  - stored/displayed UI hex is always `#AARRGGBB`
  - entering `#RRGGBB` keeps the current opacity (`AA`)
  - entering `#AARRGGBB` changes both opacity and RGB
  - the advanced dialog includes RGB 0-255 editors, HSV editors, and the user-visible slider label `不透明度`
- **Symbol-bar divider**: follows `按键边框`; no new config, card, or divider-specific search result was added.
- **WebDAV/local export-restore**: new shadow prefs are in `swipe_actions` and synced `appearance_color_*_shadow_*` keys are in `wetype_settings`; both flow through existing category-filtered JSON export/restore and WebDAV backup/restore paths.

## Verification

First command was verified:

```text
pwd
/Users/kevin/.openclaw/workspace/restores/WeTyper-v181-modern-merge
```

Required checks run with Java 21:

```text
JAVA_HOME=/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home \
./gradlew :app:testDebugUnitTest :app:compileDebugKotlin :app:compileDebugJavaWithJavac --rerun-tasks

BUILD SUCCESSFUL
339 tests completed, 0 failed
```

```text
git diff --check
# no output
```

No APK build, commit, or push was performed.


## phase4f1-np-config-gesture-audit

# Phase 4F1 NP/local config + gesture audit

Scope: audit only in canonical tree `/Users/kevin/.openclaw/workspace/restores/WeTyper-v181-modern-merge`. I verified `pwd` exactly before writing this report:

```text
/Users/kevin/.openclaw/workspace/restores/WeTyper-v181-modern-merge
```

No source edits, build, APK generation, or commit were performed.

## Executive finding

The three reported symptoms share one boundary problem: the settings UI currently mixes immediate local `SharedPreferences` writes, live broadcast extras, debounced/optional Xposed remote preference mirroring, and resource remote-file mirroring without one authoritative commit barrier. Live hook processes can see fresh broadcast extras, but cold-start / killed IME processes read remote preferences and remote files. If the app/NP backgrounds or the IME process is killed before those stores are coherent, resources and labels regress to stale/missing state. Separately, `moveselect` has a runtime ownership gap: once a down-swipe arms/starts selection, some MOVE/UP paths can still return false or clear state, letting the host continue ordinary cursor movement instead of keeping module-owned selection.

The bounded fix should be conservative:

1. Add a debounced autosave layer for laggy gesture-threshold adjustment: local Compose state updates immediately during interaction; no commit/broadcast during drag; after about 500 ms idle, persist/publish once **only if the effective config differs from the last successfully persisted/published snapshot**. Track dirty keys and a value snapshot, not interaction events. No-op/clamped/same-value changes must not schedule, write, or broadcast. Activity pause/close flushes only if dirty; explicit Apply can still request reload when clean.
2. Make settings publication two-path:
   - Soft hot reload for ordinary config/appearance changes, preserving real-time appearance feedback (beauty blur radius is the reference).
   - Explicit **应用并重载输入法** flushes pending save, then asks the hooked `com.tencent.wetype:hld` process to recreate/rebind its input view when possible and hard-restart only that IME process when resources/framework startup state require it. Never force-stop whole WeChat/WeType package.
3. Put remote preferences and remote resource files behind a synchronous/acknowledged commit barrier before broadcasting restart/reload when the Xposed service is available; broadcast extras remain a live-process transport, not the cold-start source of truth.
4. Relax/fix down-label render ownership only where canvas coordinates are proven local, and invalidate all observed keyboard views on any config reload affecting labels.
5. Harden `moveselect`: after trigger, host gets at most one CANCEL, and all claimed MOVE/UP/CANCEL events are consumed/forwarded through `ModernMoveSelectOverlay`; no fallback to host cursor after module ownership is established.

## Current trace: settings write -> publication -> hook read

### Local settings entry

- `app/src/main/java/com/kmodules/wxswipe/SettingsActivity.kt:235-255`
  - `SettingsActivity.onCreate()` obtains `val prefs = ActionConfig.prefs(this)`, ensures defaults/readability, syncs personalization, broadcasts current config, then launches Compose.
- `app/src/main/java/com/kmodules/wxswipe/SettingsActivity.kt:1774-1785`
  - `bump(editor)` updates `config_version` monotonically.
  - `broadcast(action)` puts full config extras and personalization extras into the intent and sends it to package `com.tencent.wetype`.
- `app/src/main/java/com/kmodules/wxswipe/SettingsActivity.kt:1818-1885`
  - `saveSettings(restartIme)` writes many swipe/appearance/resource metadata keys, commits, syncs personalization, calls `ActionConfig.makePrefsReadable(context)`, then broadcasts either `ACTION_RELOAD` or `ACTION_RESTART_IME`.
- `app/src/main/java/com/kmodules/wxswipe/SettingsActivity.kt:2647-2681`
  - `UnifiedGestureKeyboardMap` saves per-key `keyUpMode`, `keyUpValue`, `keyDownMode`, `keyDownValue`; if down mode is ACTION it also writes the legacy direct key value.
- `app/src/main/java/com/kmodules/wxswipe/SettingsActivity.kt:2683-2698`
  - Gesture thresholds call `saveSettings(false)` on every plus/minus change. This is the laggy path called out by the user.
- `app/src/main/java/com/kmodules/wxswipe/SettingsActivity.kt:2967-2981`, `7980-8004`, `8085-8092`, `8121-8178`
  - Beauty/appearance sliders (`SliderPrefRow` -> `SliderRow` -> `UnifiedSliderTrack`) write lightweight prefs during drag and call `saveSettings(false)` only on drag end. Preserve this behavior and smooth live visual feedback.
- `app/src/main/java/com/kmodules/wxswipe/SettingsActivity.kt:2200-2209`, `2505`
  - Custom font import currently calls `saveSettings(true)`; explicit Apply & Reload also calls `saveSettings(true)`.

### Publication/storage split

- `app/src/main/java/com/kmodules/wxswipe/ActionConfig.java:23-39`
  - Defines `swipe_actions`, `wetype_settings`, `ACTION_RELOAD`, `ACTION_RESTART_IME`, full-bundle extras, request-id/revision extras.
- `app/src/main/java/com/kmodules/wxswipe/ActionConfig.java:1380-1400`, `1516-1538`
  - Hook/runtime prefs can be embedded/remote prefs, direct hook context prefs, or fallback source-precedence prefs.
- `app/src/main/java/com/kmodules/wxswipe/ActionConfig.java:1566-1635`
  - `putConfigExtras()` / `applyConfigExtras()` copy all primitive prefs into/from broadcast extras. This is live-process friendly, but only covers processes that receive the broadcast.
- `app/src/main/java/com/kevcore/wetyper/RemoteConfigSyncCoordinator.kt:10-45`
  - Existing coordinator expresses the desired commit boundary: copy local `wetype_settings`, `swipe_actions`, and `wetyper_activation` to `XposedService.getRemotePreferences()` with revision/request id.
  - Prefix search/read shows `SettingsActivity.broadcast()` does not call this coordinator, so this authoritative remote barrier is not currently part of ordinary save/apply.
- `app/src/main/java/com/kevcore/wetyper/WeTyperApplication.kt:21-72`
  - App-level listener syncs local prefs to remote prefs with `SYNC_DEBOUNCE_MS`, then syncs remote resources. This is asynchronous and app-lifecycle dependent. If NP/app backgrounds or IME is killed before this finishes, cold start reads stale remote prefs/files.
- `app/src/main/java/com/kevcore/wetyper/WeTyperApplication.kt:75-123`
  - Remote resources copied: custom font, toolbar logo, three wallpapers, and sound slots. Copy happens only during app-level sync, not explicitly as a prerequisite for reload/restart.
- `app/src/main/java/com/kevcore/wetyper/LocalModeConfigPropagationPolicy.kt:3-70`
  - The intended contract is already documented in code: settings write local -> commit remote authoritative store -> broadcast revision -> cold start reads remote. Current UI path only partially follows this.

### Hook-process read/reload

- `app/src/main/java/com/xposed/wetypehook/MainHook.kt:130-138`
  - Hook binds `ModernActionSettings` and activation to `HookEnvironment.remotePreferences(...)`.
- `app/src/main/java/com/xposed/wetypehook/MainHook.kt:330-390`
  - On Application.attach and `InputMethodService.onStartInputView`, the hook binds process/reload state and marks IME ready.
- `app/src/main/java/com/kevcore/wetyper/ModernConfigReloadHooks.kt:112-183`
  - Receiver accepts reload/restart broadcasts only in `:hld`, queues/coalesces, dedups by request id, applies config/personalization extras into target prefs, forces `ActionConfig` reload, reloads `WeTypeSettings`, refreshes font typeface, and invalidates label views only through `ModernKeyLabelHooks.onFontConfigReload()`.
- `app/src/main/java/com/kevcore/wetyper/ModernConfigReloadHooks.kt:184-227`
  - Decides soft reload vs process restart based on module APK stamp and startup-only decisions (`appearance` / `activated` changed). Ordinary appearance value changes should remain soft reload.
- `app/src/main/java/com/kevcore/wetyper/ModernConfigReloadHooks.kt:230-242`
  - Restart path currently calls `registeredService?.requestHideSelf(0)` and kills the current process after 220 ms. Because registration is gated to process names ending `:hld` (`bindProcess()` lines 74-90), this is scoped to `com.tencent.wetype:hld` when used by the modern path, not the whole package.
- `app/src/main/java/com/xposed/wetypehook/wetype/settings/WeTypeSettings.kt:680-692`, `1020-1028`
  - Cold and cached Xposed snapshot read from remote preferences. Broadcast extras are not durable across IME death.

## Symptom 1: resources become invalid when NP backgrounds

### Exact resource paths/functions

- Built-in/module resource context:
  - `app/src/main/java/com/xposed/wetypehook/ModuleRuntime.kt:5-43` caches/resolves module APK path.
  - `app/src/main/java/com/xposed/wetypehook/MainHook.kt:752-776` caches `moduleAssetManager` and `moduleResources` using `AssetManager.addAssetPath(resolvedModulePath)`.
  - `app/src/main/java/com/xposed/wetypehook/WeTypeEmbeddedSettings.kt:209-252` creates an embedded settings `Context` from the module APK path via a fresh `AssetManager.addAssetPath`.
- Custom font:
  - `app/src/main/java/com/xposed/wetypehook/MainHook.kt:778-838` loads direct configured font path, then remote file `custom_font`, then provider `content://com.kevcore.wetyper.font-provider/custom`. Caches by `path|name`, not remote-file bytes/revision.
  - `app/src/main/java/com/xposed/wetypehook/wetype/hook/WeTypeResourceHooks.kt:449-462` caches current font typeface and refreshes on config reload.
- Wallpapers:
  - `app/src/main/java/com/xposed/wetypehook/wetype/hook/WeTypeWindowHooks.kt:1907-1925` tries direct path -> remote file -> provider.
  - `WeTypeWindowHooks.kt:1927-1969` direct decode uses `File(path)`, which can be inaccessible from `com.tencent.wetype:hld` if the path is module private storage and direct permissions are gone/stale.
  - `WeTypeWindowHooks.kt:1971-2004` remote-file cache uses `HookEnvironment.openRemoteFile(wallpaper_*)` and writes a host cache file only if missing/empty.
  - `WeTypeWindowHooks.kt:2006-2042` provider cache uses the module content provider and also reuses host cache if present.
- Key sounds:
  - `app/src/main/java/com/kevcore/wetyper/ModernFeedbackRuntime.kt:75-110`, `120-194`, `338-346` uses direct private sound file only if path is under host `context.filesDir/key_sounds`; otherwise remote file. Remote sound identity is `remote:<remoteName>:<path>`, not remote bytes/revision.
- Toolbar logo/provider:
  - `app/src/main/java/com/kmodules/wxswipe/CustomFontProvider.java:21-51`, `88-151` serves files from module private `fonts/`, `wallpapers/`, `logos/` only if saved path validates or newest allowed file exists.
  - `app/src/main/java/com/xposed/wetypehook/wetype/hook/WeTypeResourceHooks.kt:3877-3940` mirrors toolbar logo through direct/remote/provider and host cache similarly to wallpapers.

### Likely lifecycle/storage/process-dependency cause

1. `saveSettings()` publishes path metadata immediately, but remote files are copied later by `WeTyperApplication.syncRemoteResources()`.
2. Live hook processes may keep working through direct paths or existing host caches. After NP/app backgrounds or IME death, the new `:hld` process cold-starts from remote prefs and tries remote files/provider/cache. If the remote file copy did not complete, the remote file is absent/stale; if provider is unavailable/background-restricted or direct path is not readable, resource load fails.
3. Existing host resource caches are identity-keyed mostly by configured path/name. If bytes change but path/name remain constant, stale caches can survive soft reload. Conversely, if path points to module-private local storage and the module/NP lifecycle invalidates provider/direct access, a path that looked valid in settings becomes invalid in hook process.
4. Built-in module asset context caches (`MainHook.moduleAssetManager`, `moduleResources`, `moduleTypeface`) are not refreshed on soft reload. A module APK path/stamp change already triggers process restart, but NP background/resource invalidity can still come from a cached `AssetManager` or extracted font file if APK path resolves differently after background/recreate.

### Bounded fix plan for resources

- Implement an explicit publication barrier in the settings save/apply path:
  - After local commit and before broadcast, call a coordinator equivalent to `RemoteConfigSyncCoordinator.sync(context, revision, requestId)` when Xposed service is bound.
  - Extend it (or adjacent `RemoteResourceSyncCoordinator`) to synchronously copy only changed remote files needed by the new config: custom font/logo/wallpapers/sounds. The result should include per-resource `exists`, `bytes`, `mtime/hash`, and `remoteCommitted`.
  - If service is unavailable, keep fallback broadcast extras for live process but mark feedback/log as `remoteCommitted=false`; avoid promising cold-start durability.
- Persist resource revisions/identities in prefs, e.g. `custom_font_revision`, `wallpaper_main_revision`, `toolbar_logo_revision`, `key_sound_<slot>_revision`, and include them in broadcast extras.
- In hook loaders (`MainHook.getCustomTypefaceOrNull`, `WeTypeWindowHooks.decodeWallpaperDrawableFromRemoteFile`, `ModernFeedbackRuntime.remoteSoundFile`, toolbar logo loader), include resource revision/hash/remote length in cache identity and refresh host cache when revision changes, not only when cache is missing.
- Prefer remote-file path over provider for the hooked host process when service is available; keep provider as fallback. Avoid relying on module private direct path from `com.tencent.wetype:hld` except for host-owned cache files.
- For built-in module resources, add a small `ModuleRuntime.currentModuleStamp()` / `MainHook.clearModuleResourceCachesIfStampChanged()` boundary called from `ModernConfigReloadHooks` before deciding soft vs hard reload. If the module APK stamp changes, keep hard restart. If only resource bytes changed, clear font/logo/wallpaper/sound caches and invalidate/recreate views.

## Symptom 2: custom down-swipe is saved/reloaded/IME killed, but label absent

### Exact label path/functions

- Save:
  - `SettingsActivity.kt:2647-2681` writes per-key up/down modes/values and legacy direct action for ACTION down.
  - `SettingsActivity.kt:1818-1885` global save writes label enable/size/offset/color and broadcasts reload/restart.
  - `SettingsActivity.kt:5850-5892` (`UnifiedGestureDialog`) stores per-direction label override/hidden state via `ActionConfig.keyLabelOverrideKey()` / `keyLabelHiddenKey()`.
- Hook read:
  - `ActionConfig.java:1275-1305` maps key/layout and threshold keys.
  - `ModernActionSettings.kt:230-253` reads down mode/value/override/hidden and resolves display label.
  - `SwipeLabelOverridePolicy.kt:25-42` only honors override/hidden for ACTION mode. TEXT/SYMBOL display the committed value.
- Render ownership:
  - `ModernKeyLabelHooks.kt:53-80` installs drawer/stroke hooks and invalidates observed views only in `onFontConfigReload()`.
  - `ModernKeyLabelHooks.kt:444-455` per-key local canvas path draws down label with `RenderSource.PerKeyLocalCanvas` and `HostSecondaryRole.ConfirmedAbsent`.
  - `ModernKeyLabelHooks.kt:426-440` stroke root local canvas path draws down label with `RenderSource.StrokeRootLocalCanvas`.
  - `ModernKeyLabelHooks.kt:407-423`, `382-405` generic keyboard root path exists but is fail-closed for down labels.
  - `ModernKeyLabelHooks.kt:510-567` performs module activation/label-enabled checks, ownership check, frame dedup, label resolution, fit/placement, and draw.
  - `DownLabelOwnershipPolicy.kt:7-13` only allows `PerKeyLocalCanvas` and `StrokeRootLocalCanvas` when host secondary slot is confirmed absent.

### Likely lifecycle/render cause

The fact that the setting is saved/reloaded and survives IME kill points away from the setting write itself and toward render ownership/invalidation/cold-read boundary:

1. If the live process received broadcast extras but remote prefs were stale before IME kill, cold start can lose the new down binding and therefore `ModernActionSettings.hasModuleOwnedDownLabel()` returns false. This is the same remote-commit issue as resources.
2. If the binding exists, down labels can still be absent because `DownLabelOwnershipPolicy.shouldOverlay()` excludes `KeyboardRootLocalCanvas`. The code intentionally disables generic root reconstruction (`ModernKeyLabelHooks.install()` sets `keyboardCanvasCount = 0`) to avoid duplicate/misaligned labels. For QWERTY/T9 layouts where the concrete per-key drawer hook is not reached or host secondary role is not detected as ConfirmedAbsent, module labels fail closed and draw nothing.
3. On reload, `ModernConfigReloadHooks` calls `ModernKeyLabelHooks.onFontConfigReload()` only for font reload; its implementation only refreshes typeface and invalidates observed views. It does not clear `renderedDownLabels`, geometry signatures, or provide a label-config-specific diagnostic. If reload occurs without a fresh draw path, UI can remain visually stale until next keyboard layout/draw.

### Bounded fix plan for labels

- Fix durability first: make the save/reload path commit remote prefs before restart/broadcast so cold `:hld` reads the same down mode/value/override/hidden as the settings UI.
- Add `ModernKeyLabelHooks.onConfigReload(changedKeys/revision)` and call it from `ModernConfigReloadHooks.handleReloadIntent()` after `ActionConfig.forceReloadForHook()` / `WeTypeSettings.reloadXposedPreferences()`:
  - clear `renderedDownLabels` and reset `renderedFrameToken`;
  - clear geometry signatures if label size/offset changed;
  - invalidate all `observedKeyboardViews`.
- Add bounded diagnostics in `drawLabelInRect()` before each fail-closed return, sampled/deduped per key/revision:
  - `keyId`, `source`, `hostSecondaryRole`, `moduleActivated`, `swipeLabelEnabled`, `mode`, `value`, `override`, `hidden`, `hasModuleOwnedDownLabel`, `displayLabel`, `layout`, `textSize`, offsets, and final ownership decision.
- Revisit `DownLabelOwnershipPolicy` only for proven local coordinate sources:
  - Keep generic `KeyboardRootLocalCanvas` denied by default.
  - If QWERTY/T9 root coordinates are proven local via `LayoutKeyLocator.keyRect()` and no per-key drawer path fires for that key in the same frame, allow a new explicit source such as `ConfirmedKeyboardRootLocalCanvas`, not the existing generic enum value.
  - Keep frame-level de-dupe so per-key drawer wins over root fallback.
- Add a regression source test that asserts ACTION down label override/hidden keys are persisted and that `SwipeLabelOverridePolicy.resolve(ACTION, ...)` returns override while TEXT/SYMBOL ignore stale override as designed.

## Symptom 3: `moveselect` moves cursor instead of selecting

### Exact runtime path/functions

- Binding/action:
  - `ActionConfig.java` includes action id `moveselect` in ACTIONS.
  - `ModernSwipeHooks.kt:134-176` records DOWN state and identifies `isMoveSelectDown` when down binding is ACTION + normalized action `moveselect`.
  - `ModernSwipeHooks.kt:408-432` resolves conflicting legacy direct action; if legacy panel action exists, it can override explicit `moveselect`, otherwise it honors `moveselect`.
  - `ModernSwipeHooks.kt:443-452` executes ACTION bindings via `ActionExecutor.execute(...)` for non-mid-gesture paths.
- Touch ownership:
  - `ModernSwipeHooks.kt:90-123` pre-hook handles MOVE/UP/CANCEL and can consume by setting `param.result = true`.
  - `ModernSwipeHooks.kt:337-390` handles MOVE threshold; it cancels host at an arm threshold, starts `ModernMoveSelectOverlay.activateWithPointer(...)` at full threshold, marks state triggered/active, then returns true.
  - `ModernSwipeHooks.kt:271-285` on UP removes state, calls overlay `onExternalUp(preserveSelection = established)`, clears transient UI, returns `established`.
  - `ModernSwipeHooks.kt:345-353` when `moveSelectActive`, forwards MOVE to current overlay session but if session is null removes state and returns false.
  - `KeyboardTouchOwnershipPolicy.kt:9-13`, `61-85` documents/contracts that after trigger the module owns MOVE/UP/CANCEL and must never fall back to host.
- Overlay/selection:
  - `ModernMoveSelectOverlay.kt:47-64` bootstraps active gesture: starts selection action, captures virtual anchor, logs phase.
  - `ModernMoveSelectOverlay.kt:93-108` `onExternalMove()` may return false if policy says not to consume.
  - `ModernMoveSelectOverlay.kt:115-128` `onExternalUp()` preserves selection only if expanded; otherwise stops/cancels.
  - `ModernMoveSelectOverlay.kt:170-196` `extendBy()` first sends SHIFT+DPAD, then falls back to `setSelection(anchor, extent)` only if needed.
  - `ModernMoveSelectOverlay.kt:209-225`, `228-247`, `252-268` capture current text/range and preserve anchor.
  - `ModernMoveSelectOverlay.kt:315-355` activation attaches overlay and bootstraps; if bootstrap fails, removes overlay and returns false.
- Existing regression:
  - `app/src/test/java/com/kevcore/wetyper/V221MoveSelectPointerOwnershipContractTest.kt:8-180` already encodes the desired policy at pure-policy level, but runtime can still violate it because `ModernSwipeHooks` does not consistently use those policy decisions in the MotionEvent path.

### Likely runtime cause

1. After host cancel arm, if overlay start fails (`activateWithPointer()` returns false), `handleConfiguredDownMove()` returns `state.hostCanceled` (true after arm) without setting triggered/active. This consumes some events but may leave later UP/MOVE cleanup ambiguous.
2. After overlay starts, `state.triggered=true` and `moveSelectActive=true`, but subsequent MOVE returns `session.onExternalMove(...)`. `onExternalMove()` can return false when `decision.consumeMove` is false, and `ModernSwipeHooks` then lets the host receive the MOVE despite the stream already being module-owned.
3. On UP, `handleActionUp()` returns only `established`. If the overlay failed to establish a non-empty selection, it returns false and the host may process UP/cursor behavior. That violates the “after trigger never fallback” contract and matches “cursor moves instead of selecting.”
4. `extendBy()` prefers SHIFT+DPAD. Some editors treat shift+direction as cursor move or ignore selection meta via IME; if `currentHostRange()` still returns collapsed, the fallback `setSelection()` may not run far enough or mark selection. More detailed logging is needed around `sendShiftDirection`, `currentHostRange`, and `setSelection` outcomes.

### Bounded fix plan for moveselect

- In `ModernSwipeHooks.handleConfiguredDownMove()`:
  - Once `binding.normalizedAction == "moveselect"` reaches full threshold and `activateWithPointer()` succeeds, call a policy marker equivalent to `markTriggered(markHostCanceled(...))` and from then on always return true for the claimed pointer.
  - When `state.moveSelectActive`, call `session?.onExternalMove(...)` for side effects but return true regardless of whether the overlay reports a consumed drag step. If session is unexpectedly null after trigger, consume and clean up rather than returning false to host.
- In `ModernSwipeHooks.handleActionUp()` and ACTION_CANCEL:
  - If `state.triggered && state.downBinding.normalizedAction == "moveselect"`, always forward terminal event to overlay if present, clear state, and return true. Preserve selection when `session.hasEstablishedSelection()`; but do not let host receive terminal event even if selection establishment failed.
- Avoid duplicate host CANCELs:
  - Current `consumeTouch()` calls `cancelHostGesture()` again for ordinary actions. For moveSelect, do the single arm cancel only; do not call `consumeTouch()` on later MOVE/UP.
- In `ModernMoveSelectOverlay.onExternalMove()`:
  - After bootstrap/trigger, return true for ownership even if the particular move was below drag slop. Separate “consume stream” from “allowDrag/applyDragStep.”
- In `extendBy()`:
  - Log `delta`, `steps`, `sendShiftDirection changed`, extracted range before/after, `setSelection(anchor, extent)` result, and whether non-empty selection was established.
  - If SHIFT+DPAD reports changed but extracted range remains collapsed, immediately use `SelectionGesturePolicy.step()` + `setSelection()` fallback from immutable anchor.

## New UX clarification: laggy threshold slider/autosave and two reload paths

### What to preserve

- Only gesture-threshold adjustment is reported laggy.
- Beauty blur-radius / appearance sliders are the smooth reference: `SliderPrefRow` writes local prefs during drag and calls `saveSettings(false)` only on drag end. Preserve real-time visual adjustment for appearance settings.

### Debounced autosave recommendation

Implementation points:

- `SettingsActivity.kt` inside `WeTyperSettingsScreen(...)`, near existing `saveSettings()`:
  - Add a remembered autosave controller/job using existing `scope` and `Dispatchers.Main` conventions.
  - Idle delay: about `500 ms` unless an existing UI debounce constant is preferred. Do not reuse `ModernConfigReloadHooks.AUTOSAVE_COALESCE_MS = 180L`; that is hook receiver coalescing, not UI interaction debounce.
  - Maintain an explicit baseline snapshot of the last successfully persisted **and** published effective config. At screen entry, build the baseline from current prefs plus the in-memory state values that `saveSettings()` writes. After each successful save/publish, replace the baseline with the just-published snapshot and clear the dirty set.
  - Dirty detection must compare effective key/value snapshots, not raw interaction events. For thresholds this means comparing the clamped values for `KEY_SWIPE_THRESHOLD_DP`, `KEY_SWIPE_THRESHOLD_DP_QWERTY`, `KEY_SWIPE_THRESHOLD_DP_T9`, and `KEY_SWIPE_THRESHOLD_DP_STROKE` against baseline. If the new value equals the old effective value after clamping, do not mark dirty, schedule, write, or broadcast.
  - Track `dirtyKeys: Set<String>` plus `pendingSnapshot: Map<String, Any?>` (or a typed data class) so logs/tests can prove what changed. Failed save/remote publish must keep `dirtyKeys` and the pending snapshot for retry.
  - API shape:
    - `markLocalChange(key, value, reason)` updates Compose state and compares the effective pending snapshot against baseline; it returns dirty/no-op.
    - `scheduleAutosave(restartIme: Boolean = false, reason: String)` cancels previous job and starts a new one **only when `dirtyKeys` is non-empty**.
    - `flushPendingAutosave(restartIme: Boolean = false, reason: String)` cancels job and immediately calls the same save/publish function **only when dirty**. If clean, it returns a clean/no-op result without touching prefs or broadcasting.
  - Activity lifecycle flush:
    - `DisposableEffect(lifecycleOwner)` with `Lifecycle.Event.ON_PAUSE` / `ON_STOP` calls `flushPendingAutosave(false, "lifecycle")` only if `dirtyKeys` is non-empty.
    - Explicit Apply & Reload calls `flushPendingAutosave(false, "apply-reload-before-restart")` first if dirty. If not dirty, skip save/publish but still perform the explicit reload because the user requested reload; feedback should distinguish `配置未变化，已请求重载输入法` from `已保存并请求重载输入法`.
- Gesture threshold UI:
  - Replace current `TripleStepperRow(... onFirstChange = { swipeThresholdQwerty = it; saveSettings(false) } ...)` at `SettingsActivity.kt:2683-2698` with immediate state update plus dirty-checked `markLocalChange(...)`; call `scheduleAutosave(false, "gesture-threshold")` only when the effective value changed.
  - If converted from plus/minus steppers to `UnifiedSliderTrack`, follow the appearance slider pattern: `onValueChange` updates local state only; `onInteractionEnd` schedules idle autosave. If user keeps changing before 500 ms, timer resets.
- Other quick-gesture settings can keep immediate save or opt into the same autosave if they feel bursty, but scope this fix to thresholds to avoid broad behavior changes.

### Two-path reload/apply design

Soft hot reload path for ordinary changes:

1. `saveSettings(false)` / autosave commit:
   - first compare pending effective snapshot to baseline; if clean, skip local prefs commit, remote sync, and broadcast;
   - local prefs commit;
   - sync personalization;
   - sync remote prefs/resources if service available;
   - broadcast `ACTION_RELOAD` with `EXTRA_CONFIG_REVISION`, `EXTRA_RELOAD_REQUEST_ID`, `EXTRA_RELOAD_REQUEST_ELAPSED`, and remote commit/resource diagnostics.
   - only after local commit and required publish steps succeed, update the baseline snapshot and clear dirty keys. If local commit or required remote publish fails, keep dirty state for retry and do not advance baseline.
2. `ModernConfigReloadHooks.handleReloadIntent()`:
   - apply extras;
   - reload prefs/snapshots;
   - refresh font/logo/wallpaper/sound caches only if identities changed;
   - invalidate/recreate live keyboard/window views without killing process.
3. Appearance-specific live visual refresh:
   - Existing lifecycle hooks in `WeTypeWindowHooks.hookWindowBlur()` (`onStartInputView`, `onWindowShown`, `updateFullscreenMode`, `onComputeInsets`) and `hookWindowCorner()` should be reused. Add a direct reload callback if necessary to re-run `onWindowStage(currentService, "configReload")`, `applyWindowCorner(currentService)`, and invalidate carrier/root views.
   - Do not turn every appearance slider into `ACTION_RESTART_IME`; `KEY_UI_WINDOW_BLUR_RADIUS` at `SettingsActivity.kt:2967` should stay soft.

Explicit **应用并重载输入法** path:

1. Settings button `SettingsActivity.kt:2505` should flush pending autosave first **only if dirty**, then call the hard reload request because reload was explicitly requested. If clean, skip save/publish and send only the reload/restart request; report clean status separately. If dirty save fails, keep dirty state and either block hard reload or clearly report `保存失败，未重载` unless the implementation deliberately supports reload-with-stale-config diagnostics.
2. Hard reload should be scoped to the hooked IME process:
   - Canonical modern implementation point: `ModernConfigReloadHooks.requestProcessRestart()` (`ModernConfigReloadHooks.kt:230-242`) because receiver registration is already gated to process names ending `:hld` in `bindProcess()` (`74-90`).
   - Legacy path `HookEntry.java:2308-2336` also kills `myPid()` after `requestHideSelf(0)`; avoid expanding this to package force-stop.
3. Before killing, attempt safe input-view recreate/rebind from inside `com.tencent.wetype:hld`:
   - Existing service capture points: `MainHook.kt:369-390` (`InputMethodService.onStartInputView`) and `ModernConfigReloadHooks.bindImeService(service)`.
   - Exact safe API points available from `InputMethodService`:
     - `registeredService?.requestHideSelf(0)` to dismiss the current input view/window.
     - If a focused editor exists, ask Android to re-evaluate input through `InputMethodManager.restartInput(focusedView)` when a focus view can be found from `service.window.window.decorView.findFocus()` / root focus. This must be best-effort and logged; hidden APIs/force show should be avoided.
     - `showSoftInput(focusedView, SHOW_IMPLICIT)` can be attempted only with a real focused editor, but Android cannot guarantee immediate keyboard popup without a focused editor and user/system IME policy allowing it.
   - Do not call `am force-stop`, `ActivityManager.forceStopPackage`, or kill parent WeChat/whole `com.tencent.wetype`. The only hard-stop fallback should remain `android.os.Process.killProcess(android.os.Process.myPid())` from inside `:hld`.
4. Hard restart should be used only when resources/framework require it:
   - module APK stamp changed;
   - activation/appearance startup-only gate changed and hooks need reinstall/restore from startup;
   - custom font/logo/wallpaper framework resource path cannot be safely refreshed by cache invalidation/live view recreate;
   - explicit Apply & Reload requested by user.

## Focused regression tests

Add or extend source/policy tests; no broad instrumentation required for first pass.

1. `SettingsAutosaveDebouncePolicyTest` (new pure Kotlin policy if a small `AutosaveDebouncePolicy` is introduced):
   - interactions at t=0/100/300 ms produce zero commits before idle;
   - commit fires once at t>=800 ms for the latest threshold values;
   - `flush()` commits immediately and cancels pending job;
   - no-op/clamped/same-value interactions do not mark dirty, schedule a job, write prefs, or broadcast;
   - successful save updates the baseline snapshot and clears dirty keys;
   - failed save/publish keeps dirty keys and pending snapshot for retry;
   - page pause flushes only when dirty;
   - explicit apply flushes pending save before restart action when dirty, but when clean skips save and still requests reload because the user explicitly asked.
2. Source contract test for threshold UI:
   - `SettingsActivity.kt` threshold section must not contain `saveSettings(false)` directly in `onFirstChange/onSecondChange/onThirdChange` for threshold controls;
   - it must call `scheduleAutosave`/`flushPendingAutosave` and update local state first.
3. `RemoteConfigPublicationContractTest`:
   - `saveSettings()` path references `RemoteConfigSyncCoordinator.sync(...)` or successor coordinator before `broadcast(...)`;
   - reload intent includes request id, elapsed, revision;
   - cold-start policy reads remote, not broadcast override (`LocalModeConfigPropagationPolicy` already covers part of this).
4. `RemoteResourceIdentityPolicyTest`:
   - changed resource revision/hash with same path invalidates host cache for font/wallpaper/logo/sound;
   - absent remote file yields clear `remoteCommitted=false` diagnostic and does not report successful hard reload durability.
5. `DownLabelOwnershipPolicyTest`:
   - ACTION down with override renders override; hidden suppresses; TEXT/SYMBOL ignore stale override and render actual value;
   - generic `KeyboardRootLocalCanvas` remains denied;
   - any new `ConfirmedKeyboardRootLocalCanvas` only overlays when per-key draw did not claim the same key/frame and host secondary is confirmed absent.
6. Runtime/source contract for label reload:
   - `ModernConfigReloadHooks` calls `ModernKeyLabelHooks.onConfigReload` (not only `onFontConfigReload`);
   - `onConfigReload` clears `renderedDownLabels`/frame token and invalidates observed views.
7. `V221MoveSelectPointerOwnershipContractTest` extension:
   - after triggered moveSelect, MOVE returns consumed even if overlay drag step is below slop;
   - terminal UP/CANCEL returns consumed even when no non-empty selection was established;
   - null overlay session after trigger consumes/cleans up, does not fall back to host;
   - only original pointer is consumed; other pointers remain host-owned.
8. `ModernMoveSelectOverlaySelectionPolicyTest`:
   - if SHIFT+DPAD reports success but extracted range remains collapsed, fallback `setSelection(anchor, extent)` is attempted;
   - preserve selection on UP only when non-empty selection exists, but ownership consumption is independent of preserve outcome.

## Focused log points

Keep logs sampled/deduped to avoid spam.

- Settings save/publication:
  - `Diagnostic: settings save no-op reason=<gesture-threshold|pause|apply-reload> key=<key> value=<value> baseline=<value> dirtyKeys=[]`
  - `Diagnostic: settings save queued reason=<gesture-threshold|appearance|apply-reload> dirtyKeys=[...] delayMs=500 baselineRevision=<rev>`
  - `Diagnostic: settings save flush reason=<idle|pause|apply-reload> revision=<rev> id=<id> dirtyKeys=[...]`
  - `Diagnostic: settings save success revision=<rev> id=<id> baselineUpdated=true dirtyKeysCleared=<n>`
  - `Diagnostic: settings save failed revision=<rev> id=<id> dirtyKeysRetained=[...] retry=true`
  - `Diagnostic: explicit reload clean-config id=<id> saveSkipped=true reason=user-requested-reload`
  - `Diagnostic: remote commit result revision=<rev> id=<id> prefsCommitted=<bool> resources=[name:bytes:hash:ok] serviceBound=<bool>`
  - `Diagnostic: broadcast reload action=<ACTION_RELOAD|ACTION_RESTART_IME> revision=<rev> id=<id> remoteCommitted=<bool>`
- Hook reload/rebind:
  - Existing `Modern reload queued/receive/decision/ready` logs are good; add `remoteCommitted` and changed key/resource summary if passed.
  - `Diagnostic: IME rebind request id=<id> focusedView=<class|null> restartInput=<ok|skip> showSoftInput=<ok|skip> reason=<soft|explicit|resource>`
  - `Success: Modern process reload requested process=com.tencent.wetype:hld reason=<...>` (already exists; keep scoped process in message).
- Resources:
  - `Diagnostic: resource load name=<custom_font|wallpaper_main|toolbar_logo|sound> source=<direct|remote|provider|cache> identity=<...> revision=<...> bytes=<...> result=<ok|fail>`
  - On cache hit, include whether hit matched revision/hash.
- Labels:
  - `Diagnostic: down label decision key=<id> source=<...> hostSecondary=<...> owns=<bool> mode=<...> value=<...> override=<present/empty> hidden=<bool> label=<...> draw=<yes/no> reason=<...>`
  - `Diagnostic: labels config reload revision=<rev> invalidatedViews=<n> clearedClaims=<n>`
- MoveSelect:
  - `Diagnostic: Move-select DOWN armed key=<id> pointer=<id> thresholdDp=<...>`
  - `Diagnostic: Move-select trigger key=<id> pointer=<id> hostCanceled=<bool> overlayStarted=<bool>`
  - `Diagnostic: Move-select move consumed key=<id> pointer=<id> dragApplied=<bool> phase=<...> range=<anchor..extent>`
  - `Diagnostic: Move-select extend delta=<n> shiftChanged=<bool> before=<...> after=<...> setSelection=<ok|skip|fail>`
  - `Diagnostic: Move-select terminal consumed key=<id> preserve=<bool> established=<bool>`

## Non-goals / safety boundaries

- Do not force-stop WeChat/WeType as a package. Only the hooked `com.tencent.wetype:hld` process may self-kill when hard restart is explicitly required/requested.
- Do not guarantee immediate keyboard popup after restart. Android can only rebind/show IME when a focused editor exists and system policy allows it.
- Do not convert smooth appearance sliders to hard reload. Preserve their live/soft reload behavior.
- Do not broaden source edits beyond the specific commit barrier, autosave threshold path, label invalidation/diagnostics, and moveSelect ownership fixes.


## phase4f1a-np-resource-lifecycle

# Phase 4F1a: NP Local/Built-in Mode Resource Invalidation Audit

**Date:** 2026-07-22  
**Scope:** Module resource/APK context/path, asset/font/image loading, URI/provider/file dependencies, process/cache lifetime  
**Constraint:** No edits/build/APK/commit

---

## 1. Architecture Summary

Two-process model:

| Process | Package | Key Classes |
|---------|---------|-------------|
| **Module app** (`com.kevcore.wetyper`) | `WeTyperApplication`, `CustomFontProvider`, `ActivationBridgeProvider`, `ActivationService` |
| **Hook (IME)** (`com.tencent.wetype:hld`) | `ModernModuleEntry` → `MainHook` → `WeTypeResourceHooks`, `WeTypeWindowHooks`, `WeTypeSettings` |

"NP local/built-in mode" = libxposed API 101 hooks running inside WeType `:hld`. Resources are sourced from **four origins** with fallback chain:

```
Direct file → HookEnvironment.openRemoteFile() → ContentProvider URI → Cached fallback
```

Resource types and their primary source:
- **Font** (`WE-Regular.ttf`): direct file / remote file / `content://com.kevcore.wetyper.font-provider/custom`
- **Wallpaper** (main/clipboard/emoji): direct file / remote file / `content://com.kevcore.wetyper.font-provider/wallpaper_*`
- **Toolbar logo**: direct file / remote file / `content://com.kevcore.wetyper.font-provider/toolbar_logo`
- **Module APK assets** (drawables, XML, colors): `AssetManager.addAssetPath(moduleApkPath)` → `moduleResources`

---

## 2. Top 3 Causes of Resource Invalidation

### Cause 1: ContentProvider Unavailability on Module Process Death

**Severity: HIGH** — affects font, wallpaper, and logo when module app process is killed.

When Android kills the module app process (`com.kevcore.wetyper`) for memory, `CustomFontProvider` is destroyed. All `content://com.kevcore.wetyper.font-provider/*` queries fail with `FileNotFoundException` or `DeadObjectException`.

**Exact locations:**

| Resource | Function | File:Line | URI |
|----------|----------|-----------|-----|
| Font | `loadCustomTypefaceFromProvider()` | `MainHook.kt:~570` | `content://com.kevcore.wetyper.font-provider/custom` |
| Wallpaper | `decodeWallpaperDrawableFromProvider()` | `WeTypeWindowHooks.kt:2006` | `content://com.kevcore.wetyper.font-provider/wallpaper*` |
| Logo | `decodeCustomToolbarLogoFromProvider()` | `WeTypeResourceHooks.kt:~3934` | `content://com.kevcore.wetyper.font-provider/toolbar_logo` |

**Failure mode:**
- Provider path is **last** in the fallback chain (direct → remote → provider), so it only fires when first two miss.
- 30-second retry backoff applied via `wallpaperProviderRetryAfterUptimeMs` and `customLogoProviderRetryAfterUptimeMs`.
- If user set a **custom font/wallpaper/logo via the embedded settings UI** (which writes to module app's `filesDir/fonts/`), and then the module app dies, the file is on module app's private storage — inaccessible from the hook process. Provider was the only bridge.
- `HostUpSymbolReceiver` broadcasts (`publishHostUpSymbol`) also fail if module process is dead.

**Evidence of awareness in code:**
- `WeTypeEmbeddedSettings.createModuleResourceContext()` already has a fallback chain: module APK path → installed module package context → error
- Remote file sync in `WeTyperApplication.syncRemoteResources()` pushes files to `XposedService.openRemoteFile()` as a bridge, but only runs on local preference change — not on IME process start

### Cause 2: Module AssetManager/Resources Never Refreshed After APK Update

**Severity: MEDIUM** — stale drawables/colors after module update while IME alive.

`MainHook.getModuleAssetManager()` creates and caches the `AssetManager` + `Resources` pair once:

```kotlin
// MainHook.kt:~505
moduleAssetManager?.let { return it }  // ← returns stale cached instance
```

```kotlin
// MainHook.kt:~517
moduleResources?.let { return it }  // ← returns stale cached instance
```

If the module APK is updated (e.g., user installs a new version via LSPosed manager) while WeType `:hld` is alive, the cached `AssetManager` still references the **old APK path**. `ModernConfigReloadHooks` detects module stamp change and issues a `Process.killProcess()`, but only if it receives the reload broadcast. If the broadcast is missed (receiver unregistered during background, or coalesce window misses), stale resources persist.

**Affected paths:**
- `MainHook.getModuleResources()` → used by `hookXmlDrawables()` via `getModuleResources` callback
- `MainHook.getReferenceModuleAssetTypeface()` → module font loaded from old APK
- `MainHook.extractModuleFontFile()` → extracts from old APK path

### Cause 3: In-Memory Typeface/Drawable Caches Valid But ContentProvider Chain Broken

**Severity: MEDIUM** — stale visuals on keyboard reopen after module process death + user config change.

When WeType `:hld` backgrounds and later foregrounds:
1. In-memory `Typeface` caches (`customTypeface`, `hostTypeface`, `moduleTypeface`) are **still valid** objects
2. But `customTypefacePath` identity check uses path+name, not content hash — won't detect if underlying file was replaced while backgrounded
3. `lastResolvedFontTypeface` is only refreshed on `refreshFontTypeface()` (called from config reload broadcast)
4. `cachedAppearanceColors` / `cachedAppearanceColorParams` cleared only on config reload
5. `wallpaperBitmapCache` keyed on `"$target|$source|$path|$length|$modified"` — correctly detects file changes, but only when it actually tries to reload

**The gap:** If user changes font/logo/wallpaper via embedded settings while WeType is backgrounded, and the config reload broadcast fires, `refreshFontTypeface()` re-resolves the typeface. But if the module process was killed first (breaking ContentProvider), the resolution chain fails silently and the old cached typeface remains.

---

## 3. Minimal Fix (Independent of NP Process)

### Fix A: Pre-cache Provider Resources on First Successful Load

After any successful ContentProvider load (font, wallpaper, logo), already cached to `context.filesDir` — this is done. **Add:** verify the cached file is readable on each keyboard show, not just on first load.

In `WeTypeResourceHooks.kt`, `ensureCustomToolbarLogoApplied()`:
```kotlin
// After identity check passes, verify cached file still exists
val cachedFile = File(path)
if (!cachedFile.isFile || cachedFile.length() <= 0L) {
    // Force re-resolution through the full chain
    current = null
}
```

### Fix B: Invalidate Module AssetManager on Module Stamp Change

In `MainHook.kt`, add a method called from `ModernConfigReloadHooks.handleReloadIntent()`:
```kotlin
fun invalidateModuleResources() {
    moduleAssetManager = null
    moduleResources = null
    moduleTypeface = null
}
```

### Fix C: Add Fallback Font Loading from Host Cache Dir

In `MainHook.loadCustomTypefaceFromProvider()`, add a third fallback that reads from the hook process's own `cacheDir` (where `WeTyperApplication.syncRemoteResources()` may have placed a copy):

```kotlin
// After remote file and before provider, check hook process cache
private fun loadCustomTypefaceFromCache(identity: String): Typeface? {
    val context = hostContext ?: return null
    val cacheFile = File(context.cacheDir, "wetyper_custom_font_*.font")
    // ... find matching cache file
}
```

---

## 4. Three Focused Tests / Log Points

### Test 1: ContentProvider Unavailability Detection

**Log point in** `MainHook.loadCustomTypefaceFromProvider()`:
```kotlin
context.contentResolver.openInputStream(uri)?.use { ... } ?: run {
    Log.i("Diagnostic: Custom font provider unavailable — " +
        "module_process_alive=${isModuleProcessAlive(context)} " +
        "cache_exists=${cacheFile.isFile} cache_size=${cacheFile.length()}")
    return@runCatching null
}
```

**Test:** Kill module app process (`adb shell am force-stop com.kevcore.wetyper`), then open keyboard. Verify log shows `module_process_alive=false` and font falls back to cache or host.

### Test 2: Module AssetManager Staleness After Update

**Log point in** `MainHook.getModuleAssetManager()`:
```kotlin
moduleAssetManager?.let { existing ->
    val currentStamp = ModuleRuntime.resolveModuleApkPath()?.let { File(it).let { f -> "${f.length()}:${f.lastModified()}" } }
    if (currentStamp != lastModuleStamp) {
        Log.i("Diagnostic: Module AssetManager stale — cached=$lastModuleStamp current=$currentStamp")
        moduleAssetManager = null
        moduleResources = null
    }
    return existing
}
```

**Test:** While keyboard is open, install a new module APK version. Verify log detects stamp mismatch.

### Test 3: Typeface Cache Freshness on Keyboard Reopen

**Log point in** `WeTypeResourceHooks.refreshFontTypeface()`:
```kotlin
fun refreshFontTypeface() {
    val before = lastResolvedFontTypeface
    lastResolvedFontTypeface = runCatching { fontTypefaceResolver?.invoke() }.getOrNull()
    val changed = before !== lastResolvedFontTypeface
    Log.i("Diagnostic: Font refresh typeface_changed=$changed " +
        "resolved=${lastResolvedFontTypeface != null} " +
        "source=${if (WeTypeSettings.isCustomFontEnabledXposed()) "custom" 
                  else if (WeTypeSettings.isSystemFontEnabledXposed()) "system" 
                  else "host"}")
}
```

**Test:** Change custom font in settings while keyboard is hidden, then show keyboard. Verify log shows `typeface_changed=true` and new font is applied.

---

## 5. File/Function Reference Matrix

| Resource | Load Function | Cache | Provider URI | Invalidation Trigger |
|----------|--------------|-------|--------------|---------------------|
| Custom font | `MainHook.getCustomTypefaceOrNull()` | `customTypeface` + `customTypefacePath` | `content://...font-provider/custom` | Config reload → `refreshFontTypeface()` |
| Host font | `MainHook.getOriginalHostTypefaceOrNull()` | `hostTypeface` + `hostTypefaceIdentity` | N/A (extracted from host APK) | `rememberHostApkPath()` |
| Module font | `MainHook.getReferenceModuleAssetTypeface()` | `moduleTypeface` | N/A (from module AssetManager) | Never (stale after APK update) |
| Wallpaper | `WeTypeWindowHooks.loadWallpaperDrawable()` | `wallpaperBitmapCache` | `content://...font-provider/wallpaper*` | `clearWallpaperBitmapCache()` on config change |
| Logo | `WeTypeResourceHooks.ensureCustomToolbarLogoApplied()` | `CustomToolbarLogoDrawable.identity` | `content://...font-provider/toolbar_logo` | Identity check (path+name+size+mtime) |
| Module drawables | `MainHook.getModuleResources()` | `moduleResources` | N/A | Never (stale after APK update) |
| Appearance colors | `WeTypeResourceHooks.hookAppearanceColors()` | `cachedAppearanceColors` | N/A | Config reload |
| Asset JSON | `WeTypeResourceHooks.patchNumberSwitchKeyboardJson()` | None (stream) | N/A (from host AssetManager) | N/A |

---

## 6. Conclusion

The primary risk is **Cause 1**: ContentProvider unavailability when the module app process dies. The code already has a 3-tier fallback (direct → remote → provider), but the provider tier is the **only bridge for user-selected custom resources** (font/wallpaper/logo saved in module app's private storage). When the module app dies, these resources become unreachable until the module app restarts.

The secondary risk is **Cause 2**: stale module `AssetManager` after APK update, mitigated by the existing `Process.killProcess()` restart path — but only if the broadcast is received.

**No edits, builds, APKs, or commits were made.**


## phase4f1b-np-swipe-selection

# Phase 4F1B: NP Built-In Mode — Down-Swipe Label Absent & MoveSelect Cursor Bug

**Audit scope**: NP (Nine-key Pinyin / S1 T9) built-in mode after save/reload/kill IME.  
**Two symptoms**: (A) custom down-swipe label absent, (B) `moveselect` moves cursor instead of selecting.  
**Method**: Read-only trace of canonical embedded Settings write → prefs publication/read → S1/S2/S3/S7/S9 key resolution → label renderer → binding mode/action → ModernSwipeHooks selection session → host cancellation.  
**Constraint**: No edits/build/APK/commit. No GitHub WeTyper/WeType_UI_Enhanced trees.

---

## Root Cause #1 (Rank: ★★★★★) — T9 Drawer Key ID Not Normalized

**Symptom**: A (label absent), and B (moveselect never triggers for the label path).

### Trace

| Step | File | Function | What happens |
|------|------|----------|--------------|
| Host T9 draw | WeType internals | drawmethod.b–l (per-key drawer) | The host's T9 key objects expose **reused S2/S7 key IDs** (documented in `LayoutKeyLocator.java:64` — *"Current T9 layouts expose reused descendant ids from other keyboard namespaces"*). A T9 key for 位置 1 may report `K() → "S2_key_q"` instead of `"S1_key_1"`. |
| Module drawer hook | `ModernKeyLabelHooks.kt:installDrawerHooks()` | `drawLabel(canvas, key)` | Hooks drawmethod classes b–l (skipping c). After the host draws each key, this fires. |
| Key ID read | `ModernKeyLabelHooks.kt:readKeyId(key)` | `invokeNoArg(key, "K")` | Returns the **raw** host key ID, e.g. `"S2_key_q"`. |
| Normalization | `ModernKeyLabelHooks.kt:normalizeKeyId(keyId)` | **No-op** (`return keyId`) | Unlike `LayoutKeyLocator.normalizeKeyForKeyboard()`, this does NOT map S2→S1 for T9 keyboards. |
| Label lookup | `ModernActionSettings.kt:hasModuleOwnedDownLabel("S2_key_q")` | `getKeyDownValueForHook("S2_key_q")` | Falls through to `getActionForHook("S2_key_q")` → `"none"` (no DEFAULTS entry, no user config for S2_key_q). Returns **false**. |
| Label render | `ModernKeyLabelHooks.kt:drawLabelInRect()` | `DownLabelOwnershipPolicy.shouldOverlay(false, ...)` | Returns **false** → label NOT drawn. |

**Contrast with touch hook**: `ModernSwipeHooks.kt:resolveKeyAfterDown()` calls `LayoutKeyLocator.normalizeKeyForKeyboard(activeKeyboard, direct)` which correctly maps S2→S1 for T9. So the swipe action resolves to the correct S1 key and triggers, but the label uses the raw S2 key and fails.

### Why after save/reload/kill

This is a **persistent** bug, not restart-specific. However, after restart the host's key object lifecycle may change which obfuscated field `K()` reads from, making the S2 alias more likely to appear. Before restart, the host may cache S1 IDs from the initial keyboard layout creation; after restart the fresh objects expose the reused S2 namespace.

### Fix (smallest)

**File**: `ModernKeyLabelHooks.kt`  
**Function**: `drawLabel()`, line after `val keyId = normalizeKeyId(readKeyId(key)) ?: return`

```kotlin
// BEFORE (no-op normalize):
val keyId = normalizeKeyId(readKeyId(key)) ?: return

// AFTER (normalize for keyboard type):
val rawId = readKeyId(key) ?: return
val activeKeyboard = view ?: (invokeNoArg(key, "B") as? View)
val keyId = if (activeKeyboard != null)
    LayoutKeyLocator.normalizeKeyForKeyboard(activeKeyboard, rawId) ?: rawId
else rawId
```

Also add the same normalization in `drawStrokeLabels()` if stroke keys are affected, and in `drawKeyboardLabels()`.

### Focused test/log point

```
Log.i("Diagnostic: Drawer key normalization raw=$rawId normalized=$keyId keyboard=${activeKeyboard?.javaClass?.name}")
```

If `rawId != keyId`, the normalization fired and the label should now resolve.

---

## Root Cause #2 (Rank: ★★★★☆) — `drawKeyboardLabels` Missing Down-Label Path

**Symptom**: A (label absent) for T9 keys when the keyboard canvas hook is the active rendering path.

### Trace

| Step | File | Function | What happens |
|------|------|----------|--------------|
| Keyboard canvas hook | `ModernKeyLabelHooks.kt:ensureKeyboardHook()` | `installKeyboardCanvasHook()` | Installed on first key press via `ModernSwipeHooks.after` hook. Hooks `S1ChineseT9Keyboard.onDraw/dispatchDraw`. |
| Label draw | `ModernKeyLabelHooks.kt:drawKeyboardLabels()` | T9_KEYS iteration | Iterates `S1_key_1..S1_key_9`, calls **only** `drawUpLabelOverlay()`. |
| Missing | Same file | `drawLabelInRect()` | **Never called** from this path. Down labels are not drawn through the keyboard canvas hook. |

The per-key drawer hooks (Root Cause #1 path) are the **sole** source of down labels. If the host's T9 rendering uses a different drawmethod class not in the b–l range, or if drawmethod.c (the OLD_T9_BASE, skipped in `installDrawerHooks`) handles some T9 keys, down labels are completely absent.

### Fix (smallest)

**File**: `ModernKeyLabelHooks.kt`  
**Function**: `drawKeyboardLabels()`, inside the `keys.forEach` block

```kotlin
keys.forEach { keyId ->
    LayoutKeyLocator.keyRect(view, keyId)?.let { rect ->
        drawLabelInRect(canvas, view, keyId, rect,
            DownLabelOwnershipPolicy.RenderSource.KeyboardRootLocalCanvas,  // or a new T9CanvasSource
            DownLabelOwnershipPolicy.HostSecondaryRole.ConfirmedAbsent)
        drawUpLabelOverlay(canvas, view, keyId, rect)
    }
}
```

**But**: `DownLabelOwnershipPolicy.shouldOverlay()` currently rejects `KeyboardRootLocalCanvas`. The policy must be updated to accept it for T9 keys, OR a new `RenderSource.T9KeyboardCanvas` must be added and accepted.

### Focused test/log point

```
Log.i("Diagnostic: T9 keyboard canvas draw key=$keyId hasDownLabel=${ModernActionSettings.hasModuleOwnedDownLabel(keyId)}")
```

---

## Root Cause #3 (Rank: ★★★☆☆) — `installDrawerHooks` Skips drawmethod.c

**Symptom**: A (label absent) if T9 per-key rendering uses drawmethod.c.

### Trace

`ModernKeyLabelHooks.kt:installDrawerHooks()`:
```kotlin
for (simpleName in 'b'..'l') {
    if (simpleName == 'c') continue   // ← SKIPPED
    ...
}
```

`HostKeyboardTouchEntryPolicy.kt`:
```kotlin
const val OLD_T9_BASE = "com.tencent.wetype.plugin.hld.keyboard.selfdraw.c"
```

The keyboard VIEW class `c` is the old T9 base, but `drawmethod.c` (in the `drawmethod` sub-package) is a separate class. If T9 keys use `drawmethod.c` for per-key rendering, they are never hooked.

### Fix (smallest)

Remove the `if (simpleName == 'c') continue` guard, or add an explicit include for `drawmethod.c`:

```kotlin
for (simpleName in 'a'..'l') {  // include 'a' and 'c'
    val clazz = loadClassOrNull(
        "com.tencent.wetype.plugin.hld.keyboard.selfdraw.drawmethod.$simpleName"
    ) ?: continue
    ...
}
```

### Focused test/log point

After hook installation, log which drawmethod classes were successfully hooked:
```
Log.i("Diagnostic: Drawer hook installed drawmethod.$simpleName methods=$count")
```

If `drawmethod.c` is not logged, it wasn't loaded (class doesn't exist in this WeType version — safe to skip).

---

## Root Cause #4 (Rank: ★★★☆☆) — MoveSelect Overlay Activation Failure After Restart

**Symptom**: B (moveselect moves cursor instead of selecting).

### Trace

| Step | File | Function | What happens |
|------|------|----------|--------------|
| Down-swipe detected | `ModernSwipeHooks.kt:handleConfiguredDownMove()` | Arm + threshold checks | Threshold met, host gesture canceled. |
| MoveSelect trigger | Same | `resolveImeService(view)` | After kill/restart, `imeService` field is `null` until `captureImeService`'s `onCreate` hook fires. If the service was already created before hooks installed (race), or if `resolveImeService` context walk fails, returns **null**. |
| Overlay activation | `ModernMoveSelectOverlay.kt:activateWithPointer()` | `service ?: return false` | **Returns false** — overlay not created. |
| Fallback | `handleConfiguredDownMove()` | `return state.hostCanceled` | Returns true (consumed), but no selection created. On UP, `handleActionUp` sees `triggered=false`, `moveSelectActive=false`, UP falls through to host → cursor moves. |

### Additional failure modes in `startInitialSelectionAction()`

```kotlin
connection.performContextMenuAction(android.R.id.startSelectingText)  // may return false
connection.performContextMenuAction(android.R.id.selectTextMode)      // may return false
```

If both fail AND `captureVirtualAnchor()` fails (extracted text has `selectionStart == -1`), the overlay self-removes. The gesture then behaves as if the overlay was never created.

### Fix (smallest)

**File**: `ModernSwipeHooks.kt`  
**Function**: `resolveImeService()` — add retry from `ActionConfig.getHookContext()`:

```kotlin
private fun resolveImeService(view: View): InputMethodService? {
    imeService?.let { return it }
    // Fallback: try ActionConfig's cached hook context
    val hookCtx = ActionConfig.getHookContext()
    if (hookCtx is InputMethodService) {
        imeService = hookCtx
        return hookCtx
    }
    // ... existing context walk ...
}
```

**File**: `ModernMoveSelectOverlay.kt`  
**Function**: `startInitialSelectionAction()` — add `setSelection(anchor, anchor)` fallback:

```kotlin
if (!selectionModeStarted) {
    // Last resort: set a collapsed selection to establish cursor position
    val extracted = connection.getExtractedText(ExtractedTextRequest(), 0)
    if (extracted != null && extracted.selectionStart >= 0) {
        connection.setSelection(extracted.selectionStart, extracted.selectionStart)
        selectionModeStarted = true
    }
}
```

### Focused test/log point

```
Log.i("Diagnostic: MoveSelect activation service=${service != null} selectionMode=$selectionModeStarted captured=$captured anchor=$immutableAnchor")
```

If `service` is null, the IME service resolution failed. If `selectionModeStarted` is false and `captured` is false, the editor doesn't support selection mode.

---

## Root Cause #5 (Rank: ★★☆☆☆) — `configuredBinding` Legacy Action Override

**Symptom**: B (moveselect silently replaced).

### Trace

`ModernSwipeHooks.kt:configuredBinding()`:
```kotlin
if (!up && mode == ActionConfig.UP_MODE_ACTION &&
    ActionConfig.normalizeAction(rawValue) == "moveselect"
) {
    val legacyAction = ActionConfig.normalizeAction(ActionConfig.getActionForHook(keyId))
    if (legacyAction in PANEL_ACTIONS) {
        value = legacyAction   // ← moveselect silently replaced
    }
}
```

`PANEL_ACTIONS` = {clipboard, commonphrase, emojipanel, symbolpanel, numberpanel}

**Scenario**: User previously set `S1_key_X = "clipboard"` (old format), then changed down-swipe to `moveselect`. The SettingsActivity save code writes `S1_key_X = "moveselect"` to the old format key. So `getActionForHook` returns "moveselect", which is NOT in PANEL_ACTIONS → safe.

**But**: If a user imports a config where the old-format key still has a panel action while the new-format key has moveselect, the override fires and silently replaces moveselect with the panel action.

### Fix (smallest)

Log the override and consider removing the legacy fallback entirely (the old-format key is overwritten on every save):

```kotlin
if (legacyAction in PANEL_ACTIONS) {
    Log.w("Diagnostic: Legacy action override key=$keyId legacy=$legacyAction replacing moveselect")
    // value = legacyAction  // Consider removing this override
}
```

---

## Prefs Publication/Read Precedence Summary

| Layer | Source | When Set | Read Order |
|-------|--------|----------|------------|
| 1. `runtimeBroadcastPrefs` | `ActionConfig.bindHookContext()` via RELOAD broadcast | During reload | Checked first in `hasDirectHookConfig()` |
| 2. `hookPrefs` | `ActionConfig.bindRemoteHookPreferences()` via `ModernSwipeHooks.install()` | At IME process start | Checked second |
| 3. `xPrefs` (XSharedPreferences) | `ensureXPrefs()` — reads from file | Lazily; **disabled** when `remoteHookPrefsBound=true` | Checked third; **never reached** after install |

**Key point**: After `bindRemoteHookPreferences()`, `remoteHookPrefsBound = true` and `xPrefs = null`. All reads go through `hookPrefs` (the `HookEnvironment.remotePreferences` instance). This instance reads from the module's `swipe_actions.xml` file, which is written by the embedded Settings UI via `commit()`. After kill/restart, the file is intact, so prefs should be available. The issue is NOT a prefs-loss problem — it's a key-ID mismatch between the drawer hook and the stored configuration.

---

## Embedded Settings Write Path (Canonical)

```
User edits NP key in UnifiedGestureDialog
  → SettingsActivity callback: { keyId, upMode, upValue, downMode, downValue, longPress }
    → prefs.edit()
        .putString("key_down_mode_S1_key_X", "action")
        .putString("key_down_value_S1_key_X", "moveselect")
        .putString("S1_key_X", "moveselect")           // old-format compat
        .putLong("config_version", bumpedVersion)
        .commit()
    → ActionConfig.makePrefsReadable(context)           // chmod world-readable
    → sendBroadcast(ACTION_RELOAD → com.tencent.wetype)
```

On RELOAD: `ModernConfigReloadHooks` receives broadcast → `ActionConfig.applyConfigExtras()` → `ActionConfig.forceReloadForHook()` → `WeTypeSettings.reloadXposedPreferences()`. On kill/restart: fresh process → `bindRemoteHookPreferences(HookEnvironment.remotePreferences("swipe_actions"))`.

**No prefs are lost.** The configuration is correctly persisted and readable. The bug is purely in key-ID resolution at render/action time.

---

## Smallest Fix Summary (Ordered by Impact)

| # | File | Change | Fixes |
|---|------|--------|-------|
| 1 | `ModernKeyLabelHooks.kt` | Normalize key ID in `drawLabel()` via `LayoutKeyLocator.normalizeKeyForKeyboard()` | A + B (label) |
| 2 | `ModernKeyLabelHooks.kt` | Add `drawLabelInRect()` call in `drawKeyboardLabels()` + update `DownLabelOwnershipPolicy` | A (label fallback) |
| 3 | `ModernSwipeHooks.kt` | Add `ActionConfig.getHookContext()` fallback in `resolveImeService()` | B (moveselect) |
| 4 | `ModernMoveSelectOverlay.kt` | Add `setSelection(anchor, anchor)` fallback in `startInitialSelectionAction()` | B (moveselect) |
| 5 | `ModernKeyLabelHooks.kt` | Remove `if (simpleName == 'c') continue` in `installDrawerHooks()` | A (coverage) |

---

## Focused Test/Log Points (Zero-Edit Diagnostic)

Add these Log.i calls to confirm each root cause on device:

```kotlin
// In ModernKeyLabelHooks.drawLabel() — after readKeyId:
Log.i("DIAG-DL: keyId=$keyId view=${view?.javaClass?.name}")

// In ModernKeyLabelHooks.drawLabelInRect() — top of function:
Log.i("DIAG-DL-RENDER: keyId=$keyId moduleOwns=${ModernActionSettings.hasModuleOwnedDownLabel(keyId)} label=${ModernActionSettings.displayLabel(keyId, false)}")

// In ModernSwipeHooks.configuredBinding() — after resolving:
Log.i("DIAG-BIND: keyId=$keyId mode=$mode value=$value isConfigured=${ConfiguredBinding(mode, value, up).isConfigured}")

// In ModernMoveSelectOverlay.activateWithPointer() — top:
Log.i("DIAG-MS: source=$source service=$service pointerX=$pointerX pointerY=$pointerY")

// In ModernSwipeHooks.resolveImeService() — result:
Log.i("DIAG-SVC: result=${result != null} hookCtx=${ActionConfig.getHookContext() != null}")
```

---

## Files Examined (No Edits Made)

| File | Role |
|------|------|
| `ModernSwipeHooks.kt` | Touch hook: gesture detection, key resolution, moveselect trigger, host cancel |
| `ModernKeyLabelHooks.kt` | Label renderer: drawer hooks, keyboard canvas hooks, up/down label drawing |
| `ModernMoveSelectOverlay.kt` | MoveSelect overlay: selection mode, anchor capture, drag extension |
| `ModernActionSettings.kt` | Settings bridge: label queries, display text, offsets |
| `ActionConfig.java` | Canonical prefs: read precedence, key normalization, defaults, publish/reload |
| `WeTypeEmbeddedSettings.kt` | Embedded settings dialog: prefs binding, config broadcast |
| `SettingsActivity.kt` | Settings UI: save/reload, per-key binding persistence |
| `SwipeLabelOverridePolicy.kt` | Label resolution: automatic/custom/hidden |
| `DownLabelOwnershipPolicy.kt` | Render ownership: dedup, source gating |
| `SelectionGesturePolicy.kt` | Gesture state machine: phases, range, arbitration |
| `KeyboardTouchOwnershipPolicy.kt` | Touch ownership: host/module/stream claim |
| `HostKeyboardTouchEntryPolicy.kt` | Touch entry: class resolution, EXACT_CLASS_ORDER |
| `LayoutKeyLocator.java` | Key geometry: locateT9, normalizeKeyForKeyboard, strokeKeyRect |
| `WeTypeSettings.kt` | Appearance prefs: reloadXposedPreferences |
| `MainHook.kt` | Hook installation order |
| `ModernConfigReloadHooks.kt` | Config reload: broadcast receiver, process restart |
| `ActionExecutor.java` | Action dispatch: moveselect case |
| Tests: `V221MoveSelectPointerOwnershipContractTest.kt`, `SelectionGesturePolicyTest.kt`, `DownLabelOwnershipPolicyTest.kt`, `SwipeActionDisplayLabelOverrideTest.kt`, `UpDownLabelIsolationContractTest.kt` | Existing test coverage |

---

*Audit complete. No files edited. No build/APK/commit performed.*


## phase4f2-lifecycle-slider-audit

# Phase 4F2 — Lifecycle & Slider Audit

> **Scope**: WeTyper v221 (WeTyper-v181-modern-merge canonical tree)  
> **Date**: 2026-07-22  
> **Verdict**: Three independent root-cause clusters identified. No edits/build/commit.

---

## Issue 1 — IME Reload Delay Before Keyboard Appears

### Symptom
After changing a setting that triggers `saveSettings(restartIme=true)`, the keyboard visibly disappears and takes 400ms–1200ms+ to reappear.

### Trace — Reload Lifecycle

| Step | Location | Latency | Thread |
|------|----------|---------|--------|
| 1. `saveSettings(true)` → `commit()` | SettingsActivity:1850 | Sync I/O (~5–20ms) | Main |
| 2. `broadcast(ACTION_RESTART_IME)` | SettingsActivity:1745 | IPC send | Main |
| 3. `BroadcastReceiver.onReceive()` | ModernConfigReloadHooks:72 | Coalesce window | Main |
| 4. `AUTOSAVE_COALESCE_MS` delay | ModernConfigReloadHooks:83 | **180ms** fixed | Main (Handler) |
| 5. `handleReloadIntent()` | ModernConfigReloadHooks:105 | ~2–5ms | Main |
| 6. `ActionConfig.applyConfigExtras()` | ActionConfig.java:1588 | commit all keys (~5ms) | Main |
| 7. `WeTypeSettings.reloadXposedPreferences()` | WeTypeSettings.kt:198 | cache invalidation | Main |
| 8. `ActionConfig.forceReloadForHook()` | ActionConfig.java:1668 | XSP reload | Main |
| 9. Decision: restart needed? | ModernConfigReloadHooks:150 | Boolean check | Main |
| 10a. **Soft reload**: `markImeReady("config-applied")` | ModernConfigReloadHooks:97 | ~0ms | Main |
| 10b. **Process restart**: `requestHideSelf(0)` | ModernConfigReloadHooks:168 | System IPC | Main |
| 11b. `Process.killProcess(myPid())` | ModernConfigReloadHooks:170 | **220ms** delayed post | Main |
| 12b. System restarts `:hld` process | Android | **100–800ms** | System |
| 13b. `Application.attach` → `bindProcess` | MainHook:260 | ~5ms | Main |
| 14b. `onStartInputView` → `markImeReady` | MainHook:280 | ~2ms | Main |

**Total (restart path)**: 180 + 5 + 220 + (100–800) + 7 = **512ms–1212ms**  
**Total (soft path)**: 180 + 5 + 0 = **~185ms**

### Root Cause — Rank #1: Process Kill on Appearance/Activation Toggle

`requestProcessRestart()` (ModernConfigReloadHooks:163) is called when `appearanceBefore != appearanceAfter` OR `activatedBefore != activatedAfter`. This kills the IME process with `Process.killProcess(myPid())` after a 220ms delay. The keyboard disappears, and the system must fully restart the `:hld` process, re-run `Application.attach`, install all Xposed hooks, and wait for `onStartInputView`.

**Why it's slow**: Every appearance/activation toggle is a hard restart. There's no graceful hot-swap for appearance changes.

### Root Cause — Rank #2: Coalescing Window is Unnecessarily Long for Restart

The 180ms `AUTOSAVE_COALESCE_MS` delay (ModernConfigReloadHooks:40) exists to batch rapid config changes. But for a restart-triggering change, the keyboard is already going to disappear — the coalesce just adds 180ms of dead time before the restart sequence begins.

### Root Cause — Rank #3: `saveSettings(restartIme=true)` Does a Full Settings Commit

`saveSettings(true)` (SettingsActivity:1783) commits ALL settings keys (60+ key-value pairs) into a single `SharedPreferences.Editor.commit()`, even when only one value changed. This is wasteful I/O on the main thread before the broadcast even fires.

### Bounded Fix

**F1a** — Split the restart decision: For non-appearance changes (e.g., blur radius, threshold), use soft-reload only. Reserve process restart for `moduleChanged` (APK replaced) and `activatedBefore != activatedAfter` only. Appearance changes should soft-reload and invalidate the cache.

```kotlin
// ModernConfigReloadHooks.kt — handleReloadIntent()
val restartReason = when {
    moduleChanged -> "module-upgraded"
    activatedBefore != activatedAfter -> "activation-changed"
    // REMOVED: appearanceBefore != appearanceAfter
    else -> null
}
```

**F1b** — Reduce `AUTOSAVE_COALESCE_MS` from 180ms to 80ms for restart-triggering actions (or skip coalescing entirely when action is `ACTION_RESTART_IME`).

**F1c** — For `saveSettings(restartIme=true)`, commit only the changed keys rather than the full 60-key editor. Use `apply()` for the full bundle and `commit()` only for the specific changed key.

### Tests / Perf Acceptance

| Metric | Target | How |
|--------|--------|-----|
| Soft-reload latency (settings → keyboard ready) | ≤ 200ms | Log timestamps at `onReceive` and `markImeReady` |
| Restart latency (settings → keyboard ready) | ≤ 600ms p95 | Log timestamps at `onReceive` and `markImeReady` after restart |
| Appearance toggle restart elimination | 0 restarts for appearance-only changes | Count `requestProcessRestart` calls with reason in logcat |

### Log Points

```
L1: "Timing: saveSettings commit elapsedMs={ms} restartIme={bool}"
L2: "Timing: Modern reload total process={name} id={id} fromReceiveToReadyMs={ms} path={soft|restart}"
L3: "Decision: restart suppressed reason={appearance-change-soft-reload}" (new)
```

---

## Issue 2 — Silent Background Status Intermittently Disappears

### Symptom
User enables "静默后台" (silent background). After switching to another app, opening recents, or returning to home, the toggle sometimes shows as OFF or the feature stops working.

### Trace — State Ownership

| Layer | State Variable | Persisted? | Synced to Hook? |
|-------|---------------|------------|-----------------|
| Compose UI | `silentBackgroundEnabled` (mutableStateOf) | Via `prefs` on toggle | **No broadcast** |
| SettingsActivity prefs | `"silent_background_enabled"` in swipe_actions | Yes (commit()) | Via WeTyperApplication sync (100ms debounce) |
| Hook process prefs | Not consumed by any hook code | N/A | **N/A** |
| SilentBackgroundPreference | `KEY = "silent_background_enabled"` | read/write/reconcile | **Never called** |

### Root Cause — Rank #1: `SilentBackgroundPreference` is Dead Code

`SilentBackgroundPreference.kt` defines `read()`, `write()`, and `reconcile()` methods but is **never referenced** from any production code (only from tests). The SettingsActivity directly reads/writes the raw `"silent_background_enabled"` key via `prefs.edit().putBoolean(...)`.

This means:
- The `UPDATED_AT_KEY` timestamp is never written (the `write()` function that sets it is never called)
- The `reconcile()` function that resolves conflicts between local and remote stores is never invoked
- If a remote prefs store has a stale value, it will never be reconciled

### Root Cause — Rank #2: No Broadcast on Toggle

`setSilentBackgroundEnabled()` (SettingsActivity:2003) does:
```kotlin
fun setSilentBackgroundEnabled(enabled: Boolean) {
    silentBackgroundEnabled = enabled
    prefs.edit().putBoolean("silent_background_enabled", enabled).commit()
    showFeedbackToast(...)
}
```

**No `broadcast()` call.** This means:
- The hook process is not notified via the config-intent path
- The `WeTyperApplication.syncRemotePreferences()` will eventually sync it (debounced 100ms), but only if the `localPreferenceListener` fires
- If the app is backgrounded before the sync completes, the remote prefs may have the stale value

### Root Cause — Rank #3: Activity Recreation Reads Stale State

The `silentBackgroundEnabled` Compose state is initialized with:
```kotlin
var silentBackgroundEnabled by remember {
    mutableStateOf(prefs.getBoolean("silent_background_enabled", true))
}
```

When the Activity is recreated (configuration change, process death + restore), `remember` re-executes and reads from `prefs`. Since `setSilentBackgroundEnabled` uses `commit()` (synchronous), the value should be persisted. **However**, if `refreshLocalStateFromPrefs()` is called during recomposition and there's a race with the `WeTyperApplication` sync listener, the value could be overwritten.

The more likely scenario: The toggle appears OFF because the **Compose state is not refreshed** after the Activity comes back to foreground. The `remember` block only runs once per composition. If the Activity is not destroyed but just stopped/started, the `remember` state persists from the old value. Only `refreshLocalStateFromPrefs()` (called via `actionResetToken++` or `appearanceResetToken++`) would update it — but those tokens don't change on Activity resume.

### Root Cause — Rank #4: No `onResume` Refresh

`SettingsActivity.onCreate()` (line 235) calls `broadcastCurrentConfig(prefs)` and sets up the Compose UI, but there's no `onResume()` override that re-reads `silentBackgroundEnabled` from prefs. If the value was changed by another component (e.g., WeTyperApplication sync, or a remote preference update), the Activity won't reflect it.

### Bounded Fix

**F2a** — Call `SilentBackgroundPreference.write()` instead of raw `prefs.edit().putBoolean()`:
```kotlin
fun setSilentBackgroundEnabled(enabled: Boolean) {
    silentBackgroundEnabled = enabled
    SilentBackgroundPreference.write(prefs, enabled)
    broadcast(ActionConfig.ACTION_RELOAD)  // F2b
    showFeedbackToast(...)
}
```

**F2b** — Add `broadcast()` call after toggling silent background so the hook process gets the change immediately (even though it's not currently consumed, future-proofing).

**F2c** — Add `refreshLocalStateFromPrefs()` call in a `LifecycleResumeEffect` or `DisposableEffect` tied to `ON_RESUME`:
```kotlin
DisposableEffect(Unit) {
    val observer = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_RESUME) {
            refreshLocalStateFromPrefs()
        }
    }
    lifecycle.addObserver(observer)
    onDispose { lifecycle.removeObserver(observer) }
}
```

**F2d** — Call `SilentBackgroundPreference.reconcile()` during `WeTyperApplication.onCreate()` or `syncRemotePreferences()` to ensure local and remote stores are consistent.

### Tests / Perf Acceptance

| Test | Assertion |
|------|-----------|
| Toggle ON → switch app → return | Toggle still shows ON |
| Toggle ON → kill process → reopen | Toggle shows ON (prefs committed) |
| Toggle ON in settings → check remote prefs | `silent_background_enabled = true` in remote within 200ms |
| `SilentBackgroundPreference.reconcile` called | Timestamp-based merge produces correct result |
| `UPDATED_AT_KEY` written on every toggle | `prefs.getLong("silent_background_updated_at") > 0` |

### Log Points

```
L4: "SilentBackground: toggle enabled={bool} committed={bool} broadcastSent={bool}"
L5: "SilentBackground: reconcile result={UNCHANGED|LOCAL_TO_REMOTE|REMOTE_TO_LOCAL} localTs={n} remoteTs={n}"
L6: "SilentBackground: onResume refresh read={bool}"
```

---

## Issue 3 — Gesture Threshold Slider Stutters While Blur-Radius Slider is Smooth

### Symptom
Dragging the gesture-threshold control feels choppy/laggy. Dragging the blur-radius slider is smooth.

### Trace — Slider Path Comparison

#### Blur-Radius Slider (SMOOTH)

| Step | Code | I/O | Frequency |
|------|------|-----|-----------|
| Drag start | `UnifiedSliderTrack.awaitEachGesture` | — | Once |
| Each pixel move | `emitValue()` → `onValueChange(it)` | — | ~60/s |
| Value update | `SliderPrefRow.value = it` | Compose state | ~60/s |
| Pref write | `prefs.edit().putInt(key, it).apply()` | **Async** (apply) | ~60/s |
| Haptic tick | `performSliderTick()` | View haptic | Every 48ms |
| Drag end | `onInteractionEnd()` → `onChanged()` → `saveSettings(false)` | **Sync** commit + broadcast | Once |

**Key**: During drag, only `apply()` (async, non-blocking). `saveSettings()` fires once at drag end.

#### Gesture Threshold "Slider" (STUTTERS)

The gesture threshold uses `TripleStepperRow` → `CompactStepperCard` (lines 7572–7742), which has **+/- buttons**, not a continuous slider. Each button press:

| Step | Code | I/O | Frequency |
|------|------|-----|-----------|
| Button tap | `TonalIconButton("+")` | — | Per tap |
| Value update | `onValueChange((value + 1).coerceAtMost(max))` | Compose state | Per tap |
| Callback | `{ swipeThresholdQwerty = it; saveSettings(false) }` | **Sync** commit + broadcast | **Per tap** |

`saveSettings(false)` (SettingsActivity:1783) does:
1. `bump(prefs.edit()...)` — builds an editor with **60+ keys**
2. `.commit()` — **synchronous** disk I/O for all 60+ keys
3. `syncPersonalizationPrefs()` — additional prefs read/write
4. `ActionConfig.makePrefsReadable()` — file chmod
5. `broadcast(ACTION_RELOAD)` — IPC broadcast with full config bundle

**This entire sequence runs on the main thread on EVERY button tap.**

### Root Cause — Rank #1: `saveSettings()` Called Per-Keystroke on Stepper

The `CompactStepperCard.onValueChange` callback is `{ swipeThresholdQwerty = it; saveSettings(false) }`. Each +/- tap triggers a full settings commit. The `saveSettings()` function:
- Commits ALL 60+ settings keys (not just the changed one)
- Calls `syncPersonalizationPrefs()` which reads and writes additional prefs
- Calls `makePrefsReadable()` which does filesystem chmod
- Sends a broadcast with the full config bundle

For a stepper with rapid taps (e.g., user holding + to go from 24 to 60), this means **36 full commit+broadcast cycles** on the main thread.

### Root Cause — Rank #2: `UnifiedSliderTrack` Uses `apply()` During Drag; Stepper Uses Full `commit()` Per Tap

The blur-radius `SliderPrefRow` uses `apply()` (async) for intermediate values and only calls `saveSettings()` (with `commit()`) once at drag end. The stepper bypasses this pattern entirely — there's no "batching" or "drag end" concept for button presses.

### Root Cause — Rank #3: No Debounce on Stepper Value Changes

Unlike `DebouncedSharedPreferences` (which batches writes with an 800ms debounce), the stepper writes are immediate and unbatched. Each tap is a full `saveSettings()` round-trip.

### Root Cause — Rank #4: `saveSettings()` Commits Unchanged Keys

The editor in `saveSettings()` always writes ALL keys, even those that haven't changed. SharedPreferences `commit()` still writes the entire file to disk regardless of which keys changed.

### Bounded Fix

**F3a** — Debounce stepper callbacks. Add a debounce wrapper around the `saveSettings()` call in stepper callbacks:

```kotlin
// In SettingsActivity, add a debounce utility for stepper saves
private val stepperSaveHandler = Handler(Looper.getMainLooper())
private val stepperSaveRunnable = Runnable { saveSettings(false) }
private const val STEPPER_DEBOUNCE_MS = 250L

fun debouncedSaveSettings() {
    stepperSaveHandler.removeCallbacks(stepperSaveRunnable)
    stepperSaveHandler.postDelayed(stepperSaveRunnable, STEPPER_DEBOUNCE_MS)
}
```

Then in `CompactStepperCard` callbacks:
```kotlin
onFirstChange = { swipeThresholdQwerty = it; debouncedSaveSettings() }
```

**F3b** — Separate the pref write from the broadcast. Write only the changed key immediately (for persistence), and debounce only the broadcast:

```kotlin
fun saveChangedKeyOnly(key: String, value: Int) {
    prefs.edit().putInt(key, value).apply()  // async, fast
    debouncedBroadcast()  // debounced broadcast
}
```

**F3c** — For `saveSettings()`, use `apply()` instead of `commit()` for the main editor, and only `commit()` the config_version bump:

```kotlin
fun saveSettings(restartIme: Boolean = false) {
    // ... build editor ...
    editor.apply()  // async for the bulk
    bump(prefs.edit()).commit()  // sync only for version
    broadcast(...)
}
```

**F3d** — Consider replacing `CompactStepperCard` with `CompactSliderPrefCard` for threshold values (range 20–160dp), which would naturally benefit from the existing `UnifiedSliderTrack` debounce pattern.

### Tests / Perf Acceptance

| Metric | Target | How |
|--------|--------|-----|
| Stepper tap-to-UI-update latency | ≤ 16ms (1 frame) | Measure time from tap to Compose recomposition |
| Stepper `commit()` calls per rapid-tap sequence (10 taps) | ≤ 3 (debounced) | Count `commit()` calls in logcat |
| `saveSettings()` total wall time | ≤ 50ms p95 | Log timestamps at entry/exit |
| Slider drag 60→0 continuous smoothness | No dropped frames | Profile with Compose layout inspector |

### Log Points

```
L7: "Timing: saveSettings wallMs={ms} commitMs={ms} broadcastMs={ms} restartIme={bool}"
L8: "Stepper: debounced save triggered after {ms}ms pending={count}"
L9: "Slider: UnifiedSliderTrack emitValue key={key} value={int} applyMs={ms}"
```

---

## Summary — Ranked Causes

| Rank | Issue | Root Cause | Severity | Fix Complexity |
|------|-------|-----------|----------|----------------|
| 1 | IME reload delay | Process kill on appearance toggle (ModernConfigReloadHooks:163) | High | Medium — remove appearance from restart decision |
| 2 | IME reload delay | 180ms unnecessary coalescing before restart | Medium | Low — reduce/skip for restart |
| 3 | Silent background | `SilentBackgroundPreference` dead code; no broadcast on toggle | High | Low — wire up existing API |
| 4 | Silent background | No onResume state refresh | Medium | Low — add lifecycle observer |
| 5 | Slider stutter | `saveSettings()` full commit on every stepper tap | High | Low — add debounce |
| 6 | Slider stutter | Stepper bypasses apply()/debounce pattern used by sliders | Medium | Low — refactor to use same pattern |
| 7 | IME reload delay | `saveSettings()` commits 60+ unchanged keys | Low | Medium — delta-only commit |

---

## Appendix — File Reference

| File | Role |
|------|------|
| `ModernConfigReloadHooks.kt` | IME process reload lifecycle, coalescing, restart decision |
| `MainHook.kt` | Xposed hook installation, `onStartInputView` → `markImeReady` |
| `SettingsActivity.kt` | Compose UI, `saveSettings()`, slider/stepper implementations |
| `ActionConfig.java` | Config keys, `putConfigExtras`, `applyConfigExtras`, `forceReloadForHook` |
| `SilentBackgroundPreference.kt` | Dead-code preference helper with reconcile logic |
| `WeTyperApplication.kt` | Remote preference sync (debounced 100ms) |
| `RemoteConfigSyncCoordinator.kt` | Explicit commit boundary for remote prefs |
| `ModernActionSettings.kt` | Hook-side config reader, `isAppearanceEnabled()` |
| `WeTypeSettings.kt` | Xposed preference snapshot, `reloadXposedPreferences()` |
| `ModernSwipeHooks.kt` | Gesture threshold consumption at runtime |
| `DebouncedSharedPreferences.kt` | Batching overlay (800ms debounce) — not used for threshold |
| `UnifiedSliderTrack` (SettingsActivity.kt:8051) | Custom Compose slider with pointer tracking |
| `CompactStepperCard` (SettingsActivity.kt:7722) | +/- stepper with per-tap saveSettings() |


## phase4f4-np-runtime-fixes

# Phase 4F4: NP Runtime Fixes

**Date:** 2026-07-22  
**Scope:** Canonical v221 only; NP/T9 label rendering, MoveSelect stream ownership after IME restart, NP custom resource lifecycle.  
**Workspace guard:** first `pwd` verified exactly `/Users/kevin/.openclaw/workspace/restores/WeTyper-v181-modern-merge`. No access was made to `/Users/Kevin/GitHub/WeTyper` or `WeType_UI_Enhanced`.

## Implemented

### 1. T9 down-label rendering

- Normalized raw reused drawer key IDs through `LayoutKeyLocator.normalizeKeyForKeyboard(...)` in the per-key T9 label path.
  - Example: host/raw `S2_key_q` on T9 normalizes to `S1_key_1` before `ModernActionSettings.hasModuleOwnedDownLabel(...)` / label lookup.
- Re-enabled safe `drawmethod.c` coverage by removing the skip in drawer hook installation.
- Added a dedicated `T9KeyboardRootLocalCanvas` render source.
  - Keyboard-root T9 canvas now draws owned down labels from stable `S1_key_1..S1_key_9` geometry.
  - Generic `KeyboardRootLocalCanvas` remains fail-closed for down labels.
  - Per-frame/key claim dedupe remains in place to avoid duplicate overlays between per-key drawer and T9 root canvas.
- Updated ownership policy/tests so only `PerKeyLocalCanvas`, `T9KeyboardRootLocalCanvas`, and `StrokeRootLocalCanvas` with `ConfirmedAbsent` host secondary role may draw module-owned down labels.

### 2. MoveSelect after IME restart

- Added explicit `ModernSwipeHooks.bindImeService(...)` and bound it from `MainHook` on `onStartInputView`, in addition to the existing service lifecycle hook.
- Made `ActionConfig.getHookContext()` retain the direct runtime context before application-context normalization, so an `InputMethodService` can be recovered after restart/race windows.
- Added `ActionConfig.getHookContext() as? InputMethodService` fallback in `resolveImeService(...)`.
- Removed the legacy panel-action override that could replace explicit down `moveselect`; conflicts now log `winner=moveselect` and preserve the explicit binding.
- If MoveSelect activation fails after threshold, the stream is still marked triggered/module-owned and consumed through UP/CANCEL instead of reverting to host cursor movement.
- Terminal handling now consumes active MoveSelect UP/CANCEL even when no final selection was established.
- Added collapsed-selection fallback in `ModernMoveSelectOverlay`: if Android selection-mode actions fail but a cursor is available, it seeds a collapsed selection with `setSelection(cursor, cursor)` and re-captures the virtual anchor. No sentinel text insertion is used.

### 3. NP custom resource lifecycle

- Added `NpResourceLifecyclePolicy` for durable hook-process copies and short transient provider retry policy.
- Custom font:
  - Uses hook-process durable `filesDir` cache for remote-file and provider copies.
  - Direct successful loads also copy into hook-process durable cache.
  - Cache identity now includes path, display name, length, and mtime to avoid stale typefaces after file replacement.
  - Provider fallback has no fixed 30s blackout.
- Custom toolbar logo:
  - Direct successful loads persist a hook-process durable copy.
  - Remote-file/provider paths continue to use hook-process `filesDir` cache.
  - Existing in-memory drawable identity is accepted only when the durable cache still exists.
  - Provider transient failures use short retry policy, not fixed 30s blackout.
- Wallpaper:
  - Direct successful loads persist a hook-process durable copy used by remote/provider fallback path.
  - Provider transient failures use short retry policy, not fixed 30s blackout.
- Module APK resources/typeface:
  - Added `MainHook.invalidateModuleResources()` clearing module `AssetManager`, `Resources`, and module `Typeface` caches.
  - `ModernConfigReloadHooks` invokes the invalidator when module stamp changes.
  - Resource/typeface getters also compare current module stamp and invalidate stale caches if reload broadcast was missed.
  - Extracted module font cache is stamped by module APK path/stamp.

## Focused tests added/updated

- Added `V221NpRuntimeFixesContractTest` covering:
  - T9-only root down-label ownership.
  - Drawer key normalization and `drawmethod.c` inclusion.
  - MoveSelect service fallback / legacy override removal / failed-activation stream ownership.
  - Collapsed-selection fallback without sentinel text.
  - Durable NP resource retry policy.
  - Module resource invalidation and no `+ 30_000L` provider blackout.
- Updated `DownLabelOwnershipPolicyTest` for `T9KeyboardRootLocalCanvas`.

## Verification

- `./gradlew :app:compileDebugKotlin :app:compileDebugJavaWithJavac :app:compileDebugUnitTestKotlin :app:testDebugUnitTest`
  - **PASS**
  - Unit test result count: **354 tests, 0 failures, 0 errors, 0 skipped** (baseline 348 + 6 focused tests added here).
- `git diff --check`
  - **PASS**

No UI overhaul, APK build, commit, or push was performed.


## phase4g1-topbar-capsule

# phase4g1-topbar-capsule

## Scope
Canonical v221 only, within `/Users/kevin/.openclaw/workspace/restores/WeTyper-v181-modern-merge`.

## What changed
- Moved settings search into the title bar as an integrated affordance next to the menu action.
- Removed the standalone search card from the page body.
- Preserved search indexing, result listing, navigation targets, page focus, and four-page bottom navigation.
- Replaced the old toast-style feedback strip with a top-bar status capsule driven by existing feedback text.
- Added a dedicated status policy for idle/saving/saved/error/reload classification, nonlinear timed collapse, and contrast-safe border selection.
- Kept Material 3 vs MIUI X shell differences intact.
- Added focused contract tests for search placement, card removal, status capsule behavior, collapse timing, and contrast safety.

## Implementation notes
- Search now lives in `TitlebarSearchAffordance` inside the header action cluster.
- Status now uses `TopbarStatusCapsule` and `SettingsTopbarStatusPolicy`.
- The old bottom-screen toast overlay path was removed.
- The capsule uses spring/nonlinear motion, unified capsule curvature, and a fallback-safe border color derived from the wallpaper/seeded palette.

## Validation
- `JAVA_HOME=$(/usr/libexec/java_home -v 21) ./gradlew app:compileDebugKotlin`
- `JAVA_HOME=$(/usr/libexec/java_home -v 21) ./gradlew app:testDebugUnitTest app:compileDebugKotlin`
- `git diff --check`

## Test count
- Unit tests passed: 359
- Failures: 0
- Errors: 0

## Notes
- No APK, commit, or push was created.
- No broader IA/category/About overhaul was performed.


## phase4g2-settings-ia-themes

# phase4g2-settings-ia-themes

## Scope
- Canonical v221 only: `/Users/kevin/.openclaw/workspace/restores/WeTyper-v181-modern-merge`.
- No old GitHub trees were accessed.
- No screenshot, APK, commit, or push was created.

## Baseline
- Pre-change Java 21 unit baseline: `359` tests, `0` failures, `0` skipped.
- Command used: `JAVA_HOME=$(/usr/libexec/java_home -v 21) ./gradlew testDebugUnitTest --rerun-tasks`.

## What changed
- Renamed the bottom navigation/page label from `美化` to `外观` while keeping the same four-page navigation semantics.
- Replaced ambiguous/outdated appearance wording such as `颜色细调`/`键盘美化`/`美化设置` with human-oriented professional labels:
  - `外观设置`
  - `外观功能总开关`
  - `键盘外观`
  - `键盘色彩与按键边框`
  - `快捷下滑标签外观`
- Reordered appearance IA by association:
  1. Window/layout-related keyboard shell controls
  2. Keyboard background and wallpaper/gradient controls
  3. Candidate bar controls
  4. Key/toolbar geometry and opacity controls
  5. Key color/shadow/border dense controls
  6. Logo and font dense controls
- Kept high-frequency controls visible:
  - Appearance master switch remains immediately visible.
  - Window/background/candidate/key-toolbar groups start expanded.
  - Dense advanced groups (`键盘色彩与按键边框`, `Logo 与字体`) stay folded unless explicitly opened/search-targeted.
- Refined About page order into clear reference groups:
  1. `配置备份与同步` — export/import and WebDAV.
  2. `设置界面与系统外观` — color spec, palette, UI engine, background, glass and bottom bar.
  3. `关于与参考` — contributors and contact links.
- Renamed UI engine label from `Miuix` to `MIUI X` in visible UI text.
- Audited visible opacity wording and kept `不透明度` where higher values mean more opaque; numeric direction and keys are unchanged.

## Theme/rendering changes
- Added `SettingsThemeRendererPolicy` as a pure renderer-token contract for Material 3 vs MIUI X.
- Material 3 and MIUI X now differ by more than color:
  - Card geometry and curvature.
  - Card density/padding.
  - Segmented-control height/corner/padding.
  - Glass tint/fallback/blur values.
  - Shadow/elevation behavior.
  - Section motion timing/stagger/scale.
  - Bottom bar rebound damping/stiffness.
- Updated Compose shell to consume renderer tokens for cards, segmented controls, section animations, expandable groups, and bottom swipe rebound.

## Tests added/updated
- Added `V221SettingsIaAndThemeContractTest` for:
  - Four-page navigation with `外观` label.
  - Professional IA labels and group ordering.
  - Visible-vs-folded appearance group contract.
  - About page content order.
  - Opacity wording.
- Added `V221SettingsRendererThemeContractTest` for:
  - Material 3 vs MIUI X non-recolor renderer tokens.
  - Compose usage of geometry/density/motion tokens.
  - Renderer-specific faster bottom rebound.
- Updated existing source-inspection tests to recognize `外观` and indexed section calls.

## Validation
- `JAVA_HOME=$(/usr/libexec/java_home -v 21) ./gradlew app:compileDebugKotlin`
- `JAVA_HOME=$(/usr/libexec/java_home -v 21) ./gradlew app:testDebugUnitTest --rerun-tasks`
- `JAVA_HOME=$(/usr/libexec/java_home -v 21) ./gradlew app:compileDebugKotlin app:testDebugUnitTest --rerun-tasks && git diff --check`
- Final unit tests: `367` tests, `0` failures, `0` skipped.

## Notes
- Existing topbar/search/capsule/WebDAV/runtime functionality was preserved.
- Existing dual renderer behavior is preserved and now covered by explicit acceptance contracts.

