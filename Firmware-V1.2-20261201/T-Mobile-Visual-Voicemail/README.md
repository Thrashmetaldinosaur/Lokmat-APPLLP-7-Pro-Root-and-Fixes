# T-Mobile Visual Voicemail on the 7 Pro

Which versions of the T-Mobile Visual Voicemail app (`com.tmobile.vvm.application`) work on this watch, tested on V1.2 with a **Mint Mobile** SIM on 22 December 2026.

| Version | Result |
| --- | --- |
| **10.0.3** (version code 784285) | **Works.** Activates and lists voicemails. |
| 5.37.10 | Rejects the Mint SIM. |
| Version code 549994052 | Crashes. It needs eSIM support that the watch doesn't have. |
| Version code 552091204 | Crashes for the same reason. |

Other carriers were not tested. Whether the app shows a notification for each new voicemail was not tested either.

The APK isn't included here because it is T-Mobile's app. After installing 10.0.3, turn off auto-update for it in the Play Store, because the two versions that crash could come back as an update.

## Alternative: Google Phone

Google Phone's built-in visual voicemail also worked with this SIM, but it is hidden while the T-Mobile app is installed. To use it:

1. Uninstall the T-Mobile app: `adb uninstall com.tmobile.vvm.application`
2. Restart Google Phone: `adb shell am force-stop com.google.android.dialer`
3. Open Google Phone's voicemail settings and turn on visual voicemail.
