# Contributing to Muteora

Thanks for helping! Muteora is deliberately small, so the best contributions are focused ones.

## Most useful things you can do

1. **Test on your device** and report the result (model, Android version, Spotify app language) via an issue.
2. **Add ad keywords** for a language where detection fails (see below).
3. **Fix bugs** and improve battery or compatibility.

## Project principles

- **No new permissions** without a very strong reason. In particular, **never add `INTERNET`**.
- **No third-party dependencies.** The app is plain Android SDK on purpose.
- **Fail safe:** every path that mutes must also have a path that unmutes.
- **Keep it event-driven.** No polling, timers, wake locks or foreground services.

## Development setup

```bash
git clone https://github.com/your-github-username/Muteora.git
cd Muteora
echo "sdk.dir=$HOME/Android/Sdk" > local.properties
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Requires JDK 17+ and Android SDK platform 37.1 / build-tools 37.0.0 (or adjust `compileSdk` locally, but do not commit that change unless needed).

Read [docs/TECHNICAL.md](docs/TECHNICAL.md) first; it explains the design and the debugging commands.

## Adding a language or fixing detection

1. While an ad plays, run `adb shell dumpsys media_session | grep -A30 "com.spotify.music"`.
2. Look at the `metadata: ... description=` line. The ad label is the word you need.
3. Add it (lower-case) to `AD_WORDS` in `MuteoraListener.java`, or adjust the rules in `evaluate()`.
4. Open a pull request with the dumpsys line (remove anything personal) and your language/device.

## Pull requests

- Branch from `main`, keep PRs small and describe *what* and *why*.
- Make sure `./gradlew assembleDebug` succeeds.
- Test on a real device if you touch detection or muting; say what you tested.
- Update [CHANGELOG.md](CHANGELOG.md) for user-visible changes.
- Use clear commit messages (for example `fix: restore volume when session ends`).

By contributing you agree your work is released under the [MIT License](LICENSE).
