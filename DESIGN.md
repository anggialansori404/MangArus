# Laju — speedtest app design brief (v1 mockup, awaiting approval)

Working name: **Laju** (placeholder, user may rename).
Date: 2026-12-17. Status: mockup only, no build started.

## Visual thesis
A measuring instrument, not an Ookla clone. No circular gauge, no dark neon.
The authored moment is the live throughput **trace** (oscilloscope-style):
the user watches the measurement happen, ramp and plateau included, which is
also the honesty story of the app. Everything else stays quiet: hairline
spec rows instead of card soup, one primary action per screen.

## Tokens
- Background: cool instrument paper `#EDF1EF`
- Panel: `#FAFCFB`, hairline `#CBD6D2`
- Ink: petrol `#142A30`, muted `#5C6E72`
- Download accent: signal orange `#E85D1F`
- Upload accent: teal `#0E7C7B`
- Type: display sans for the big number (tabular feel), regular sans for UI,
  mono only for small measured values (ms, seconds). Indonesian decimal comma.
- UI language: Indonesian (bilingual ID/EN later, like MangDrive).

## Screens (mockup v1 sheet)
1. **Siap** — network + server spec strip, empty trace panel, last result,
   data-usage warning, one "Mulai tes" button, phase rail (Ping/Unduh/Unggah).
2. **Mengukur** — phase + elapsed, huge live number, live trace, ping/jitter/
   loaded latency, "Berhenti".
3. **Hasil** — download dominant, upload second, latency row, plain-language
   verdict, "Tes lagi" + "Bagikan".

Sample numbers are placeholders modelled on a 300 Mbps IndiHome line.

## Measurement plan (from feasibility discussion)
- v1 prototype against Cloudflare speed-test endpoints (Jakarta PoP),
  validated against Ookla/Cloudflare web on the user's line (target ±10%).
- Multi-stream parallel download/upload, warm-up discarded, median reported.
- Ping/jitter via timed requests (Android restricts ICMP); loaded latency
  measured during transfer for bufferbloat.
- Later decision: own LibreSpeed/OpenSpeedTest server vs staying on
  Cloudflare; iperf3 mode only if it becomes a BPR diagnostics tool.

## Open questions for user
- Name: Laju, or Mang-branded (MangLaju / MangSpeed)?
- Standalone app, or a tool inside NetKit?
- Dark mode in v1 or light only?
- History screen design (next mockup round if direction approved).

## v2 (2026-12-17, user direction: "More like MangDrive M3")
Revised to MangDrive's M3 Expressive language, same tokens as
`mangdrive/DESIGN.md`: sage-cream background `#EFF2E4`, surface cards 28dp,
moss primary `#3F6212`, lime primaryContainer `#D7EABD`, scalloped icon
holders, tonal chips, wavy progress (testing screen), double-hump bottom
nav with centre FAB seated in the dip (Mulai / Stop / Lagi per state),
destinations Tes + Riwayat. Trace kept as the authored moment, now in moss.
Seed-color appearance + dark/pure-black derived like MangDrive if built.
Mockup: `laju-mockup-v2-m3-sheet.png`. Awaiting approval.

## v3 pivot (2026-12-17, user direction)
Speedtest demoted to an extra feature. Main feature = **net speed meter +
usage**: live speed in status bar, persistent notification, home-screen
widgets, Wi-Fi vs mobile data usage focus.
- Screen 1 Pantau: current speed hero, today Wi-Fi/mobile split, hourly
  graph, mobile quota remaining (wavy progress). Nav: Pantau / centre FAB
  Tes (speedtest) / Riwayat.
- Screen 2: notification shade - status-bar speed pill, expanded persistent
  notification (today usage, mini trace, actions Tes/Jeda/Pengaturan).
- Screen 3: widgets (4x2 live speed+today, 2x2 quota, 2x2 last speedtest)
  + meter toggles (status bar number, persistent notification,
  screen-on-only).
Mockup: `laju-mockup-v3-netmeter-sheet.png`. Awaiting approval.

### Android feasibility notes (honest constraints)
- Status-bar number = persistent notification's small icon rendered as a
  bitmap of the speed (standard trick; Android gives no direct status-bar
  text API). Needs foreground service + notification permission (13+).
- Live speed: TrafficStats total Rx/Tx deltas polled ~1s; pause when
  screen off to save battery.
- Wi-Fi vs mobile history + per-app usage: NetworkStatsManager, requires
  Usage Access permission (PACKAGE_USAGE_STATS) granted in Settings.
- Widgets: AppWidget + Glance; live updates pushed from the service via
  RemoteViews (system periodic update floor is 30 min, service push is
  the workaround, throttled to ~1s only while visible).
- Quota: manual plan size + reset date; alerts at thresholds.

## v4 alternatives (2026-12-17, user: simple notification, non-MangDrive options)
Notification simplified across all directions: two lines only
(speed now; today Wi-Fi/data), no trace, no action buttons.
Four dashboard directions on one sheet (`laju-mockup-v4-alternatives-sheet.png`):
A Instrument (v1 lineage, petrol/orange/teal, trace, hairlines),
B Dark telemetry (arc gauge, cyan/amber on near-black blue),
C Pop sticker (yellow, thick borders, offset shadows, color blocks),
D Swiss minimal (white, black, one red rule, table rows).
Awaiting user pick; MangDrive M3 (v3) remains a candidate too.

## v5 minimalist Material (2026-12-17, user: none of A-D clicked; minimalist + Material)
Baseline Material 3, deliberately NOT MangDrive expressive: white background,
Google-blue primary `#0B57D0`, primaryContainer `#D3E3FD`, teal secondary for
mobile data, light-weight display numerals, standard NavigationBar with pill
indicator (Pantau/Riwayat/Pengaturan), tonal chips, thin progress/sparkline,
no cards on Pantau (list rows + whitespace), simple two-line notification.
Screens: Pantau, Riwayat (7-day stacked Wi-Fi/data bars + per-app rows),
Tes kecepatan (thin arc, phase chips). Speedtest stays secondary (tonal
button on Pantau). Mockup: `laju-mockup-v5-minimal-material-sheet.png`.
Awaiting approval.

## v6 dark Material (2026-12-17, user pick)
Same layout as v5, M3 dark scheme: background `#131314`, surface `#1E1F20`,
primary `#A8C7FA`, primaryContainer `#0842A0`, teal secondary `#7FC8BC`.
Mockup: `laju-mockup-v6-dark-material-sheet.png`. Awaiting approval.
If built: follow system theme (light v5 / dark v6) unless user wants dark-only.

## v7 chart alternatives (2026-12-17, user: bar chart kurang)
Riwayat chart options in v6 dark Material: A stacked area, B two lines,
C horizontal daily rows, D hourly dot heatmap (7x24).
Mockup: `laju-mockup-v7-chart-alternatives-sheet.png`. Awaiting pick.

## v8 full mockup (2026-12-17, user pick: dua garis)
Full set in v6 dark minimalist Material with two-line Riwayat chart:
1 Pantau, 2 Riwayat (dua garis + per-app), 3 Tes kecepatan,
4 Pengaturan (meter toggles, quota/theme, usage-access permission),
5 Widget (4x2 live, 2x2 quota, 2x2 last test), 6 simple notification shade.
Mockup: `laju-mockup-v8-full-dark-material-sheet.png`. Awaiting user check.

## v9 status bar (2026-12-17, user correction)
Status-bar speed is plain text with down/up icons, NO pill:
`▼ 4,8  ▲ 0,6` next to the clock. Applied to all six surfaces.
Mockup: `laju-mockup-v9-statusbar-text-sheet.png`.
Implementation note: Android small-icon bitmap is system-tinted monochrome,
so real arrows/numbers will render in the status-bar foreground colour;
two numbers are wide and some OEMs may crop — offer turun-saja option.

## v10 status-bar alternatives (2026-12-17, user: v9 not right either)
Zoomed strips: A turun saja, B angka dulu rapat, C dua baris bertumpuk,
D dengan satuan, E panah garis tipis, F di kanan dekat sinyal.
Note: F is not actually placeable — Android puts app notification icons
on the left; right side is system-only. Mockup:
`laju-mockup-v10-statusbar-alternatives-sheet.png`. Awaiting pick.

## v11 dynamic indicator (2026-12-17, user pick: A dynamic)
Status bar shows ONE number with arrow of the dominant direction:
download-heavy -> `▼ 4,8`, upload-heavy -> `▲ 12,3`. Number is the
dominant direction's speed. Anti-flicker hysteresis: flip only when the
other direction exceeds current by >20% sustained 2 s. Idle shows `▼ 0,0`.
Mockup: `laju-mockup-v11-dynamic-indicator-sheet.png`.

## v12 balanced icon (2026-12-17, user: merged up/down round icon when balanced)
Balanced state gets its own merged round icon; number shows combined total.
Balanced = ratio within 0.8-1.25 and both directions >0.5 Mbps.
Variants: A circle outline side-by-side triangles, B filled circle
up-over-down cutouts, C sync chasing arrows, D circle vertical line arrows.
Mockup: `laju-mockup-v12-balanced-icon-sheet.png`. Awaiting pick.

## v13 FINAL design lock (2026-12-17)
User locked: dark minimalist Material (v6/v8 layout), two-line Riwayat
chart, simple two-line notification, dynamic single status-bar indicator
(dominant direction arrow + its speed, hysteresis >20%/2s), balanced state
= filled disc with up/down cutouts (v12 B) + combined total, idle `▼ 0,0`.
Mockup: `laju-mockup-v13-final-sheet.png`. Next: build prototype on approval.

## v14 dual theme + smaller indicator + stack decision (2026-12-17)
User: status icon/text smaller; dual theme; background must not eat power;
asked about Rust for RAM saving.
- Indicator shrunk (~80%: 14px triangle, 22sp text at mockup scale).
- Dual theme: light v5 / dark v6, follow system + manual override.
- Battery design: TrafficStats poll 1s ONLY while screen on; pause on
  screen-off (receiver), no wakelock; notification/icon redraw only when
  displayed value changes; widget RemoteViews throttled (change-bucket /
  2-5s); NetworkStatsManager queries cached (today totals refresh on open
  + hourly), never per-second; foreground service type specialUse/dataSync
  with minimal work; Doze-friendly.
- Stack: Kotlin native. Rust rejected for this app: status-bar icon,
  foreground service, widget RemoteViews, NetworkStatsManager are all
  Android platform APIs needing Kotlin/Java anyway; Tauri/Dioxus add
  WebView RAM + startup cost, opposite of the goal. UI Compose (MangDrive
  stack) or plain Views for lightest RAM; service plain Kotlin, no Compose
  in service path, minimal allocations. RAM target: service <15MB PSS.
Mockup: `laju-mockup-v14-dual-theme-sheet.png`.

## v15 navbar alternatives (2026-12-17, user: navbar rework)
A floating pill, B centre FAB Tes, C expanding pill active-label,
D text-only + dot, E icon-only compact, F segmented no bottom nav.
Mockup: `laju-mockup-v15-navbar-alternatives-sheet.png`. Awaiting pick.
Note B elevates speedtest to primary, against the meter-first concept.

## v16 full design (2026-12-17, user pick: pill melebar; no AI slop)
Expanding-pill navbar across Pantau/Riwayat/Pengaturan (active icon+label,
others icon-only, animated width in Compose). Tes is a focused sub-screen
without navbar. Smaller dynamic status indicator, dual theme (Ikuti sistem
default), two-line chart, simple notification, widget set.
No-slop pass: one focal number per screen, no gradients/glow/glass,
no decorative cards on Pantau (proximity + hairlines), accent only for
state (active pill, download) and teal only for mobile-data meaning,
every control maps to a real setting/destination, honest placeholder data.
Mockup: `laju-mockup-v16-full-expanding-pill-sheet.png`. Awaiting approval to build.

## v17 onboarding (2026-12-17)
First-open flow, 4 screens: Selamat datang (disc logo, 3 honest points) ->
1/3 Izin notifikasi (preview of simple notification, skip allowed) ->
2/3 Akses penggunaan (why, 3 steps to Settings, degraded-mode note) ->
3/3 Jalan di latar (vivo autostart/battery, screen-on-only toggle).
Behaviour: shown once; each step skippable; permission state rechecked on
resume from Settings and auto-advances when granted; skipped permissions
surface as a quiet banner in Pengaturan, never a blocking dialog.
Mockup: `laju-mockup-v17-onboarding-sheet.png`.

## v18 onboarding revised (2026-12-17, user: more attractive)
Hero panel with disc + status-bar preview strip + live trace on welcome;
icon circles per permission; shade preview card; two-line chart preview
card; setting rows as surface cards with icons. Still no gradients/glow;
visuals are previews of the real surfaces, not decoration.
Mockup: `laju-mockup-v18-onboarding-revised-sheet.png`.

## v19 name + icon (2026-12-17)
Name candidates: MangArus (recommended: Mang family + arus=traffic flow),
Arus (standalone), MangMeter (descriptive), Deras, Lintas, MangNet.
Play title pattern: "<Name>: Net Speed Meter" for search.
Icon variants: A disc gelap, B disc biru, C panah naik-turun, D jejak
kecepatan; small-size previews included. Mockup:
`laju-mockup-v19-app-icon-sheet.png`. Awaiting name + icon pick.

## v20 name locked + original icons (2026-12-17)
Name: **MangArus** (user pick). Icon must not resemble existing net-meter
apps (no gauge, no generic up/down arrows, no disc). Original variants:
A M panah (M monogram, teal down-arrow vertex, up-arrow right stem, blue),
B arus S berlawanan, C M jejak, D jam pasir arus.
Mockup: `mangarus-mockup-v20-icon-original-sheet.png`. Awaiting icon pick.
Note: originality is by construction (custom monogram geometry); no
trademark search performed.

## v21 icon identity (2026-12-17, user: firm identity with name)
A ligatur MA (M+A shared stem, teal wave crossbar, blue),
B M dua arus (blue down-stream + teal up-stream M),
C wordmark MANG/ARUS (triangle A, current underline),
D M terpotong arus (solid M cut by current wave + arrowhead).
Mockup: `mangarus-mockup-v21-icon-identity-sheet.png`. Awaiting pick.

## v22 icon D polished (2026-12-17, user pick D, polish)
Supersampled clean geometry, wave as smooth band polygon.
D1 blue/white/teal arrow (recommended), D2 dark, D3 no arrow, D4 low wave.
Mockup: `mangarus-mockup-v22-icon-d-polished-sheet.png`. Awaiting final pick.

## v23 icon professional sheet (2026-12-17, user: act as professional designer)
D refined on 8-unit grid, M inset for adaptive safe zone, arrow tip inside
safe-zone circle, single sine wave band, one teal accent. Sheet includes
construction grid, rationale, size ramp 192-32, dark/mono/no-arrow variants.
Mockup: `mangarus-mockup-v23-icon-professional-sheet.png`.

## v24 arrow fix (2026-12-17, user: arrow was cropped)
Arrowhead redrawn complete on top of the stem with a blue keyline
separating it from the white M; tip inside adaptive safe zone.
Mockup: `mangarus-mockup-v24-icon-arrow-fixed-sheet.png`.
