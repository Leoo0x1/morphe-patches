# Patches

> Generated from `patches-list.json` — **v1.3.0-dev.4** (`dev`) · **38 patches** across **3 apps** · back to [README](README.md)

---

## Discord (com.discord)

**Supported versions:** `351.11 - Stable`

| Patch | Details |
|---|---|
| **Block telemetry hosts** | Makes every TLS connection to Sentry, AppsFlyer, OneLink, Qualtrics, Firebase Analytics and Crashlytics fail, by adding these domains to the network security config without a trust anchor. Discord's own traffic is not affected. |
| **Disable Cronet media networking** | Makes media playback use ExoPlayer's own HTTP stack instead of the Cronet engine from Google Play services, so Google no longer sees CDN URLs and timings. |
| **Disable OTA bundle updates** | Stops Discord from downloading and applying a new JavaScript bundle at runtime. The bundle is verified with an MD5 hash from the same server, so a compromised certificate replaces the code that holds the login token. |
| **Disable Sentry crash reporting** | Stops crash reports, breadcrumbs and logcat buffers from being sent to Sentry by initialising the SDK with an empty DSN, the same way Discord's debug builds do. The SDK stays initialised, so nothing else breaks. |
| **Disable install attribution** | Stops Discord from initialising AppsFlyer and from collecting the Google Play install referrer, so installs are no longer attributed and no advertising or FCM identifiers leave the device. Regular discord.com and discord:// links still open the app. |
| **Disable installed app probing** | Stops Discord from checking whether other apps are installed and removes those apps from the manifest's package visibility list, so the app inventory cannot be used as a device fingerprint. |
| **Disable logcat capture** | Stops Discord from continuously reading the app's logcat output, which is uploaded with crash reports. Message fragments, channel IDs and URLs were part of that buffer. |
| **Disable screenshot detection** | Stops Discord from watching MediaStore for screenshots, so it no longer reads the names, paths and dates of images in shared storage. |
| **Disable touch telemetry** | Stops Discord from recording taps and inferring which conversation was touched, by making the touch analytics module inert in both directions. |
| **Harden exported components** | Stops other apps from binding Discord's RPC service, which accepts connections from any caller, and from launching its incoming call screen. Both components keep working for Discord itself. |
| **Narrow WebView file provider** | Limits the WebView's content provider to Discord's own external files directory. Its manifest root covered the whole of shared storage, so a URI grant could point at any file on the SD card. |
| **Remove Google Analytics components** | Removes the Firebase and Google Analytics background services and the datatransport upload machinery that ships with them. Push notifications are not affected; check the app after applying in case a library expects the component. |
| **Remove debug artifacts** | Deletes React Native development sample pages and coroutines debug resources that ship in the release build, and clears the internal build server address that is exposed as a string resource. |
| **Remove privacy-invasive permissions** | Removes the permissions Discord only needs for contact sync, advertising ID, install attribution, the in-call overlay and OEM cross-app data access. Reading contacts, the advertising ID and the install referrer then fail closed. |

---

## Pixel Camera (com.google.android.GoogleCamera)

**Supported versions:** `11.3.038.1034874806.21`

| Patch | Details |
|---|---|
| **Block telemetry and AI hosts** | Adds a network security config with an empty trust anchor for ClientTracing, C2PA registration/timestamping, Camera Coach (Pixel Daimon) and Google Analytics hosts, so TLS connections to them fail inside the camera app. Other destinations, including Aratea model downloads, are not affected. |
| **Disable Camera Coach** | Disables Pixel Camera's Camera Coach (Gemini / Pixel Daimon) at its master feature flag: the Phenotype key is renamed so the shipped config cannot override it, and its default is changed from true to false. The Coach guidance UI and its AI request paths stay off. |
| **Disable Content Credentials (C2PA)** | Forces Pixel Camera's C2PA Content Credentials feature gate off, so the app no longer provisions hardware-backed keys, requests C2PA certificates or timestamps from Google, or embeds Content Credentials metadata in captured media. |
| **Disable Google Primes telemetry** | Stops Pixel Camera's Google Primes stack from initialising its metric collectors, logging network and app events, transmitting Clearcut metric snapshots (including lifeboat crash uploads) and capturing native crashes. The camera still captures and processes photos normally. |
| **Disable app backup** | Turns off Android backup and removes Pixel Camera's custom backup agent, so its settings, databases and serialised camera data can no longer be uploaded through cloud backup or copied during device transfer. |
| **Disable optional background components** | Disables legacy Google Analytics v4, the Compose preview debug activity, retail-demo and Pact camera servers, Wear remote control, the Sideline camera-HAL updater and KeepAlive prewarm jobs. Wear remote shutter, Google Photos camera-server integration and retail-demo mode stop working; the camera itself is unaffected. |
| **Harden exported components** | Stops other apps from accessing Pixel Camera's exported debug providers, Pact camera server, Wear remote control, ProcessingBoost/retail demo services and store marketing deep-link alias. The components keep working inside the app. |
| **Open gallery instead of Google Photos** | Makes the thumbnail and review-photo buttons open the system image gallery instead of requiring Google Photos. A plain implicit VIEW intent with MIME type image/jpeg shows Android's Open-with resolver with Just once / Always, remembers the chosen gallery, and opens the gallery's all-media browser with photos and videos, so the Photos required dialog no longer appears. |
| **Remove privacy-invasive permissions** | Removes 19 permissions Pixel Camera only needs for geotagging, nearby Wi-Fi/local network features, Wear casting, the Sideline HAL updater, Primes storage metrics, Camera Coach (AICore) and C2PA timestamps. Camera, microphone and media permissions stay so the app still opens and captures normally. |

---

## X (Twitter) (com.twitter.android)

**Supported versions:** `12.51.0-prod.01`

| Patch | Details |
|---|---|
| **Disable Braze SDK** | Prevents Braze from being configured even if the server enables its feature switch by renaming the switch key at every call site, makes the custom event logger a no-op, and disables the Braze WebView, Content Cards, push trampoline and push receiver manifest components. |
| **Disable Datadog logging in ScribeUp** | Stops ScribeUp (X Money) from initialising the Datadog logs SDK and makes its log and exception helpers no-ops, so subscription and payment job details are no longer sent to Datadog. |
| **Disable Firebase Analytics, Performance and Sessions** | Adds false manifest collection flags for Firebase Analytics, Performance and Sessions, matching the existing disabled Crashlytics flag. FCM push notifications and Firebase Installations keep working. |
| **Disable Google SSP and GMA ads** | Forces X's Google SSP ad decision to Disabled, disables the DSP and mock-ad flags, and skips MobileAds initialisation so no ad units are requested even if the server changes the feature switch. Local SSP diagnostic, immersive and paid-event/slot-fate scribe switches are turned off too. |
| **Disable Grok analytics** | Stops Grok and Xlite analytics events from being sent to X Scribe and grok.com/_data/v1/analytics. Grok chat and voice continue to use their own API and websocket paths. |
| **Disable X Scribe telemetry upload** | Stops X's own telemetry from being uploaded by returning Worker success from ScribesWorker before any batch is sent to api.x.com/1.1/jot/client_event. Local defaults for Scribe, Perftown sampling, control-tower probes and session logging are also disabled. |
| **Disable installed app inventory** | Stops X from scanning for ~90 social, crypto, finance and AI apps and uploading the installed-app inventory to write_user_installed_apps. The 86 matching package-visibility queries are removed so the packages are not visible to the app at all. |
| **Disable promoted ad logging** | Stops PromotedContentLogger from draining its local queue or POSTing promoted ad impressions, clicks and video events to promoted_content/log.json, and turns off its local feature-switch default. First-party promoted posts still render. |
| **Enable media downloads** | Adds Save Photo / Save Video / Save GIF for all post, viewer and gallery media by forcing isDownloadable true, downloads photos at 4096px instead of ?name=large, bypasses the Premium gate on the video tab's Download Video action and skips the Premium watermarked-video path. |
| **Enforce HTTPS** | Turns off cleartext traffic and adds a network security config that only trusts system CAs and denies cleartext for all hosts, closing any accidental http:// fallback. X's pinned HTTPS API and CDN traffic is not affected. |
| **Remove device-risk package queries** | Removes the 339 manifest package-visibility queries X uses to probe for VPNs, GPS spoofers, emulators and root managers, so those packages are hidden from the app. A real tradeoff: X's local root/VPN/emulator detection no longer sees those packages. |
| **Remove legacy permissions** | Removes eight legacy declarations: external storage read/write (already capped at API 32/28), Bluetooth (capped at API 30), Samsung and OPPO launcher badge/settings permissions and alarm scheduling. Nothing used on Android 10+. |
| **Remove privacy-invasive permissions** | Removes 13 permissions X only needs for advertising ID, Privacy Sandbox, install attribution, promoted notifications, location, contacts, calendar, phone state, screenshot detection and overlay access. Core timeline, DMs, posting, media and push notifications keep working. |
| **Remove promoted posts and ads** | Filters X's first-party promoted posts, RTB image ads, promoted trends and promoted event summaries out of every timeline, including items nested in timeline modules, before they reach the UI. Server-delivered ads are removed while normal timeline items keep working. |

---

## Universal

| Patch | Details |
|---|---|
| **MicroG support** | Redirects Play services to Morphe MicroG, so the app uses microG on devices without Google Play services. Morphe MicroG must be installed. Apps that refuse to run without the original Play services signature may need their own patch as well. |
