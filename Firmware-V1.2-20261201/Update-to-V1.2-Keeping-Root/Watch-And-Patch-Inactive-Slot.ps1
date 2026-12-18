# Waits for LOKMAT's System Update app to finish writing the OTA to the inactive slot,
# then writes the Magisk-patched init_boot into that slot BEFORE you reboot.
# Start this script first, then tap Install in System Update. Do not reboot until it prints a result.
param(
  [Parameter(Mandatory)][string]$Serial,          # from: adb devices
  [Parameter(Mandatory)][string]$StockSha256,     # sha256 of the new firmware's stock init_boot.img
  [Parameter(Mandatory)][string]$PatchedSha256,   # sha256 of new-boot.img printed by patch_init_boot.sh
  [string]$Adb = 'adb'
)
$ErrorActionPreference = 'Stop'
$slot = ((& $Adb -s $Serial shell getprop ro.boot.slot_suffix) -join '').Trim()
if ($slot -eq '_a') { $target = '_b' } elseif ($slot -eq '_b') { $target = '_a' } else { throw "Unknown slot '$slot'" }
$part = "/dev/block/by-name/init_boot$target"
Write-Output "Running on slot $slot. The OTA will be written to $target. Watching System Update..."
& $Adb -s $Serial logcat -T 1 -v brief -s FotaUpdate:D '*:S' | ForEach-Object {
  $line = [string]$_
  if ($line -match 'onPayloadApplicationComplete,errorCode\s*=\s*(\d+)') {
    $code = [int]$Matches[1]
    Write-Output "OTA_COMPLETE_CODE=$code"
    if ($code -ne 0) { Write-Output 'OTA_INSTALL_FAILED: nothing patched'; break }
    $now = ((& $Adb -s $Serial shell getprop ro.boot.slot_suffix) -join '').Trim()
    if ($now -ne $slot) { Write-Output "ABORT: slot changed to $now"; break }
    $hash = ((& $Adb -s $Serial shell su -c "sha256sum $part") -join '').Trim().Split(' ')[0]
    Write-Output "NEW_SLOT_STOCK_HASH=$hash"
    if ($hash -ne $StockSha256) { Write-Output 'ABORT: new slot init_boot is not the expected stock image; nothing written'; break }
    if ((((& $Adb -s $Serial shell su -c "blockdev --getro $part") -join '').Trim()) -eq '1') {
      & $Adb -s $Serial shell su -c "blockdev --setrw $part"
    }
    & $Adb -s $Serial shell su -c "dd if=/sdcard/Download/init_boot_magisk.img of=$part bs=1048576 conv=fsync"
    if ($LASTEXITCODE -ne 0) { Write-Output 'PATCH_WRITE_FAILED'; break }
    $result = ((& $Adb -s $Serial shell su -c "sha256sum $part") -join '').Trim().Split(' ')[0]
    Write-Output "NEW_SLOT_PATCHED_HASH=$result"
    if ($result -eq $PatchedSha256) { Write-Output 'INACTIVE_SLOT_PATCH_SUCCESS: you can reboot now' }
    else { Write-Output 'INACTIVE_SLOT_PATCH_VERIFY_FAILED: do not reboot, see README' }
    break
  }
}
