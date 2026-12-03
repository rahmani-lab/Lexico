# Yamora — Design System

**Version:** 0.1 · **Status:** Draft specification; numerical candidates are not approved implementation tokens.

This document records the current foundation, target rules and unresolved decisions. It is not a request to modify source code. [Design Vision](DESIGN_VISION.md) defines the approved Modern Premium direction.

## 1. Architecture and governance

Separate primitive values (hex colors, sizes, durations), semantic tokens (text, success, spacing roles), component specifications (cards, buttons, sheets) and platform adapters. Use a platform-neutral `tokens/tokens.json` only after concept review and approval. Kotlin theme mapping remains the Android adapter; iOS mapping is deferred until the platform architecture is chosen. Do not copy Material 3 implementation details blindly into the shared specification.

Proposed token namespaces: `color.brand`, `color.surface`, `color.text`, `color.border`, `color.status`, `color.rating`, `typography`, `spacing`, `radius`, `icon`, `elevation`, `motion`, `size`. Record units, modes, semantic usage, derivation and fallback rules. A generated or validated mapping should prevent silent token drift. Avoid parallel manual sources of truth where practical.

All new shared components must document state, layout, semantics, theme behavior and RTL behavior. Avoid creating a wrapper for every Material primitive; extract repeated patterns with a real consistency benefit.

## 2. Color and theme

### Current baseline (from audit; preserve options)

| Brand palette | Primary light / dark | Secondary light / dark | Primary container light / dark |
|---|---|---|---|
| INDIGO_SLATE (current default) | #3B5BDB / #748FFC | #475569 / #94A3B8 | #E7ECFF / #25346B |
| INDIGO | #3B5BDB / #748FFC | #0CA678 / #38D9A9 | #E7ECFF / #25346B |
| TEAL | #0F766E / #2DD4BF | #D97706 / #FBBF24 | #CCFBF1 / #134E4A |
| TERRACOTTA | #C2410C / #FB923C | #334155 / #94A3B8 | #FFEDD5 / #5A220B |

| Surface mode | Background | Surface | Surface variant |
|---|---|---|---|
| CLEAN_LIGHT | #F8F9FC | #FFFFFF | #EFF2F7 |
| WARM_PAPER | #F7F4EC | #FFFDF8 | #EDE7D8 |
| MATERIAL_DARK | #111318 | #1B1E26 | #252A36 |
| AMOLED | #000000 | #0E1015 | #181B22 |

SYSTEM resolves to Clean Light or Material Dark. Preserve user-selected palette and surface settings. The audit reports surface-container interpolation weights 0.35/0.55/0.80 and secondary-container compositing for non-default palettes (0.16 light, 0.24 dark); document and verify these before extracting portable tokens. Current `tertiary` aliases `secondary`; do not use that alias for correctness feedback.

### Target rules

- Use semantic foreground/background pairs, not literal hex values inside screens.
- Reserve primary accent for actionable emphasis and selection; use neutral surfaces for ordinary content.
- Separate `success`, `warning`, `error` and `info` from brand palette and review grades. Define foreground, container, on-container and border roles for both light and dark modes.
- Retain distinct review grades Again, Hard, Good, Easy. Existing light/dark colors are #E03131/#FF6B6B, #E67700/#FFA94D, #2F9E44/#69DB7C, #1971C2/#4DABF7. Verify contrast of actual foreground/background pairs; do not rely on color alone.
- Validate text contrast (target WCAG AA: 4.5:1 for normal text, 3:1 for qualifying large text) and meaningful non-text controls/indicators (target 3:1 where applicable). Test disabled and selected states for usability too. Do not claim compliance before validation.
- Keep reading highlights legible and distinct from selections. Use gradients sparingly.
- Align launcher/splash assets with final brand identity, avoiding obvious startup flashes. The OS splash may not know persisted in-app theme settings; document platform limitations.

**Pending:** final default palette, refined brand colors, exact status colors, card tones and any updated gradient. Evaluate all 16 resolved palette/surface combinations, plus SYSTEM transitions.

## 3. Typography and internationalization

The existing system uses system fonts, Material 3 size defaults with customized line heights and weights, and a reader default of 19sp scaled by a setting (0.8–1.8). Preserve these capabilities until tested replacements exist. Existing language resources: en, de, es, fr, tr, ja, ko, zh, ar, fa.

| Role | Current nominal scale (sp) | Target use |
|---|---|---|
| Display | 36 / 45 / 57 | Rare, prominent numeric or editorial content |
| Headline | 24 / 28 / 32 | Screen and major section hierarchy |
| Title | 14 / 16 / 22 | Cards, dialogs and sections |
| Body | 12 / 14 / 16 | Descriptions, explanations and learning content |
| Label | 11 / 12 / 14 | Supporting labels and controls |

These are baseline roles, not a new final type scale. Test typeface candidates using real Persian/Arabic, Latin, IPA and CJK content; keep system fallback where needed. Define shared text styles for user-authored/mixed-direction text (`TextDirection.Content` where appropriate), while allowing UI layout direction to follow locale. Use Start/End alignment, auto-mirrored directional icons and tested tree connectors. Avoid fixed text heights and truncation of essential controls. Respect system font scaling and retain reader-specific scale. Test long translated strings and mixed numbers/punctuation; never translate user-authored data automatically.

**Pending:** brand font, fallback policy, adjusted weights/line heights and final role names.

## 4. Spacing, sizing, shapes and depth

Audit: spacing is currently literal dp; shape tokens exist but several screens bypass them. Existing shape radii: extraSmall 12, small 12, medium 16, large 20, extraLarge 24; `CardShape` and `SheetShape` reportedly unused.

| Token group | Proposed candidate (not final) |
|---|---|
| Spacing | 4, 8, 12, 16, 24, 32, 48 logical units; 0 where necessary |
| Screen inset | 16 compact; 24 on wider layouts where appropriate |
| Card inset / gaps | 16 / 12, with content-specific exceptions |
| Radius | 8 small control, 12 control, 16 card, 24 sheet; pill for truly pill-shaped elements |
| Interactive targets | Android at least 48dp; iOS at least 44pt as design targets |
| Icons | 16 inline, 20 compact, 24 standard, 32 prominent; optical exceptions documented |

Use responsive constraints rather than fixed sizes for reading, flashcards and dialogs. A small visual icon can have a larger interactive target. Inspect the 40dp tree icon buttons and verify effective hit areas. Define a consistent card surface rule: ordinary content neutral/tonal, actionable card accent only when appropriate, raised surfaces reserved for hierarchy or overlays. Use subtle borders if needed for separation, not decoration. Avoid arbitrary shadows and corner radii; exceptions require a reason. Ensure safe area and keyboard handling.

## 5. Iconography

Current icons are predominantly Material Filled; directional icons use AutoMirrored variants according to the audit. Choose one coherent visual family after concept comparison, with selected/unselected differences only where helpful. Map shared concepts to platform-appropriate assets; do not assume icons are interchangeable between libraries. Standardize chevrons for expand/collapse, disclosure and navigation. Label unfamiliar icons, use accessible names for icon-only controls, and mark decorative icons appropriately. Preserve mirrored direction in RTL. Do not indicate correctness or selection by icon color alone.

## 6. Motion and haptics

Current baseline: 400ms flashcard flip, default spring/crossfade for other interactions; no haptics reported.

Proposed motion candidates: 100–150ms for small feedback, 180–250ms for simple transitions, 250–400ms for deliberate card/sheet movement. These are exploratory ranges, not approved timings. Define easing, interruption behavior and reduced-motion alternatives. Never delay learning input or navigation just to finish animation. Avoid looping decorative animations during study. Preserve flip semantics for assistive technology; provide a simple reveal alternative. Haptics should be subtle, optional, and platform-aware, with candidates for meaningful rating selection or completed actions. Never depend on vibration alone or require it for normal use.

## 7. Shared components and states

| Component family | Contract / purpose |
|---|---|
| Buttons, icon buttons | Primary, secondary, tertiary and destructive intent; enabled, disabled, pressed, loading and accessible labels |
| Cards / list rows | Consistent padding, hierarchy, tonal surface, optional actions; avoid nested ambiguous tap targets |
| Section header / labeled row / stats | Predictable hierarchy, optional actions, long strings and numeric alignment |
| Chips / badges | Filter, status or category; clear selected state; no excessive decoration |
| Learning card / rating row | Question/reveal states, Again/Hard/Good/Easy labels, accessible grade selection |
| Feedback banner / notice | Success, info, warning, error; plain-language explanation and recovery action |
| Empty / loading / offline states | Explain situation and offer a next step; no false progress; retain cached data where possible |
| Dialog / bottom sheet / menus | Focus management, dismissal, scrolling, keyboard/safe area, clear confirmation for destructive actions |
| Collapsible section / tree row | Shared disclosure, connector geometry, expansion semantics, RTL and touch target |
| Language selector / settings switch | Consistent labels, current state, long locale names and accessible interactions |
| Reader and pronunciation controls | Mixed-script rendering, readable content, loading/error states, audio accessibility |
| Progress indicators | Honest values, distinguish observed vs estimated data, text alternative and no color-only encoding |

Inventory starting points: `ui/components/` (Chips, CommonComponents, EmptyState, OffsetTapText, PronunciationControls, RatingButtons, TokenEditor); screen-local and backup patterns from the audit. Prioritize extracting disclosure/tree rows, feedback banners, labeled rows, language dropdowns, switch rows and card styles where behavior matches. Do not merge unrelated domain-specific components merely because they look alike.

## 8. Accessibility, localization and quality gates

Test screen-reader traversal, names/roles/states, focus order, larger text, keyboard navigation where relevant, reduced motion, theme contrast, RTL mirroring, long translations, small and large displays, orientation where supported, offline and error states. Use text/icons in addition to color. Verify charts and progress can be understood without visual perception. Verify persistent settings, backups and review data across upgrades. Include visual regression screenshots or Compose previews with representative locales/themes; automation complements device tests, not replaces them.

## 9. Platform boundaries

Keep shared tokens free of Android-specific types and resource IDs. Android `ColorScheme`, CompositionLocals, `R.string`, activity result launchers, system bars, splash assets, permissions and native time pickers remain adapters or platform integrations. The audit identifies these as coupling points; their presence is not itself a defect. Use iOS-native accessibility and navigation conventions when an iOS implementation is chosen. No commitment to KMP, SwiftUI or other stack is made here.

## 10. Decision log and baseline references

Approved direction and constraints: see DESIGN_VISION.md. Candidate numeric scales and design rules above require concept review before `tokens.json` is created. Current implementation references: `ui/theme/Color.kt`, `Theme.kt`, `Type.kt`, `Shape.kt`, `ui/components/`, `YamoraApp.kt`, `res/values/`, plus screen paths in the supplied read-only audit of `feat/selective-export-import`. Audit findings are reported, not independently verified. No app files have been changed.
