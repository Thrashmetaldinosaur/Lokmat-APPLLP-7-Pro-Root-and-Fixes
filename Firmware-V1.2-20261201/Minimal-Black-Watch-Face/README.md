# S13MinimalWeather - minimal black digital watch face

> **V1.2 firmware:** the ZIP in this folder has the corrected `month.xml` (`month_0` to `month_11`). V1.2's watch-face engine already fixed LOKMAT's month-off-by-one bug, so the V1.0 workaround (an extra leading `month_11` entry) shows the month one too high. If you upgraded with the V1.0 face installed, delete the first `<image>month_11.png</image>` line from `/sdcard/clockskin/S13MinimalWeather/month.xml` and restart the launcher.


Actual active face recovered from the APPLLP 7 Pro on December 17, 2026. All 99 original clockskin files are included. White time/date, battery and colored weather icon with degree-only temperature.

[Download watch face ZIP](S13MinimalWeather-APPLLP7-Pro-v1.0.zip)

Extract the ZIP and run `adb -s YOUR_SERIAL push S13MinimalWeather /sdcard/clockskin/` or run ` .\Install-S13MinimalWeather.ps1 -Serial YOUR_SERIAL `. Long-press the face, refresh the selector and select S13MinimalWeather. If needed restart the launcher or reboot. Roll back by selecting another face.

For Fahrenheit use the separate [7 Pro Fahrenheit hook](../../Firmware-V1.0-20260921/Fahrenheit-on-Weather-and-Watchfaces/README.md). Do not install the 5 Pro hook on the 7 Pro.

![Actual APPLLP 7 Pro face](verified-APPLLP7.png)
