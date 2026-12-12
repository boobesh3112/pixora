<div align="center">

<!-- Animated Waving Hero Banner -->
<img src="https://capsule-render.vercel.app/api?type=waving&amp;color=0:2563EB,50:4F46E5,100:8B5CF6&amp;height=250&amp;section=header&amp;text=PIXORA&amp;fontSize=76&amp;fontColor=ffffff&amp;fontAlignY=36&amp;desc=Your%20Products%2C%20One%20Tap%20Away.&amp;descSize=22&amp;descAlignY=58&amp;animation=fadeIn" width="100%" alt="PIXORA Animated Hero Banner" />

<!-- Multi-Line Blurred-Style Typing Tagline Animation -->
<a href="https://github.com/boobesh3112">
  <img src="https://readme-typing-svg.demolab.com?font=Plus+Jakarta+Sans&amp;weight=600&amp;size=22&amp;duration=2800&amp;pause=900&amp;color=6366F1&amp;center=true&amp;vCenter=true&amp;multiline=true&amp;repeat=true&amp;width=780&amp;height=75&amp;lines=Your+Products%2C+One+Tap+Away.;100%25+Offline+Product+Catalogue+%26+Multi-Image+Sharing;AES-256-GCM+Encrypted+Backups+%E2%80%A2+240+FPS+Fluid+Compose+UI" alt="PIXORA Typing Animation" />
</a>

<br/>

<!-- Tech & Architecture Badges -->
<p align="center">
  <img src="https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?style=for-the-badge&amp;logo=android&amp;logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Language-Kotlin-7F52FF?style=for-the-badge&amp;logo=kotlin&amp;logoColor=white" alt="Kotlin" />
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose%20M3-4285F4?style=for-the-badge&amp;logo=jetpackcompose&amp;logoColor=white" alt="Jetpack Compose Material 3" />
  <img src="https://img.shields.io/badge/Database-Room%20Offline-4F46E5?style=for-the-badge&amp;logo=sqlite&amp;logoColor=white" alt="Room Offline" />
  <img src="https://img.shields.io/badge/Security-AES--256--GCM%20(.pxb)-8B5CF6?style=for-the-badge&amp;logo=letsencrypt&amp;logoColor=white" alt="AES-256-GCM" />
  <img src="https://img.shields.io/badge/Motion-240%20FPS%20Fluid-2563EB?style=for-the-badge&amp;logo=framer&amp;logoColor=white" alt="240 FPS Fluid Motion" />
</p>

<!-- Quick Jump Navigation Pills -->
<p align="center">
  <a href="#-core-workflow"><strong>Workflow</strong></a> &nbsp;•&nbsp;
  <a href="#-feature-cards"><strong>Features</strong></a> &nbsp;•&nbsp;
  <a href="#-motion--240-fps-choreography"><strong>240 FPS Motion</strong></a> &nbsp;•&nbsp;
  <a href="#-architecture--data-flow"><strong>Architecture</strong></a> &nbsp;•&nbsp;
  <a href="#-aes-256-pxb-security"><strong>.pxb Security</strong></a> &nbsp;•&nbsp;
  <a href="#-developer"><strong>Developer</strong></a>
</p>

</div>

<!-- Animated Gradient Divider -->
<img src="https://capsule-render.vercel.app/api?type=rect&amp;color=0:2563EB,50:6366F1,100:8B5CF6&amp;height=4" width="100%" alt="Gradient Divider" />

## ✨ Overview

**PIXORA** is a native, **100% offline Android business utility** designed for small-business owners who need to organize product photos and share selected catalogues with customers in seconds—without accounts, cloud sync, pricing clutter, or checkout friction.

> **Core Promise:** Add a product once. Find it anytime offline. Share multiple images in one tap.

<br/>

## 🔄 Core Workflow

<div align="center">

<img src="https://readme-typing-svg.demolab.com?font=JetBrains+Mono&amp;weight=600&amp;size=16&amp;duration=3200&amp;pause=1000&amp;color=3B82F6&amp;center=true&amp;vCenter=true&amp;width=820&amp;height=40&amp;lines=1.+Add+Product+%E2%9E%94+2.+Browse+%26+Filter+%E2%9E%94+3.+Select+Cart+%E2%9E%94+4.+Share+via+Android+Sharesheet" alt="Workflow Pipeline" />

<table>
  <tr>
    <td align="center" width="20%">
      <h3>📸</h3>
      <strong>1. Add Once</strong><br/>
      <sub>Single-screen form: Photo, Product Name, Colour &amp; Optional Category.</sub>
    </td>
    <td align="center" width="20%">
      <h3>🔍</h3>
      <strong>2. Browse Fast</strong><br/>
      <sub>2-column grid with instant case-insensitive name &amp; colour search.</sub>
    </td>
    <td align="center" width="20%">
      <h3>🛒</h3>
      <strong>3. Pick Items</strong><br/>
      <sub>Tap cards directly to add/remove items into a persistent share cart.</sub>
    </td>
    <td align="center" width="20%">
      <h3>👤</h3>
      <strong>4. Review</strong><br/>
      <sub>Preview original-quality photos &amp; add optional local customer notes.</sub>
    </td>
    <td align="center" width="20%">
      <h3>🚀</h3>
      <strong>5. Share</strong><br/>
      <sub>Send all photos together via WhatsApp, Telegram, Gmail &amp; Sharesheet.</sub>
    </td>
  </tr>
</table>

</div>

<!-- Animated Gradient Divider -->
<img src="https://capsule-render.vercel.app/api?type=rect&amp;color=0:8B5CF6,50:4F46E5,100:2563EB&amp;height=4" width="100%" alt="Gradient Divider" />

## 🎴 Feature Cards

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>🗂️ Offline-First Product Catalogue</h3>
      <ul>
        <li><strong>Zero Internet Required:</strong> Full Room database + app-managed internal image storage (<code>filesDir/pixora_images/</code>).</li>
        <li><strong>Fast Grid Thumbnails:</strong> Automatic aspect-preserving thumbnails keep scrolling silky smooth on large catalogues.</li>
        <li><strong>Smart Filtering:</strong> Instant search across product names and colours plus horizontal category chips.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>📤 Multi-Image Android Sharesheet</h3>
      <ul>
        <li><strong>Secure <code>content://</code> URIs:</strong> Powered by <code>FileProvider</code> with <code>ClipData</code> and temporary read permissions.</li>
        <li><strong>Batch Sharing:</strong> Uses <code>ACTION_SEND_MULTIPLE</code> to pass original-quality images to WhatsApp, Telegram, or Email.</li>
        <li><strong>Honest Share History:</strong> Logs local share initiations without falsely claiming message delivery.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🔐 AES-256 Encrypted <code>.pxb</code> Backups</h3>
      <ul>
        <li><strong>Custom Binary Format:</strong> Exports portable <code>.pxb</code> archives with <code>PXB1</code> magic header validation.</li>
        <li><strong>Authenticated Encryption:</strong> <code>AES/GCM/NoPadding</code> + <code>PBKDF2WithHmacSHA256</code> (100,000 iterations) rejects wrong passwords cleanly.</li>
        <li><strong>Atomic Restore:</strong> Staged extraction and transaction swap protect existing data from corrupted files.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>📊 Category Storage Manager &amp; Pie Chart</h3>
      <ul>
        <li><strong>Interactive Donut Chart:</strong> Custom Compose <code>Canvas</code> chart with smooth sweep fill-in animations.</li>
        <li><strong>Category Breakdown:</strong> Computes real on-disk byte usage across categories, uncategorized items, and profile assets.</li>
        <li><strong>Tap-to-Inspect Slices:</strong> Selecting any slice expands it radially and updates the center storage readout.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>🎨 Dual Light &amp; Obsidian Dark Themes</h3>
      <ul>
        <li><strong>Living Welcome Card:</strong> Dynamic time-of-day gradient palettes (Morning, Afternoon, Evening, Night) with gentle wave motion.</li>
        <li><strong>Local Business Profile:</strong> Custom owner photo, business logo badge, and offline profile card in Settings.</li>
        <li><strong>Floating Toast System:</strong> Non-blocking pill notifications with quick <em>View Cart</em> and <em>Undo</em> actions.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>🔊 Tactile Sound &amp; Universal Delete Guards</h3>
      <ul>
        <li><strong>Low-Latency <code>SoundPool</code>:</strong> Subtle audio feedback for cart, save, share, and error states that respects system silent mode.</li>
        <li><strong>Settings Audio Toggle:</strong> One-tap switch persisted via Jetpack DataStore.</li>
        <li><strong>Universal Safety Warnings:</strong> Every delete/clear action requires an explicit Material 3 confirmation dialog.</li>
      </ul>
    </td>
  </tr>
</table>

<!-- Animated Gradient Divider -->
<img src="https://capsule-render.vercel.app/api?type=rect&amp;color=0:2563EB,50:6366F1,100:8B5CF6&amp;height=4" width="100%" alt="Gradient Divider" />

## ⚡ Motion & 240 FPS Choreography

Every transition in PIXORA is engineered to run on GPU `graphicsLayer` and `drawBehind` phases—avoiding layout recomposition passes for ultra-fluid high-refresh-rate performance:

| Component | Motion & Transition Spec | Technical Implementation |
| :--- | :--- | :--- |
| **Splash Screen** | Blurred left-to-right `PIXORA` sweep (`14dp → 0dp`) followed by sequential blurred typing tagline | Coordinated `Animatable` choreography + `compatBlur()` (`API 31+`) |
| **Onboarding Flow** | Horizontal card parallax (`±24dp`), elastic morphing page pill dots & ambient glow | `HorizontalPager` offset interpolation in `Modifier.graphicsLayer` |
| **Bottom Nav & Theme Pill** | Shared spring-driven indicator capsule gliding smoothly between tabs and theme options | `spring(dampingRatio = 0.78f, stiffness = 380f)` |
| **Cart Count Bubbles** | Tactile spring bounce (`1.0f → 1.28f → 1.0f`) with vertical digit roll transitions | `AnimatedContent` + spring scale transform |
| **Screen Transitions** | Quintic ease-out directional slides (`CubicBezierEasing(0.22f, 1f, 0.36f, 1f)`) with depth parallax | Unified `NavHost` enter/exit transitions & hoisted shared FAB |
| **Welcome Gradient Card** | Time-reactive color shifting (Morning / Afternoon / Evening / Night) + subtle floating glass orb | `rememberInfiniteTransition` + `animateColorAsState` |

<!-- Animated Gradient Divider -->
<img src="https://capsule-render.vercel.app/api?type=rect&amp;color=0:8B5CF6,50:4F46E5,100:2563EB&amp;height=4" width="100%" alt="Gradient Divider" />

## 🏗️ Architecture & Data Flow

```mermaid
flowchart LR
    subgraph UI["Jetpack Compose UI (Material 3 • Light & Dark)"]
        A[Home & Welcome Card]
        B[Add / Edit Product]
        C[Persistent Cart]
        D[Ready to Share]
        E[Storage Pie Chart & Backup]
    end

    subgraph Domain["ViewModels & Managers"]
        VM[StateFlow ViewModels]
        IMG[ImageStorageManager]
        SHR[ImageShareManager]
        CRY[BackupCryptoManager]
        SFX[SoundEffectManager]
    end

    subgraph Storage["100% Offline Local Storage"]
        DB[(Room SQLite DB)]
        FS[(Internal filesDir\nImages & Thumbs)]
        DS[(DataStore\nTheme & Profile)]
        FP[Android FileProvider\ncontent:// URIs]
    end

    A & B & C & D & E --> VM
    VM --> DB & DS
    VM --> IMG --> FS
    VM --> SHR --> FP
    VM --> CRY
    VM --> SFX
    FP -->|ACTION_SEND_MULTIPLE| EXT[WhatsApp / Telegram / Gmail / Sharesheet]

    style UI fill:#1E293B,stroke:#6366F1,stroke-width:2px,color:#F8FAFC
    style Domain fill:#162032,stroke:#8B5CF6,stroke-width:2px,color:#F8FAFC
    style Storage fill:#0F172A,stroke:#3B82F6,stroke-width:2px,color:#F8FAFC
    style EXT fill:#312E81,stroke:#A78BFA,stroke-width:2px,color:#FFFFFF
```

<details>
<summary><strong>📂 Click to expand Project Structure & Architecture Layers</strong></summary>
<br/>

```text
app/src/main/java/com/pixora/app/
├── PixoraApp.kt                  # Application entry & dependency container
├── MainActivity.kt               # Edge-to-edge host & pre-warmed startup route
├── core/
│   ├── audio/                    # SoundPool manager & silent-mode aware SFX
│   ├── backup/                   # AES-256-GCM crypto & .pxb archive manager
│   ├── components/               # Fluid BottomBar, TopBars, CartBubbles, Toasts, DeleteDialogs
│   ├── design/                   # Stitch Color tokens, Dual Themes, Type, Gradients
│   ├── navigation/               # 240fps-curved NavHost & route definitions
│   ├── sharing/                  # Secure FileProvider & ACTION_SEND_MULTIPLE builder
│   └── storage/                  # Thread-safe image copy, thumbnailer & disk calculator
├── data/
│   ├── local/                    # Room Database, Entities, DAOs & TypeConverters
│   └── repository/               # Reactive Flow repositories (Product, Category, Cart, History)
└── feature/
    ├── splash/                   # Blurred wordmark & typing tagline splash screen
    ├── onboarding/               # Parallax 3-slide onboarding carousel
    ├── profile/                  # Local owner & business logo setup
    ├── home/                     # Dynamic Welcome Card, Search, Category Chips & Grid
    ├── productdetails/           # Full-res preview, favorite, edit & delete guard
    ├── addproduct/               # Single-screen Add/Edit product + Photo Picker
    ├── categories/               # Category CRUD with live counts & safe unlink
    ├── cart/                     # Persistent selection review & Select All/Deselect All
    ├── sharing/                  # Pre-share image strip & optional customer details
    ├── history/                  # Chronological local share initiation log
    ├── storage/                  # Animated category-wise Donut/Pie Chart storage manager
    ├── favorites/                # Quick-access favorite products grid
    └── settings/                 # Profile card, theme switcher, SFX toggle & developer info
```

</details>

<details>
<summary><strong>🔐 Click to expand AES-256-GCM <code>.pxb</code> Encrypted Backup Specification</strong></summary>
<br/>

```mermaid
sequenceDiagram
    actor Owner as Business Owner
    participant UI as Backup & Restore UI
    participant Crypto as BackupCryptoManager
    participant Disk as Internal Storage & Room

    Owner->>UI: Tap "Create Backup (.pxb)" + Enter Password
    UI->>Disk: Collect manifest.json, images/ & profile/
    Disk-->>Crypto: Inner ZIP byte stream
    Note over Crypto: Generate 16B Salt + 12B IV (SecureRandom)<br/>Derive 256-bit Key via PBKDF2WithHmacSHA256 (100k iter)
    Crypto->>Crypto: Encrypt with AES/GCM/NoPadding (128-bit auth tag)
    Crypto-->>Owner: Write [PXB1][Salt][IV][Ciphertext+Tag] via SAF
    Note over Crypto: Zero-fill password CharArray & key bytes in finally block
```

- **Header Magic:** `PXB1` (4 bytes) — rejects non-PIXORA files before decryption begins.
- **Salt & IV:** 16-byte random salt + 12-byte random GCM nonce generated per export.
- **Authenticated Integrity:** `AEADBadTagException` immediately detects wrong passwords or tampered archives without touching the active Room database.

</details>

<details>
<summary><strong>🛠️ Click to expand Build & APK Generation Commands</strong></summary>
<br/>

```bash
# Run all automated unit tests (Crypto, Catalogue/Cart logic, Share Intent builder)
./gradlew testDebugUnitTest

# Build Debug APK for testing
./gradlew assembleDebug

# Build Minified & Resource-Shrunk Release APK
./gradlew assembleRelease
```

</details>

<!-- Animated Gradient Divider -->
<img src="https://capsule-render.vercel.app/api?type=rect&amp;color=0:2563EB,50:6366F1,100:8B5CF6&amp;height=4" width="100%" alt="Gradient Divider" />

## 👨‍💻 Developer

<div align="center">

<table>
  <tr>
    <td align="center" width="520">
      <br/>
      <img src="https://img.shields.io/badge/DEVELOPER-PIXORA-6366F1?style=flat-square" alt="Developer Badge" />
      <h2>Boobesh J</h2>
      <p><strong>AI &amp; DS Engineer</strong> &nbsp;•&nbsp; Native Android &amp; Full-Stack Developer</p>
      <p>
        <a href="https://github.com/boobesh3112">
          <img src="https://img.shields.io/badge/GitHub-boobesh3112-1E293B?style=for-the-badge&amp;logo=github&amp;logoColor=white" alt="GitHub - Boobesh J" />
        </a>
        &nbsp;&nbsp;
        <a href="https://linktr.ee/boobesh">
          <img src="https://img.shields.io/badge/LinkTree-boobesh-10B981?style=for-the-badge&amp;logo=linktree&amp;logoColor=white" alt="LinkTree - Boobesh J" />
        </a>
      </p>
      <sub>Built with Kotlin, Jetpack Compose &amp; Material 3 — 100% Offline, Privacy-First.</sub>
      <br/><br/>
    </td>
  </tr>
</table>

<!-- Animated Waving Footer Banner -->
<img src="https://capsule-render.vercel.app/api?type=waving&amp;color=0:8B5CF6,50:4F46E5,100:2563EB&amp;height=130&amp;section=footer" width="100%" alt="PIXORA Animated Footer" />

</div>
