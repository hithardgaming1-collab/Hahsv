# Nova + Dragon + Dragon Shield

Three things in one app, all private and all running on your phone:

* **Nova**: a voice assistant. Speech recognition, the wake phrase and the voice that answers are offline. No account, no analytics, no server.
* **Dragon**: a fast, dark, dragon-themed **home screen (launcher)**. The glowing dragon eye in the dock is Nova's button.
* **Dragon Shield**: a **virus scanner for downloads**. Scan an app from any website *before* you install it.

Written for the **realme Narzo 50A Prime** (Unisoc T612, 4 GB RAM, Android 11), but it runs on any Android 8.0+ phone.

> **Status, honestly.** All the Kotlin code compiles with zero errors against the real Android 13 SDK (checked with
> `kotlinc`, using small stand-ins for AndroidX and Vosk). The manifest and every resource pass `aapt`, and 35 unit
> tests pass (`./gradlew testDebugUnitTest`; the scanner's verdict rules, link and file-name handling, and app search).
> **Not checked:** the Gradle build itself and how it behaves on a real phone, because neither was possible where
> this was written. Expect the odd small first-build or on-device issue. Send me the error text and I'll fix it.

## Get the APK

You need an APK to install. Pick whichever way suits you.

### A. From a phone, with GitHub (no PC needed)

1. Make a free account at github.com, then **New repository** (choose *Private*).
2. In the repo: **Add file → Upload files**, pick `Nova-Dragon.zip` (don't unzip it), and **Commit**.
3. **Add file → Create new file**. Name it exactly `.github/workflows/build.yml`, paste in the contents of the
   `android.yml` file that came with the zip, and **Commit**.
4. Open the **Actions** tab. The build starts by itself and takes about 6 to 12 minutes.
5. Open the finished run, scroll to **Artifacts**, download **Nova-Dragon-APK**, unzip it, and install the `.apk`.

To build again later, open Actions → *Build Nova APK* → **Run workflow**.

### B. From a PC, with GitHub

Unzip, then in the folder: `git init`, `git add .`, `git commit -m "Nova"`, add your GitHub repo as `origin`, and
`git push`. The workflow in `.github/workflows/android.yml` builds it. To also get a Release page with the APK attached, push a tag:
`git tag v1.1 && git push origin v1.1`.

### C. With Android Studio

**File → Open** the `Nova` folder, let Gradle sync, then **Run** with the phone plugged in (USB debugging on), or
**Build → Build APK(s)**. Or on the command line: `./gradlew assembleDebug`
(the APK lands in `app/build/outputs/apk/debug/`).

### Updating without "App not installed"

Android only accepts an update signed with the *same* key as the installed app. The workflow reuses one debug key
between builds, which works until GitHub clears its cache (about a week without builds). If an update says
"App not installed", either uninstall Nova first, or make your own key once and the problem never returns:

1. Run `tools/make-keystore.sh` (needs Java; in Termux: `pkg install openjdk-17`).
2. Add the four secrets it prints under **Settings → Secrets and variables → Actions**
   (`KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`). Keep the `.jks` file safe and never upload it.

The workflow then builds a properly signed **release** APK.

## First-run setup on the phone

1. Install the APK. Android will ask you to allow installs from your browser or file manager, which is normal for an app that isn't from the Play Store.
2. Open **Nova** and go down the screen top to bottom; each row shows a tick when done.
   * **Make Dragon my home screen** opens Android's *Default home app* chooser. Pick *Dragon Launcher*. You can switch back any time.
   * **Download the voice model** (about 40 MB, once). After that, listening is offline.
   * **Permissions.** All optional; allow what you want to use. *Display over other apps* is needed for most voice actions, because Android 10+ stops background apps opening other apps without it.
   * **Battery → Unrestricted**, and on realme: Settings → Apps → App management → Nova → **Auto-start** on and **Allow background activity**.
   * Turn on **Listen for the wake phrase** if you want hands-free "hey nova".
3. Open **Dragon Shield** (it has its own icon) and add your VirusTotal key (see below).

## Dragon (the launcher)

| Do this | What happens |
|---|---|
| Swipe up on the home screen | Opens the app drawer |
| Type in the drawer | Searches your apps, forgiving typos and initials ("ym" finds YouTube Music) |
| Press **Go** on the keyboard | Opens the top match. If nothing matches, asks Nova |
| Tap **Ask Nova** / **Search the web** under the search box | Sends what you typed to Nova (it answers on the home screen) or to a web search |
| Tap the **dragon eye** | Nova listens. The pupil widens while it listens and the eye glows while Nova is awake |
| Long-press the dragon eye | Opens Nova's settings |
| Long-press an app | Pin to dock, hide, app info, uninstall |
| Long-press empty home screen | Menu: Dragon Shield, Nova settings, launcher settings (columns, app names, lite mode, hidden apps) |
| Swipe down on the home screen | Pulls down notifications (needs Nova's Accessibility switched on) |
| Double-tap empty home screen | Locks the screen (needs Nova's Accessibility switched on) |
| Back / Home | Closes the drawer |

**Why it stays smooth.** There are no widgets, no wallpaper compositing and no background work. Icons are turned into
small bitmaps once, on a background thread, and each app cell is a single view drawn straight onto a canvas. The
dragon-scale background is one tiny tile repeated by the GPU, and the ember glow only changes its transparency. The
eye is perfectly still when Nova is idle, and every animation stops when the launcher is not on screen. **Lite mode**
(long-press empty space → Launcher settings) switches animations off completely. I have not measured frame rates on
your phone, so if anything feels slow, try Lite mode and tell me where.

**Not included:** widgets, folders, drag-and-drop icon rearranging, notification badges and multiple home pages.
The dock holds four apps, set from the long-press menu.

## Dragon Shield (scan before you install)

Ways to scan:

* Open **Dragon Shield** and **paste a download link** (an `https://` link that goes straight to the `.apk`), or tap **Paste link from clipboard**.
* In a browser or chat, **Share → Dragon Shield** on a link.
* Share a downloaded `.apk` file to Dragon Shield, or tap **Choose an APK file**.
* Say *"Open Dragon Shield"*, or copy a link and say *"Scan the link I copied"*.
* If you choose Dragon Shield as the app that opens APK files (pick it in Android's "Open with" popup), it checks files first. Android doesn't let any app intercept *every* download, so sharing the link or file is the reliable route.

What it does, in order:

1. **Downloads the file into Nova's private storage** (https only, up to 300 MB, never runs it) and works out its SHA-256 fingerprint.
2. **Offline checks.** Reads the APK without installing it: the app name against its package (spots "GBWhatsApp"-style fakes of WhatsApp, Instagram, YouTube, Telegram and others), whether it claims to be an *update* of an app you already have but is signed by someone else, and risky combinations such as reading texts plus screen control plus overlays (how banking trojans work), device-admin requests, hidden `.dex`/`.apk` files, debug or test-signed builds.
3. **VirusTotal.** Sends only the file's **fingerprint** and asks about about 70 antivirus engines. It also asks what VirusTotal knows about the website the link came from. If VirusTotal has never seen the file, Shield **asks** before uploading it.
4. **Verdict**: *No threats found*, *Not fully checked*, *Caution*, *Suspicious* or *Dangerous*, with the reasons in plain words. *Dangerous* files can't be installed from Shield. For others, **Install** asks you to confirm and then hands the file to Android's own installer, which asks again. Nothing is ever installed without your taps.

**Your VirusTotal key.** Open Dragon Shield → *VirusTotal* box → paste the key → **Save key**. Get a free key at
virustotal.com (sign up, then profile → API key). A free key allows 4 checks a minute and 500 a day. The key is stored
only in Nova's private storage. Without a key, Shield still does the offline checks. If you'd rather build a default key into
the APK, add a GitHub secret called `VT_API_KEY`; but anyone who gets that APK can extract the key, so typing it into the app is safer.
VirusTotal's free key is for **personal, non-commercial use**; don't hand this app to other people with your key inside it.
The scanner uses VirusTotal. If you meant a different scanning service, tell me and I'll add it: the lookup code lives in one file (`shield/VirusTotal.kt`).

**Limits.** "No threats found" means the engines found nothing, not that an app is guaranteed safe. Brand-new malware can
slip past every engine, and a link that goes through an ad page instead of straight to the file can't be downloaded (copy
the real download button's link instead). `.xapk`/`.apks` bundles can be fingerprinted but not installed from Shield.
Prefer the Play Store or F-Droid when the app is available there.

## Voice commands

Everything from before still works. New: *"Open Dragon Shield"*, *"Scan the link I copied"*. Typed commands (from the launcher
search) now work **without** the voice model installed; only listening needs it.

| Area | Examples |
|---|---|
| Calls | "Call Mom", "Answer the call", "Hang up", "Speaker on" |
| Messages | "Text Rahul saying I'll be late" (asks you to confirm), "WhatsApp Priya saying happy birthday" |
| Time | "Set an alarm for 6:30 am", "Timer for 1 hour 30 minutes", "Remind me to take medicine at 9 pm", "What are my reminders" |
| Calendar | "What's on my calendar tomorrow", "Add meeting with Sam tomorrow at 4 pm" |
| Notes & lists | "Take a note buy gift for dad", "Read my notes", "Add milk and eggs to my shopping list" |
| Phone controls | Flashlight, volume, mute, silent / vibrate, brightness, Do Not Disturb, Wi-Fi / Bluetooth / data / airplane panels, battery, storage, RAM |
| Apps | "Open WhatsApp", "Open youtube dot com" |
| Screen control | "Go back", "Go home", "Scroll down", "Tap Settings", "Type hello", "Read the screen", "Take a screenshot", "Lock the phone" |
| Notifications | "Read my notifications", "Clear notifications" |
| Media & places | "Pause", "Next song", "Play Arijit Singh", "Take a selfie", "Navigate to Connaught Place" |
| Safety | "Open Dragon Shield", "Scan the link I copied" |
| Everyday | Time, date, calculator, unit conversion, jokes, facts, "search the web for …" |
| Optional online | "Weather in Delhi", "Who is …" (Wikipedia). **Off until you switch it on.** |

Say "what can you do" for a spoken summary. Follow-ups work: "Remind me to call Dad" → "When should I remind you?" → "tomorrow at 6".

## Privacy: what leaves the phone

* **Never:** your voice, what it recognised, contacts, notes, lists, reminders, notification text, screen text, your app list, anything the launcher does.
* **Once:** the voice model download from alphacephei.com.
* **Only if you enable "Online lookups":** the city or topic of a weather / "who is" question goes to Open-Meteo or Wikipedia.
* **Only when you scan with Dragon Shield:** the download link and the file's SHA-256 fingerprint go to VirusTotal (and the file itself, only if you choose to upload it, in which case VirusTotal shares it with its security partners). The file is downloaded straight from the website you gave.
* **When you ask for it:** "search the web", "play …", WhatsApp, maps and similar open *those apps*, and they then do whatever they normally do.

The foreground notification is Android's required indicator for a microphone service. `allowBackup` is off, and all data sits in the app's private storage.

## Limits you should know about

* **Accuracy.** The small offline model is good for commands, not dictation, and sometimes mishears names and numbers.
* **Wake phrase.** Always-on listening costs battery; check Settings → Battery after a day and turn it off if it's too much.
* **Wi-Fi, Bluetooth, mobile data, airplane mode, hotspot, location.** Android 10+ forbids apps from flipping these. Nova opens the right panel and you tap the switch.
* **Texts** are sent only after you say yes. **WhatsApp** opens the chat with the message filled in; you tap send.
* **Not an AI chatbot.** Nova understands a fixed set of commands; anything else it offers to search the web.

## Project map

```
.github/workflows/android.yml   builds the APK on GitHub (also works if only the .zip is uploaded)
tools/make-keystore.sh          makes your signing key so updates always install
app/src/main/java/com/example/nova/
  MainActivity.kt        setup + settings screen
  launcher/              Dragon: DragonHome (screen), AppRepo (app list + icons), AppViews (icon cells),
                         DragonViews (scales, glow, the eye), AppSearch (matching), LauncherPrefs
  shield/                Dragon Shield: ShieldActivity (screen), ShieldEngine (download + scan flow),
                         ShieldLogic (pure rules and verdicts), VirusTotal (API client), ApkInspector,
                         ApkInstaller, ShieldPrefs
  AssistantService.kt    microphone loop: wake phrase → listen → answer → speak
  Core.kt                Router, Skill interface, reply / follow-up model
  Skills*.kt             all voice commands (SkillsDragon.kt holds the Shield ones)
  ScreenServices.kt      accessibility (screen control) + notification reader
  TimeParsing.kt, NumberWords.kt, Stores.kt, Receivers.kt, ModelManager.kt, ...
app/src/test/            unit tests (run in CI before every build)
```

To add a voice command: create an `object MySkill : Skill`, return a `Reply` when `q` matches (otherwise `null`), and
add it to the list in `Router` (`Core.kt`). Order matters: specific commands go first.

## Licences

Vosk (Apache 2.0), JNA (Apache 2.0 / LGPL), AndroidX (Apache 2.0). The speech model is Apache 2.0 from Alpha Cephei.
Dragon Shield uses the VirusTotal public API, which is subject to VirusTotal's terms of service.
