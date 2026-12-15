$ErrorActionPreference='Stop'
Set-Location $PSScriptRoot
$sd=Join-Path $env:LOCALAPPDATA 'Android\Sdk'
$bt=Join-Path $sd 'build-tools\35.0.0'
$jar=Join-Path $sd 'platforms\android-35\android.jar'
New-Item -ItemType Directory -Force -Path 'classes','dex','assets' | Out-Null
[IO.File]::WriteAllText((Join-Path (Get-Location) 'assets\xposed_init'),("com.appllp7.roundheadsup.RoundHeadsUp"+[Environment]::NewLine))
& javac.exe -source 8 -target 8 -encoding UTF-8 -cp "$jar;xposed-api.jar" -d classes RoundHeadsUp.java
if($LASTEXITCODE){throw 'Java compilation failed'}
$classes=@(Get-ChildItem classes -Recurse -Filter '*.class' | ForEach-Object FullName)
& (Join-Path $bt 'd8.bat') --min-api 26 --lib $jar --classpath xposed-api.jar --output dex @classes
if($LASTEXITCODE){throw 'DEX build failed'}
Copy-Item 'dex\classes.dex' 'classes.dex' -Force
& (Join-Path $bt 'aapt.exe') package -f -M AndroidManifest.xml -I $jar -A assets -F unsigned.apk
if($LASTEXITCODE){throw 'aapt manifest failed'}
& (Join-Path $bt 'aapt.exe') add unsigned.apk classes.dex
if($LASTEXITCODE){throw 'aapt add failed'}
& (Join-Path $bt 'zipalign.exe') -f 4 unsigned.apk aligned.apk
if($LASTEXITCODE){throw 'zipalign failed'}
& (Join-Path $bt 'apksigner.bat') sign --ks "$env:USERPROFILE\.android\debug.keystore" --ks-key-alias androiddebugkey --ks-pass pass:android --key-pass pass:android --out APPLLP-Round-HeadsUp-v0.1.apk aligned.apk
if($LASTEXITCODE){throw 'signing failed'}
& (Join-Path $bt 'apksigner.bat') verify --verbose APPLLP-Round-HeadsUp-v0.1.apk
if($LASTEXITCODE){throw 'apk signature verification failed'}
Write-Output 'BUILD_VERIFIED'
