# Stylish Keyboard

বাংলা + English Android keyboard. Type Bengali in the Probhat (প্রভাত) or
phonetic layout, English in Unicode stylish styles
(𝓢𝓬𝓻𝓲𝓹𝓽, 𝐁𝐨𝐥𝐝, 𝔉𝔯𝔞𝔨𝔱𝔲𝔯, …), and send Bengali text as a picture
rendered in the Li Sabbir Sorolota font.

## Why a picture for Bengali?

A keyboard sends characters, not fonts. English has stylish Unicode
look-alike characters, so styled English arrives styled on any phone.
Bengali has no stylish Unicode forms, so the only way the other phone
sees the Sorolota shape is as an image. Tap **✦ ছবি পাঠাও** and the
text becomes a fixed-size 1200×800 picture (the font shrinks to fit,
the picture never grows). Where an app will not take an image straight
from the keyboard (Messenger), the share sheet opens instead.

## Features

- **Three layouts** — slide left/right on the spacebar to switch:
  প্রভাত (Probhat, fixed layout) ⇄ English ⇄ ফনেটিক (`ami` → আমি, `bangla` → বাংলা, `kkh` → ক্ষ)
- **9 English styles** — Normal, Script, Italic, Bold, Fraktur,
  Double-struck, Circled, Fullwidth, Small caps
- **Cut / copy / paste** — long-press `X` / `C` / `V`;
  with no selection they act on the whole text field
- **Toolbar** — image send, emoji panel, clipboard paste, symbols
  (?123), themes, settings
- **Themes** — 8 presets plus a custom theme (pick your own background,
  key, text and accent colours in the app)
- Long-press a key for its shifted character; long-press backspace to
  delete repeatedly; key preview popup while typing
- One canvas-drawn view for the whole keyboard — no per-key widgets,
  so typing stays fast

## Install

Download the APK from the
[Releases](https://github.com/muzahid-akramdev/stylish-keyboard/releases)
page (or build it yourself, below), install it, open the app, tap
**কীবোর্ড চালু করো**, enable Stylish Keyboard, then tap
**কীবোর্ড বেছে নাও** and select it.

## Build from source

You need a JDK and the Android SDK (platform 34, build-tools) — no
Gradle, the build is one shell script:

```sh
# point SDK in build.sh at your Android SDK if it is not ~/workspace/android-sdk
bash build.sh
# -> StylishKeyboard.apk (signed with a local debug keystore)
```

The fonts and launcher icon are stored base64-encoded (`*.b64`) because
this repo was first uploaded through an API that only carries text;
`build.sh` decodes them automatically on the first run.

## Project layout

```
app/
  AndroidManifest.xml
  assets/fonts/          sabbir.ttf (Li Sabbir Sorolota), greatvibes.ttf
  res/                   input-method XML, strings, launcher icon
  src/com/muzahid/stylishkb/
    StylishIme.java      the keyboard (canvas view, layouts, image send)
    Phonetic.java            phonetic conversion (pure Java, testable)
    Styles.java          English Unicode style tables
    Themes.java          theme presets + custom theme storage
    MainActivity.java    setup screen + theme settings
    ImageProvider.java   serves the rendered PNG to the receiving app
build.sh                 aapt2 + javac + d8 + apksigner, no Gradle
```

## Fonts and licence

Code is MIT — do what you like with it. The fonts are **not** mine:
Li Sabbir Sorolota belongs to its designer and Great Vibes is under the
SIL Open Font License. Check their terms before reusing them elsewhere.
