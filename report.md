# Always Hear device test

Commit: 895c310532f25c22a202772435e85d3d5fc4d4e2 · 14 (API 34)

## Upgrade from v1.2
- ✅ v1.2 names and numbers moved into one card
- ✅ old v1.2 keys kept untouched
- ✅ migration hint shown

## Screens
- ✅ moving a name created a second card
- ✅ urgent words switched on
- ✅ pause and resume

## Calls
- ✅ call from a number on the card rings through Do Not Disturb
- ✅ first call from a stranger stays silent
- ✅ second call within 3 minutes rings (repeated calls)
- ✅ does nothing when the phone is not silent

## SMS (best effort, depends on the emulator's Messages app)
- ✅ SMS from a number on the card rings
- ✅ SMS with an urgent word rings

## Azerbaijani

## Release build (R8) installed over the same data
- ✅ release build installs as an update
- ✅ release build starts without crashing
- ✅ release build opens every screen

**All checks passed.**
