# Release test checklist

Automated CoreSmoke checks allowlisted source hosts, license fields, invalid host and insecure URL rejection, LRC parsing and timestamp lookup. CI compiles and lints.

Manual gates (not yet executed): install/upgrade on Android 7, 13 and 15; import two authorized audio files; tap play/pause/seek/next; verify notification, Bluetooth, focus interruptions and background playback; open lyrics import and tap timed lines; set sleep timer and minimize; verify playlist and history persistence; test search for real catalog track on each provider and correct credits; configure valid Jamendo ID; disable network then restore; verify unavailable message; reject gated audio; rotate/resize; measure startup, memory, battery and UI frame timing. Review licenses and release signing before distribution.
