# Zotero for Android — Boox / e-ink fork

This is a fork of [zotero/zotero-android](https://github.com/zotero/zotero-android) with changes for reading and annotating papers on e-ink tablets. It was developed and tested on a **Boox Tab X C** (Android 13, color Kaleido e-ink), but most changes help on any Android tablet.

Everything here is kept up to date with upstream `master`. Most features are submitted upstream as pull requests (see [Upstream status](#upstream-status)). The rest are e-ink specific tweaks that stay in this fork.

**Branches**

| Repository | Branch | Contents |
|---|---|---|
| [andrewjong/zotero-android](https://github.com/andrewjong/zotero-android/tree/boox-fit-to-content) | `boox-fit-to-content` | upstream `master` + all app changes below |
| [andrewjong/reader](https://github.com/andrewjong/reader/tree/boox-integration) | `boox-integration` | the reader commit upstream pins + all reader (PDF view) changes below |

The app branch's `reader` submodule points at the reader fork, so a recursive clone gets the right code.

---

## Features

### Reading PDFs

**Fit to Content** (reader **Aa** settings → *Fit to Content*, PDFs only)
PDFs open zoomed so that the page body fills the screen. Blank margins, the rotated arXiv identifier, line numbers, running headers and page numbers are left out. Figures wider than the text and footnotes are kept.
- The content area is detected by rendering a sample of pages at low resolution and measuring where the ink is.
- Running headers underlined by a full-width rule (CoRL, ICML, ICLR and some journals) are trimmed as well.
- In horizontal scroll mode both axes are fitted, otherwise the width. Edge-tap page turns keep the fitted zoom.
- **Content Margin** setting: None, Small (1%), Medium (4%) or Large (8%) of the screen kept around the content.
- Changing either setting refits the open document. A fit is recomputed for the current screen size each time a document opens.
- **Double-tap returns to the fit** after you zoom or pan. Double-tapping a fitted page zooms into the tapped block, so double-tap toggles between the two.

https://github.com/user-attachments/assets/3f8bb708-fcaa-4150-8f12-8d418c542c47

**Remember zoom and position per PDF**
Upstream only stores the page number. This fork stores each PDF's zoom and scroll position on the device and restores them when you reopen it. If you changed page on another device, only the zoom and horizontal position are restored. Documents you never zoomed keep opening with the default zoom.

**Double-tap the gutter to fit both columns**
On two-column papers, double-tapping the space between the columns zooms to show both columns, instead of zooming into one. Taps on text behave as before.

**Tap Figures to Zoom** (reader **Aa** settings → *Tap Figures to Zoom*, PDFs only, on by default)
A single finger tap on a figure or table opens it full screen in a zoomable viewer. Taps anywhere else behave as before.
- In the viewer, double-tap or pinch zooms, drag pans, and a single tap or Back closes it.
- Figures and tables are found through the structured text that Reading Mode also uses. It's generated in the background a few seconds after a PDF opens for the first time and kept on the device (up to 100 MB, least recently used documents are dropped first). Until it's ready, taps on figures behave as before.
- Off in Reading Mode and while an annotation tool is selected.

**Ignore swipes from the screen edge**
Boox's own gesture navigation (back, home, notification shade) also sends the swipe to the app, so the page used to pan along with every system gesture. Finger touches that start within 32 dp of a screen edge are now held back: if the finger moves, the touch is dropped. Edge *taps* (page turns), long presses and two-finger gestures still work. The stylus is not affected.

### Highlighting and text selection

**Highlight colors that read correctly on color e-ink**
- PDF highlights are drawn at **50% opacity** in light mode instead of 40%. At 40% on Kaleido panels, green looked yellow. Dark mode and Reading Mode are unchanged.
- **Orange is drawn with a redder hue** (#f15937 instead of #f19837), because Zotero's orange looks almost the same as its yellow on Kaleido. This is a display-only change: stored and synced annotation colors stay #f19837, so other devices see the normal orange. The color picker and sidebar in the app still show the original orange.

**Touch text selection fixes**
- **Selection no longer jumps by paragraphs** when a long-press drag or handle drag crosses a gap between text spans.
- **Highlight/underline drags end where your finger lifts**, instead of short of it (the last pointer moves were being dropped).
- **The selection menu always comes back** after dragging a selection. Selections starting at the beginning of a line used to leave the menu hidden until you scrolled.
- **Selection handles line up with the text** when the system font size isn't 100%. Boox sets 115% by default, which made the selection drift further from the text along each line.

### Library and downloads

**Show Items from Subcollections** (Settings)
A settings switch, as on iOS, for the existing option to list items from subcollections at any depth in a collection's items list. While it's on, the tag filter also lists tags from subcollection items, and *Download Attachments* includes subcollection items.

**Faster, visible batch downloads**
- **No more "Zotero is not responding"** when running *Download Attachments* on All Items or a large collection. Checking already-downloaded files ran on the main thread (over 15 s for ~900 items). It now runs in the background and reuses cached file hashes.
- A **progress strip** above the bottom panel shows "Preparing downloads…" and then "Downloaded X / Y". It updates only when a file finishes and has no animation, so it doesn't keep redrawing the e-ink screen.
- A **progress notification** with a Cancel button keeps downloads running while the app is in the background. On Android 13+ you're asked once for notification permission, and downloads work either way.
- Fixed items that kept showing a download at 0% after finishing.

https://github.com/user-attachments/assets/6a0390b5-c2b4-4137-b392-be98f8b55454

**Collection sidebar doesn't expand unrelated collections** on tablets
Includes [Gregor Lichtner's fix from zotero/zotero-android#322](https://github.com/zotero/zotero-android/pull/322), plus a follow-up that applies the expansion at the same time as the update that caused it.

### Stability

**Fixed WebView crashes on some image-heavy PDFs.** PDF.js didn't recognize Android WebView as Chromium, so it used `ImageDecoder`, which crashed the WebView renderer and the app with it. It's now turned off in WebView.

---

## Upstream status

| Feature | Pull request |
|---|---|
| Remember zoom and position per PDF | [zotero-android#352](https://github.com/zotero/zotero-android/pull/352) |
| Fit to Content, Content Margin, double-tap refit | [zotero-android#353](https://github.com/zotero/zotero-android/pull/353) + [reader#260](https://github.com/zotero/reader/pull/260) |
| Double-tap the gutter to fit both columns | [reader#261](https://github.com/zotero/reader/pull/261) |
| Show Items from Subcollections | [zotero-android#354](https://github.com/zotero/zotero-android/pull/354) |
| Batch download ANR fix, progress strip and notification | [zotero-android#355](https://github.com/zotero/zotero-android/pull/355) |
| Collection sidebar expansion | [zotero-android#322](https://github.com/zotero/zotero-android/pull/322) (by Gregor Lichtner) + follow-up |
| Tap Figures to Zoom | fork only for now |
| Edge swipes, selection fixes, font-size selection offset, ImageDecoder crash | fork only for now |
| Highlight opacity and redder orange | fork only (e-ink specific) |

---

## Building and installing

Prebuilt APKs aren't provided, so you need to build it yourself. The debug build installs as **"Zotero Debug"** (`org.zotero.android.debug`) alongside the Play Store Zotero app, with its own login and data.

Requirements: JDK 17, the Android SDK, Python 3, and Node.js ≥ 22.13 (for the reader).

```sh
git clone --recursive -b boox-fit-to-content https://github.com/andrewjong/zotero-android.git
cd zotero-android

# Bundled data, as in .github/workflows/android.yml
python3 scripts/bundle_translators.py
python3 scripts/bundle_translation.py
python3 scripts/bundle_pdf-worker.py
python3 scripts/bundle_citation_proc.py
python3 scripts/bundle_csl_locales.py
python3 scripts/bundle_styles.py
bash scripts/bundle_utilities.sh
bash scripts/bundle_document-worker.sh

# Build the reader from the submodule. Don't use scripts/bundle_reader.sh:
# it downloads upstream's prebuilt reader, which doesn't have these features.
(cd reader && npm ci)
bash scripts/bundle_reader_local.sh

./gradlew assembleDevDebug
adb install -r app/build/outputs/apk/dev/debug/app-dev-debug.apk
```

On Boox, if the launcher says "No activity found" after the first install, run `adb shell pm enable org.zotero.android.debug`.

---

## License

Zotero for Android is licensed under the [GNU Affero General Public License v3](COPYING), as is this fork. See [CONTRIBUTING.md](CONTRIBUTING.md) for how to contribute upstream.
