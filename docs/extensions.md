# Sources and extensions

Nuru ships with a built-in **MangaDex** source and can install and run
Tachiyomi / Mihon / Aniyomi style extension APKs.

## Built-in MangaDex source

- Search and popular titles from `https://api.mangadex.org` (no API key).
- Covers from `uploads.mangadex.org`, English chapter feed, and page images
  from the MangaDex@Home network (`/at-home/server/{chapterId}`), preferring
  the data-saver quality.
- Licensed chapters that MangaDex only links externally (`pages: 0` with an
  `externalUrl`, for example Manga Plus) are shown as external and open in
  the browser instead of the reader.

## Installing extensions

Open **Extensions** in the app:

1. The default repository is the Keiyoushi index
   (`https://raw.githubusercontent.com/keiyoushi/extensions/repo/index.json`).
   Any Tachiyomi-style repository index URL can be pasted instead; both the
   current manifest format (`extensionList.extensions[]`) and the legacy
   `index.min.json` array format are understood.
2. Filter by name or language and tap **Install**. The APK is downloaded and
   handed to the Android package installer, so installing unknown apps must
   be allowed for Nuru.
3. Installed extensions are detected through their
   `tachiyomi.extension.class` (manga) or `tachiyomi.animeextension.class`
   (anime) manifest metadata and loaded with a `DexClassLoader`. Manga
   sources then appear next to MangaDex in **Discovery** and work through the
   same search → details → chapters → reader flow.

## Compatibility layer

Extensions are compiled against the Tachiyomi source API, so Nuru provides
that API surface under its original `eu.kanade.tachiyomi.*` packages:
`Source`, `CatalogueSource`, `SourceFactory`, `SManga`, `SChapter`, `Page`,
`MangasPage`, filters, `HttpSource`, `ParsedHttpSource`, the network helpers
(`GET`/`POST`, `NetworkHelper`), and `Response.asJsoup()`. RxJava 1, OkHttp,
and Jsoup are bundled for extensions that expect them.

Known limits of this first version:

- Extensions that depend on additional host libraries (for example Injekt
  injection, Cloudflare bypass helpers, or preference screens) may fail to
  load or run; they are skipped instead of crashing the app.
- Anime (Aniyomi) extensions are detected and listed, but anime playback is
  not implemented yet.
- Extension signing keys are not verified yet; only install extensions from
  repositories you trust.
