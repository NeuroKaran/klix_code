<div align="center">

  <img src="app_logo.png" alt="Klix Code Logo" width="128" height="128" style="border-radius: 28px;" />

  # Klix Code ⚡
  ### Autonomous AI Agent IDE for Android — *Cursor & Claude Code for your pocket*

  [![Android Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com)
  [![Kotlin](https://img.shields.io/badge/Kotlin-2.0+-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org)
  [![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
  [![Bionic 16KB PTY](https://img.shields.io/badge/Sandbox-Bionic%2016KB%20PTY-0D597F?style=for-the-badge&logo=linux&logoColor=white)](#-key-features)
  [![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg?style=for-the-badge)](LICENSE)
  [![BYOK Privacy](https://img.shields.io/badge/Privacy-100%25%20BYOK%20Zero--Telemetry-00C853?style=for-the-badge&logo=shield&logoColor=white)](#-security--100-byok-privacy)

  <br />

  <p align="center">
    <b>Klix Code</b> is a mobile-first, native Android agentic IDE. Describe a task in plain natural language; Klix reasons, plans, inspects files, creates diffs, and executes real terminal commands inside an on-device isolated <b>Bionic 16 KB Linux sandbox</b> over a native C++ PTY bridge.
  </p>

  <p align="center">
    <a href="https://klixcode.vercel.app/"><b>🌐 Official Website</b></a> •
    <a href="https://klixcode.vercel.app/klix-code-v0.6.1.apk"><b>📦 Download APK (v0.6.1)</b></a> •
    <a href="#-architecture"><b>🏗️ Architecture</b></a> •
    <a href="#-features"><b>✨ Features</b></a> •
    <a href="#-getting-started"><b>🚀 Quick Start</b></a>
  </p>

</div>

---

## 📱 Screenshots & Visual Overview

<div align="center">
  <table>
    <tr>
      <td width="33%" align="center">
        <b>🤖 Autonomous Agent Chat & Plan</b><br/><br/>
        <img src="docs/screenshots/app-screen-1.jpg" alt="Autonomous AI Agent Chat" width="100%" />
      </td>
      <td width="33%" align="center">
        <b>📝 Sora Code Editor & Syntax</b><br/><br/>
        <img src="docs/screenshots/app-screen-2.jpg" alt="Code Editor Interface" width="100%" />
      </td>
      <td width="33%" align="center">
        <b>📊 Visual Diff & Review</b><br/><br/>
        <img src="docs/screenshots/app-screen-3.jpg" alt="Git Diff and Review Tool" width="100%" />
      </td>
    </tr>
    <tr>
      <td width="33%" align="center">
        <b>🐚 Native Bionic PTY Terminal</b><br/><br/>
        <img src="docs/screenshots/app-screen-4.jpg" alt="Embedded Linux Terminal" width="100%" />
      </td>
      <td width="33%" align="center">
        <b>🔑 Multi-Provider BYOK Settings</b><br/><br/>
        <img src="docs/screenshots/app-screen-5.jpg" alt="Provider and API Key Management" width="100%" />
      </td>
      <td width="33%" align="center">
        <b>⚡ Home Screen Quick Widget</b><br/><br/>
        <img src="Widget_UI.png" alt="Klix Code Glance Widget" width="100%" />
      </td>
    </tr>
  </table>
</div>

---

## 💡 Why Klix Code?

Agentic coding tools (Cursor, Claude Code, Antigravity) revolutionized modern desktop software development: **"Describe the feature, review the diff, run tests, ship."** 

However, mobile development tools have remained stuck as simple syntax highlighters or chat wrappers without an execution runtime.

**Klix Code bridges this gap:**
- 🧠 **Autonomous Execution Loop:** Formulates multi-step plans, invokes tool operations, inspects command outputs, self-heals compiler errors, and loops until the job is done.
- 🐧 **On-Device Bionic 16 KB Runtimes & Native PTY:** Ships lean at **27.7 MB** (`arm64-v8a`) with Python 3.12, Dash, and a native C++ PTY bridge built-in—plus on-demand Node.js and C/C++ Clang/LLVM toolchains with SHA-256 verification.
- 🛡️ **100% BYOK (Bring Your Own Key):** Zero proxy servers. Your API requests travel directly from your phone to model providers over TLS.
- ⚔️ **Daily Challenges & Duel Arena (Beta):** Practice with on-device evaluated coding challenges, streaks, live Arena games, and local Wi-Fi Hotspot LAN multiplayer.
- 📱 **Designed for Mobile Ergonomics:** Edge-to-edge Jetpack Compose UI, expanding multi-line chat composer, touch-optimized diff reviewers, symbol quick bars, and homescreen Android widgets.

---

## ✨ Key Features

```
┌────────────────────────────────────────────────────────────────────────┐
│                              KLIX CODE                                 │
├────────────────────┬────────────────────┬──────────────────────────────┤
│ 🤖 Agent Engine    │ 🐧 Bionic Sandbox  │ 📝 Developer Ergonomics      │
│ • ReAct Tool Loop  │ • 16 KB ELF Align  │ • Sora TextMate Editor       │
│ • Multi-turn Plan  │ • Native C++ PTY   │ • Visual Diff Review         │
│ • Auto Error-Fix   │ • Python Built-in  │ • Arena & Daily Challenges   │
│ • Multi-line Chat  │ • Node & Clang DLC │ • Bento Settings & Widget    │
└────────────────────┴────────────────────┴──────────────────────────────┘
```

### 1. 🤖 Autonomous Multi-Step Agent Harness & Streamlined Chat
- **ReAct Orchestration:** Executes tools sequentially (`read_file`, `write_file`, `edit_patch`, `run_command`, `git_status`, `grep_search`).
- **Streamlined Chat & Expanding Composer:** Inline model selector showing human-readable display names, expanding multi-line composer with an animated `+` menu for Slash Commands (`/`) and File Tagging (`@`), and continuous edge-to-edge root gradients.
- **Plan-Then-Execute Flow:** Generates a structured execution roadmap for verification before touching code.
- **Background Execution:** Long-running builds and multi-file refactoring run reliably in an Android Foreground Service with status notifications.

### 2. 🐧 Bionic 16 KB Native Runtimes & C++ PTY Bridge
- Lean **27.7 MB** ARM64 (`arm64-v8a`) base build with **Python 3.12**, **Dash**, and a native **C++ PTY bridge** built-in.
- **On-Demand Toolchains:** Download **Node.js** and **C/C++ Clang/LLVM** directly from the Bento Sandbox hub with SHA-256 verification and `/system/bin/linker64` execution.
- **16 KB Page-Size Hardening:** Compiled native binaries and ELF libraries verified for Android 15/16 16 KB page-alignment compatibility.

### 3. 📝 Native Sora Code Editor
- High-performance code editor built on [Rosemoe/sora-editor](https://github.com/Rosemoe/sora-editor).
- TextMate & Tree-Sitter grammars for TypeScript, JavaScript, Python, Kotlin, JSON, Markdown, HTML, CSS, Rust, and Go.
- Mobile symbol keyboard, line numbering, bracket matching, and fast search/replace.

### 4. 🔀 Unified Diff & Chunk Staging
- Inspect granular side-by-side or unified colored diffs proposed by AI before writing to disk.
- Approve or reject specific chunks with a single tap.

### 5. 🛡️ 100% BYOK Privacy & Keystore Security
- Hardware-backed **Android Keystore** encryption for all API keys.
- Direct-to-provider networking via OkHttp (no third-party telemetry, proxy, or data relay).
- Supports:
  - **Anthropic** (`claude-3-7-sonnet`, `claude-3-5-sonnet`)
  - **OpenAI** (`gpt-4o`, `o3-mini`, `o1`)
  - **Google Gemini** (`gemini-2.0-flash`, `gemini-1.5-pro`)
  - **OpenRouter & OpenAI-Compatible Custom Endpoints** (DeepSeek, Groq, Ollama, vLLM)

### 6. ⚔️ Daily Coding Challenges & Duel Arena (Beta)
- **Daily Challenges & Streaks:** Interactive Home Daily Challenges folder card (Two-Sum, Palindrome Check, FizzBuzz) with automated on-device test evaluation, difficulty points, and streak tracking.
- **Duel Arena (`BETA`) & LAN Multiplayer:** Home Duel Bento card and full Arena screen featuring live coding/logic games, local **Wi-Fi Hotspot LAN** host/join multiplayer, and unmocked stats & rankings.

### 7. ⚙️ Bento Settings Hub & Glance Widget
- **Bento Settings & Profile:** Expandable panels for AI & Models (OpenRouter Free/Paid/All filtering), Local Sandbox downloads, Appearance, Onboarding Flow, and User Profile.
- **Android Glance Homescreen Widget:** Track recent projects, prompt the agent instantly, or jump directly into active files right from your Android launcher.

---

## 🏗️ Architecture

```mermaid
flowchart TB
    subgraph UI ["User Interface (Jetpack Compose)"]
        ChatScreen["Agent Chat & Plan UI"]
        EditorScreen["Sora Code Editor"]
        DiffScreen["Visual Diff Reviewer"]
        TerminalScreen["Interactive Terminal (C++ PTY)"]
        ArenaScreen["Duel Arena & Daily Challenges"]
        Widget["Android Glance Widget"]
    end

    subgraph Harness ["Agent Harness & Core Loop"]
        Orchestrator["Agent Orchestration Loop"]
        ContextManager["Session & Context Window Manager"]
        ToolRegistry["Tool Call Schema & Dispatcher"]
        ApprovalGate["Tool Permission Gate (Auto/Manual)"]
    end

    subgraph Providers ["Direct LLM Provider Adapters (BYOK)"]
        Anthropic["Anthropic API"]
        OpenAI["OpenAI API"]
        Gemini["Google Gemini API"]
        OpenRouter["OpenRouter / Custom Endpoints"]
    end

    subgraph LocalSystem ["Local Android System"]
        Bionic["Bionic 16 KB Runtimes & PTY"]
        SAF["Storage Access Framework (SAF)"]
        Keystore["Android Keystore (Encrypted Keys)"]
        JGit["JGit Native Git Engine"]
    end

    UI --> Harness
    Harness --> ApprovalGate
    ApprovalGate --> ToolRegistry
    ToolRegistry --> Bionic
    ToolRegistry --> SAF
    ToolRegistry --> JGit
    Orchestrator --> ContextManager
    Orchestrator <--> Providers
    Harness -. Secure Keys .-> Keystore
```

---

## 🧰 Built-in Agent Tools

Klix Code provides a unified tool interface across all supported LLM providers:

| Tool | Description | Safety Level |
|---|---|:---:|
| `read_file` | Read line-ranges or entire files from the workspace | 🟢 Safe |
| `write_file` | Create or overwrite workspace files | 🟡 Approval Required |
| `edit_patch` | Precise surgical file edits using search & replace blocks | 🟡 Approval Required |
| `run_command` | Execute shell commands inside the Bionic 16 KB sandbox | 🔴 Explicit Approval |
| `grep_search` | Ripgrep-grade regex file and pattern searching | 🟢 Safe |
| `list_dir` | Explore workspace directory hierarchy and file metadata | 🟢 Safe |
| `git_status` | View staged, unstaged, and untracked file status | 🟢 Safe |
| `git_diff` | Generate unified diffs of workspace modifications | 🟢 Safe |
| `git_commit` | Commit staged changes with conventional messages | 🟡 Approval Required |

---

## 🚀 Getting Started

### 1. Download & Install
Grab the latest release APK directly from our releases or website:
- **Direct APK:** [Download Klix Code v0.6.1](https://klixcode.vercel.app/klix-code-v0.6.1.apk) (`27.7 MB`, ARM64)
- **SHA-256:** `f74498d4fd16ac2178f5c60f069e9bd6da8cc9c37786de91e743698b22c5be2a`
- **Official Web:** [https://klixcode.vercel.app](https://klixcode.vercel.app/)

> *Minimum Requirement:* Android 8.0 (API 26) or higher. Recommended: 4GB+ RAM.

### 2. Configure Your Model Provider (BYOK)
1. Open **Klix Code**.
2. Tap the **Settings (⚙️)** icon in the top right.
3. Select your provider (**Anthropic**, **OpenAI**, **Gemini**, or **Custom/OpenRouter**).
4. Paste your API key. Keys are instantly encrypted inside the on-device **Android Keystore**.

### 3. Open Sandbox Workspace
1. Select or create a workspace under **Recent Workspaces** on the home screen.
2. Access the isolated native Linux `/workspace` environment directly on-device.
3. Use the terminal, pre-configured toolchains (Node.js, Python, Git, C/C++), and prompt the AI agent to write features, diagnose bugs, or build apps!

---

## 🛠️ Building from Source

### Prerequisites
- **Android Studio Ladybug (2024.2+)** or newer
- **JDK 17** or **JDK 21**
- **Android SDK 35** (Platform tools + NDK installed)

### Build Instructions

```bash
# 1. Clone the repository
git clone https://github.com/NeuroKaran/klix_code.git
cd klix_code

# 2. Check Android SDK configuration
# Ensure local.properties points to your Android SDK:
# sdk.dir=/path/to/Android/sdk

# 3. Build debug APK
./gradlew assembleDebug

# 4. Install onto connected Android device or emulator
adb install app/build/outputs/apk/debug/app-debug.apk
```

---

## 🔒 Security & 100% BYOK Privacy

- **No Intermediate Relay:** Your source code, file structures, and prompts are transmitted solely to the AI provider endpoint you explicitly configured.
- **Zero Third-Party Telemetry:** No user analytics, no session replay scripts, and no data harvesting trackers.
- **Hardware-Backed Keystore:** API keys and credentials are never stored in plaintext SharedPreferences or SQLite databases.
- **Scoped Storage Access:** Operates strictly within user-granted directories via Android's modern Storage Access Framework (SAF).

---

## 🗺️ Roadmap

- [x] Autonomous ReAct Agent Loop & Expanding Multi-Line Composer
- [x] Bionic 16 KB Native Runtimes (`python3`, `dash`, on-demand `node` & `clang`) + Native C++ PTY
- [x] Rosemoe Sora Editor Integration
- [x] Granular Unified Diff Review
- [x] Direct Anthropic, OpenAI, Gemini, and OpenRouter integration
- [x] Daily Coding Challenges, Streaks & Duel Arena (Beta) with Wi-Fi Hotspot LAN Multiplayer
- [x] Android Glance Home Screen Quick Widget
- [ ] SSH & Remote Target Execution Tier
- [ ] Android 16 Native Linux Microdroid VM support
- [ ] Language Server Protocol (LSP) diagnostics & completion over stdio
- [ ] F-Droid official packaging and repository listing

---

## 🤝 Contributing

Contributions, bug reports, and suggestions are welcome!
1. Fork the repo (`https://github.com/NeuroKaran/klix_code/fork`)
2. Create your feature branch (`git checkout -b feature/amazing-feature`)
3. Commit your changes (`git commit -m 'feat: Add amazing feature'`)
4. Push to the branch (`git push origin feature/amazing-feature`)
5. Open a Pull Request

---

## 📄 License

Distributed under the **MIT License**. See `LICENSE` for more information.

---

<div align="center">
  <sub>Built with ❤️ by <a href="https://github.com/NeuroKaran">Karan</a>. Powered by Kotlin, Compose & Open Source.</sub>
</div>
