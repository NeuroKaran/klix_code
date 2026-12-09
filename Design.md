# Klix Code (v0.6.5) — Official UI/UX Design System (`Design.md`)

> **Design Style Name**: **Soft-Tonal Bento UI** *(Cozy Tactile Neo-Bento)*
> **Target Stack**: Kotlin + Jetpack Compose (Material 3) + Jetpack Glance
> **Core Rule**: Layered soft-tonal surfaces (`bgRootGradient` → `surfaceSheet` → `surfaceBentoGroup` → `surfaceCardItem`), generous `22.dp–28.dp` corner radii, full-pill CTAs, subtle hairline/specular borders (`KlixBorderHairline` / `glassBorder`) only where elevation needs separation, expressive typography, tactile audio/haptics, and real 2D Klix Bot mascot assets.

---

## 1. Strict Visual & Engineering Rules

1. **Preserve Business Logic & Zero Mock Data**:
   - Keep all existing ViewModel `StateFlow`s (`AgentViewModel`, `ArenaViewModel`, `ChallengeViewModel`, `EditorViewModel`, `TerminalViewModel`, `OnboardingViewModel`, `UpdateViewModel`), coroutine scopes, `libproot.so` / `SandboxManager` / `PtyBridge` bridges, Sora Editor bindings, Android Keystore encryption (`KeyManager`), `StreakManager`, `ChallengeRepository`, `ArenaStatsRepository`, and `agent_sessions.json` persistence intact.
   - All onboarding, sandbox, challenge, duel, and settings actions MUST execute real operations (real Alpine RootFS & `apk add` provisioning, real Keystore key storage, real `DataStore` / `SharedPreferences` persistence)—never static or mocked states.
2. **Soft-Tonal Surfaces & Hairline Discipline**:
   - Avoid heavy opaque strokes around buttons or inner Bento items. Achieve hierarchy through layered tonal surface contrast (`bgRootGradient` → `surfaceSheet` → `surfaceBentoGroup` → `surfaceCardItem`), soft shadows, and subtle `1.dp` `KlixBorderHairline` / `glassBorder` rim highlights where elevated sheets meet root gradients.
3. **Zero Emojis — 100% Vector Tech Logos & Custom Vector Icons**:
   - Never use system Unicode emojis (`🐍`, `🐧`, `🧠`, `💡`, `✨`, `🚀`, `🛠️`, `📁`).
   - Use official vector drawables (`R.drawable.ic_logo_*`) for **Google Gemini** (`ic_logo_gemini`), **Anthropic Claude** (`ic_logo_claude`), **OpenAI** (`ic_logo_openai`), **OpenRouter** (`ic_logo_openrouter`), **Kotlin** (`ic_logo_kotlin`), **Python** (`ic_logo_python`), **Node.js** (`ic_logo_nodejs`), **Git** (`ic_logo_git`), **C++** (`ic_logo_cpp`), and **Alpine Linux** (`ic_logo_alpine`).
   - Pair with monochromatic custom vector icons (`ic_icon_home`, `ic_icon_agent`, `ic_icon_terminal_prompt`, `ic_icon_settings`, `ic_icon_menu`, `ic_icon_folder`, `ic_icon_flame`, `ic_icon_play`, `ic_icon_save`, `ic_icon_swords`, `ic_icon_layers`, `ic_icon_search_code`, `ic_icon_test_tube`, `ic_icon_shield_check`, `ic_icon_git_branch`, `ic_icon_wrench`, `ic_icon_book_open`, `ic_icon_cpu`, `ic_icon_more_vert`, `ic_arena_trophy`, `ic_arena_block_memory`, `ic_arena_schulte`, `ic_arena_bolt`).
4. **No Hand-Drawn Mascot SVGs**:
   - Never draw the Klix Bot mascot using custom `Canvas` or `ImageVector` paths. Always render the real PNG assets in `app/src/main/res/drawable*`:
     - **In-App Mascots**: `mascot_typing`, `mascot_peeking`, `mascot_running_terminal`, `mascot_streak_fire`, `mascot_waving`, `mascot_coding_laptop`, `mascot_celebration`, `mascot_corner_headphones`.
     - **Widget Mascots (12 States)**: `klix_mascot_01_wave` through `klix_mascot_12_chill_shades`, paired with `widget_bg_01_start_sunburst` through `widget_bg_12_saved_chill_sun`.

---

## 2. Color & Background Gradient Tokens (`KlixThemeTokens.kt` & `KlixOnboardingTheme.kt`)

### Background Gradients

| Gradient Token | Light Theme (`Brush.verticalGradient` / `linearGradient`) | Dark Theme (`Brush.verticalGradient` / `linearGradient`) | Usage |
| :--- | :--- | :--- | :--- |
| `bgRootGradient` (`KlixThemeTokens.kt`) | `#7AE8D1` → `#A9F1E1` → `#D5F7EE` → `#EDF6FC` → `#F8FBFF` | `#104338` → `#0E2B2D` → `#0E1B2B` → `#06080E` | Root screen background behind Home, Agent, Settings, Challenges, Arena, and elevated sheets |
| `OnboardingColors.backgroundGradient` | `#8FD2FE` → `#C5F6E6` → `#F8FBFF` | `#0E2452` → `#103C3E` → `#070A12` | 4-page onboarding flow with drifting ambient radial orbs |
| `surfaceMacroTint` | `LinearGradient(#E2F9C8 -> #D4F5E9)` | `LinearGradient(#16302B -> #1E2638)` | `Custom Macros` & hero feature card tint |
| `streakCardGradient` | `LinearGradient(#FFB36B -> #D4F87A -> #7CE8C8)` | `LinearGradient(#9A521E -> #4E6E24 -> #2B5836)` | `Daily Streak` hero card background |

### Surface, Ink & Border Tokens (`KlixPalette`)

| Token Name | Light Theme Value | Dark Theme Value | Usage |
| :--- | :--- | :--- | :--- |
| `surfaceSheet` | `#F4F8FB` (96% alpha `0xF5F4F8FB`) | `#121521` (96% alpha `0xF5121521`) | Elevated modal cards & peeking bottom sheets (`28.dp` top radius) |
| `surfaceBentoGroup` | `#E6EEF6` | `#1B2030` | Grouped Bento containers (`App Theme`, `Active AI Provider`, `Quick Mentions`, file context box) |
| `surfaceCardItem` | `#FFFFFF` | `#23293D` | Unselected tiles, provider pills, workspace rows, prompt pills |
| `primaryCtaBg` | `#0C0D14` | `#D5FB66` | Full-width `54.dp` pill CTAs (`KlixPrimaryPillButton`) |
| `primaryCtaText` | `#FFFFFF` | `#0C0D14` | Label & icon tint inside primary CTAs |
| `accentLime` | `#D5FB66` | `#D5FB66` | Active selection fill, floating dock active pill, `Solve Now` CTA, badges |
| `accentLimeText` | `#4D7C0F` | `#0C0D14` | High-contrast text/icon tint paired with lime accents |
| `inkPrimary` | `#0F172A` | `#F8FAFC` | Display headlines, card titles, primary labels |
| `inkSecondary` | `#475569` | `#94A3B8` | Subtitles, descriptions, inactive tabs, secondary labels |
| `borderHairline` | `#CBD5E1` (60% alpha `0x99CBD5E1`) | `#2E364F` (80% alpha `0xCC2E364F`) | Subtle `1.dp` hairline rim on elevated sheets & Bento surfaces |
| `borderActiveLime` | `#84CC16` | `#D5FB66` | Active selection border accent |
| `trustVaultBg` / `trustVaultInk` (`OnboardingColors`) | `#E6F7ED` / `#14532D` | `#122923` / `#86EFAC` | `100% On-Device Keystore Vault` trust card |

---

## 3. Commercial-Free Typography (`KlixTypography.kt` & `Type.kt`)

All three **SIL Open Font License 1.1** font families are bundled in `app/src/main/res/font/`:
- **Display & Headlines**: `bricolage_grotesque.ttf` (**Bricolage Grotesque**, Light–Black) — expressive editorial curves with tight tracking.
- **UI Body, Cards & Buttons**: `plus_jakarta_sans.ttf` (**Plus Jakarta Sans**, Light–ExtraBold) — clean, soothing readability.
- **Code, Filenames & CLI Tags**: `jetbrains_mono.ttf` (**JetBrains Mono**, Light–ExtraBold) — developer monospace for editor, terminal, and tags.

| Style Token (`KlixTypography`) | Font Family | Size | Line Height | Weight | Letter Spacing | Usage |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `displayHero` | Bricolage Grotesque | `32.sp` | `38.sp` | `ExtraBold (800)` | `-0.8.sp` | Onboarding headlines & hero displays |
| `statCounter` | Bricolage Grotesque | `28.sp` | `32.sp` | `ExtraBold (800)` | `-0.5.sp` | Streak counts, challenge points, duel timers |
| `screenTitle` | Bricolage Grotesque | `24.sp` | `30.sp` | `ExtraBold (800)` | `-0.5.sp` | `Settings`, `Klix AI Agent`, `Local Sandbox`, `Slash Commands`, `Arena` |
| `sheetHeader` | Bricolage Grotesque | `20.sp` | `26.sp` | `Bold (700)` | `-0.3.sp` | Sheet titles, `Chat History`, `Alpine Linux Active`, `Klix AI Sessions` |
| `sectionHeader` | Bricolage Grotesque | `16.5.sp` | `22.sp` | `Bold (700)` | `-0.2.sp` | `Recent Workspaces`, `App Theme`, `Active AI Provider`, `Pre-Configured Toolchains` |
| `cardTitle` | Plus Jakarta Sans | `15.sp` | `20.sp` | `Bold (700)` | `-0.15.sp` | Toolchain tiles, AI provider rows, workspace rows, challenge cards |
| `buttonText` | Plus Jakarta Sans | `15.sp` | `20.sp` | `Bold (700)` | `-0.15.sp` | Full-pill CTA labels |
| `bodyPrimary` | Plus Jakarta Sans | `14.sp` | `20.sp` | `SemiBold (600)` | `0.sp` | Subtitles, pill CTA labels, action rows |
| `bodySecondary` | Plus Jakarta Sans | `12.5.sp` | `17.5.sp` | `Medium (500)` | `0.1.sp` | Helper descriptions, status subtitles |
| `caption` | Plus Jakarta Sans | `11.sp` | `15.sp` | `Medium (500)` | `0.15.sp` | Timestamps, footnotes, muted descriptors |
| `codeEditor` | JetBrains Mono | `13.sp` | `20.sp` | `Medium (500)` | `0.sp` | Sora Code Editor & Alpine Linux terminal output |
| `codePill` | JetBrains Mono | `12.sp` | `16.sp` | `SemiBold (600)` | `-0.1.sp` | Package tags, `/slash` commands, filenames |

---

## 4. Shared Reusable Components (`KlixComponents.kt`, `FloatingNavDock.kt`, `GlassComponents.kt`)

1. **`KlixFullScreenDialog`**:
   - Non-floating `ComponentDialog` (`Theme_KlixCode_FullScreenDialog`) extending edge-to-edge behind status bar, display cutout, and navigation bar with `SOFT_INPUT_ADJUST_RESIZE` and dynamic system bar icon contrast.
2. **`KlixPeekingMascotScaffold`**:
   - Used on **Settings**, **Klix AI Agent**, and **Slash Commands**.
   - Renders a `170.dp` `KlixBgRootGradient` header with `title` or custom `topBar`, positions `mascot_peeking` (`135.dp x 75.dp`, `offset(y = 12.dp)`) overlapping the `28.dp` top-rounded `KlixSurfaceSheet` (`1.dp` `KlixBorderHairline`), and draws a centered `36.dp x 4.dp` drag-handle pill.
3. **`KlixPrimaryPillButton`**:
   - Full-width `54.dp` height `CircleShape` button using `KlixPrimaryCtaBg` / `KlixPrimaryCtaText`, `pressEffect(0.96f)`, optional `leadingIcon`, and `KlixFeedbackEvent` integration.
4. **`KlixFloatingBottomDock` & `FloatingNavDock`**:
   - Floating pill bar (`height = 64.dp`, `RoundedCornerShape(32.dp)`, `#121521` surface) with `#D5FB66` active pill highlight across 4 `NavTab` destinations: `HOME` (`Home`), `AGENT` (`Agent`), `TERMINAL` (`Terminal`), and `SETTINGS` (`Settings`).
   - `FloatingNavDock` provides an alternate `GlassSurfacePillColor` + `glassBorder` variant.
5. **`GlassSurface`, `GlassCard`, `GlassButton`, `GlassIconButton` (`ui/components/glass/`)**:
   - Modular rounded containers (`24.dp` default radius) with specular `glassBorder` rim lighting and `pressEffect` spring physics.

---

## 5. Motion, Sound & Haptics Choreography (`KlixFeedbackManager.kt`, `GlassModifiers.kt`)

- **Ambient & Onboarding Motion**:
  - `DriftingAmbientBackground`: soft blurred radial orbs drifting via `rememberInfiniteTransition`.
  - `HorizontalPager` (Onboarding & Daily Challenges): `graphicsLayer` crossfade/scale and subtle mascot parallax.
  - `CornerBurstStar`: rotating multi-point starbursts (`28000ms` infinite loop) on Onboarding Page 4.
  - **Tap Physics**: `pressEffect(...)` (`animateFloatAsState` press scale) + `animateColorAsState` morph to `#D5FB66` (`200ms–220ms`).
- **Tactile Sound & Haptics System (`ui/feedback/`)**:
  - Backed by `KlixFeedbackManager`, `KlixSoundPlayer` (18 `.wav` assets in `app/src/main/res/raw/`), and `KlixHapticEngine` (`HapticStrength`: `WHISPER` `0.55f`, `SOFT` `0.80f`, `CRISP` `1.0f`).
  - `FeedbackAudioMath` handles perceptual gain curves, subtle pitch jitter (`pitchJitter`), and per-event `minIntervalMs` throttling across UI taps (`SOFT_TAP`, `NAV_TAB`, `TOGGLE_ON/OFF`), mechanical keyboard ticks (`MECH_KEY`, `MECH_SPACE`, `MECH_ENTER`, `MECH_BACKSPACE`), Agent events (`AGENT_SEND`, `AGENT_REPLY`), and Arena/Streak events (`COUNTDOWN_TICK`, `ARENA_GO`, `MEMORY_REVEAL`, `ROUND_CLEAR`, `CELEBRATION`, `GAME_LOSS`).

---

## 6. Onboarding Flow (`ui/onboarding/` — 4 Pages + Real Wiring)

1. **Page 1 — Open Editorial Hook (`OnboardingPage1.kt`, `mascot_typing`)**:
   - Headline: `Still Carrying` `[ </> A Brick? ]` `Just To Code?`
   - Floating mascot (`0.dp -> -7.dp` idle loop) + `Skip` top-right action.
2. **Page 2 — Peeking-Mascot Bento Sheet (`OnboardingPage2.kt`, `mascot_peeking` + Real Alpine Setup)**:
   - Headline: `Phones Can't Compile?`
   - 2x2 toolchain grid bound to real `StateFlow<SandboxInstallState>` (`DownloadingRootFs`, `ExtractingRootFs`, `InstallingPackages`).
3. **Page 3 — Peeking-Mascot Bento Sheet (`OnboardingPage3.kt`, `mascot_peeking` + Real Keystore Vault)**:
   - Headline: `Paying Rent [ AI Copilot ✦ ] For Your Own AI?`
   - Stacked provider pills (`ModelProvider`: Google Gemini, Anthropic Claude, OpenAI, OpenRouter) + `ApiKeyInputDialog` + `TrustVaultCard` (`#E6F7ED` / `#122923`).
4. **Page 4 — Open Editorial Celebration (`OnboardingPage4.kt`, `mascot_celebration`)**:
   - Floating `mascot_celebration` framed by rotating `CornerBurstStar` accents in sky-blue (`#38BDF8`/`#60A5FA`) and lime (`#D5FB66`/`#84CC16`).

---

## 7. Core App Screens, Arenas, Modals & Widgets

- **Home Dashboard (`HomeDashboard.kt`)**:
  - **Top Bar**: Circular Drawer button (`ic_icon_menu`) | Centered Workspace Dropdown Pill (`ic_icon_folder`, active workspace name, create/delete workspace menu) | Streak Flame Badge Pill (`ic_icon_flame`, streak count, unclaimed orange dot).
  - **Bento Cards**:
    1. `DailyChallengesFolderCard`: Interactive folder card with `mascot_corner_headphones` and language logos (`Python`, `Node.js`, `C++`, `Kotlin`).
    2. `DuelBentoCard`: `"Challenge a Friend"` `1v1` Bento card (`ic_icon_swords`) launching the Coding Arena.
  - **Recent Workspaces**: List of `RecentWorkspaceRow` items with `+ New` CTA, above `KlixFloatingBottomDock`.
- **Daily Challenges Carousel (`DailyChallengesCarouselScreen.kt`)**:
  - Top-left Points pill + Top-right Close button, `HorizontalPager` with adjacent peeking pastel cards, active elevated card with `mascot_corner_headphones`, language logo, difficulty/time pill, syntax-highlighted code preview (`CodeSyntaxHighlighter`), full-width lime `"Solve Now"` CTA, and animated progress dots.
- **Coding Duel & Solo Arena (`ArenaScreen.kt`, `ArenaGameScreens.kt`, `ArenaHostJoinSheets.kt`)**:
  - Supports `SOLO`, `HOST`, and `CLIENT` (`ArenaConnectionMode`) over LAN (UDP broadcast, NSD mDNS, Gateway probe).
  - Three playable modes (`ArenaGameType`): **Coding Sprint** (`ic_arena_trophy`), **Block Memory** (`ic_arena_block_memory`), and **Schulte Table** (`ic_arena_schulte`), with `Live Room` and `Rankings` tabs.
- **Code Editor & Companion (`SoraEditorView.kt`, `EditorTabBar.kt`, `EditorAccessoryBar.kt`, `FindReplaceBar.kt`, `DiffViewer.kt`, `KlixBuddyCompanionCard.kt`)**:
  - Multi-tab Sora Editor with `JetBrains Mono`, accessory symbol bar, find/replace, diff viewer, and `KlixBuddyCompanionCard` (`mascot_coding_laptop`).
- **Klix AI Agent (`AgentChatPanel.kt`, `MarkdownText.kt`)**:
  - `KlixPeekingMascotScaffold` with session selector, quick workspace prompt pills (`ic_icon_layers`, `ic_icon_search_code`, `ic_icon_test_tube`, `ic_icon_shield_check`), and floating composer.
- **Settings & Studio Modals (`AgentSettingsDialog.kt`, `CustomSlashCommandsDialog.kt`, `NotificationsSettingsPanel.kt`, `SoundHapticsSettingsPanel.kt`)**:
  - `KlixFullScreenDialog` + `KlixPeekingMascotScaffold` for App Theme (`Light`, `Dark`, `System`), AI Providers (`Gemini`, `Claude`, `OpenAI`, `OpenRouter`), Toolchain provisioning, Sound & Haptics tuning, Notification preferences, and Custom Slash Commands Studio.
- **Local Sandbox & Terminal (`SandboxSetupDialog.kt`, `SandboxWarningDialog.kt`, `ToolchainDownloadCard.kt`, `TerminalView.kt`)**:
  - `Alpine Linux Active` card (`mascot_running_terminal`, `ic_logo_alpine`), toolchain cards (`Python 3`, `Node.js`, `C/C++`), `SandboxWarningDialog` (`mascot_peeking`), and `TerminalView` (`JetBrains Mono`).
- **Streak, Unsaved Changes & Update Modals (`DailyStreakDialog.kt`, `UnsavedChangesDialog.kt`, `UpdateDialog.kt`)**:
  - `DailyStreakDialog`: Daily missions (`RUN_CODE`, `PLAY_GAME`, `COMPLETE_CHALLENGE`) with countdown timer and `mascot_peeking`.
  - `UnsavedChangesDialog`: Language badge (`ic_logo_*`), file context, save/discard/keep-editing actions.
  - `UpdateDialog`: In-app release notes & update prompt (`klix_logo`).
- **Home Screen Glance Widget (`KlixMascotGlanceWidget.kt`, `KlixWidgetStateResolver.kt`)**:
  - 5 state groups (`START`, `PRACTICE_TIME`, `STREAK_AT_RISK`, `LAST_CHANCE`, `STREAK_SAVED`) mapped to 12 visual states (`klix_mascot_01_wave`..`12_chill_shades` + `widget_bg_01`..`12`), deep-linking into `DAILY_CHALLENGES`, `DUEL_ARENA`, or `STREAK_DIALOG`.
