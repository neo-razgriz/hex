# Android wishlist (from daily use of the Hebrew prototype, coming from SwiftKey)

Status as of the `claude/beautiful-johnson-ib1iyr` branch. "Built" means written and pushed, not yet tried on a phone.

The review of these changes is in [REVIEW.md](REVIEW.md). The Review column names its findings for each row (D for design, Q for quality). Work through them there and tick them off.

| # | Wish | Status | Review |
| --- | --- | --- | --- |
| 1 | Remove the emoji key, show it as a hint above Enter | Built, now one Keyboard > Emoji key choice: Key, On Enter or Off | D8, Q12 |
| 2 | Switch languages by sliding the space key | Built, Labs > Keyboard > Slide space to switch layout | D1, D4, Q12 |
| 3 | High contrast theme | Built, Labs > Key colors > High contrast | Q5 |
| 3b | SwiftKey's flat dark look: black keys that look better than High contrast's harsh black and white | Built as Fluent Adaptive (Key colors), using the grey measured from your SwiftKey video: keys #222222 in dark, white keys in light, all keys one flat color. Pressed shades are guesses. The keyboard background stays the system's (SwiftKey's is #131313) | Q5 |
| 3c | Option to hide the emoji key (no replacement) | Built, as Keyboard > Emoji key > Off | D8 |
| 4 | Haptics for long press and for release | Long press: already exists as Labs > Click when a hold opens. Release: built, Labs > Tick on every release | Q10, Q12 |
| 5 | Word suggestions are poor (the left slot is always the typed word in quotes) | Withdrawn: English autocomplete is fine. Only Hebrew (6) lacks suggestions |  |
| 6 | Hebrew word suggestions | Built: he.hextm (100,000 words, 425,000 word pairs, 3.6 MB) and he.valid (152,000 more words), from OpenSubtitles 2018 and Hebrew Wikipedia. It also turns on spatial autocorrect for Hebrew. Not yet tried on a phone. See below | D5, D9 |
| 7 | Fork defaults: the Labs I built start on (Hebrew layout, Hebrew dictation, Fast model, Emoji on Enter, Slide space, Tick on every release) | Built. Hide the emoji key stays off, because Emoji on Enter already removes the key. Say if you want other toggles on by default |  |
| 8 | Sort the Labs options into proper categories (existing ones where they fit, new ones where not) | Partly built (not tried on a phone): the Hebrew layout, Emoji on Enter, Hide the emoji key, Slide space and Tick on every release toggles moved from Labs to the Keyboard page, and the English and Hebrew model rows moved to Speech models. The rest of Labs is untouched. Notes from before: HexSettings.kt is one 1,000 line screen, so this is a restructure of its Labs section | D8, Q9 |
| 9 | Make the Models button at the bottom of Dictation useful: pick the model for each language, download and delete models | Built, first version (not tried on a phone): Dictation > Speech models has the standard model (download), English (Faster English model with its download and delete) and Hebrew (Fast model, Whisper, full precision, each with download and delete). The dictation language each model serves is the section it sits in. Still missing: one place to choose among several models for the same language by a plain pick, and a Delete for the standard model. Notes from before: Needs a Models page that lists Whisper small, Faster English (Parakeet), the Hebrew q5_0 and full precision files and the Zipformer, each with a download, delete and use for this language action. Today those rows are scattered through Labs | D1, D2, Q1, Q9 |
| 10 | Languages shown by checkbox: only the checked ones appear in the lists | Built (CI green, not tried on a phone): Dictation > Languages shown, one checkbox list. It filters the Dictation language and Keyboard layout pickers, the keyboard's Language page and the space slide, and always keeps the language in use. Original notes: needs a saved set of shown languages, a checkbox list in settings, and the keyboard's Language page, Keyboard layout and dictation language pickers filtered by it (always keeping the active one) | D4, D6, Q8 |
| 11 | Backspacing to the end of the previous word shows autocorrect suggestions for that word | Built, in a limited form (CI green, not tried on a phone): backspacing over the space after a word reopens it, the strip shows the word and up to two completions, and a pick replaces it. Typo fixes for the reopened word are not offered, because they need taps. Notes from before: `KeyboardEngine.delete()` resets the word once the space is gone, and `TypingWord.restored()` makes a literal-only word with no taps, which offers no fixes. A real fix needs a reopened word that suggests from the letters alone (near words and completions, not spatial reading of taps that no longer exist), then a test for it |  |
| 12 | Language switching UI on the space bar when sliding (SwiftKey's arrows and live name) | Built (CI to confirm, not tried on a phone): with Slide space on, the bar shows the language between arrows, and past the switching distance it already shows the language the lift will switch to. SwiftKey's reference video is the model for this |  |
| 13 | A ",!?" hint above the period | Built, on the letters page. It matches the marks a hold of the period offers |  |
| 14 | Haptics: short press 1 tick. Hold: a click at the press, one when the hint pops up, one on the release | Built: the click when a hold opens is now on by default, "Tick on every release" is off by default, and choosing a held option now ticks on the release too. Not tried on a phone |  |
| 15 | Tapping a word moves the cursor to its end | Built, Keyboard > Edit a tapped word (on by default). Once the cursor rests in a word for 150 ms, it moves to the word's end |  |
| 16 | The tapped word is underlined and its suggestions show (SwiftKey's generic behaviour) | Built with 15: the word becomes the underlined composing text and the strip shows the same suggestions as backspacing into it. Not tried on a phone |  |
| 17 | Held backspace deletes whole words, on by default | Built: the existing Delete words when held setting is on by default in the fork |  |
| 18 | Android's red underline and Add to dictionary on Hebrew words (seen with Gboard and Hex, not SwiftKey) | Not fixable from the keyboard as far as I could find. It comes from the system spell checker, which follows Android's own spell checker languages, not the keyboard. Workaround on the phone: Settings > System > Languages > Spell checker, turn it off or add Hebrew. Why SwiftKey avoids it is unknown. Open |  |
| 19 | Themes in the Hex menu and in settings | Built: Keyboard > Theme in settings and Theme in the Hex menu. The default layout comes first, with the key colors listed below it as its customization. A color turns the key colors on, the default turns them off. The Labs key colors toggle is gone |  |

## Notes on what was built

1. **Emoji on Enter.** On the letters page the emoji key is removed and space takes its width. Enter gets a small emoji in its corner. Holding Enter offers an emoji, and lifting on it opens the emoji panel. The symbol pages keep their number pad key. `KeyboardPage.emojiOnEnter`, `KeyPlaneView.layBottom`.
2. **Slide space.** With the lab on, a slide of at least 56 dp across space switches the layout when the finger lifts (right for next, left for previous) and types no space. It cycles the layouts of the phone's languages (plus the current one), or every enabled layout if the phone has fewer than two. It pins the layout the way Keyboard > Keyboard layout does, so Automatic dictation follows it. The cursor slide is off while the lab is on, so the Hold space trackpad is the way to move the cursor. `HexKeyboard.switchLayout`.
3. **High contrast.** Pure black keys with white labels on the light keyboard, pure white keys with black labels on the dark one, yellow pressed keys in dark, deep blue action key. Every label pair is above 7:1 (checked in `HighContrastTest`). The keyboard background and the strip keep the system colours.
4. **Release tick.** Every key that types as it lifts ticks, not only after 200 ms. `KeyCap.typedOnLift`.

## 5 and 6: suggestions

Historical note, written before the Hebrew model was built (see the end of this file). The strip only offered your typed word in quotes because Hebrew had no typing model. A layout with no model (`hasModel = false`, as Russian, Arabic and now Hebrew) is read literally, and `TypingWord.strip()` returns just the typed word. English and the other shipped languages are not affected, so "word suggestions are crap" is the missing model, not a strip bug. Please say if English also feels wrong.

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
- **Hebrew dictation speed** (review D1, D3). The first measurement on a phone was 28 s and 40 s for one word with the 574 MB model at Whisper's full 30 s window. The window is now sized to the speech. Still unmeasured. Other costs: loading and hashing the model on each process start, and Hex's repeat guard re-decoding.
- **Quantized model.** `JoaoZaokk/ivrit-whisper-large-v3-turbo-ggml` q5_0, same SHA-256 as three other uploaders. Reproduced: whisper.cpp's quantizer (Hex's pinned commit) on ivrit.ai's fp16 file gives the same SHA-256. Not yet checked on Hebrew speech.
- **CI.** `.github/workflows/android-debug.yml` builds the debug APK and runs the JVM tests on pushes to `claude/**`.

## Zipformer Fast model (proof of concept)

Labs > Hebrew dictation > Fast model. Review: D2, D3, D7, Q2, Q3, Q4, Q6. It uses sherpa-onnx's prebuilt library, which imports dlopen, so `check-imports.cmake` exempts that one library from the dlopen and exports rules. Hex may not be listed on Google Play with this in the build. Before shipping, build sherpa-onnx and ONNX Runtime without dlopen or drop the option.

## Hebrew typing model (built)

`benchmark/typing/build-hebrew-model.py` builds `he.hextm` and `he.valid` from the OpenSubtitles 2018 Hebrew frequency list (hermitdave/FrequencyWords, CC BY-SA 4.0) mixed 50/50 by share with the words of Hebrew Wikipedia (CC BY-SA 4.0), with word pairs from Wikipedia. Checked on 20,000 held-out Tatoeba Hebrew sentences: 96.5% of their words are in the model, 99.4% in the model or its validity list. Not done: the full quality gate (it needs Hebrew tap sets built from the English benchmark input, which is not in the repository), and any check that Hebrew autocorrect leaves correctly typed words alone. Hebrew has no vowels in everyday writing, so test it on a phone before trusting autocorrect, and turn it off with the main Autocorrect toggle if it misbehaves. The two source datasets are share-alike, so the model files carry CC BY-SA 4.0 terms (see THIRD_PARTY_NOTICES.md). ivrit.ai transcripts were not used: those datasets are gated.


## Decisions taken

- Dictation follows the selected layout's language. "Automatic listens for the language" (the auto-detect) is off by default, so Hebrew on the Hebrew layout always goes to ivrit.ai. The switch is still in Labs. Its saved setting was reset by renaming the key.
- Emoji on Enter and Hide the emoji key are one Emoji key choice. The two old settings still hold the value.
- Space slide keeps the cursor on hold, not on a plain slide.
- Reopened words offer completions only, no typo fixes.
