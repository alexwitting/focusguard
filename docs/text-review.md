# Text review: applied changes

All 78 changes below were applied on 2026-12-08. The final wording lives in each module's
`Copy.kt`, so review or change the text there; this file is a record of what changed and why.

The rules used:
- **Not needed:** the text adds nothing the screen doesn't already show.
- **Second person:** "you" or "your".
- **Too long:** it can say the same thing in fewer words.
- **Describes the UI:** it explains what a button or layout already makes clear.
- **Subtext:** a subtitle under a title that is clear on its own.

All text now lives in a `Copy.kt` object in each module that shows text: `:app`,
`:feature:block`, `:feature:settings`, `:feature:home`, `:feature:onboarding`, `:core:system` and
`:core:ui`. Each object is grouped by screen.

## Notifications

| # | Current | Proposed | Why |
|---|---|---|---|
| 1 | Cooldown is turning off — *Your block list unlocks when the countdown ends.* | Remove the body | Not needed: the countdown shows it |
| 2 | Cooldown is off — *You can change your block list again.* | Remove the body | Not needed; second person |
| 3 | FocusGuard blocking is off — *Tap to turn the accessibility service back on* | App blocking is off (no body) | Same title as Settings and Today; the body describes the UI |
| 4 | {n} min left of today's limit | {n} min left today | Too long |
| 5 | FocusGuard — *Website blocking is active* (VPN) | Website blocking is on (no body) | The app name is already in the notification header |

## Block screen over an app or site

| # | Current | Proposed | Why |
|---|---|---|---|
| 6 | You've used today's limit for {app} | {App} limit reached | Second person |
| 7 | *The limit resets at midnight.* | Resets at midnight | Too long |
| 8 | {App} is blocked — *You can change this in your block list.* | Remove the body | Second person; nudges toward unblocking |
| 9 | {App} is blocked right now | {App} is blocked | "right now" is implied |
| 10 | *It's outside the hours you allowed.* | Outside allowed hours | Second person; too long |
| 11 | This feed is blocked — *The rest of {app} still works.* | Remove the body | Not needed: you land back in the app |
| 12 | This website is blocked — *It's on your block list.* | Remove the body | Not needed; second person |
| 13 | It's bedtime | Bedtime | Too long |
| 14 | *{App} is blocked until bedtime ends.* | Blocked until bedtime ends | The app name is already in context |

## Today

| # | Current | Proposed | Why |
|---|---|---|---|
| 15 | Couldn't load usage data — *Try reopening the app* | Remove the body | Subtext |
| 16 | Blocking is off | App blocking is off | Matches Settings and the notification |
| 17 | *Turn the accessibility service back on to block apps again.* | Accessibility service is off | Too long; the Fix button says what to do |
| 18 | No app usage recorded today yet | No usage yet today | Too long |
| 19 | {day}: {time} (screen reader, lowercase "monday") | {Day}: {time} | Day names should be capitalised |

## Block

| # | Current | Proposed | Why |
|---|---|---|---|
| 20 | Always / Limit / Schedule (row badge) | Always / Limit / Hours | "Schedule" doesn't match the rule name "Allowed hours" |
| 21 | Allowed from (rule sheet) | From | "Allowed hours" is already the selected option |
| 22 | Start and end times must differ. | Start and end can't match | Matches bedtime (see 61) |
| 23 | No websites blocked yet | No websites blocked | "yet" isn't needed |
| 24 | Block a website (card title) | Remove | Describes the UI: the field and Block button say it |
| 25 | Enter a domain like instagram.com (field error) | Not a valid domain | The placeholder already shows the example |
| 26 | Enter a valid domain (e.g. instagram.com) (snackbar) | Not a valid domain | Same as 25 |
| 27 | Include subdomains (m., www., …) | Include subdomains | Too long |
| 28 | These sites aren't blocked yet | Browser scan is off | Says what's actually wrong |
| 29 | *Turn on the browser scan to block them.* | Remove | Describes the Turn on button |
| 30 | Enter your PIN | Enter PIN | Second person |
| 31 | *Needed to change your block list* | Remove | Subtext; second person |
| 32 | Instagram Reels — *Closes the Reels tab and feed* | Remove the subtitle | Subtext |
| 33 | YouTube Shorts — *Closes Shorts, keeps regular videos* | Remove the subtitle | Subtext |
| 34 | TikTok For You — *Closes the For You feed* | Remove the subtitle | Subtext |
| 35 | Couldn't load your block list | Couldn't load block list | Second person |
| 36 | Couldn't check the PIN. Try again. | Couldn't check PIN | Too long |
| 37 | Cooldown is on. Turn it off in Settings to make changes. | Cooldown is on | Matches the cooldown note |

## Settings

| # | Current | Proposed | Why |
|---|---|---|---|
| 38 | All permissions granted — *Apps and websites are being blocked.* | Remove the subtitle | Subtext |
| 39 | {n} things need attention | {n} issues | Too long |
| 40 | *Start with: {first issue}.* | Remove | Subtext: the issues are listed below |
| 41 | PIN lock — *On · needed to change any rule* | On | Subtext |
| 42 | PIN lock — *Require a PIN to change rules* | Off | Subtext; shows the state like the other rows |
| 43 | Cooldown — *On · block list locked* | On | Subtext |
| 44 | Turn on cooldown? — *Your block list and the pause length will be locked. Turning cooldown off takes 24 hours.* | Locks the block list and pause length. Turning it off takes 24 hours. | Second person; too long |
| 45 | Browser scan — *Checks the address bar in your browser* | Remove the subtitle | Subtext; second person |
| 46 | Accessibility service — Enable (button) | Turn on | Matches the other rows |
| 47 | App blocking is off — *Blocked apps will open until the accessibility service is on.* | Remove the subtitle | Not needed: the title says it |
| 48 | Website blocking (VPN) is off — *Optional. The browser scan blocks sites without it.* | Optional | Too long |
| 49 | Usage access is off — *Daily limits and usage reports need it.* | Needed for limits and reports | Too long |
| 50 | Android may pause FocusGuard | Battery optimisation is on | Says what's wrong, like the other issue titles |
| 51 | *Blocking can stop while the screen is off.* | Remove | Subtext |
| 52 | Exact alarms are off — *Time limits may block a few minutes late.* | Limits may block late | Too long |
| 53 | Bedtime dialog — *Every app with a rule is blocked during these hours* | Blocks every app with a rule | Too long |
| 54 | {length} · ends the next morning | {length} · overnight | Too long |
| 55 | {length} · ends the same day | {length} | Not needed |
| 56 | PIN prompt: Enter your PIN | Enter PIN | Second person |
| 57 | PIN prompt subtitles: *Then you can choose a new one*, *To turn off PIN lock*, *To save your bedtime*, *To turn off bedtime*, *To start turning cooldown off*, *To change the pause length*, *Needed to change your rules* | Remove all | Subtext: you just tapped the action |
| 58 | Choose a PIN — *6 digits. You'll need it to change any rule.* | New PIN — *6 digits* | Second person; too long |
| 59 | Enter it again — *Confirm your new PIN* | Confirm PIN (no subtitle) | Says it twice |
| 60 | Couldn't cancel | Couldn't cancel switch-off | Too vague |
| 61 | Bedtime needs different start and end times | Start and end can't match | Matches 22 |
| 62 | PINs didn't match, try again | PINs didn't match | Too long |
| 63 | Couldn't check the PIN. Try again. | Couldn't check PIN | Matches 36 |
| 64 | Cooldown is on. Turn it off to change this. | Cooldown is on | Matches 37 |

## Onboarding

| # | Current | Proposed | Why |
|---|---|---|---|
| 65 | FocusGuard blocks apps, websites and short-video feeds. The next steps set up the permissions it needs. | Blocks apps, websites and short-video feeds. | Too long; the step counter shows what's next |
| 66 | Lets FocusGuard see which app is open, so it can block it. | Detects which app is open | Too long |
| 67 | Reads only which app is open and the browser's address bar | Reads only the open app and the address bar | Too long |
| 68 | Lets FocusGuard see how long you spend in each app, to enforce daily limits and build your weekly report. | Tracks time in each app for limits and reports | Second person; too long |
| 69 | Stays on this phone. Nothing is uploaded. | Stays on this phone | Says it twice |
| 70 | Stops Android pausing FocusGuard. Without this, blocking can stop while the screen is off. | Stops Android pausing FocusGuard | Too long |
| 71 | Sets up a VPN on this phone that blocks lookups for the sites on your list. Other lookups are sent to Cloudflare's DNS (1.1.1.1). | A local VPN blocks lookups for listed sites. Other lookups go to Cloudflare DNS (1.1.1.1). | Second person; too long |
| 72 | Only website lookups go through it, not your traffic | Only lookups pass through it, not traffic | Second person |
| 73 | Optional. The browser scan blocks websites without it. | Optional | Too long; the browser scan hasn't been introduced yet |
| 74 | Lets FocusGuard block an app as soon as its daily limit runs out. | Blocks an app the moment its limit runs out | Too long |
| 75 | Optional. Skip it if you don't use daily time limits. | Optional | Second person; describes the Skip button |
| 76 | Android blocks this setting for apps installed outside an app store. Open App info, tap ⋮ in the top corner, choose "Allow restricted settings", then come back and try again. | Android restricts this for apps installed outside an app store. In App info, tap ⋮ › Allow restricted settings, then try again. | Too long |
| 77 | Setup is done | All set | Too long |
| 78 | Add apps and websites in Block. To stop rules being changed on impulse, set a PIN in Settings. | Add rules in Block. Set a PIN or cooldown in Settings. | Too long; also mentions cooldown |

## Checked and left alone

These stay as they are:
- The guide steps in onboarding, such as "Find FocusGuard in the list".
- Button labels, tab names and row titles.
- Counts like "Rules · 3".
- Empty states like "No apps found".
- The remaining failure snackbars, which already read "Couldn't …".
- The PIN pad messages.
- Notification channel names.
- The two wordings you set yourself: "24hr delay for changes to apply" and "2 pauses daily limit".
