# GBADuo Vertical

**Both screens of [GBADuo](https://github.com/khumam/gba-duo) on one display: hold your tablet or foldable upright, with the game on top and its companion below.**

GBADuo is a Game Boy Advance, Game Boy Color and Game Boy player made for dual-screen handhelds like the AYN Thor. The game plays on one screen, and the other shows a **companion**: a pack that reads the game's memory as you play and shows your party, bag, map and more.

This fork brings that to devices with a single screen. Turn a tablet or an unfolded foldable upright and the screen splits like a DS: the game on top, touch controls in the middle, the companion at the bottom. Turn it sideways and it works as before, with the companion as an overlay you call up.

## What this fork adds

- **Split view when held upright.** On a device with one screen, the game can turn with the device (following your auto-rotate setting). Upright, the game fills the full width at 3:2, and the companion is always on screen below it while the game keeps running.
- **A control strip between the two.** L, the menu button and R on top; the D-pad and A/B below, set in from the edges where your thumbs reach; Select and Start in the middle. Tablets and unfolded foldables get bigger buttons, and phones and folded foldables get a compact layout.
- **Hides when a controller connects.** Pair a controller and the strip disappears, giving its space back to the companion. Disconnect, and it comes back.
- **Foldable-friendly.** Folding, unfolding or connecting a controller no longer restarts the game.
- **Faster, smoother game start.** The ROM is unzipped in the background, so large zipped ROMs no longer make Android report the app as not responding.

Devices with two screens (like the AYN Thor) behave exactly as in GBADuo.

## Devices

| Device | Status |
| --- | --- |
| Samsung Galaxy Z Fold 8 | Tested, unfolded and folded |
| Lenovo Legion Y700 and other Android tablets | Made for it, not yet tested |
| AYN Thor and other dual-screen devices | Unchanged from GBADuo, not retested |

Needs Android 11 or newer on a 64-bit ARM device.

## Install

1. On your device, open the [latest release](https://github.com/cuoreesitante/gba-duo-vertical/releases/latest) and download `GBADuo-Vertical-<version>.apk`.
2. Open it. If Android asks, allow your browser or file manager to install apps.
3. Open **GBADuo Vertical** and tap **+** to add a ROM folder. Every `.gba`, `.gbc` and `.gb` file in it shows up in your library.

GBADuo Vertical installs as its own app, beside GBADuo instead of replacing it, and keeps its own library and saves. New releases install over the last one.

**No games are included.** Use your own legally dumped ROMs.

## Features

Everything else (companion packs, Wide view, save states, shaders, save folder, RetroAchievements and so on) works as in GBADuo. See the [GBADuo README](https://github.com/khumam/gba-duo#features) for the full list, and its [pack guide](https://github.com/khumam/gba-duo#make-your-own-pack) to build your own companion.

## Building from source

You need JDK 17, the Android SDK and NDK `27.2.12479018`, and the mGBA submodule:

```sh
git clone --recurse-submodules https://github.com/cuoreesitante/gba-duo-vertical.git
cd gba-duo-vertical
./gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/`. It installs as **GBADuo Vertical Dev**, beside the release, and includes tools for tracking down hangs: if the app stops responding, it offers a report you can share. Release builds (`./gradlew assembleRelease`) leave those tools out.

## Releasing

Pushing a version tag (`v1.0.7-vertical.1`, matching the app's version) makes GitHub build, sign and publish the release; see [`.github/workflows/release.yml`](.github/workflows/release.yml). Write the release notes in `release-notes/<tag>.md` first.

To pick up a new version of GBADuo, merge its release tag, set `verticalRevision` back to 1 in `app/build.gradle.kts`, test, and tag the new version.

## Contributing

The split-view work lives on the [`portrait-split`](https://github.com/cuoreesitante/gba-duo-vertical/tree/portrait-split) branch. Problems that aren't specific to one-screen devices are better reported to [GBADuo](https://github.com/khumam/gba-duo/issues) itself.

This fork was built with AI assistance (Claude), and changes are tested on real devices before they're committed.

## Credits

- [GBADuo](https://github.com/khumam/gba-duo) by khumam and contributors: the app this fork is built on.
- [mGBA](https://mgba.io) by Vicki Pfau (endrift) and contributors runs the games (MPL 2.0; source in [`engine/mgba`](https://github.com/mgba-emu/mgba)).
- [Lua](https://www.lua.org) by PUC-Rio (MIT) runs the companion packs' scripts.
- [glslang](https://github.com/KhronosGroup/glslang) (BSD-3 / Apache 2.0 / MIT, in [`engine/glslang`](engine/glslang)) and [SPIRV-Cross](https://github.com/KhronosGroup/SPIRV-Cross) (Apache 2.0, in [`engine/spirv-cross`](engine/spirv-cross)) translate libretro's slang shaders for OpenGL ES. The shaders are downloaded on request from [khumam/gba-duo-slang-shaders](https://github.com/khumam/gba-duo-slang-shaders), a copy of [libretro/slang-shaders](https://github.com/libretro/slang-shaders), each under its own license.
- AndroidX, Jetpack Compose, Material Components and Kotlin (Apache 2.0).
- Companion pack memory maps come from [Data Crystal](https://datacrystal.tcrf.net/wiki/Harvest_Moon:_Friends_of_Mineral_Town/RAM_map), samurai goroh's code guide, the [pret](https://github.com/pret) decompilation and the Ironmon-Tracker.

## License

Like GBADuo, this fork is free software under the [GNU GPL v3](LICENSE): you can share and change it, and anything built from it must stay open source under the same license.

GBADuo Vertical is a fan project, not affiliated with or endorsed by Nintendo, Game Freak, Creatures, The Pokémon Company, Marvelous, Camelot, Samsung or Lenovo. Pokémon, Harvest Moon, Metroid, The Legend of Zelda, Golden Sun and all related names are trademarks of their respective owners; Game Boy, Game Boy Color and Game Boy Advance are trademarks of Nintendo. No games, BIOS or game art are included: use your own legally dumped ROMs.
