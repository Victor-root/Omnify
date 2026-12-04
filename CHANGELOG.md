# 📋 Changelog

## 🚀 v1.0.9-beta.10 (Unreleased)

### ✨ Added
- **Choose which file of a release to install**: an external source's version list unfolds the APKs each release ships, each with what it is built for (a processor, or a variant such as "freenet" or "fdroid"), the one Omnify picks marked. Picking another installs it and keeps the source on it for its updates, said under the installed version; picking Omnify's own choice again brings that back. A file this phone can't run is shown but can't be picked.
- **Choose where an app's updates come from**: when several sources offer an app, F-Droid, IzzyOnDroid or its project's own GitHub, GitLab or Codeberg releases, its version list, now one card, shows them at its top, two at a time with dots when there are more, with the version each one has, and the one its updates come from carries a star. Following another one takes over the update badge, Update all and the notifications. With the same signing key, its newer build installs right away; with another key, Omnify says the app has to be uninstalled first, and its data with it, and does it only if you agree. A followed source switched off or removed hands back to Omnify's own choice, which the page says. Android TV has the same choice, as pills under Versions. A tracked source's own page has the same tabs, opened on that source, and says where else the app is. Backups carry these choices.
- **Betas of F-Droid repositories are no longer offered as ordinary updates**: a version a repository publishes as a beta, newer than the one it recommends (Termux, Magisk and a few others on F-Droid), wears a "Pre-release" badge, and the app's page offers the same pre-release choice as an external source: hidden, shown, followed with stable releases or followed alone. Hidden by default.
- **Default pre-releases**, in Settings: what apps and sources without a choice of their own do with pre-releases. Changing it offers to give it to every app at once.
- **Home tabs**, in Settings: the home screen's tabs show their names, their icons, or both (the default).
- **Stop a sync from the header**: tap the sync bar twice and it stops, the bar going flat and giving way to "Cancelled" before the name comes back. A scheduled sync stopped this way stays scheduled.
- **Translate a changelog**: the changelog page has the same Translate button as the description and the README, and "Translate automatically" translates it on opening when it isn't in your language.
- **A catalogue app's changelog opens in the app**: when it is a changelog file or a releases page on GitHub, GitLab or Codeberg, it opens in the same page as an external source's, instead of the browser. Any other link still opens in the browser. Android TV gets a Changelog button on both kinds of app pages.
- **Show every installed app**, in Settings, off by default: the Installed tab then also lists, under "Other apps", the apps on the device Omnify neither offers nor follows, with a filter bringing in the system's own. Each opens a page of its own: version, size, who installed it and when, the Android versions it is made for, its permissions, already unfolded, and buttons to open or uninstall it and Android's own page for it. Android TV gets the same, through the remote.

### 🔄 Changed
- **A new header**: on the home screen and on a repository's or an account's page, the header ends in rounded corners over a soft shadow, and its tabs are pills that follow the page as it is swiped. The home header shows Omnify's own logo in colour, and the updates count sits in an amber badge. The sync bar still takes the name's place while a sync runs. Android TV keeps its own layout.
- **Solid "Root" and "Shizuku" badges**: on an app's page, the two compatibility badges are filled in full colour, with white text, instead of the soft pastel tint they had, so they read at a glance: Root in a full rose, Shizuku in the accent, like the Install button, and the "Pre-release" pill beside them in a full orange. Android TV gets the same.
- **An external app's icon follows colours that name other colours**: a repository's launcher background given as one colour pointing at another, in the same file or another (VFiles' blue, written as `@color/google_blue_600`), is now read, where it came out as a plain black background. Sources already tracked have their icon composed again once, on the first launch after the update.
- **Android TV starts on its home, not on a loader**: the home shows the rows of its last visit at once and rebuilds them behind, instead of a "Fetching repositories" screen at every cold start, which on a slow television lasted a long time though the catalogue was already there. While even that is read, Explore shows placeholder rows of app tiles rather than an empty screen, and the icons are given their turn first: the repository logins they wait on are read as the app starts, the rows are rebuilt and the WebView engine loaded a moment after they show. The loader now only shows on the very first sync.
- **"Check now" keeps the focus on Android TV**: pressing it on the Updates tab no longer sends the focus back to the sidebar while the check runs.
- **Android TV's Updates tab, like the phone's**: with updates waiting, "Update all" is the same full-width button above the tiles, with the count, and while a batch runs how many apps are done, how far the whole run has come and the way to stop it, where a small button sat in a corner with only "Cancel" to say a run was on.
- **Android TV starts with the focus on Search**: a cold start puts the focus on the sidebar's Search button, where it stays until the remote is first used, instead of landing on a card.
- **Headers slide away as the page scrolls with edge-to-edge off too**, coming back on the slightest scroll up, under a status bar that stays the accent's solid colour.
- **Edge-to-edge is on by default**: unless turned off in Settings, the app draws behind the status and navigation bars.
- **Redesigned Settings**: each section is a card like the app page's own, white in its accent frame, its name on a band in the accent across its top, every row has its icon on a tile in the accent, a switch row toggles from anywhere on it, and a row gives a little when pressed. Android TV keeps its own layout.
- **A new "Everything is up to date" card**: it now fills with the theme's colour, carrying on from the header, says how many apps are up to date, and shows when updates were last checked for and how often on a darker strip. The big check mark and the "Check now" button gave way to a small refresh button in its corner, whose arrows turn while a check runs.
- **"Update all" and the source picked stand out in the theme's colour**: the Updates tab's "Update all" button is filled like the "Everything is up to date" card, its progress ring in white on it, and in an app's version list the source on screen sits on a piece in the accent, its name in white, instead of a plain white one.
- **"Your latest updates" fills the screen**: under the "Everything is up to date" card, it lists as many of the last month's updates as fit down to the bottom of the screen, rather than three at most, so a taller phone shows more. The header no longer slides away when this page has nothing to scroll.
- **"Incompatible versions" says what it does**: its description now explains that it only shows, in the version list of an app from a repository, the versions this device can't install, and changes nothing to installs or updates.
- **Simplified Chinese translation completed**: the 253 texts still shown in English, mostly the newer ones (welcome screens, paired devices, pre-releases, update sources, backgrounds, the move from the beta), are now translated, and four older ones are brought up to date with their English text.
- **"Update all" stays on one line while it runs**: its progress label, which wrapped onto a second line now and then as the counts grew, now keeps to one, shrinking a little if it must, its figures no longer shifting it sideways as they tick up.
- **The header slides back in after a tab swipe**: with the header scrolled away, swiping to another tab brought it back in a single frame, jerking everything below down; it now slides down with the content.
- **The back-to-top button goes all the way up, smoothly**: it scrolled the page to its top but left the header slid away over it, the first row hidden under where the header had been; the header now slides back in once at the top, on the home screen and on every app page. On the home screen, the trip up no longer races through every screen in between, which came out as a few stills on a modest phone: from far down it jumps to a couple of screens from the top, then glides the rest of the way and slows into it.
- **Five barely translated languages are no longer offered**: Lojban, Standard Moroccan Tamazight, Javanese, Gothic and Okinawan, which had from none to a quarter of Omnify's texts translated and so showed it almost entirely in English.
- **24 more languages translated in full**: German, Spanish, Italian, Dutch, Polish, Brazilian and European Portuguese, Russian, Turkish, Japanese, Indonesian, Traditional Chinese, Korean, Ukrainian, Czech, Swedish, Danish, Norwegian Bokmål, Finnish, Catalan, Romanian, Hungarian, Greek and Vietnamese. Their newer texts, and for most of them two thirds of the app, still showed in English.
- **Rounded banners**: the messages under the header (no GitHub token, no connection, background activity off, and the others) are rounded like the cards around them, kept clear of the screen's edges.
- **An app's version list takes the home tabs' look**: its title and pre-release choice sit on a band in the header's accent, and below it, on the card itself, the sources offering the app are rectangles in a grid of two rows of two, the one shown filled with the accent and the others in a light grey, each with its name and the version it offers, an amber star before the version of the one the updates come from.
- **The bottom of an app's card says things one at a time**: under the buttons, the installed version and where it came from, then where the updates come from, each on its own line behind a mark (a tick, an amber star), in a tinted box. Below, a bar across the card's bottom edge says how many repositories offer the app, unfolding their list in the card with the version each offers, and jumps to all its versions on the other side. Tapping a repository in that list brings the version list up on it. Android TV's app pages get the same box under their buttons.
- **Jumps down and up the app pages move in one go**: "See all versions" and the back-to-top button stopped short after the header slid away, or before it slid back, then set off again; the header and the page now move together.
- **Android TV: the sidebar's focus can't be missed**: the button the remote is on turns into a light pill with dark text, where a faint tint of the accent on the near-black sidebar was hard to see, on a washed-out screen most of all. The section shown keeps its accent colour, so the two never look alike. The External button's Git mark is now the phone's clean one, in the same orange, where the branch inside was drawn thin and broken.
- **A smaller back-to-top button**: the big filled square in the bottom corner is now a small round button on the page's tinted ground, with the accent's chevron, on the app pages and the home screen alike.
- **Your own repositories lead Explore's categories**: each repository you added, rather than one Omnify ships, now opens the categories list under its own name and logo, unfolding into all its apps, ahead of "Recommended by Victor-root" and the categories its apps are filed under. Before, only those categories came first and the repository itself appeared nowhere.
- **The Repositories page's dialogs blur what is behind them**: adding a source, choosing which kind, or editing one now blurs the page under the dialog instead of only darkening it, from Android 12 (earlier versions keep the plain dimming). A source's or an account's ⋮ menu opens as a sheet from the bottom of the screen, named after it, its actions on the accent tiles of the home menu, the sheet's colour running on under the navigation bar.
- **The Repositories page has tabs like the home screen's**: external sources, F-Droid repositories and Omnify's picks each get a tab, a pill with its icon (F-Droid's own logo for its repositories) shown as the home tabs are set to, and each tab keeps where it was scrolled to. Its list sits in one card like the settings', under how many sources or repositories it holds and how many are on, clear of the navigation bar at its end. The header shows a box in a rounded square beside the page's name, the way the home's shows Omnify's logo, and while a sync runs the name gives way to the home's sync bar, stopped the same way, instead of a bar under the header. A repository's or an account's page gets the same icons on its Info and Apps tabs, and its Info tab is laid out like an app's page: its logo, name and address in a card with its number of apps and last update, and the switch turning it on, then its description, its address and its fingerprint under headings, with the same Translate button as an app's page for the description, which "Translate automatically" also translates on opening. Android TV keeps its own pages.
- **App pages open more smoothly on a modest phone**: when a page opens or closes, only the page on top fades now, over the other left as it is, which looks the same but spares the phone drawing both through the whole fade; and a collapsed description lays out only the lines it can show, where it measured every line of a long one each time its page opened. On a Galaxy J7, the time an opening spends over a frame's budget drops by about a third, and the longest frames from up to 200 ms to about 100. Android TV keeps both screens fading, its screens letting the background through.
- **Android TV: Repositories and Settings look like the phone's**: their sections run down a sidebar like the home's, the one shown in the accent and the one the remote is on a light pill, and what is shown sits in the phone's cards beside it. Repositories has External, F-Droid and Omnify, the Made-for-TV picks in a card of their own under Omnify's, and Sync and Add buttons at the sidebar's foot, Sync showing how far a sync has come as on the home, the count of a tab's sources centred above its card; Settings has one entry per section, from Personalization to Special credits, each row with its icon on a tile in the accent and its switch in the accent, as on the phone.
- **Android TV: the sidebars fit their names**: on the home, Repositories and Settings alike, the sidebar widens to the longest of its buttons' names, so none is cut short ("Repositor…"), up to a limit past which a Settings section's name runs to a second line.
- **Android TV: the Sync button stops a sync when pressed twice**, as tapping the phone's sync bar twice does, saying "Cancelled" for a moment; pressed once while a sync runs, it no longer asks for another.
- **Android TV: adding a source shows its choices side by side**: F-Droid repository, single app, whole account (and the Obtainium import where there is a file picker) stand as tiles across a wider dialog, all of them in sight, the first one taking the focus.
- **Card frames keep to the theme's colour**: the gradient around the app page's cards and the settings sections now runs between tones of the accent itself, where it used to swing to another colour (green in a red theme's frame).
- **Dialogs take the theme's colour**: every dialog fades from a tint of the accent at the top to the plain surface, inside a fine accent outline.
- **Updates keep to the key an app is signed with**: with no source chosen for it, an installed app is only offered builds signed like the copy on the device, when any repository publishes one. KeePassDX installed from F-Droid was offered IzzyOnDroid's newer build, signed by its developer, and Update all asked every time to uninstall it first. Choosing that repository on the app's page still takes its builds, after saying so.
- **The official F-Droid repository wins a tie**: when several repositories have the same newest version of an app, it installs and updates from F-Droid's own repository, not from whichever one the catalogue happened to read first.
- **The pre-release choice only applies to a project publishing both kinds**: one with stable releases only can now be added while following pre-releases alone, and gets its stable releases.
- **"Unstable updates" is gone from Settings**: it no longer did anything, and Default pre-releases now covers F-Droid repositories too.
- **Changing a source's pre-release choice answers at once**: the choice shows the moment it is tapped, the version list fades under a loading bar while it is fetched again, then the new one fades in. A catalogue app's list fades from one to the other too.
- **An app turning up in the Updates tab grows into place**, once "Everything is up to date" has faded away, instead of appearing all at once.
- **"Match accent to app icon" takes the colour a logo reads as**: a logo drawn in relief or as a gradient gave its brightest highlight, which looked lighter on the page than the logo itself (Melyxar's red). Its shades are now taken together; a logo of one flat colour keeps exactly that colour.
- **App pages open more smoothly**: an app's description is read along with the rest of its data instead of while the page is first drawn, what lies below the fold follows a frame later, and a source's README waits for its page to finish appearing (the first one after opening Omnify started the whole web engine in the middle of the transition, a tenth of a second on a slow phone). A repository holding several apps no longer has its whole file list searched again on every visit to say which languages it speaks (most of a second on a slow phone for Ente).
- **The Dunes background costs far less to draw, and looks exactly the same**: its waves are drawn once and slid along instead of being drawn again at every step, and every background is kept as a ready picture between two steps. On a slow phone, a page at rest went from 23 to 11 ms a frame, and opening a page went from three frames late out of four to one out of three.
- **Sections unfold, buttons fade**: Permissions, Supported languages and Signing certificate open and close smoothly, "Show more" under a description or a README unfolds the rest instead of snapping it open, and an app page's buttons fade into a download's progress, an install's, and back.

### 🐛 Fixed
- **Android TV: "Follow this source for updates" holds still**: with the remote on it, the page shook up and down without end, two requests to bring it into view, a few pixels apart, taking turns.
- **Android TV: a README's code blocks and tables wrap**: a remote can't scroll them sideways, so their long lines (an APK fingerprint, a licence) ran off their edge.
- **Android TV: "Update all" grows when the remote is on it**, as the other buttons do, where it showed no sign of it.
- **Android TV: coming into Repositories' or Settings' list from the sidebar lands on its first row** while the list is at its top, rather than on whichever row stood level with the sidebar's button; further down, on the row in front, without the list moving.
- **Page swiping works on the Repositories page too**: with "Page swiping" on, its External, F-Droid and Omnify tabs follow a horizontal swipe as the home's do, the tab pills trading colours as the pages move, and a tab tapped still fades through to it. Only the home's tabs followed the finger.
- **An app offered by a repository and by its project shows once in Updates**: installed outside Omnify, an app found both on F-Droid and on its project's own releases (Étagère, on F-Droid and Framagit) was listed twice, once for each, and "Update all" went for both. It now comes from the one its page names, as "Updates from: F-Droid (automatic)".
- **A self-hosted GitLab works for one app too**: an address on a GitLab of your own, such as Framagit, was taken for a Forgejo, because a GitLab answers an address it doesn't know with its sign-in page, and adding the app failed with "No release found". Omnify now checks which forge really answers, Gitea, Forgejo or GitLab, and finds a project filed in groups within groups (framagit.org/framasoft/peertube/mobile-application). Such a project's links, issues, releases and files, on gitlab.com too, no longer lead nowhere. The add dialog says self-hosted forges are welcome.
- **An app's icon shows on forges that block robots**: a self-hosted Forgejo behind an anti-bot wall (Anubis, which many now use) answers a repository's images with its check page, and the app showed a blank box until installed. Omnify now notices and takes the icon from the app itself.
- **The icon the app really uses**: when a repository keeps a leftover icon next to the real one (SelfPrivacy kept Flutter's default logo), Omnify could pick the wrong one. It now takes the one the app itself declares.
- **An app named after its build variants takes its own name**: when a project names each of its builds in its build file and lists a test build first, Omnify could call the app by that build's name ("PeerTube Nightly" for PeerTube). It now takes the name the others are built on.
- **Big repositories on Gitea and Forgejo read in full**: only their first thousand files were looked at, which could miss an app's icon, name or languages.
- **An app page stays put while a version installs from its list**: scrolled down to the versions, installing one moved the whole page, as the buttons at the top turned into a download bar and back, as the description filling the screen under them followed, and as the version list faded in anew once the version was installed. The page now keeps what is on screen in place, the list updates in place, and a version row grows and shrinks smoothly as it turns into a download and gains or loses its "Installed" chip. Under the source tabs, an app not installed yet now says that its updates will come from the source on screen, so the card no longer grows by a line when the install ends and that line turns into where they come from. The signing certificate likewise says, before the install, that it will be compared with the app once installed, in the room the verdict will take; and the source tabs keep room for the star whichever source has it, so a long name going onto two lines with it no longer grows the card. On an external source's page, the notice shown before the install going away no longer pulls the page up either, nor the README's "Show more" that can go with it.
- **Links read on any colour**: links were a fixed pure blue, lost on the accent-coloured notice above an external source not installed yet and barely visible on a dark theme. The notice's link now takes its text's own colour, bolder and underlined, and the links in app and repository descriptions take the accent, underlined.
- **"Match accent to app icon" takes the logo's colour, not the near-black plate behind it**: a dark plate tinted with the logo's own hue, far bigger than the logo, could pass as the accent, and the page came out a dull brown-red instead of the logo's red (Melyxar).
- **Android TV: going back to the sidebar lands on the section shown**: moving left from the content, or pressing Back, put the focus on whichever sidebar button was level with it; it now goes to the section's own, External's from the External page. Coming back from Repositories or Settings still lands on their button.
- **Android TV: "Check now" stands out in Updates**: on the "Everything is up to date" card, the small button in its corner becomes a wide white "Check now" button under the title, and coming in from the sidebar lands right on it.
- **Android TV: moving between Explore's rows lands on the card just below**: going down or up from a card further along a row scrolled the next row to line it up with the one left, instead of simply focusing the card under it. A row now only moves when the card landed on is out of sight; along a row it scrolls as before.
- **Android TV: an app page follows the remote down a long card**: when the card on the left was taller than the screen (a long line on what is installed, or larger text), moving below Favourites left the focus off screen, the page staying at its top. It now scrolls just enough to show the button, without shaking, and still goes back to the top for those that fit there.
- **The changelog keeps the app's colour**: with "Match accent to app icon" on, a catalogue app's changelog opened in the default theme colour instead of the one taken from the app's icon, and so did both kinds of changelog on Android TV.
- **"Update all" goes from start to finish without a hitch**: it no longer comes back while its last apps install, nor once they are done (it stays on the batch until the list has caught up, then fades out with it); it turns to the batch the moment it is tapped rather than a moment after; its percentage never goes back (it fell to 66 % while the last app installed, its finished download counting for nothing until its install was over); its count is of the apps done ("0/3" … "3/3"), where "1/3 · 89 %" read as going nowhere while several downloaded at once; "Cancel" no longer lets an app whose download finishes just after go on to install; and Omnify updating itself last no longer has the whole batch run again once it reopens.
- **Omnify updates itself last in "Update all"**: once every other app of the batch is installed. Updating Omnify restarts it, which stopped the batch there and left the apps after it un-updated. The same goes for automatic updates.
- **An app offered by several repositories looks like the one it comes from**: its icon, name and summary, in the lists and on its page, are those of the repository followed for it, or else of the one whose builds are signed like the copy on the device. A fork installed from a repository of one's own wore the upstream's icon from F-Droid.
- **A source page no longer crashes with a large font size** (thedjchi's Shizuku fork): its hero card pushed the README below the bottom of the screen, which left the README preview no height at all, and the README, measured at zero pixels tall, then claimed to be hundreds of thousands of pixels long.
- **Markor is added as one app**: its APK names carry a build number ("markor-v164-2.16.1"), and since one of its releases once held two builds, each build was taken for an app of its own, about ten to tick, of which only one ever got updates.
- **Omnify comes back after updating itself every time, not only now and then**: with Shizuku or root, it was opened again the moment its new version was in place, which can be just before Android stops the old one. The old one then came back to the front only to be stopped. Omnify now waits for it to be stopped, and tries again if Android refuses.
- **An external source's icon keeps its background when the project draws it as a plain shape**: AukDialer's white handset showed on nothing instead of on its violet square, before it was installed.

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
