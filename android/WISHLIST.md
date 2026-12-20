# Android wishlist (from daily use of the Hebrew prototype, coming from SwiftKey)

Status as of the `claude/beautiful-johnson-ib1iyr` branch. "Built" means written and pushed, not yet tried on a phone.

| # | Wish | Status |
| --- | --- | --- |
| 1 | Remove the emoji key, show it as a hint above Enter | Built, Labs > Keyboard > Emoji on Enter (off by default) |
| 2 | Switch languages by sliding the space key | Built, Labs > Keyboard > Slide space to switch layout (off by default) |
| 3 | High contrast theme | Built, Labs > Key colors > High contrast |
| 3b | SwiftKey's flat dark look: black keys that look better than High contrast's harsh black and white | Wishlisted, not started |
| 3c | Option to hide the emoji key (no replacement) | Built, Labs > Keyboard > Hide the emoji key |
| 4 | Haptics for long press and for release | Long press: already exists as Labs > Click when a hold opens. Release: built, Labs > Tick on every release |
| 5 | Word suggestions are poor (the left slot is always the typed word in quotes) | Withdrawn: English autocomplete is fine. Only Hebrew (6) lacks suggestions |
| 6 | Hebrew word suggestions | Researched, not started. See below |

## Notes on what was built

1. **Emoji on Enter.** On the letters page the emoji key is removed and space takes its width. Enter gets a small emoji in its corner. Holding Enter offers an emoji, and lifting on it opens the emoji panel. The symbol pages keep their number pad key. `KeyboardPage.emojiOnEnter`, `KeyPlaneView.layBottom`.
2. **Slide space.** With the lab on, a slide of at least 56 dp across space switches the layout when the finger lifts (right for next, left for previous) and types no space. It cycles the layouts of the phone's languages (plus the current one), or every enabled layout if the phone has fewer than two. It pins the layout the way Keyboard > Keyboard layout does, so Automatic dictation follows it. The cursor slide is off while the lab is on, so the Hold space trackpad is the way to move the cursor. `HexKeyboard.switchLayout`.
3. **High contrast.** Pure black keys with white labels on the light keyboard, pure white keys with black labels on the dark one, yellow pressed keys in dark, deep blue action key. Every label pair is above 7:1 (checked in `HighContrastTest`). The keyboard background and the strip keep the system colours.
4. **Release tick.** Every key that types as it lifts ticks, not only after 200 ms. `KeyCap.typedOnLift`.

## 5 and 6: suggestions

The strip only offers your typed word in quotes because Hebrew has no typing model. A layout with no model (`hasModel = false`, as Russian, Arabic and now Hebrew) is read literally, and `TypingWord.strip()` returns just the typed word. English and the other shipped languages are not affected, so "word suggestions are crap" is the missing model, not a strip bug. Please say if English also feels wrong.

What a Hebrew model needs:

- An HXTM v3 file (`<lang>.hextm`, about 3.6 MB for the others) built by `benchmark/typing/build-typing-model.py` from a word list with counts and word pair counts, plus a `.valid` word list (`build-valid-words.py`). There are no capitals in Hebrew, so no `.capitals` file.
- Sources to check, none verified yet: a Hebrew frequency list (for example hermitdave/FrequencyWords `he_50k`, on GitHub), Hebrew Wikipedia dumps, the ivrit.ai transcripts (CC-BY-4.0 for the zipformer, other datasets differ), and Tatoeba Hebrew for a test set. Licences must be read before any of this is shipped.
- Hebrew specifics: prefixes attach to words (ו ה ב ל מ ש כ), so the vocabulary is far larger than English and a plain frequency list under-covers it. Final letters are separate keys, so the model must keep ך ם ן ף ץ distinct. Typing without vowels (no nikud) is the norm.
- Key geometry for the spatial decoder: `build-layout-model.py` builds it from the layout rows, which now exist for Hebrew.
- Quality gate: `quality-gate.py` needs a held-out Hebrew set and thresholds (`thresholds.json`, `accent-keys.json`). Hebrew has no accents to restore, so the accent check is skipped.
- Dictation vocabulary could also help: the words a person dictates could feed personal words, which already complete in the strip.

A first useful step that needs no model: while there is no model, show completions from the personal dictionary and recently dictated words, which the strip already supports for English.

## Other saved work

- **Analysis for issue 3036** (kept out of GitHub for now): the options for Hebrew dictation (Whisper small, ivrit.ai Whisper turbo through whisper.cpp, ivrit.ai zipformer through sherpa-onnx), with sizes, licences and risks, is saved as `android/ISSUE-3036-ANALYSIS.md`. Key facts: the ivrit.ai ggml is 1.6 GB fp16, the zipformer is about 72 MB int8 (CC-BY-4.0, WER close to ivrit.ai Whisper turbo on the authors' tests).
- **Hebrew dictation speed.** The first measurement on a phone was 28 s and 40 s for one word with the 574 MB model at Whisper's full 30 s window. The window is now sized to the speech. Still unmeasured. Other costs: loading and hashing the model on each process start, and Hex's repeat guard re-decoding.
- **Quantized model.** `JoaoZaokk/ivrit-whisper-large-v3-turbo-ggml` q5_0, same SHA-256 as three other uploaders. Reproduced: whisper.cpp's quantizer (Hex's pinned commit) on ivrit.ai's fp16 file gives the same SHA-256. Not yet checked on Hebrew speech.
- **CI.** `.github/workflows/android-debug.yml` builds the debug APK and runs the JVM tests on pushes to `claude/**`.

## Zipformer Fast model (proof of concept)

Labs > Hebrew dictation > Fast model, off by default. It uses sherpa-onnx's prebuilt library, which imports dlopen, so `check-imports.cmake` exempts that one library from the dlopen and exports rules. Hex may not be listed on Google Play with this in the build. Before shipping, build sherpa-onnx and ONNX Runtime without dlopen or drop the option.
