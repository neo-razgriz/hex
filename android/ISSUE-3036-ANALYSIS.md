## Hebrew on Android: keyboard layout and dictation

Analysis only, no code proposed for merge. Everything below was read from `dev` (Android sources, `android/README.md`, `android/benchmark/README.md`) and the desktop and iOS sources that already handle Hebrew. Anything I could not check is marked **unverified**.

### What exists today

| Piece | State |
| --- | --- |
| Android keyboard layouts | `Spoken` has English, Spanish, German, Norsk, French, Italian, Portuguese, Russian, Magyar, Svenska, Turkce, plus Arabic as an off by default Labs layout (`labs = true`). No Hebrew. |
| Android dictation languages | `DictationLanguage` has 15 entries (Chinese was added last in #4212). No Hebrew. |
| Android speech engine | whisper.cpp through `hexspeech.cpp`, default model Whisper small Q5_1 (190 MB), tiny bundled. Optional Labs model for English only: Parakeet through transcribe.cpp, built with a Parakeet only patch. |
| Desktop | Ships `ivrit.ai Whisper large-v3-turbo` (GGUF Q8_0, 886 MB, Apache-2.0). Hex's table lists it at about 19x realtime and 18.45 WER. It always runs with the Hebrew hint because the fine-tune lost language detection. |
| iOS | Hebrew is dictated through Apple's `DictationTranscriber`, and there is no Hebrew layout. iOS keeps the keyboard on English for a Hebrew phone ("Hebrew has no layout yet" in `KeyboardLayoutTests`). |
| `ios-hebrew-dictation` branch | One commit on top of `dev` (a56e244), changing only `SpeechModelInstall.swift`, `dictation.md` and one test. It fixes iOS saying "Hebrew isn't available on this iPhone yet. Try English." for a hand picked language, and now hands it to Hex to download. It carries no Android work and no ivrit.ai model, so it is background and not something to build on. |

### Part 1: Hebrew keyboard layout

This is the easy half, and Arabic shows the exact shape of the change.

**Files an Arabic style layout touches**

- `speech/SpeechOptions.kt`: a `Spoken.Hebrew("he", "עברית", hasModel = false, labs = true)` entry.
- `keyboard/KeyboardLetters.kt`: the letter rows.
- `keyboard/LetterFeedback.kt`: held options.
- `typing/TypingPreferences.kt`, `HexSettings.kt`, `keyboard/HexKeyboard.kt`: the Labs switch. Today the gate is written as `it == Spoken.Arabic && typing.arabicLayout` in four places (`HexSettings.kt` lines 166 and 884, `HexKeyboard.kt` lines 127 and 132), so a second lab layout is the moment to turn that into one helper, for example `Spoken.enabled(typing)`, instead of copying the condition.
- `res/values*/strings*.xml`: toggle title and detail, in every shipped language.
- A test file like `ArabicLayoutTest.kt`, and a line in `android/README.md`.

**Rows.** `KeyboardView` forces `LAYOUT_DIRECTION_LTR`, and the Arabic strings are stored left to right in the order the keys sit on screen, so no right to left view handling is needed. Hebrew can do the same. The standard Israeli layout (SI 1452) puts these letters on the QWERTY positions:

```
row 1  ק ר א ט ו ן ם פ        (E to P, 8 letters)
row 2  ש ד ג כ ע י ח ל ך ף    (A to semicolon, 10 letters)
row 3  ז ס ב ה נ מ צ ת ץ      (Z to period, 9 letters)
```

All 27 letters are present (22 plus 5 final forms). Open question: whether the phone layout should add the two other SI 1452 keys (`/` and `'`) to make row 1 ten wide, or stay at 8 and let `KeyboardMetrics.sideWidth` center it. I could not inspect Gboard's or Apple's Hebrew keyboard from here, so the final row shapes need a check against a real device by someone who types Hebrew.

**Hebrew specific details**

- No capitals, so shift types the same letters, as with Arabic.
- Digits stay 0 to 9, so unlike Arabic there is no digit set to swap and `commaText` can stay a comma.
- Punctuation marks worth holding: geresh (׳) on the apostrophe, gershayim (״) on the double quote, maqaf (־) on the hyphen.
- No typing model, same as Arabic and Russian: `hasModel = false`, letters type as tapped, `typingLayout` returns null, and `swipeUnreadableIn` already names the layout in the strip.
- Final forms are separate keys, so no key shaping is needed.
- The strip, cursor movement and `Insertion.kt` spacing need an on device check with mixed Hebrew and Latin text. Parentheses mirror under bidi, so insertion next to a bracket is worth a manual test.

**Suggested gate:** a new Labs switch, off by default, in line with the Arabic precedent (#2421).

### Part 2: Hebrew dictation

There are three realistic routes. They can ship in order.

**A. Add Hebrew as a dictation language on the existing Whisper small.** Add `Hebrew("he", "עברית", Spoken.Hebrew)` to `DictationLanguage`. Whisper is multilingual and `whisper_lang_id("he")` works, so nothing in `hexspeech.cpp` needs to change. No new download. Cost is quality, because stock small Hebrew is weak. I have no Hebrew number for it on this device, and the repo benchmark does not include Hebrew. A Hebrew clip set would have to be measured before claiming anything. Follow the Chinese commit (#4212) for what else a language touches: `Insertion.kt`, `SpokenText.kt` sentence ending, README language count.

Items to decide for A:
- Whether `SpokenCleanup` should be left to skip Hebrew (the README says languages it does not read are skipped, which is the safe default).
- Whether Labs › Automatic listens for the language can include Hebrew as a candidate. With stock Whisper it can, with the ivrit.ai fine tune it cannot (see below).

**B. ivrit.ai Whisper large-v3-turbo through the existing whisper.cpp path, as an opt in download.** `Whisper.load(assets, file)` already takes a model file path, and `SpeechModel.load` already switches between the bundled and the downloaded model. So a Hebrew model is mostly a second `ModelStore` entry (pinned revision, size, SHA-256, Wi-Fi first, like `small` and `english`) and a choice of file when the language is Hebrew, in the style of `engineFor` and `Engine`. The same architecture means Whisper large-v3-turbo compatible code in `hexspeech.cpp` should apply, though the 128 mel bins of the large models versus 80 for small is **unverified** against Hex's patched whisper.cpp (`whisper-threadpool.patch`, `whisper-state-timings.patch`, the encoder window sizing), and needs a test run.

What the model repositories show (checked on Hugging Face):

1. **ivrit.ai already publishes a whisper.cpp file**, `ivrit-ai/whisper-large-v3-turbo-ggml` (Apache-2.0). It is one `ggml-model.bin` of **1,624,555,275 bytes (1.6 GB)**, which looks like unquantized fp16. Hex would need to quantize it (for example Q5) and host its own pinned copy to get a sensible size. The Q5 size is still **unverified**, and I would expect it to land around 550 to 600 MB.
2. **Size and memory.** Even quantized, that is about three times Whisper small's 190 MB. The repo's benchmark has small peaking at roughly 340 to 500 MiB of native memory. The turbo model has a 32 layer, 1280 wide encoder against 12 layers and 768 wide for small, about 7 times the encoder arithmetic by my back of envelope count (an estimate, not a measurement). The benchmark's own estimate for small on a Snapdragon 695 class phone is already 3 to 7 seconds for a short clip. Dictation runs inside the keyboard's process, and `SpeechModel` notes that loading a model is what gets that process killed (`SHORT_OF_MEMORY = 300 MB`). So B needs a memory and speed run on a mid range phone before it is offered.
3. **128 mel bins versus 80** for small, against Hex's patched whisper.cpp (`whisper-threadpool.patch`, `whisper-state-timings.patch`, the encoder window sizing) is **unverified** and needs a test run.
4. The fine tune lost language detection, so Hebrew through this model is always a single language dictation and cannot take part in Automatic listens for the language.

**C. ivrit.ai `zipformer2-66m-streaming-he` through sherpa-onnx.** Checked on its model card:

| Fact | Value |
| --- | --- |
| Model | 66M parameter streaming Zipformer2 transducer, by Yakov Kolani, mirrored by ivrit.ai |
| Size (sherpa-onnx int8) | encoder 70.5 MB, decoder 1.0 MB, joiner 0.8 MB, about **72 MB** in all, plus a 17 KB `tokens.txt` |
| Licence | **CC-BY-4.0** (not Apache-2.0), so it needs attribution in `THIRD_PARTY_NOTICES.md` |
| Input | 16 kHz mono, 80 dim fbank, decodes in 1.28 s chunks |
| WER on ivrit.ai test sets (eval-d1 / eval-whatsapp) | this model 5.1 / 8.9, int8 export 5.3 / 8.8, ivrit.ai Whisper large-v3-turbo 5.3 / 7.1, stock Whisper large-v3-turbo 8.4 / 12.8 |
| Limits stated by the authors | English is weak (spelled letter by letter), numbers come out as words or digits inconsistently |

So it is roughly the same accuracy as the 1.6 GB class model at about 4.5 percent of the size, and far better than stock Whisper on Hebrew. These WERs are the authors' numbers on their own test sets, not something I measured on a phone or on Hex's audio path. The card does not give a phone speed or memory figure. Costs on the Hex side:

- A second inference runtime, sherpa-onnx (Apache-2.0) with onnxruntime, as another native library, in the way `libhexenglish.so` carries Parakeet. I could not list sherpa-onnx's Android release assets from this session, so prebuilt ARM64 libraries and their APK size are **unverified**. Hex's existing rule of one native library per engine, loaded only when used, fits.
- A third engine case next to `Standard` and `English` in `engineFor`, with its own load, abort and result types.
- Batch use on the recorded PCM keeps the integration small, because `Recognizer.decode` takes the whole clip. The model is streaming, so true live text can come later. The 1.28 s chunking means the clip needs trailing silence flushed at the end, as the card's example does.
- Output has no punctuation or casing needs for Hebrew, but numbers and Latin words are weak, so Hex's `SpokenNumbers` and cleanup steps should be tried before assuming they help.
- Hex's existing path for new engines is transcribe.cpp, which desktop already uses. Whether it will support this zipformer on Android is something only the maintainers can say.

### Recommendation

1. **Part 1 plus route A as one small change** behind a Labs switch: a Hebrew layout and Hebrew as a dictation language on Whisper small. It is low risk, mirrors #2421 and #4212, and gives Hebrew users typing and basic dictation right away. State plainly that quality is limited until C or B lands.
2. **Make the zipformer (C) the primary ivrit.ai route.** It is about 72 MB against 1.6 GB, the authors report accuracy level with ivrit.ai's large Whisper fine tune, and it avoids the memory risk that dictation in the keyboard process makes serious for B. Its costs are the new runtime and the CC-BY-4.0 attribution. Prototype it in batch mode first.
3. **Keep B as the fallback or a later quality option** only if a phone measurement shows it fits. It reuses the existing whisper.cpp path but needs a quantized, self hosted file and is heavy.
4. Before choosing, run on one mid range Android phone: decode time for a 5 s and a 15 s Hebrew clip, peak native memory, and WER on a small Hebrew set, for stock small, the zipformer and ivrit Whisper turbo (Q5). Offer any ivrit.ai model as an explicit opt in Labs download, Wi-Fi first, with a pinned revision and SHA-256, never bundled.

### What I could not do from this session

- Open issue 3036 itself. The GitHub API is not enabled for `anomalyco/hex` here, so this analysis follows the request as relayed to me, not the thread.
- Measure anything. The model facts above come from the Hugging Face repositories and model cards. No model was downloaded or run, so there are no speed, memory or accuracy numbers from a phone or from Hex's audio path.
- List sherpa-onnx's prebuilt Android libraries, so their size per ABI is unknown.
- Build or run the Android app. There is no Android SDK in this environment, so no code was compiled or tested, and none is attached.
- Look at Gboard's or Apple's Hebrew keyboards, so row shapes above come from the SI 1452 standard, not from a phone.
