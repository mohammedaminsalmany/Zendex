# Zendex

**Live tech news, in one clean feed.**

Zendex reads the public RSS and Atom feeds of the biggest technology publications and shows them as one fast, calm, distraction-free feed. There are two ways to read it:

- **Zendex for Android** — a native app in Kotlin and Jetpack Compose, with offline reading, background sync and a liquid-glass interface. This is v2.0.
- **Zendex Web** — the whole reader as a single `index.html` file: no framework, no build step, no dependencies.

Neither one needs an account, a sign-in, or a server.

---

## Get it

**Android app (v2.0.0)** — download the APK from the release page:

➡️ **https://github.com/mohammedaminsalmany/Zendex/releases/tag/v2.0.0**

Open `zendex_v2.0.0.apk` on the phone and allow installation from your browser or file manager when Android asks — Zendex is distributed here directly, not through Google Play. It runs on Android 7.0 (API 24) and newer, and the interface, stories and images are laid out for phones.

> If you still have the 1.0 build installed, it stays as its own app: 1.0 was a WebView wrapper under `co.median.android.krldrmj`, while 2.0 is a native app under `app.zendex.news`. Installing 2.0 does not replace 1.0 — uninstall the old one whenever you like.

**Web** — `index.html` is the whole app. Open it in a browser, or put it on any static host (GitHub Pages, Netlify, an S3 bucket, your own server) and open the URL on a phone. Add it to the home screen from the browser menu to run it full-screen.

## Sources

Stories are read live from each publisher's own public feed:

| Source | Feed | Default |
| --- | --- | --- |
| The Verge | `theverge.com/rss/index.xml` | on |
| TechCrunch | `techcrunch.com/feed` | on |
| Ars Technica | `feeds.arstechnica.com` | on |
| Wired | `wired.com/feed/rss` | on |
| Engadget | `engadget.com/rss.xml` | on |
| Hacker News | `hnrss.org` (front page, 150+ points) | on |
| MIT Technology Review | `technologyreview.com/feed` | off by default |

Any of them can be switched off, and any other RSS or Atom feed — in any language — can be added from **Profile → Add an RSS feed**. Headlines and summaries come from the feed itself; **Read full story** opens the article on the publisher's site.

## What's in the Android app

- **One merged feed** — every story from every enabled source, newest first, grouped by day with relative timestamps, a "N new stories" pill when something arrives, pull to refresh, back-to-top, and paging ("Show 20 more") so long lists stay smooth.
- **Liquid-glass interface** — a translucent bottom tab bar, source-filter menu and toggles drawn with real backdrop blur and spring-damped motion, plus a star that pulses on the loading screen.
- **Source filter** — a sheet listing every source with its story count; see one publication at a time, and check each source's live status (loading, loaded, or why it failed).
- **Read view** — a bottom sheet with the story's image, title, author, summary and tags. Pull it up to read full screen, swipe down to dismiss, or swipe to the next story.
- **Reader mode and text size** — warm-paper background and a serif face (Newsreader), with four text sizes and Inter for the interface.
- **Saved stories, offline** — bookmark any story and it stays on the device, readable with no connection. Read stories are tracked so the feed shows what's new to you.
- **Search** — across loaded and saved stories by title, summary, source and tag, with highlighted matches, recent searches and trending-topic chips.
- **Topic tags** — stories are tagged automatically from their text: AI, Apple, Google, Microsoft, Security, Chips, Space, EVs, Gaming, Funding, Policy, Social. Tap one to search it.
- **Background sync and notifications** — WorkManager refreshes the feeds every 15 minutes when the network is up and the battery isn't low, and posts one notification for the newest story; tapping it opens that story in the app.
- **Right-to-left ready** — Persian and Arabic headlines and summaries are laid out and aligned correctly, mixed with English text.
- **Light and dark** — the app follows the system theme.
- **Stays on the device** — stories, saved items and settings live in a local Room database and DataStore. No account, no analytics, no tracking, nothing sent anywhere but the feeds themselves.

### Build it yourself

Prerequisites: [Android Studio](https://developer.android.com/studio) with a JDK, and an Android SDK with API 36.

1. Open the project folder in Android Studio and let Gradle sync.
2. For a debug build, generate a debug keystore at the project root (the AI Studio export expects `debug.keystore` there):
   `keytool -genkeypair -v -keystore debug.keystore -storepass android -keypass android -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000`
3. Run the `app` configuration on an emulator or a device.

Release builds read their signing key from the `KEYSTORE_PATH`, `STORE_PASSWORD` and `KEY_PASSWORD` environment variables (defaulting to `my-upload-key.jks` in the project root), so point them at your own keystore.

The AI Studio export declares `versionCode 1` and `versionName "1.0"` in `app/build.gradle.kts` and `applicationId app.zendex.news`; the GitHub release for this build is tagged **v2.0.0**.

### How the app is put together

```
app/src/main/java/com/example/
  MainActivity.kt, ZendexApplication.kt
  data/remote/      FeedFetcher (OkHttp), RssParser (RSS 2.0, RSS 1.0/RDF, Atom; Jsoup cleanup)
  data/local/       Room database: cached, saved, read articles and custom feeds; DataStore prefs
  data/repository/  NewsRepository — fetch, merge, dedupe, cache
  sync/             NewsSyncWorker + NewsSyncScheduler (WorkManager, every 15 minutes)
  notifications/    NewsNotificationHelper (one channel, opens the story)
  ui/               ZendexApp (nav + shell), screens/ (Feed, Search, Settings), components/
                    (NewsCard, ArticleReaderSheet, StarLoadingPage, liquidglass/)
  ui/viewmodel/     ZendexViewModel — all UI state
  util/             ArticleActions, TimeFormatters, TextDirectionUtils (bidi/RTL)
```

- **Fetching.** OkHttp with 12-second connect/read timeouts, a 15-second call timeout, redirects followed and a 4 MB cap per feed; each feed reports its own failure reason instead of failing the whole refresh.
- **Parsing.** RSS 2.0, RSS 1.0/RDF and Atom are parsed with the platform XML parser, HTML in descriptions is flattened with Jsoup, only `http(s)` links are kept, and each story gets up to three tags — its source host plus automatic topic tags.
- **Merging.** Stories are de-duplicated by a hash of their link and merged newest first; a refresh that finds new stories shows them behind a pill rather than reshuffling what you're reading.
- **Storage.** Room holds the cached feed plus saved and read articles, so the last refresh is available offline; small preferences (theme, reader mode, text size, source filter, recent searches) go in DataStore.

## The web app

`index.html` is the same reader for the browser — one file, no dependencies. It is included in this repository unchanged (`public/assets/aistudio/index_f1444948.html` is an identical copy from the export) and it works on its own.

- **One merged feed**, newest first, with relative times and day grouping.
- **Source filter**, per-source status, and custom RSS/Atom feeds.
- **Read view** in a bottom sheet, expandable to full screen, with **reader mode** and four text sizes.
- **Saved stories**, readable offline; **read** stories dimmed.
- **Search** across loaded and saved stories with recent searches and trending topics; `/` opens it.
- **Topic tags**, light/dark/system theme, pull to refresh, automatic refresh every 10 minutes, and a "N new stories" pill.
- **Works offline** from the last cached feed, with retries and backoff.
- **RTL headlines**, keyboard navigation, and live-region announcements for screen readers.
- **Installable** — a web app manifest is embedded, so it can be added to a phone's home screen.

Browsers can't read most publishers' feeds directly (CORS), so the web app tries several delivery routes for every feed and keeps the first that works: a same-origin `rss.php?url=…` proxy (if you host the optional helper), then a direct request or the rss2json service, then public CORS proxies. Each route has a 10-second timeout. Nothing you change leaves the browser: feed toggles, custom feeds, saved stories, read stories, theme, reader settings and the story cache all live in `localStorage` under the `zendex.*` prefix. Any static host works; for the most reliable feed loading, add the small same-origin `rss.php` proxy described above.

## Repository layout

```
app/                  Android app (Kotlin + Jetpack Compose)
gradle/               version catalog and wrapper
build.gradle.kts      root build file
settings.gradle.kts   module includes
gradle.properties     Gradle settings
.env.example          placeholder for optional build-time secrets — no key is needed to read news
metadata.json         AI Studio project metadata
index.html            the complete web app
public/assets/        the exported web app files
README.md             this file
```

There are no credentials in this repository: the feeds are public, and the app needs no API key to run.

## Credits

All stories, images and trademarks belong to their publishers — The Verge, TechCrunch, Ars Technica, Wired, Engadget, Hacker News and MIT Technology Review. Zendex only reads their public feeds and links back to them.

Typefaces: Inter and Newsreader (SIL Open Font License). Icons: Solar icon set. Backdrop blur and shape libraries by [Kyant](https://github.com/Kyant0). The web build loads Vazirmatn by Saber Rastikerdar (SIL Open Font License) from jsDelivr for Persian text.
