# Review of the fork's Android changes

A design and product review and a quality review of everything on `claude/beautiful-johnson-ib1iyr` over upstream `dev`, written at commit `41e1a9c`. Fork-only conveniences, such as the Labs defaults, are not reviewed.

This file goes with [WISHLIST.md](WISHLIST.md). Each finding has an ID (D for design, Q for quality). A wishlist row that a finding touches names the ID, and each finding names its wishlist row. Tick the box and add the commit when a finding is fixed. If a finding is dropped, say why.

Suggested order: D1, Q1, Q4 (small changes that affect what you see when testing on the phone), then D2 with wishlist 9, then the rest.

## Design and product

- [x] **D1. Automatic dictation skips the ivrit.ai models on a Hebrew and English phone.** Hebrew goes to ivrit.ai only when it is the only language a dictation may be in (`SpeechOptions.ivrit` needs `languages == [Hebrew]`). Labs > Automatic listens for the language is on by default and makes the choices [Hebrew, English], so Hebrew on Automatic goes to stock Whisper small. Sliding to the Hebrew layout does not help. Only picking Hebrew by hand reaches the Zipformer or ivrit.ai's Whisper. Fix options: when detection picks "he", decode again with ivrit.ai, or treat a pinned Hebrew layout as Hebrew only. Wishlist: 2, 9. *Done: Automatic starts in ivrit.ai when Hebrew is the first language (`SpeechOptions.ivrit`, test updated). Trade-off: on a Hebrew layout, English speech is also written as Hebrew, so switch the layout or pick English.*
- [x] **D2. Deleting the Whisper download turns off the Fast model.** The Delete action on the Whisper row sets `hebrewModel = false`, which hides the Fast model rows. The Zipformer does not need Whisper, but the settings nest it under Whisper, and the 574 MB download row always shows. Fix: give the Fast model its own toggle now, and a proper home on the Models page later. Wishlist: 9. *Done: Deleting the Whisper file no longer turns the lab off. The Whisper rows still sit under the lab, the Models page will move them.*
- [ ] **D3. The Zipformer waits for the end of the recording.** It is a streaming model, but `Zipformer.decode` takes the whole recording when you stop and adds a 1 s silent tail. Feeding it audio while you speak would bring the wait after you stop close to zero. This is the next speed gain worth having. Wishlist: none yet (Hebrew dictation speed, under Other saved work).
- [ ] **D4. Slide space to switch layout has costs.** It turns off the space bar cursor slide (only hold, then slide, still moves the cursor). A slide shorter than 56 dp types a space. On a phone with one system language it cycles every layout, about 20. Each switch pins the layout, which also changes Automatic's dictation language, and the setting does not say so. Wishlist: 2, 10 (the language checkboxes fix the cycle length).
- [ ] **D5. Everyone pays the APK size for a Labs feature.** `libsherpa-onnx-jni.so` (ONNX Runtime linked in) ships in every build. `he.hextm` and `he.valid` add about 6.3 MB, stored uncompressed (`noCompress`). Fix options: download the Hebrew typing model on demand like the speech models, or at least compress `.valid`. Wishlist: 6, Zipformer section.
- [ ] **D6. Hebrew dictation is not behind Labs.** `DictationLanguage.Hebrew` has no Labs gate, so every user sees Hebrew in the dictation list, and phones set to Hebrew now dictate Hebrew on Automatic with Whisper small. Arabic, the precedent, only added a layout. Upstream would expect a gate. Wishlist: 10.
- [ ] **D7. Play Store blockers.** The `dlopen` exemption must go before the Fast model can ship. Also unchecked: 16 KB page alignment of sherpa's `.so`, which Google Play needs for new apps. Wishlist: Zipformer section.
- [ ] **D8. Labs is crowded, and the emoji options overlap.** This work adds 5 keyboard toggles and up to 5 dictation rows. Hide the emoji key does nothing while Emoji on Enter is on. Make them one choice for the emoji key: Key, On Enter or Off. Wishlist: 1, 3c, 8.
- [x] **D9. Copy.** `hebrew_layout_detail` and the KDoc on `hebrewLayout` still say Hebrew has no typing model. The Fast model's download row reuses the `fast_english_*` strings, so check they read right for Hebrew. New strings are in English only, and the 8 other locales fall back to it. Wishlist: 6. *Done: the Hebrew layout copy is fixed. Other locales and the reuse of the `fast_english_*` strings are still open.*

## Quality

### Bugs and risks

- [x] **Q1. `Zipformer.state` makes a new flow on every read.** It is `val state get() = combine(...)`, and `HexSettings` calls `collectAsState` on it, so each recomposition restarts the collection. Fix: build it once (`stateIn`) or `remember` it. Wishlist: 9. *Done: `Zipformer.state` is built once.*
- [x] **Q2. A Zipformer failure loads 574 MB in the middle of a dictation.** If `Zipformer.decode` throws, `decodeStandard` calls `loadHebrew`, which reads and hashes the big file and frees the loaded Whisper model. A short failed dictation can take tens of seconds. Fix: fall back to the Whisper model already loaded. *Done: after a Zipformer failure a Whisper model already loaded is used.*
- [x] **Q3. The Zipformer stays loaded alongside Whisper.** After a Hebrew dictation, a dictation in another language loads Whisper while the Zipformer stays in memory (about 100 MB) until the keep timer. `loadHebrew` frees Parakeet but not the Zipformer. Fix: free it there and wherever the standard model loads. *Done: the Zipformer is freed when a dictation does not use it.*
- [x] **Q4. An empty Zipformer result is accepted.** `decode(...)?.let { return it }` returns `""` for audio it could not read, so Whisper never gets a chance. Fix: fall back when the text is empty and the recording is longer than about 1 s. *Done: an empty result for 1 s or more of audio falls back to Whisper.*
- [x] **Q5. High contrast may not follow a theme change.** The dark or light set is read from `uiMode` when `KeyPaints` is built. Check that the keyboard view is rebuilt when the configuration changes. Wishlist: 3. *Done: the keyboard rebuilds when the phone switches light or dark with High contrast on. Not tried on a phone.*
- [x] **Q6. The `check-imports` exemption matches by file name.** Any library named `libsherpa-onnx-jni.so` skips two rules. Pin its SHA-256 in the check as well. Wishlist: Zipformer section. *Done: the check pins the library's SHA-256. If the merged library is stripped, this check fails in CI and the pin needs the merged file's hash.*

### Code hygiene

- [x] **Q7. Misplaced comment.** In `SpeechOptions.kt`, the Full precision model comment sits above `hebrewFast`, not `hebrewFullPrecision`. *Done: moved.*
- [x] **Q8. Repeated layout filter.** `Spoken.enabled(it, feedback.arabicLayout, feedback.hebrewLayout)` appears 4 times in `HexKeyboard.kt`, plus Settings and `SpeechPreferences`. Add one helper. `SpeechPreferences.pinnedLayout` also reads the pref keys as raw strings instead of the `TypingPreferences` constants. Wishlist: 10. *Done: `TypingPreferences.layoutEnabled` replaces four copies. Also fixed a real bug: `SpeechPreferences` read the Hebrew layout switch with default off while the fork default is on.*
- [x] **Q9. Copied download rows.** The two Hebrew download rows in `HexSettings.kt` nearly repeat each other and the English one. A `ModelDownloadRow(state, store)` composable cuts about 30 lines and is the base for the Models page. `HexSettings.kt` is now about 1,170 lines. Wishlist: 8, 9. *Done: `ModelDownloadEntry` and `ModelActions` replace three copies of the row.*
- [x] **Q10. Default parameters that should be required.** `KeyCap` and `KeyCaps` take `releaseTicks` as a trailing default, and `SpeechModel.prepare` and `decodeStandard` take three Boolean defaults. Pass `SpeechOptions` or make them required, so a wrong call does not compile. Wishlist: 4. *Done: the Boolean defaults are gone, all callers pass them.*
- [x] **Q11. Unused API.** `Zipformer.installed()` is never called. *Done: removed.*

### Tests

- [ ] **Q12. Missing tests.** The decode order (Zipformer, then ivrit.ai's Whisper, then standard). The `ivrit` gate with Automatic choosing among languages (a test would have caught D1). Slide space to switch layout, Emoji on Enter and Tick on every release. Wishlist: 1, 2, 4.
- [ ] **Q13. Nothing has run on a phone.** Track phone checks in the wishlist's status column as each item is tried.

### Build

- [ ] **Q14. `downloadSherpa` has no retry.** A network failure fails CI outright. Minor, since the CI is fork-only.

## Questions for later

Gathered while working through the findings. A default listed next to a question is only what the code does today. It is not a decision, and nothing is done about an item until it is answered. Items answered are listed under Decided at the end.

1. **D1.** On a Hebrew layout (or a Hebrew phone) Automatic now starts in ivrit.ai, which cannot detect languages. English speech there is also written as Hebrew, so you switch the layout or pick English. Is that right, or do you want a per-dictation way to say "English this time" (for example the existing hold of space)?
2. **D6.** Should Hebrew dictation sit behind Labs, as upstream will probably expect, or stay in the language list in the fork?
3. **D5.** Should the Hebrew typing model (6.3 MB) and the sherpa library (22 MB) move to an on-demand download, to keep the base APK small?
4. **D7.** The dlopen import in sherpa-onnx still blocks a Play listing. Do you want me to try building ONNX Runtime without it, or plan to drop the Fast model before listing? The library is 16 KB aligned already (checked), so only dlopen remains.
5. **D4.** Slide space to switch layout removes the cursor slide on space. OK, or should the cursor slide return when the layout slide is not at the ends of the bar?
6. **D8.** Merge Emoji on Enter and Hide the emoji key into one choice (Key, On Enter, Off)?
7. **3b.** The Graphite key color is a guess at SwiftKey's grey. A screenshot of the keyboard you want to match would let me tune it.
8. **11.** The reopened word offers completions only. Do you also want typo corrections there? That needs a new way to read the typed letters without taps.
9. **Wishlist 18 (red underline on Hebrew).** Answered: it is Android's system spell checker. I could not find a way for a keyboard to switch it off, and cannot tell why SwiftKey avoids it. A fix to try on the phone first: Settings > System > Languages > Spell checker. If SwiftKey really behaves differently with that on, tell me the app you saw it in and I will dig further.
10. **Wishlist 15 and 16.** Decided: parity with SwiftKey, as built.
11. **Wishlist 12.** Decided: arrows only with two or more layouts, as built.
12. **Wishlist 19.** Decided: one Theme. The default layout, with the key colors as its customization. Built.

## Decided

D1 (dictation follows the layout, auto-detect off), D4 (as is), D8 (merged into Emoji key), wishlist 11 (completions only), 3b (Fluent Adaptive, measured from the SwiftKey video), wishlist 18 (it was Gboard's spell checker).

## Still open, waiting for an answer (nothing done on these)

- **D7.** The `dlopen` import in the sherpa library and Google Play: build ONNX Runtime without it, drop the Fast model before listing, or ignore it.
- **D6.** Hebrew dictation behind Labs or in the language list.
- **D5.** The sherpa library (22 MB) and the Hebrew typing model (6.3 MB) bundled, or downloaded on demand.
- **D3.** Feeding the Zipformer audio while you speak.
- **Q12.** Tests for the decode order and the gestures.
- **D9.** Translations of the new strings.
