# Building the three Vector / LSPosed modules

Each folder includes its own Java entrypoint and AndroidManifest.xml. The original builds were made on Windows with Android SDK Platform 35, Build Tools 35.0.0, JDK javac, and a compatible Xposed API compile-time JAR. The local one-off PowerShell build scripts contained machine-specific paths; rather than publish unusable hardcoded paths, this repository preserves the exact Java source, manifest and signed APKs.

To reproduce, adapt these general steps for **each module**:

1. Obtain an Xposed API compile-only JAR compatible with your Vector/LSPosed environment; do not package its API classes into the APK.
2. Compile the Java entrypoint using `javac -source 8 -target 8 -cp "$ANDROID_JAR:$XPOSED_API_JAR" -d classes ENTRY.java` (use `;` as the classpath separator on Windows).
3. Generate `classes.dex` using Android SDK `d8` with min API 26.
4. Package `AndroidManifest.xml`, `assets/xposed_init` containing the entrypoint's fully qualified class name, and `classes.dex` using `aapt`.
5. Zipalign and sign your APK using your own private signing key, then verify with `apksigner verify`.
6. Install via ADB, scope to Android System Framework (global transform) or launcher (All Apps fix and OEM tile), and reboot where required.

Entrypoint class names:
- Global display: `com.appllp7.privilegedrootprobe.RootProbe`
- All Apps coordinate correction: `com.appllp7.allappscoordfix.AllAppsFix`
- OEM tile: `com.appllp7.oemtilttile.TileHook`

Never mix sources from v1.0 and v1.1 in the same APK. Source and exact matching Android manifest are paired within each version directory.

The distributed APK files are signed with a local development key; verify the published SHA-256 values before installing. Backup and recovery are strongly recommended because a System Framework hook can cause boot instability if used on incompatible firmware.
