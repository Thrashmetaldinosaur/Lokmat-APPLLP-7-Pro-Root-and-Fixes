# APPLLP 7 Pro â€” fixes and development tracker

**Updated 22 November 2026 (current status and remaining priorities).** Reference device: `WP_C30_VP69_OLED`, Android 15, build `LOKMAT_APPLLP_7_PRO_C30_EN_V1.0_20260921`, Magisk 31.1, unlocked slot A. Historical entries below are retained as an audit trail; earlier "Next tasks" entries are **superseded** by this current-status section.

## V1.2 OTA - 18 December 2026

- The watch took the official OTA to `LOKMAT_APPLLP_7_PRO_C30_EN_V1.2_20261201` and now runs from **slot B**. Magisk 31.1 root and Vector kept working.
- The OTA replaced the OEM launcher (new swipe-down panel, renumbered resources). Modules with a V1.0-only firmware guard stopped working: the launcher/Fahrenheit/Wireless ADB module, the app drawer, and compact notifications. Light Doze stopped because it only allowed slot A.
- Restored for V1.2 and published in [Firmware-V1.2-20261201](Firmware-V1.2-20261201/README.md): launcher v6.2, app drawer v1.9.1, compact notifications v3.4, Light Doze v1.1, and the watch-face month fix.
- Repository reorganized: the original fixes moved to [Firmware-V1.0-20260921](Firmware-V1.0-20260921/README.md).
- Known on V1.2: the Emby live module's optional "open Android notifications from the bottom edge" hook fails to register, because V1.2 changed `GlobalWindowManager.onGestureTrigger`. That option is off by default, and the rest of the module loads.

## Current snapshot â€” 22 November 2026

**Newly completed:** [Glance Auto v1.2.2](Firmware-V1.0-20260921/Wrist-Raise-Clock-Auto-v1.2.2/README.md) is the current working wrist-raise clock. User verified 20% brightness prearming without a bright initial flash, power-button bypass, automatic 8.5-second display and sleep, media-guard behavior, and repeated screen cycles. Its exact installed APK and sanitized source were published. The exploratory Vector direct wake-gesture bridge was not installed or published; preserve the stable root/logcat implementation.

**Notification cleanup:** [Hide Glance notifications](Firmware-V1.0-20260921/Hide-Glance-Notifications/README.md) was verified user-working. Android System overlay-warning channel was retained with importance **None (0)** instead of disabled/deleted, because the channel otherwise reappeared. The separate Glance foreground-service card was snoozed for **365 days**; it can reappear on a service restart or when snooze expires. Neither fix changes the overlay permission or service. The notification task described below as "FIRST" is therefore complete **for Glance Auto**; suppress other notifications only on explicit evidence.

**Already working/preserve:** current app drawer/favorites v1.7; compact notification cards **v2** (v3 still experimental); Right-swipe *App Menu* setting; Light Doze ON / Deep Doze OFF; Vector/LSPosed; native brightness/DPI 182; Fahrenheit watchface/weather; Hark weather accuracy; native ReVanced fullscreen; disabled stock fitness apps; Pure Face watch face; rooted Magisk. Wake Cooldown Beta v3.1 is part of the working setupâ€”do not replace/retest without a concrete regression.

### QuickCenter widget-panel investigation â€” read-only, 22 November 2026

- **Architecture verified from OEM APK:** the left-of-home panel is launcher `QuickCenter`, built over Android `AppWidgetHost` but populated from a fixed `QuickCenterCard` enum. Its editor toggles a predefined card list, **not** an unrestricted installed third-party widget picker.
- **Nine predefined categories:** Assistant, Quick Apps, Weather, Battery, Countdown Timer, Recorder, Fitness, Music and Alipay. The OEM edit UI can show/hide supported cards; some packages may be disabled or unavailable. Preserve existing debloat, v1.7 All Apps module and launcher configuration.
- **Timer finding:** the OEM timer widget has 5/10/15-minute quick actions, but tapping its main area while idle opens the full OEM Timer app. The full app already supports a **Customize** action opening a built-in hour/minute/second wheel selector, plus eight presets. No new timer implementation is necessary for arbitrary durations. On-watch visual confirmation is still pending.
- **Third-party widget expansion:** exposing arbitrary external widgets inside QuickCenter would require further launcher-specific integration; merely installing an Android widget doesn't add a QuickCenter card. No launcher hooks, database edits, APK replacements, installations, restarts or active settings changes were made during this investigation. Keep this as an optional research track, not a tested fix.
- **Next physical action:** user checks QuickCenter Edit â†’ Timer and taps the idle timer widget â†’ Customize. Do not interrupt an active app session for a diagnostic. Private APK/SQLite/DEX dumps and workstation identifiers remain local, not on GitHub.

### Remaining work, by priority

1. **Right-swipe OEM widgets/options panel:** Investigate the *separate* panel to the left of home (not the Style 5 All Apps menu), its proprietary or Android widget host API, and whether third-party/custom widgets and configurable timer lengths can be supported. Read-only OEM code inspection first; preserve existing swipe gestures, v1.7 launcher, and watchface modules.
2. **Compact notification v3:** v2 is verified, v3 source/built preview exists but on-device post-reboot visual and hook verification is incomplete. Only refine or install if smaller cards are still desired, preserving the launcher and notification actions.
3. **Battery/drain characterization:** Existing Light Doze and kernel suspend verified, battery improvement unquantified. Use repeatable unplugged A/B measurements before new power policy changes; no evidence for a runaway modem or compulsory fix.
4. **Magisk root authorization prompt reliability:** Some prompts are delayed/missing while explicit superuser grants function. Investigate non-disruptively; no Magisk replacement or root resets.
5. **Optional boot-first-arm refinement for Glance v1.2.2:** One initial physical power-button screen-off may be needed following reboot; no need to fix unless user values fully hands-free first activation. Do not risk working prearmed brightness or ongoing clock.

**Closed/deferred for safety:** powered-off charging and boot-chain modifications (defer to OEM); unreliable USB diagnostic work; OTA firmware guesses; further aspect-ratio shortcut unless the native control stops working; experimental direct-gesture Vector bridge (not justified by unmeasured battery savings).

---
## Verified / keep working

| Feature | Result and caveat |
| --- | --- |
| 10-icon app drawer without the oversized clock (v1.7) | **Verified cumulative module, 14 Nov 2026:** removes clock/date; retains 10-icon 5 Ã— 2 pages, four favorites, and custom ordering; corrects early regular-app indexing and skips the blank wraparound page. Vector logs: `-1 â†’ 9` / `10 â†’ 0`, 97 app entries. **v1.7 replaces v1.6 inside one module**, not a separate add-on. [Canonical All Apps Fix](Firmware-V1.0-20260921/App-Drawer-10-Icons-No-Clock/README.md) |
| Root and recovery | Magisk 31.1 installed and verified. Stock backup retained. See [root README](README.md) |
| Light Doze without Deep Doze | Light ON, Deep OFF after full restart; see [module](Firmware-V1.0-20260921/Enable-Light-Doze-Mode/README.md). Battery improvement not quantified |
| Disable preinstalled fitness and health apps | Seven OEM packages disabled reversibly; see [guide](Firmware-V1.0-20260921/Disable-Stock-Fitness-Apps/README.md) |
| Earlier YouTube/ReVanced fullscreen workaround (disabled) | **ReVanced built-in portrait fullscreen setting discovered and verified sufficient by user (13 Nov)**; separate Magisk v6.2 service **disabled by user as redundant**. v6.2 had previously worked at native 182 DPI; 154 DPI override was incompatible with its startup guard. [Historical v6.2 guide](Firmware-V1.0-20260921/Auto-Fullscreen-YouTube-v6.2/README.md). Do not automatically re-enable it or Vector YouTube hooks |
| Round/watch display | Physical/logical baseline 466Ã—466, 182 native DPI. Global square-first experiment was removed |
| Right-swipe panel | OEM launcher setting changed from fitness to App Menu |
| App grid | `settings get system app_list_style` = **5**, Phone-style paged grid, preferred |
| Custom app sorting | 94 entries reordered, original database backup preserved; SQLite integrity and order verified after restart |
| S13MinimalWeather watch face | Actual active face recovered and visually verified. [Download and installation](Firmware-V1.0-20260921/Minimal-Black-Watch-Face/README.md) |
| Native Fahrenheit + watchface v2 | **User-confirmed working 14 Nov 2026:** native `step_user_metric=0` enables Fahrenheit throughout OEM weather; a launcher-scoped Vector hook supplies converted temperature to watch faces in memory. Successful reboot and hook-log verification. Future weather refresh and OTA compatibility not yet proven. [Verified v2 source and guide](Firmware-V1.0-20260921/Fahrenheit-on-Weather-and-Watchfaces/README.md). Old `wxf.sh` was a historical workaround, not the new fix |

## Notification vibration â€” user-reported working (14 November 2026)

- **Native system setting, no Vector module:** User ran RTOSify root command `settings put system notification_vibration_intensity 0`; prior value was `null`, afterwards `0`, exit code 0. User explicitly confirms that **new notifications no longer vibrate**. Keep this setting unchanged; test persistence after next ordinary reboot (not confirmed). Do not conflate with call/alarm vibration.

## Next tasks â€” native notification controls first (14 November 2026)

1. **Remove unwanted persistent/ongoing notifications â€” FIRST:** Inspect Android Settings â†’ Notifications â†’ App notifications / notification categories, or long-press offending notification â†’ Settings. For ongoing foreground-service notifications, determine owning package and channel before suppressing. User will be back at PC; collect sanitized read-only notification inventory if native UI doesn't expose enough controls. Avoid disabling important call, alarm, charging, security, media/navigation, accessibility, or Magisk status. No modifications yet.
2. **Reduce notification card size/text â€” SECOND:** Check built-in Display size / Font size or native compact notification UI first. Prior APPLLP7 Compact Notifications v1 Vector module launcher-scoped reportedly stopped working; source used unsupported Xposed helper API. Only debug/surgically repair if stock settings cannot solve, preserving the working All Apps v1.7 and Watchface Fahrenheit v2 modules.

### Read-only notification inventory â€” 14 November 2026, 19:14 ET

- Native setting confirmed: `notification_vibration_intensity=0`, `font_scale=0.85`, physical density 182; no obvious system setting for compact notification cards in the captured keys.
- Snapshot contained **two active notification candidates**: `com.google.android.youtube` (channel `3`, importance `3`) and `app.revanced.android.youtube` (channel `7`, importance `2`, category `transport`). Their **ongoing/foreground flags were not captured**, so these cannot yet be labeled persistent or safe to hide. User needs to identify which visible unwanted notifications to target; preferably a screenshot, or collect a snapshot while those exact cards are visible.
- No Compact Notifications v1 log marker appeared in the recent logcat; older v1 source uses an Xposed helper signature known to be incompatible with this Vector build. Avoid diagnosing it as definitely disabled from this limited log window. Prefer native settings; otherwise fix through compatible runtime hooks.
- **No notification-channel settings, modules, apps or firmware changed by inventory.**

### Compact Notifications v2 installation guard â€” 14 November 2026, 19:48 ET

- The guarded v2 **upgrade** stopped before building/installing: `pm path com.appllp7.compact` returned no installed package, although v1 had successfully installed on 12 Nov. No watch files/settings/modules were changed by the stopped attempt.
- A corrected **fresh-install-capable v2 installer** was prepared with unchanged v2 Java hook, all original firmware/launcher/DPI/vibration guards, explicit manual Vector module enable and launcher-only scope, one reboot and post-test diagnostics. **Not yet installed or visually tested**; keep GitHub source release pending actual validation. Do not reinstall the broken v1 merely to satisfy an upgrade prerequisite.

## Historical unsuccessful experiments (not active)

- **Full First Page v1 â€” FAILED ON DEVICE (13 Nov 2026)**: APK built and installed correctly at 15:55, user enabled and scoped to `com.android.launcher3` in Vector, and rebooted. A screenshot after reboot still showed the original four-app/clock/date first page. Do **not** describe v1 as working. Stock launcher, app ordering and native 182 DPI remain intact. Root cause pending read-only Vector scope/hook-log check. **Root cause established by 16:27 read-only Vector diagnostic:** Vector loaded the module class into launcher PID 2542, but the first registration raised `NoSuchMethodError` for the Xposed helper signature `XposedHelpers.findAndHookMethod(Class,String,Object[])`; no layout hooks were installed. There was no Vector scope/injection error. **v1.1 source package prepared (13 Nov)**: replace that helper entirely with `XposedBridge.hookAllMethods`, use plain Java reflection for launcher class and app-list lookup, and add hook/geometry milestone logs. Offline Java compilation passed; **device installation and rendered geometry are NOT YET verified**. v1.1 upgrades the same `com.appllp7.fullfirstpage` package (versionCode 2). Avoid reinstalling v1; disable it if unwanted. Goal remains remove clock/date and expand first page with verified tapping and pagination.

## Launcher follow-ups â€” after notification vibration (14 November 2026)

1. **Expand the distinct OEM widgets/options panel opened by swiping RIGHT to the screen LEFT of home â€” NEXT.** This is **not** the modded Style 5 app menu reached by swiping left. The stock widget picker has a limited set of widgets and poor configuration options; the owner's example is the **timer widget, which only offers a few fixed presets**. Determine whether this panel uses Android `AppWidgetHost` (and could offer third-party installed widgets) or a proprietary OEM widget/card registry. Investigate enabling more widgets, configurable widget variants and custom timer durations, preserving the stock swipe gestures, round 466 Ã— 466 layout, and the working first-page/favorites mod. Screenshots showing Celsius are from **before** the successful Fahrenheit fix; do not treat them as a regression.

## Added requests / priorities

1. **Longer lift-to-wake cooldown.** Native lift-to-wake is already available. Increase the minimum interval between allowed wake cycles to prevent repeated wrist-motion wakeups; first measure the current behavior and determine whether an OEM parameter controls cooldown. Preserve native low-power sensor path. S13's 5-second software cooldown is a device-specific reference, not a drop-in APPLLP7 fix.
2. **Aspect-ratio toggle shortcut â€” secondary to Recents.** Add to the top-button shortcut menu or an unused button combo without replacing current actions; keep native display geometry stable at rest.
3. **Battery, wake, screen-off:** earlier unplugged test showed actual kernel suspend and Light Doze functioning; no proven runaway modem. Preserve baseline and measure before changing.
4. **NYC weather accuracy â€” user-confirmed fixed with Hark (15 Nov 2026).** No additional weather-provider work requested. Preserve working Hark configuration, Fahrenheit setting and native watch-face integration. Exact Hark setup not yet documented.

5. **Fix Magisk Superuser authorization notifications / approval UI (OPEN, 15 Nov 2026).** On this Magisk 31.1 watch, root approval toasts/dialogs are not appearing automatically; the owner must grant app access manually in Magisk. Guided lift-to-wake cooldown root trial v2.1 (`com.appllp7.wakecooldowntrial2`, display label `Wake Cooldown Root Trial v2`) failed SU preflight with `exit=13 Permission denied`, before altering wrist wake; temporary app uninstalled and OEM wake restored to `1`. For the next test, install then pause to allow manual Magisk grant *while the temporary app is installed*, then explicitly resume. Investigate missing prompt/notification cause without disrupting existing functional root, Vector or other grants; don't assume toast delivery and root authorization are the same issue.

## Native lift-to-wake cooldown â€” successful guarded live trial (15 November 2026)

- **10-second event-driven root trial v2.2 PASS, one guided screen-off cycle only; NOT installed persistently.** Device-side records show `SCREEN_OFF seq=2`, a verified root-backed `settings put system persist.sys.raise.wakeup 0` readback (`WAKE_DISABLED`), then `settings put system persist.sys.raise.wakeup 1` restored on the exact alarm (17 ms past 10-second target), zero toggle/schedule exceptions. User confirmed Test A (+4 s) screen stayed OFF and Test B (+13 s) wrist raise woke screen. A second screen-on restore also succeeded.
- The Magisk 31.1 root request was initially denied (exit 13), then **manual Superuser grant** succeeded while app remained installed. User saw a Magisk "gave superuser access" notification upon the second wrist wake. This is evidence of a delayed notification, **not proof** the automatic prompt UI is fixed.
- Installer restored OEM setting to `1`, verified uninstall of the temporary test app, and completed independent watchdog cleanup. Existing unrelated Vector/System Framework hook stays disabled.
- **Next:** Validate repeated screen-off cycles, suspend/Doze/force-stop and permission persistence; design a guarded persistent opt-in package with an independent per-cycle fail-safe restore plus boot/manual rollback. Avoid persistent on-off toggling until background reliability is established.

## User decisions â€” closed without additional modifications

- **Recent Apps shortcut:** No extra shortcut needed; existing swipe gesture works.
- **Aspect-ratio compatibility:** Previously problematic apps now respond to mode changes; no further fix requested.
- **USB reliability:** Skip further troubleshooting.
- **Powered-off charging:** Do not attempt custom boot or charging changes due to brick risk; leave to OEM firmware.

## Operational notes

- Windows project root: `I:\android\Lokmat\appllp 7`.
- Provide **complete**, copy-paste PowerShell 7 commands for every changed script, bundled per session with a results ZIP.
- Prefer existing native settings and reversible scoped modules; avoid replacing launcher/root/firmware.
- Any proposed change to notifications must explicitly protect important ongoing notifications.
- Separate verified, user-reported, tested-and-regressed, and speculative states.
- Do not publish the watch's USB serial, private ADB logs, sensitive backups or device identifiers.

**v1.1 install result, 13 Nov 2026 16:45 ET:** Gradle build passed, package was upgraded in-place (`Performing Streamed Install` â†’ `Success`), correct model/Android 15/Style 5, physical 182 DPI, unchanged verified launcher APK. v1.1 module SHA-256 `6b76c03417e116147ed01d8beb7e219d193821eb0f1723d25c575c93dda35d13`. Awaiting **normal reboot and screenshot** to prove Vector hook injection and functional 12-icon layout. No new OEM or global DPI modifications.

**Full First Page v1.1 â€” ALSO FAILED ON DEVICE (13 Nov 2026):** The upgraded module installed successfully, user rebooted, but first page still has the original clock/date and limited app slots. There is **no post-v1.1 hook log in hand yet**, so do not presume v1.1 API failure versus initialization/geometry failure. Plan: inspect fresh Vector module logs; test a minimal clock-only hook and confirm runtime invocation before touching page-count/touch calculations. Avoid modifying/re-signing the privileged OEM launcher unless systemless/rollback/signature behavior can be proven; it provides Quickstep home, gesture service and notification listener. Current working app order and launcher preserved.

**Launcher replacement safety finding (13 Nov):** package dump for `com.android.launcher3` confirms it is `SYSTEM_EXT`/`PRIVILEGED`, declares shared UID `android.uid.system` (UID 1000), and hosts `QuickstepLauncher`, `TouchInteractionService` and a notification listener. A modified APK cannot safely be installed merely by re-signing with a self-generated key; shared-UID signature compatibility must be preserved. Prioritize diagnosis/repair of runtime hooks, then evaluate surgical alternative techniques with rollback before any systemless APK override.

**Full First Page post-v1.1 diagnosis (13 Nov 2026, 18:04 ET):** Read-only diagnostics from the Nov 13 17:49 boot show Vector loaded `com.appllp7.fullfirstpage` into launcher PID 2450, executed its `Application.attach` hook, resolved `MobilePagedAllAppsBoard`, and reported that all OEM hooks were registered. There were **no** subsequent `full grid enabled`, `clock suppressed`, or `app list unavailable at createDrawables` messages. Thus v1.1 passed registration but did not demonstrate invocation of its readiness-triggering code. The generic legacy `XposedHelpers.findAndHookMethod` NoSuchMethodError in the same launcher process likely comes from the **separate Compact Notifications v1** module (which still calls that missing API); this is a separate probable source of its regression.

**Full First Page v1.2 (prepared, NOT device-verified):** Experimental in-place upgrade, versionCode 3, uses the verified OEM `draw()` â†’ `getTargetPosForIndex` / `getPageIndexForApp` / `drawTimeWidget` call path as a throttled, guarded additional initialization point; logs the first draw, clock and position callback invocation. Only proceeds when `mNormalPageAppCount == 12` and at least 12 valid apps are present. Java compilation with local API stubs and ZIP checks passed. Installer retains exact firmware, native 182 DPI, root, Style 5 and OEM APK checksum guards. **Whether hooks dispatch, icons render/tap correctly and clock disappears remains unverified.** No stock launcher writes or app database edits. Disabled v1.1 is not a remedy; v1.2 attempts an actual callback fix without expanding Vector scope.

**Full First Page v1.2 device installation (13 Nov 2026, 18:20 ET):** Owner ran guarded installer; submitted results ZIP confirms `BUILD SUCCESSFUL`, `Performing Streamed Install` â†’ `Success`, correct Android 15/firmware, Style 5, physical 182 DPI, OEM launcher hash `d59e3d2ba375907ecf3ae2f95fccfa172e3fe2529d91037a211e150aa5e089f8`, and module APK SHA-256 `4e5a2ef723108e09a0256919fbf10b88c0d406ae7663965b2d6a55285d9aa6cc`. **No post-reboot layout or callback results yet.** Keep status experimental; wait for visual test before declaring the clock removal or grid change successful.

## Verified Glance Auto Beta v1.1 â€” 17 November 2026

- **User-confirmed working after reboot:** `com.appllp7.glanceauto` v1.1, with opt-in REBOOT START, continuously rearming glance clock, wrist-gesture wake, tap dismissal, 8.5-second no-tap sleep, and power-button bypass. The tester reports **one initial power-button close after reboot**, then continuous operation. [Source and installation guide](Firmware-V1.0-20260921/Wrist-Raise-Clock-Auto-v1.1/README.md).
- **Preserved:** original separate Stage 1 (`com.appllp7.glancebeta`), Magisk authorization and wake cooldown. No OEM wrist-wake or screen-timeout modifications from the Glance app.
- **Limitations:** battery impact over days, OTAs, and other watches untested. Do not replace the working signed APK without a recovery copy. Future work: optional hands-free first-arm on boot, only after preserving the current working behavior.


| RoundCascade circular keyboard | HeliBoard 4.2 custom QWERTY + functional layout tested on 7 Pro Dec 17, 2026; symbols/number layouts not yet customized. [Files and rollback](Firmware-V1.0-20260921/RoundCascade-Circular-Keyboard/README.md) |

| File Manager Plus document picker | Instructions published based on APPLLP 5 Pro OPEN_DOCUMENT test; 7 Pro behavior still unverified. [Guide](Firmware-V1.0-20260921/File-Manager-Plus-Default-Picker/README.md) |

| V1.2 fixes, 22 December 2026 | Drawer folders, notification View details fix and Stay on charging tile (v2.2), incoming call screen setting, T-Mobile Visual Voicemail version notes. [Files and notes](Firmware-V1.2-20261201/README.md) |
