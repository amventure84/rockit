# Glossary

- **Hold**: one press of a volume button, from down to release. `Hold` decides if it becomes a skip or a volume step.
- **Skip**: moving to the next or previous track.
- **Volume step**: one normal volume change.
- **Button source**: something that tells Hold about presses. There are two: the long-press hook and the session.
- **Long-press hook**: Android's hidden listener, used on the lock screen while the screen is on. Needs the optional adb permission.
- **Session**: an empty media session kept on top so button presses reach the app. Used only with the screen off, because Android shows a second volume slider for it.
- **Gap**: the short silence between two tracks. It still counts as music playing.
- **Status**: what the app can really do right now, as shown on the screen, tile and notification.
