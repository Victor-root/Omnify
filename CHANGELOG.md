# 📋 Changelog

## 🚀 v1.0.10-beta.11 (Unreleased)

### ✨ Added
- **A QR code to receive another device's data, or to pair with it**: on a phone as on Android TV, the "Receive data" and "Paired devices" screens show one with the code. Scanning it (with Omnify's scanner or the phone's camera) opens "Send my data" with the code already typed, or starts the pairing at once, so there is nothing to type. On a phone, the code field of "Send my data" and of the pairing has a button that opens the scanner. The code is still there for a device that cannot scan.
- **Android TV: "Receive" on the Repositories page**: a button in its sidebar shows a code and its QR code. Scanned with Omnify on a phone, it opens "Send my data" with only the repositories and external sources ticked, so they reach the TV without typing an address with the remote.
- **"Scan a QR code" in the home's menu**: the three dots at the top of the home screen now open the scanner, besides the one in "Add a source" and the launcher's shortcut.
- **Shortcuts on the launcher icon**: long-press Omnify to scan a QR code, add a source or open the updates.
- **Scan a QR code to add a project or a repository**: point at the QR code your browser makes for a project's page (GitHub, GitLab, Codeberg or a self-hosted Gitea, Forgejo or GitLab), at the one Omnify's site shows, or at an F-Droid repository's (a private one too: its username and fingerprint come along), and it is added the way a shared link is (asking first if "Confirm before adding" is on). From "Add a source", or straight from the launcher: long-press the app's icon, then "Scan a QR code".
- **A button to go back to the top of a changelog**: it shows once you have scrolled down, as on the app pages.
- **A changelog translates its newest versions first**: a long history no longer has to be translated whole before it can be read. The newest versions are translated at once, and a "Translate older versions" button at the bottom takes the next ones, a few at a time.
- **A cross to close the search**: at the right of the search field once something is typed, it empties the field and folds the search away in one tap.

### 🔄 Changed
- **Settings on a phone: one page per section, and a search**: the settings now list their sections, each opening on a page of its own, on plain cards without an edge. The magnifier at the top finds any setting, shows where it is, and opens its section on it, lit up for a moment.
- **Received data is applied as it arrives**: after another device sent its data, a second screen asked to apply or refuse it. That step is gone: the data is applied once it is in, since the code that was typed or scanned already says it is wanted.
- **Omnify's caches have a size limit**: downloaded APKs, half-downloaded ones, temporary files and the repositories' indexes are trimmed, oldest first, when they pass 1 GB, 512 MB, 256 MB and 1 GB. Index files of a repository that no longer exists, and abandoned half-downloads, are removed, and a temporary file is no longer deleted within an hour of its making. Test builds also log how much space each folder holds (Diagnostics, "Storage …").
- **Explore's categories open and close with an animation**: the apps fade in under the category while the rows below slide down, and the chevron turns over, instead of everything jumping at once.
- **An update's percentage rides the ring**: while an app downloads, a small pill with its percentage travels along the ring around its icon, instead of sitting on top of the icon and hiding it. The icon is no longer dimmed, and the ring and the pill glide between readings. Phone and Android TV.

### 🐛 Fixed
- **The page of some F-Droid apps no longer crashes Omnify** (#21): an app declaring an Android version Omnify didn't know (DroidTR IME says it targets API 1024) closed the app as soon as its page opened. An unknown version is now shown as its number.
- **A source's name in your language**: the name read from a project (before the app is installed) was always its default, often English one (AukDialer showed "Phone" on a French phone instead of "Téléphone"). The app's translation into Omnify's language is now read when it has one, and sources already followed are renamed at their next refresh, or after a change of language.
- **"TV apps" also filters your own repositories**: with the filter on, a repository you added still showed all its apps in its own row, phone apps included. It now only shows those made for TV, like the rest of the catalogue.
- **Android TV: "Update all" takes the focus when an update shows up**: on the Updates tab, after "Check now" found something, the focus went back to the sidebar instead of the new "Update all" button.
- **Android TV: Back from a page's content returns to its sidebar**: on the home, Repositories and Settings, Back from a card or a row now puts the focus on the sidebar, on the section shown. Only from the sidebar does Back leave the page (or, on the home, ask to press again to exit).
- **Android TV: Settings and Repositories open on their sidebar**: the focus went straight into the list. It now lands on the section shown, as on the home screen, and choosing a section (OK) moves it into that section's list.
- **Android TV: removing a source keeps the focus in the list**: it went back to the sidebar. It now moves to the next source, or to the previous one when the last was removed.
- **SmartTube and projects with many modules show their own logo and name**: when an app's module sits behind more than eight libraries, it was never read, so another module's launcher icon (or, once found, a name hidden behind `translatable="false"` or a CDATA wrapper) was shown instead. The app module called after the project is now read first, those two spellings of a name are understood, and when a project draws its icon in several build flavors (SmartTube keeps a teal template in `main` and ships a red one), the release flavor's is shown.
- **Android TV: the focus stays on the sidebar until you leave it**: pressing Down from Search while the home was still loading threw the focus into the first card once the apps appeared, and choosing a section in the sidebar did the same. The focus now stays where you put it, and going right from Updates lands on "Check now".
- **A repository's or an account's page follows a swipe between its tabs**: with Settings' page swiping on, Info and Apps could not be swiped between there, as they can on the home screen.
- **A long changelog no longer stops a little under its top**: once translated, scrolling back up left the title half hidden and took several swipes to reach it. The page is now measured until its height stops changing.
- **Offline (Mozilla) translation no longer gives up on a very long changelog**: a 600 KB one made its engine crash and nothing was translated. Long pages are now cut into parts the engine can hold, and a part it cannot read is translated piece by piece instead.
- **The "Add a source" choice looks like the rest of the app**: its options take the Settings rows' look, an accent icon tile beside the name and explanation, instead of grey slabs.
- **"Invalid address" no longer shows before anything is typed**: the Add repository page opens with a quiet empty field, and only flags an address once there is one.
- **Pre-release choice on a project's tab of an app's versions**: when an app's versions card showed a GitHub, Codeberg or other project tab beside the repositories, the "Pre-releases" choice at the top right of the card was missing there. It is now offered on that tab, on phone and TV.
- **Unfolding a section on an app page keeps the page where it is**: opening "Supported languages", "Signing certificate" or "Permissions" while scrolled down used to jump to the end of the list that unfolds, and back up when folded again. The section now opens downward from its row, and folds back in place.
- **A tap right after going back no longer lands on the page just left**: for the moment that page fades away, it still took touches, so a quick tap on the next app of the list could press its "Install", a version or a link instead (a "Cancel / Install" dialog flashing, the browser opening). A screen that is leaving now ignores touches.

## 🚀 v1.0.9-beta.10 (2026-12-05)

Choose where an app's updates come from and which file to install, a new header and settings, a quicker and more complete Android TV, and finished translations.

### ✨ Added
- **Choose which file of a release to install**: an external source's version list shows each release's APKs and what each is built for, the one Omnify picks marked.
- **Choose where an app's updates come from**: when F-Droid, IzzyOnDroid or the project itself offer an app, pick the one that updates it, on phone and TV. The chosen one carries a star.
- **Betas of F-Droid repositories are no longer ordinary updates**: they wear a "Pre-release" badge and get the same hidden, shown or followed choice as external sources.
- **Default pre-releases** in Settings, for apps and sources without a choice of their own.
- **Home tabs** in Settings: names, icons, or both.
- **Stop a sync** by tapping the header's sync bar twice.
- **Translate a changelog**, like a description or a README.
- **A catalogue app's changelog opens in the app** when it is a file or a releases page. Android TV gets a Changelog button.
- **Show every installed app**, in Settings and off by default: the Installed tab also lists the apps Omnify neither offers nor follows, each with a page of its own. On TV too.

### 🔄 Changed
- **A new header**: rounded corners over a soft shadow, tabs as pills that follow a swipe, Omnify's logo in colour. It slides away on scroll with edge-to-edge off too.
- **Edge-to-edge is on by default.**
- **Redesigned Settings**: each section is a card with an accent band and icon tiles.
- **Softer, themed surfaces**: rounded banners, dialogs and card frames in the theme's colour, blur behind dialogs.
- **The Repositories page has tabs** like the home screen's, and follows a swipe.
- **A new "Everything is up to date" card**, with how many apps it covers, when and how often updates are checked, and your latest updates.
- **Solid "Root", "Shizuku" and "Pre-release" badges** in full colour, in both themes.
- **Updates keep to the key an app is signed with**, and the official F-Droid repository wins a tie between equal versions.
- **"Unstable updates" is gone from Settings**: Default pre-releases replaces it.
- **Your own repositories lead Explore's categories.**
- **Smoother and lighter**: app pages open more smoothly, the Dunes background costs far less to draw, sections unfold smoothly, a smaller back-to-top button.
- **Translations completed**: 24 languages (German, Spanish, Italian, Russian, Japanese, Korean…) and Simplified Chinese now have every text, where part of the app still showed in English. Five barely translated languages are no longer offered.
- **Android TV looks and starts like the phone**:
  - the home shows the rows of its last visit at once, with placeholders instead of a loader, and the icons load first;
  - the focus starts on Search and the sidebar's focus is a light pill that can't be missed;
  - Repositories and Settings have sidebars like the phone's, and every sidebar fits its names;
  - the Updates tab has the phone's full-width "Update all" with count and progress;
  - Sync stops a sync when pressed twice, and adding a source shows its choices side by side.

### 🐛 Fixed
- **Icons**: an external app's icon follows colours that name other colours (VFiles' blue was drawn on black) and is composed again once after the update. Also fixed: the icon an app really declares, icons behind anti-bot walls, plain-shape backgrounds, and "Match accent to app icon" taking the logo's colour rather than its plate.
- **"Update all"** goes from start to finish without a hitch, and Omnify updates itself last, so the batch is no longer cut short.
- **Omnify comes back after updating itself** every time, with Shizuku or root.
- **Self-hosted forges**: a self-hosted GitLab works for one app too, big Gitea and Forgejo repositories are read in full, and an app takes its own name, not a build variant's.
- **An app shows once in Updates** when a repository and its project both offer it, and an app offered by several repositories wears the icon and name of the one it comes from.
- **Markor is added as one app**, not one per build.
- **An app page stays put** while a version installs from its list, and no longer crashes with a large font.
- **Links read on any colour**, and the changelog keeps the app's colour.
- **Page swiping works on the Repositories page too.**
- **Android TV focus**: "Check now" keeps it and stands out, going back to the sidebar lands on the section shown, Explore's rows land on the card below, an app page follows the remote down a long card, "Follow this source" holds still, and a README's code blocks wrap.

## 🚀 v1.0.8-beta.9 (2026-11-21)

A far faster Omnify that reopens after updating itself, update checks that keep going in the background, lists in your language, and VFiles' colours.

### ✨ Added
- **Omnify comes back after updating itself**: with Shizuku or root it opens again on its own once the update is in place. With Android's own installer, which doesn't allow that, a notification offers to open it in one tap.
- **Arrange Explore's carousels**: take away the ones you don't want, move the others up or down, add Omnify's back or make a carousel of any category, from the ⋮ menu or Settings > Explore carousels. Android TV follows the same arrangement.
- **The welcome page asks to allow background activity**, needed for updates to be checked while Omnify is closed, and on phones whose maker adds its own setting for it, says where to find it.
- **Choose how often updates are checked**: from every hour to once a day, in Settings. The two shortest say they may use more battery.
- **Opening Omnify checks for updates**, repositories and external sources alike, unless the last check is under a minute old, on any connection, like the sync button. This also makes up for a background check the phone held back.
- **The Updates tab says when automatic checks seem to have stopped**, with what to do about it, and can be dismissed.
- **The Updates tab says when background activity isn't allowed**, on phones where it can be read, and the welcome page ticks it once it is.
- **Send an external source to your TV in one tap**: pair your devices once in Settings > Paired devices, then Send to a device in a source's ⋮ menu in the repository list. The TV asks before adding it. Local network only, end-to-end encrypted, no code after the first time.
- **A "Shizuku compatible" badge** on the page of apps that can use Shizuku or Sui, next to the Root one, on phone and TV. Both badges now show on external sources too, from the permissions their APK declares. An installed app also gets the Root badge when its own code carries libsu, the usual way to reach root, as Aurora Store does while saying nothing of it.

### 🔄 Changed
- **Colours in the style of VFiles**: a deeper red among the accent colours (one already chosen follows it), cooler greys for cards, menus and dialogs, black or white text, and the shades of badges and buttons drawn the same way on every Android version.
- **An app's permissions read in your language**: each one is now named as Android names it ("Full network access"), with its technical name under it, instead of the technical name alone.
- **The ⋮ menu unrolls from the top of the screen** as a sheet over the header and the page, with a word on each entry. A tap outside, Back or a push upwards rolls it back.
- **Page swiping follows your finger**: with page swiping on, the home's tabs slide along with the drag, the next one coming in beside it, instead of switching once the gesture ends. Each tab also keeps its own scroll position.
- **The Updates tab is friendlier once everything is up to date**: how many apps that covers, when updates were last checked for and how often, your latest updates, and a button to check right away. On Android TV too.
- **Omnify starts and runs far faster, on phone and TV**: one carousel kept the database busy for several seconds at every launch while everything else waited behind it, and the animated background redrew the whole screen on every frame. A screen at rest now leaves the processor and the graphics chip alone, for a smoother app and a longer battery life, with the same look.
- **App pages open without freezing and download far less**: a README no longer holds up the screen while it loads, images far larger than any screen are scaled down, and a page opened again costs almost no data instead of fetching the same things again (Ente Auth: 4.5 MB down to a few KB).
- **"Update all" works on three apps at once**: a slow server no longer holds up the rest, the next app starts as soon as one is through, and whichever finishes downloading first is installed first.
- **Repositories sync all at once**: a slow server, F-Droid's on a bad night, no longer holds up your other repositories, and external sources are checked at the same time instead of afterwards.
- **The header shows how far a sync has come**, a percentage covering repositories and external sources together: beside the progress bar on phone, in place of the sync icon on TV.
- **Updated apps leave the Updates list smoothly**: each one shrinks and fades out in its place as it finishes, then the others slide into the gap, instead of vanishing at once.
- **Updating the last app ends on a proper finish**: "Update all" fades out with it, then the up-to-date card rises into place, its check popping in and your latest updates following, instead of the page switching at once. Opening the tab when nothing needs updating shows it straight away. On Android TV too.
- **An app's short description moves into its card**, under the author and set off by a bar in the app's colour, instead of reading as the start of the description, which is now headed by its title in the accent colour. Android TV now shows it too, and translates it with the description.

### 🐛 Fixed
- **A repository added with "Add without verifying" syncs again**: it was kept with an empty fingerprint, which no index matched, so it was refused at every sync and never showed any app. It now trusts the first index and keeps its fingerprint from then on, which also mends repositories already added that way.
- **Round app icons on Android TV no longer sit in a grey frame**: the card every TV icon is laid on showed around a round icon's corners. A round icon now goes without it; square and padded ones keep it.
- **Omnify's own page shows the Root badge** next to the Shizuku one: it declares the permission catalogues read as "can use root", which grants nothing by itself.
- **A tapped tab fades through instead of sliding**, as the system apps do: a whole screen slid in a fraction of a second jumped visibly, where a finger's swipe does not, which is unchanged. The tab pill glides over meanwhile, and a tab once opened stays ready rather than being built again on each visit. The banners of the Updates and External tabs also sit at the top of their own page now, rather than resizing the header in the middle of a change of tab.
- **An update no longer needs "Check now" to show up after opening Omnify**: the header showed a sync at every opening, but it only covered external sources; the repositories were left alone for 10 minutes after a check, and on mobile data until Wi-Fi came back with "Wi-Fi only" chosen. "Check now" now also checks external sources at once, like the header's sync button.
- **"Match accent to app icon" takes the colour you see**: a dull, near-black plate a little bigger than a bright logo (Sable's navy behind its violet animal) no longer wins; colours now count by how vivid they are as well as by how much of the icon they cover.
- **An app renamed in its repository is renamed everywhere after a sync**: the home's lists (Installed, New apps, Shizuku…) only refreshed when the number of apps or versions changed, so they kept the old name until Omnify was restarted.
- **An external source's version number is no longer crushed by its badges**: with Suggested, Installed and Pre-release side by side, in French or with large text, the number was left one character per line. The badges now go under it when they don't fit beside it.
- **No more Uninstall button for a system app that only shares an app's name**: on an app's page, a system app installed under the same package name (Google Photos for Gcam Services Provider) was offered for uninstalling, which Android takes as removing its updates, while the page itself said it couldn't be. The button is gone in that case, on phone and TV.
- **A link to an app opens its page even while another app's page is open**: a store link opened from a browser brought Omnify forward on the page already shown instead of the app it was for.
- **Installing an older version says what happens**: after uninstalling the newer one, the chosen version installs by itself, while the dialog still asked to tap it again.
- **Lists show apps in your language**: the home, Installed, Updates and search showed every app's English name and summary, while its page was translated (Coffee in the lists, Café on its page in French). Lists and pages now pick the same translation, preferring your own region (Brazilian or European Portuguese, Simplified or Traditional Chinese).
- **"Install all" on a repository's page asks first**: one tap set off every app of the repository, thousands of them on F-Droid's own page. It now says how many and waits for a yes, on phone and TV.
- **An external source shows its real name when the project spells it through a variable**: Termux was added as "&TERMUX_APP_NAME;", read as is from its strings file, where the file itself says what it stands for. Such a name is now worked out the way Android builds it, and one that can't be is left aside.
- **GitLab is spelt GitLab on Android TV**: an external source's page read "Gitlab" (and "Github").
- **"No app found" speaks your language**: a link to an app no repository carries said so in English whatever the language.
- **Back from an app, a repository's or an account's page stays on its Apps tab**: it went back to Info, the list just browsed lost.
- **Android TV no longer offers what needs a file picker it doesn't have**: backing up to a file, restoring from one and importing from Obtainium only met "You don't have an app that can do this". The welcome page leaves the file out, and Settings says to send the data from another device instead.
- **An app's page names whatever installed it**: an installer other than Google Play, F-Droid or Omnify showed as its technical id ("com.google.android.packageinstaller"); it now shows that app's name.
- **Large text no longer cuts the home's tabs**: they read "Expl…" and "Inst…", and an app's "Source code" link was cut too. Such labels now shrink just enough to show whole.
- **A connection through a VPN counts as online**: with a VPN as the only way out, as with USB tethering through one, Omnify showed "No connection" once the VPN came up after it had started.
- **Background checks no longer vanish until the next launch**: a check starting while Omnify was closed could cancel itself as the app woke up for it.
- **Apps not written in English show their real language**: an app's base text was taken for English by convention, so a French or German app could say English, or lose its own language from the list. Omnify now reads what that text says, in the app's resources, its code, or its source for Flutter and web apps, which no longer pass as "confirmed English".
- **No more false Shizuku or Root badge on external sources**: the check read a README's links as well as its text, so any project with a "Get it on Obtainium" button showed as Shizuku compatible.
- **Offline translation no longer crashes the app**: the engine cannot translate several parts of a page at once in one process, so each part is now translated in a process of its own. Just as fast, and should an engine still fail, only that part is translated again.
- **A large download no longer hangs at the very end**: once every byte has arrived, it goes on to the install instead of waiting on a connection that has nothing left to send. A download now reads 99 % at most, so it can't be taken for the install.
- **F-Droid syncs again for those it stopped for**: the day's changes were applied to an older copy of its catalogue left behind by an earlier sync, which produced a catalogue that could not be read; the whole catalogue is now fetched again instead.
- **A full catalogue download picks up where it stopped**: F-Droid's catalogue is tens of MB, and on a slow server or after leaving the app it used to start over every time. It is now checked against the fingerprint F-Droid publishes before being used.
- **The Root badge shows in every language**: an app whose description says it needs root only in English, or in French, is now recognised whichever language Omnify is in, on its page and in "For rooted devices".
- **A sync cut short no longer leaves F-Droid stuck loading**: when the day's changes fail to download, the whole catalogue is fetched again instead of falling back to a much slower older format.

## 🚀 v1.0.7-beta.8 (2026-10-25)

A welcome page for a fresh install, Obtainium import, and external sources that handle repositories publishing several apps.

### ✨ Added
- **Import from Obtainium**: apps followed on GitHub, GitLab or Codeberg become external sources, with their settings.
- **Obtainium share links open in Omnify**: an app shared from Obtainium is added with its APK filter and settings, whether the link is opened, shared to Omnify or pasted into the add dialog.
- **A welcome page on a fresh install**: permissions, data import (backup, another device, Omnify Beta), theme and sources to enable. Nothing syncs before you continue.
- **Follow several apps of one repository** (ente, Bitwarden, NullStore…), each with its own install and updates.
- **External sources show their real icon and name before install**, read from the APK.
- **A "Versions to keep" filter** on external sources.
- **Pull down on a repository's apps to sync it again.**
- **Faster downloads**: large apps are downloaded in several parts at once, each over its own connection, whenever the server allows it.
- **An empty home that says what to do** when no repository is enabled.
- **Jellyfin joins the Android TV picks.**
- **A free, fully offline translator with no Google code** (Mozilla's, the one behind Firefox's translation), beside ML Kit in Settings: a description or README is translated with its formatting kept, on several cores at once. Android 9 and 64-bit devices.
- **An on-device translator downloads its language model as soon as it is picked in Settings**, which says when it is ready, instead of on the first translation.
- **Android TV: OK on a description opens it full screen**, Back closing it; it still pages up and down in place too.
- **Translate an app's page on Android TV**, with automatic translation when it is turned on, as on a phone.
- **"See all" at the end of a category** opens the whole of it, and **apps from your own repositories come first** in each category. The categories they use come first too, keeping their own icon.

### 🔄 Changed
- **Omnify's Android TV picks no longer show on a phone's repositories screen.**
- **An app's category tags read better and open the category**: in the accent colour and in your language, a tap shows every app of that category on a page of its own.
- **A cleaner logo**: the Git glyph is drawn from exact shapes, with round rings and smooth edges, in the app, its icons and on the website.
- **Sharing an app from another repository** sends its name and a link that adds that repository to Omnify.
- **A version's badges sit on a line of their own**, under its number.
- **Pre-releases are chosen on each external app's page**, in its version list: hidden, shown, followed with stable releases or followed alone, instead of a switch in the source's settings. Apps found through an account get the choice too. The choice only appears when the repository publishes both pre-releases and stable releases.
- **Interrupted downloads resume** where they stopped, with automatic retries, external sources included.
- **Downloads keep going after you leave an app's page or Omnify**, with a progress notification, "Update all" and "Install all" included.
- **Session installer listed first**, and a **"None" background**.
- **Prettier secondary buttons**, and the app moves above the keyboard.
- **"Match accent to app icon"** available on every Android version.
- **Text in the accent colour stays readable**: a dark accent (from an app's icon or chosen in Settings) is lightened on a dark background, a pale one darkened on a light background, while the top bar keeps the exact colour.
- **No more permission prompts at first start**: they are on the welcome page.
- **Android TV**: redesigned home (rows, one per repository, starts on TV apps), two-pane app and repository pages, Halo background by default, keyboard only on OK, and many focus fixes.

### 🐛 Fixed
- **Android TV: installed apps carry the same check as on a phone**, in every row and grid.
- **Android TV: the Updates tab shows each app's download and install** with the same ring as on a phone.
- **The version list marks the release actually installed**, a nightly or one beta among several of the same version included.
- **The signing certificate is checked against the version actually installed**: a pre-release installed on purpose no longer reads as signed with the wrong key when the project signs its development builds with another one.
- **A pre-release installed on purpose is not "updated" back to an older stable release**, even when its version reads like "16.Dev".
- **The pre-release badge on an app's card is the size of the root badge beside it.**
- **In landscape, the background reaches both sides of the screen** instead of stopping short of the navigation bar and the camera.
- **Android TV: sharper, slightly larger text**: it was shrunk twice as much as the rest of the interface, which blurred it once the TV enlarged its picture to 4K.
- **"Update all" shows the apps being installed**: an app keeps a spinning ring on its icon until it is installed, instead of sitting there as if nothing were happening once downloaded.
- **The home menu opens smoothly.**
- **Omnify's own sources show its regular logo and name** in the beta and test builds too.
- **The navigation bar changes colour together with an app page's header** when it matches the app's icon, leaving the page or coming back to it.
- **A repository synced again drops what it no longer lists**: a category, version or screenshot taken off an app, or an app removed, no longer stays in Omnify.
- **Update all no longer installs an app a second time** when it was updated by hand from its own page while the batch was running: each app is checked again when its turn comes.
- **Android TV: apps made for both phones and TV are recognised as TV apps** when installed with a TV launcher entry or given a TV banner by their repository, even though their index says nothing of TV.
- **Android TV: the Installed and Updates tabs show everything**, whatever the "TV apps only" setting.
- **Android TV: back from an app's page returns to the card that was opened**, in its own row, instead of a row scrolled back to its start.
- **Android TV: an app's page opens over the usual background** instead of a white or black screen, with less work behind it: screenshots are decoded at the size they are shown, and the page is no longer built twice when "Match accent to app icon" is on.
- **Android TV: an app page opened just after another one no longer waits several seconds**, and the first one of a run no longer waits for the description viewer to start.
- **Screenshots and app icons pulse while they load** instead of showing an empty square; screenshots then fade in, in a space kept for them from the start.
- **A translated description keeps its paragraphs and links.**
- **A restore from the welcome page keeps what was chosen there**: the installer, theme, accent and background picked on those pages are no longer replaced by the backup's.
- **Adding an app of a repository already followed works with an APK filter**: another app of the same repository is added on its own, as the Obtainium import does, instead of "already in your list".
- **The Installed tab lists installed external sources too**, after the catalogue apps, on phone and TV.
- **Editing a repository** no longer fails with "Already exists" (e.g. after changing a private repository's password).
- **A first external install** no longer lets you start a second download while installing.
- **No more crash during a repository sync** on some phones (SIGBUS).
- **An external source never shows or offers another app's release.**
- **Restore**: closing the file picker no longer says the file is invalid, and receiving from another device on the welcome page no longer reopens its window afterwards.
- **No sync shown** when no source is enabled.
- **Android TV**: chosen background shows, disabled sources hidden, TV apps list complete.

---

## 🚀 v1.0.6-beta.7 (2026-10-10)

Ten backgrounds to choose from, an Updates tab that always matches its notification, and tidier categories. If you use the optional ML Kit translator (off by default), it no longer reports to Google, ahead of being replaced in the next version.

### ✨ Added
- **Ten backgrounds to pick from** in Settings, all tinted from your accent and following light, dark and black themes. Dunes is the new default; the previous one stays as "Aurora (classic)".
- **Install source per app.** For apps installed with Shizuku or root, choose Google Play (default) or Omnify from a line under the action buttons. Off by default, in Settings under Installer.

### 🔄 Changed
- **The update ring goes all the way around the app icon**, following its shape, with the percentage on a round badge.
- **Categories from your own repositories come first** in Explore, with their own icon.
- **The pre-install notice of an external source links to a GitHub issue** to report a wrong name, icon or version.
- **The optional ML Kit translator no longer reports to Google**: its usage statistics are cut, it only starts when a translation is asked for, and its Firebase requests are blocked. The next version replaces it.
- **Under edge-to-edge, every page's header slides away as you scroll** and comes back as soon as you scroll up, as on the home screen.

### 🐛 Fixed
- **The "updates available" notification always opens the Updates tab**, on the same apps it announced.
- **The Updates tab shows a loading state on a cold open** instead of "up to date".
- **External sources' pre-install icons are found in more places** (Magisk, for one), with the right background colour, and are tried again after a failed download or a backup restore instead of staying on the developer's avatar.
- **Empty categories no longer show.**
- **Search finds the apps you follow from GitHub or GitLab too**, ignores the space a keyboard suggestion leaves after a word, and says so when nothing matches.
- **With the accent matching an app's icon, the navigation bar keeps that colour** behind the install dialog.
- **No more grey veil over the status bar** under edge-to-edge.
- **Apps with one build per CPU architecture show all their versions.** Some devices got none and could not install. The next sync restores the missing builds.
- **Installed apps show their own icon at once** on external source pages.
- **Page accent follows the app's icon**, not the developer's avatar.

---

## 🚀 v1.0.5-beta.6 (2026-09-04)

A follow-up to the downgrade fix in v1.0.4-beta.5, which turned out not to cover every device it was reported from, and a large cut in the requests external sources spend.

### 🔄 Changed
- **External sources use a fraction of the requests they used to.** Omnify now remembers each answer and simply asks whether anything has changed since, which costs nothing against GitHub's hourly limit when nothing has. Checking a project that hasn't published is effectively free, and opening an app's page no longer asks the same question three times over.
- **The website follows your system's light or dark setting**, and its theme button cycles system, light and dark instead of locking onto one for good.
- **A repository link opens the add screen already filled in.** Send someone an `fdroidrepos://` link (or an fdroid.link page) and Omnify fills in whatever it carries: the address, the fingerprint, and the username too if the link names one, leaving them the password to type and nothing else. A link that says less just leaves more of the form to fill in. Omnify already answered these links; it opened an empty form.
- **A repository you added yourself now sits at the top of the F-Droid list**, above the several dozen Omnify ships with.
- **A repository keeps the logo it declares.** One serving a single app had that app's icon put in its place; this now only happens for a repository that declares no logo at all.
- **Adding a repository switches it on and syncs it**, so it shows its real name right away instead of the address you typed.
- **"Skip" on the add-a-repository screen now reads "Add without checking"**, which is what it does: it saves a repository that can't answer right now, such as one that is offline or behind a VPN.
- **The new repository texts are translated into every language Omnify ships with**, rather than showing up in English inside an otherwise translated screen.

### 🐛 Fixed
- **A first launch with no connection says so, and gets going the moment the connection is back.** The catalogue cannot load without one, and the home showed a header above an empty page with nothing to say whether anything was coming, which reads as an app that has broken. Turning Wi-Fi on then meant waiting minutes more for Android to get round to noticing. The page now explains itself, and the download starts as soon as the device is online. With a catalogue already downloaded there is no empty page to explain, so a banner under the tabs says it instead: your apps are all still listed, but nothing can be synced or installed until the connection is back.
- **Omnify never offers a version older than the one you have, whatever the build numbers say.** Two publishers of the same app number their builds on unrelated terms, so the version names you actually see (7.1.0 against 6.0.0) are now compared as well.
- **An app installed from its own project is no longer offered an older build from the catalogue**, on the app's own page as well as in the Updates tab. The signing key settles who an app belongs to now, since a build the catalogue never signed never came from it. Installing the catalogue's build on purpose is still available under "Show all versions". ([#1](https://github.com/Victor-root/Omnify/issues/1))
- **"Update all" now updates all of them.** It counted and installed only the catalogue half of the Updates tab, so the button read "(3)" above a list of four whenever one came from a project you follow. It covers both halves now, as the automatic installer already did.
- **An update running from the Updates tab shows on the page of the app it is updating.** Apps from a project you follow were the exception: opening one mid-update showed an idle page offering to start the update that was already running. Its progress now shows on the page and on the version being fetched, and Cancel there stops it.
- **Android TV announces updates from projects you follow.** Its Updates screen and the badge beside it counted repository apps only, so an update from GitHub or GitLab showed up nowhere: the only way to find it was to open the source's own page. Both halves are listed there now, exactly as on the phone.
- **A repository address is no longer refused over a character you cannot see.** A byte order mark, a stray space, a line ending left on a paste: any one of them meant "invalid address", with both save buttons greyed out and nothing on screen saying why.
- **An address pasted with a second line is refused, and says which problem it is.** The two lines used to be welded into one address nobody had typed, which was then looked for on a server that had never heard of it. The field shows a single line whatever it holds, so nothing on screen gave the second one away.
- **Adding a repository actually adds it.** The address was accepted and the check passed, then nothing: the screen stayed open and no repository appeared. It closes on success now, and says so when a save fails.
- **The keyboard no longer covers the add-a-repository form**, leaving the fields underneath it out of reach with nothing to scroll.
- **"Last updated" on a repository's page is translated** like the rest of that screen, in every language the app ships with.
- **A repository behind a password shows its logo, its apps' icons and their screenshots.** All of them were fetched without the login and refused, so nothing was ever shown.
- **The same repository can no longer be added twice** under its two spellings, with and without `/fdroid/repo`.
- **Adding a source you already follow says so, instead of claiming it was added.** A badge link for a project already in your list reported "Added" and added nothing, because the check ran before the list had been read.
- **Settings shows the language the app is really in.** It still read "System" after a language was chosen in Android's own per-app language screen, which is where Omnify sends you on Android 13 and up. Choosing "System" on older Android now really hands the app back to the device instead of asking for a language called "system".
- **A language list no longer turns into the app's own name** when a project names its translation files after itself, such as `app_DE.json`.
- **Syncing a repository no longer leaves files open** after reading its index or applying an update to it.

---

## 🚀 v1.0.4-beta.5 (2026-08-29)

The first fixes to come straight from the issue tracker (a repository you switch off stays off, and an app installed from GitHub is no longer offered an older build from the catalogue), no more crash when opening an app's page with no connection, Android's install prompt no longer going missing when you leave the app mid-update, lighter downloads, and a batch of Android TV fixes.

### 🔄 Changed
- **Downloads are much lighter.** No more extra copy of every file in 4 KB steps, and they no longer queue behind the app icons a list is loading.
- **Far fewer requests behind the scenes.** Omnify stopped re-asking every site what it had already been told, which is what made one download crawl while the next ran at full speed.

### 🐛 Fixed
- **A repository you switch off stays off.** F-Droid and IzzyOnDroid came back on by themselves every time Omnify was started from cold. ([#3](https://github.com/Victor-root/Omnify/issues/3))
- **Opening an app's page with no connection no longer closes Omnify.**
- **The changelog and README pages colour the status and navigation bars like their own header**, instead of a darker shade of it.
- **The install prompt no longer disappears when you leave Omnify mid-update.** A notification offers it while you're elsewhere, and it comes back on its own when you return.
- **Your accent colour is followed everywhere on Android 11 and older**, instead of buttons, badges and progress bars staying green.
- **Android TV explains an update Android refuses to apply** and offers to uninstall the existing copy first, as the phone already did.
- **The Installed tab opens the source an app really came from**, not the catalogue entry that happens to share its package name.
- **The "Get it on Omnify" badge is the same size in both snippets**, Markdown and HTML.
- **An app installed from an external source is no longer offered an older version from the catalogue.** The two number their builds on unrelated terms, so Omnify leaves an app's updates to whoever installed it. ([#1](https://github.com/Victor-root/Omnify/issues/1))
- **An app's languages are read right even when its translation files are named after the app**, instead of every language being listed under the app's own name. ([#1](https://github.com/Victor-root/Omnify/issues/1))
- **An external source keeps its name and its icon even when the project only settles them at build time**, instead of showing a raw marker and a flat coloured square.

---

## 🚀 v1.0.3-beta.4 (2026-08-18)

Device-to-device settings transfer, a "Get it on Omnify" badge any project can put in its README, four settings that finally do what they say, external-source update accuracy, and Android TV catching up with favourites and a real sync button.

### ➕ Added
- **Send your settings to another device:** Settings › Backup and restore gains "Send my data" / "Receive data", code-paired over the local network, no file needed.
- **The transfer is encrypted and code-authenticated:** key exchange derived from the typed code, receiver must prove it before anything is sent, three wrong tries end the session, local network only.
- **Sync button on Android TV:** a new "Synchroniser" entry next to "Mise à jour", same sync as mobile's pull-to-refresh.
- **Favourites carousel on Android TV**, matching mobile.
- **Project website shown on external-source pages**, same as the F-Droid catalogue already does.
- **External sources are checked in the background too**, riding along with the twelve-hourly sync instead of only while the app is open.
- **"Install updates automatically" now actually installs them:** the switch did nothing before. It now downloads and installs everything the Updates tab lists, catalogue and external alike, respecting your sync-network choice.
- **A "Get it on Omnify" badge any project can use:** a badge in a README now opens Omnify straight on its add-a-source screen, filled in, and adds it right away. Readers without Omnify land on a page showing the project's real icon, pointing at the download instead of a dead link. Maintainers get their snippet from the site's new badge page.
- **A setting to confirm before adding a shared or badge-linked project**, for anyone who'd rather check the details first: off by default, in Settings › External sources.
- **A badge tapped from a computer now hands the project to a phone:** Omnify only runs on Android, so a desktop visitor gets a QR code instead of a button that would do nothing. Scanning it opens the same page on their phone, where it works as it already does today.

### 🔄 Changed
- **"Notify about updates" now actually notifies.**
- **"Sync repositories automatically" respects the connection you chose** instead of always syncing on any connection.
- **"Incompatible versions" now shows them**, marked as such, instead of silently hiding them.
- **Install notification says "Updating" instead of "Installing" for an update.**
- **The "installed" notification stays up ten seconds instead of five**, now that updates can install on their own, with nobody necessarily watching when it appears.
- **Sync indicator moved into the header** instead of a separate banner.
- **Favourites carousel follows your sort order** instead of always grouping catalogue before external.
- **"Rescan" on a whole-account source now shows what it found**, spinner included.
- **Android TV sidebar icons updated** for the new sync entry.
- **Faster to open an external app's page:** only fetches the full release list once you tap "Show more".
- **Readable names for sources with no manifest to read one from** (e.g. "Brave Browser" instead of "brave-browser").

### 🗑️ Removed
- **"Ignore signature verification" is gone:** there was no real check for it to skip, so it could never have worked.

### 🐛 Fixed
- **A source now shows the same icon before installing as after.** It was showing the outdated flat fallback image instead of the real adaptive icon. Confirmed on Victor-root/OpenMessages.
- **Icons scale more sharply**, and a "master" copy some projects keep isn't mistaken for the icon anymore.
- **No more false "update available" for unversioned external releases** like Brave.
- **An external app could stop being recognised as installed** if a release pointed to a differently-packaged build mid-attempt. Now only recorded once the install is confirmed.
- **Correct initial focus on Android TV Explore.**
- **Focus comes back where you left it on Android TV.**
- **The restore dialog no longer flashes closed and open mid-restore**, and its buttons disable while it works.
- **An app no longer loses its "Installed via Omnify" tag as easily**, catalogue and external alike. Omnify now keeps its own record of what it installed instead of trusting Android to remember, which it can forget after Omnify itself is reinstalled.
- **Tapping the "updates available" notification now opens the Updates tab**, instead of the home screen's usual Explore tab, leaving you to go and find what you were just told about.
- **"Update all" no longer freezes when you leave Android's install prompt.** Walking away from that prompt (pressing Home, say) means Android answers nothing, and installs run one at a time: the rest of the batch waited behind it for a ten-minute timeout, with the button greyed out the whole time and no way to get out. Omnify now lets go the moment Android does report a result, and while a batch runs the button stops it instead of being disabled, on phone and on Android TV.

### 🛡️ Security
- **Diagnostic logging no longer runs outside debug builds:** a sweep of every log statement in the app found a large number of development traces (TV focus tracking, remote APK parsing, database queries, update-decision dumps) that ran in release and beta too. They are now limited to debug builds. No credential was ever among them, which was checked specifically; genuine error logging is untouched.

---

## 🚀 v1.0.2-beta.3 (2026-08-07)

Reliability pass across translation, language detection and icon theming, a batch of dependency updates, and an automated watch for security advisories.

### ➕ Added
- **Dependabot security watch:** every dependency Omnify uses is now checked against published security advisories, and a pull request is opened only when one is actually found. Routine "a newer version exists" noise is turned off on purpose.
- **Favourites carousel:** favourited apps, catalogue and external sources together, now get their own row at the top of Explore, appearing automatically as soon as one exists (and staying out of the way until then). The overflow menu's "Favourites" entry now only shows or hides that row, and says so directly ("Show favourites" / "Hide favourites"), instead of swapping the whole tab for a filtered list with no way back except that same menu.
- **Sort favourites your way:** the favourites carousel's "see all" page has its own sort menu, by name, by date favourited, or by date installed, entirely independent of the carousel's own fixed most-recently-favourited-first order.

### 🔄 Changed
- **The sync button refreshes external sources too:** pulling to sync from the app list used to only refresh the catalogue repositories, leaving external sources on their own timer. It now forces both at once, and says so while it works.
- **Unified in-app notifications:** every message (translation failures, sync results, and so on) now looks the same everywhere, catalogue and external sources alike, instead of four different notification styles depending on the screen.
- **Dependency updates:** Compose, commonmark, kotlinx-datetime, JUnit, the Compose lint rules, the Android Gradle Plugin, Gradle itself, and the SDK level the app compiles against, along with the libraries that unlocked.

### 🐛 Fixed
- **Apps leave the Updates tab instantly:** an app now disappears from the Updates tab as soon as its install finishes, instead of waiting for the next sync.
- **Emoji survive translation:** translated text no longer drops emoji.
- **Much faster README translation:** the on-device translator used to be rebuilt for every paragraph of an external source's README; it now stays loaded for the whole document.
- **Translation works in release and beta builds:** the code shrinker was stripping a constructor the on-device translation library needs to start up, so translation silently failed outside of debug builds.
- **Reliable language detection:** sources that ship their translations as small per-language files, such as PPSSPP, are now read correctly instead of showing "English only".
- **No more all-white app pages:** the "match icon to app theme" option no longer turns a page all-white when an icon's background plate is more common than its logo colour.

---

## 🚀 v1.0.1-beta.2 (2026-08-05)

Security audit of the app, plus fixes for external sources.

### 🛡️ Security
- **Closed an install hijack path:** any app on the device could make Omnify install a file of its choosing.
- **Repository passwords encrypted via Android's key store:** the encryption key used to sit in plain bytes right next to them.
- **No more sensitive data in Android backups:** automatic backup no longer copies the GitHub token and repository logins off the device. Use the app's own export instead.
- **Source names escaped before becoming part of an API address.**
- **Certificate fingerprints computed safely:** no longer shared across threads via a single, non thread-safe digest.
- **Removed six unused release workflows and some dead inherited code.**

Most of these came with the code inherited from Droid-ify rather than being introduced here, so other forks of the same base are likely affected. The external-sources side is Omnify's own.

### 🐛 Fixed
- **No more stale "update available":** no update offered for a release older than the installed one (Brave ships to Play before its GitHub release leaves pre-release).
- **Version-less APKs sorted correctly:** an APK with no version in its file name no longer reads as newer than everything.
- **Malformed APKs no longer break language detection for the whole file.**
- **External sources checked for new releases again:** each was frozen on the version it had the day it was added, Omnify itself included.

### 🔄 Changed
- **Twice as much README shown before "Show more".**
- **The version list now says when it is still loading.**

---

## v1.0.0-beta.1 (2026-08-02)

First public release of Omnify.
