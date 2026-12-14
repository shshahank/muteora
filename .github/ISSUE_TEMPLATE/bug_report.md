---
name: Bug report
about: Ads are not muted, sound does not come back, or something else is broken
title: "[Bug] "
labels: bug
---

**What happened?**

**What did you expect?**

**Device and software**
- Phone model:
- Android version:
- Spotify app language:
- Muteora version:

**Is Notification access on, and does the app say "Active"?**

**Output of this command while an ad was playing** (remove anything personal):
```
adb shell dumpsys media_session | grep -A30 "com.spotify.music"
```

**Battery settings** (Unrestricted / auto-start allowed?):
