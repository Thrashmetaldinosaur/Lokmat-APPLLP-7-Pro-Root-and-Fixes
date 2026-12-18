param([Parameter(Mandatory=$true)][string]$Serial,[string]$Adb='adb')
$ErrorActionPreference='Stop'
$product=(& $Adb -s $Serial shell getprop ro.product.device).Trim()
if($LASTEXITCODE -ne 0 -or $product -ne 'WP_C30_VP69_OLED'){throw 'Wrong device or ADB unavailable'}
$dest=Join-Path ([IO.Path]::GetTempPath()) ([guid]::NewGuid().ToString())
try { Add-Type -AssemblyName System.IO.Compression.FileSystem; [IO.Compression.ZipFile]::ExtractToDirectory((Join-Path $PSScriptRoot 'S13MinimalWeather-APPLLP7-Pro-v1.0.zip'),$dest); & $Adb -s $Serial shell mkdir -p /sdcard/clockskin; if($LASTEXITCODE -ne 0){throw 'mkdir failed'}; & $Adb -s $Serial push (Join-Path $dest 'S13MinimalWeather') /sdcard/clockskin/; if($LASTEXITCODE -ne 0){throw 'push failed'}; Write-Host 'Long-press the face, refresh the selector and choose S13MinimalWeather.' } finally { if(Test-Path $dest){Remove-Item $dest -Recurse -Force} }
