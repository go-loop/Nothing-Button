# Nothing Button

Make the **Essential Key** on your Nothing phone do anything you want - open apps, torch,
screenshot, media controls, custom intents, or whole chains of actions - from an interface built
around the button itself.

> Unofficial community project. Not affiliated with or endorsed by Nothing Technology Limited.
> Built for the Nothing Phone (4a) Pro; untested on other models.

## What makes it different
- The home screen is the **key itself**, drawn in dots. Press the real hardware key and a ripple
  runs through the dots; a recognised gesture sends an accent-coloured wave and flashes its name.
- Pairing is a guided flow (service -> pair -> test), not a settings page.
- Pick a gesture on a sliding dial and see what it runs as a **flow of steps**.
- Everything moves with springs and soft fades: tab changes, screens, switches, sliders, lists.
  Items reorder and delete smoothly.

## Features
- Single / double / triple / quadruple press and long press
- Each gesture runs a chain of actions with per-step delays and its own haptic style
- Per-app profiles that override the default, optionally only when the phone is locked or unlocked
- Quick-start presets (Torch + Camera, Media, Utility)
- Adjustable tap window and long-press time
- Accent colour, dot-grid background, corner radius
- Export / import your setup as JSON

## Privacy
- **No INTERNET permission** - the app cannot go online
- No analytics, no ads, no cloud backup (`allowBackup=false`)
- Settings live in the app's private storage; export/import uses files you choose
- The accessibility service only looks at your paired key and which app is in front
  (`canRetrieveWindowContent=false`, so it cannot read your screen)

## Build (GitHub Actions - no PC needed)
1. Fork or push this repo.
2. Actions tab -> **Build Nothing Button APK** -> run it -> download the `NothingButton-apk` artifact.
3. Install `NothingButton.apk`.

### Keep the same signing key between builds (recommended)
Without it every build uses a throw-away key, and Android will make you uninstall before
updating. Create your own key once and add it as repo secrets:

```
keytool -genkeypair -keystore my.jks -alias nothingbutton -keyalg RSA -keysize 2048 -validity 36500
base64 -w0 my.jks      # copy the output
```
Settings -> Secrets and variables -> Actions -> add
`KEYSTORE_BASE64` (the base64 text) and `KEYSTORE_PASSWORD` (the password you chose;
use the same for the key). Never commit the keystore.

### Releases
Push a tag such as `v1.0` and the workflow attaches the APK to a GitHub Release.

## Use
1. KEY tab -> enable the accessibility service -> **Learn** -> press the Essential key once.
2. MAP tab -> pick a gesture on the dial -> **Assign actions**.
3. TUNE tab -> grant "Display over other apps" so launching apps from the key is reliable.

If Essential Space still opens, disable its recorder once over ADB
(command shown in the KEY tab; `pm enable` undoes it).
Nothing OS 5.1 is expected to add an official remap option.

## Known limits
- The key may not reach apps while the screen is fully off (depends on Nothing OS)
- Banking apps may refuse to run while any accessibility service is on
- Brightness / auto-rotate actions need "Modify system settings"

## Status
First public version, written without access to an Android compiler. If the first CI build
fails, open an issue with the log - it should be a small fix.

## License
Add a LICENSE file (MIT recommended).
