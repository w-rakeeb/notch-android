# Changelog

## [1.5.2](https://github.com/w-rakeeb/notch-android/releases/tag/v1.5.2)

- **Navigation.** Returning to Settings and an idle Focus timer now reuses the controls you just opened. Changing an option, linking another task or resuming the app refreshes the relevant screens.
- **Motion.** Page changes keep the outgoing view in place as it fades and avoid a second full-screen blend. Switch quickly between tabs without waiting for an earlier transition to finish.
- **Timers.** Running and paused sessions always reload their live state, including after a quick trip to another tab.
- **Screenshots.** The [gallery](https://notch-android.vercel.app/#screenshots) now includes full-resolution Android captures. Open a screen to zoom in or download its original PNG.

## [1.5.1](https://github.com/w-rakeeb/notch-android/releases/tag/v1.5.1)

- **Project icons.** Choose from 15 symbols. Keep the default Projects tint or pick one of six colors.
- **Quick entry.** Tap the arrow to save a draft right away. For a reminder, tap **+ → Remind me** while the draft is still in the bar.
- **Focus.** Choose a task below the timer. Pomo keeps Pause and Reset together. On the stopwatch, tap **Pause → Save** to review your laps or **Reset** to discard the run after confirmation.
- **Birthdays.** Add a birth year to see the current age in years, months and days alongside the next birthday. You can still skip the year.
- **Motion.** Pages, sheets and selections now share a timing curve and respect Android’s disabled animation setting.

**Upgrading from an earlier version?** Existing projects start with the default tint because earlier versions didn’t record which colors you picked yourself. You can set a color for each project in its menu.

## [1.5.0](https://github.com/w-rakeeb/notch-android/releases/tag/v1.5.0)

- **Prism** is the default icon pack. Switch to Everyday, Vivid, Lagoon, Autumn, Ink or Original in **Settings → Icon colors**. Your accent and launcher icon remain independent.
- **Subcategories** split a project into smaller lists. Capture tasks directly in one, filter entries and rename or remove a subcategory without deleting tasks.
- **Subscriptions** track renewals in Dates. Add an optional amount, choose multiple reminder days and pause or resume tracking.
- **Events** can repeat weekly, every two weeks, monthly, quarterly, every six months or yearly. A monthly reminder on the 31st uses the last day of a shorter month and returns to the 31st when possible.

## [1.4.4](https://github.com/w-rakeeb/notch-android/releases/tag/v1.4.4)

- Small screens and large text get more room for countdowns, calendar headings, task names and date types.
- All seven accents fit in Settings. Android date, time and timer pickers follow the selected theme and accent.
- Navigation labels, timer controls and app icon names resize to fit. Wide windows keep the notebook centered.
- Home refreshes its date at midnight. Invalid saved appearance choices fall back to safe defaults.

## [1.4.3](https://github.com/w-rakeeb/notch-android/releases/tag/v1.4.3)

Updates now check GitHub’s official release link first and use its API as a fallback. Notch accepts stable version tags from this repository only.

## [1.4.2](https://github.com/w-rakeeb/notch-android/releases/tag/v1.4.2)

- Android source, tests and Windows build script now available under GPL-3.0-only.
- **Precise** schedules task and date alerts through Android’s alarm clock by default. Choose Automatic or Standard to reduce alarm-clock use.
- **Reminder diagnostics** shows permissions, battery status, the next task and date, and a cancelable 30-second test.
- Grouped task scheduling keeps a single next alarm, then posts all due tasks together. Pending reminders are rescheduled on upgrade.
- About includes source, offline license texts and support links.

## [1.4.1](https://github.com/w-rakeeb/notch-android/releases/tag/v1.4.1)

Focus sessions, stopwatch laps, Dates, multiple alerts per occasion and improved Settings transitions.

## [1.3.0](https://github.com/w-rakeeb/notch-android/releases/tag/v1.3.0)

Solid became the default. Classic stayed available. Projects gained their own folders and icons gained consistent color roles.

## [1.2.0](https://github.com/w-rakeeb/notch-android/releases/tag/v1.2.0)

Cards, Compact and By project views, selective sharing and Graphite improvements.

## [1.1.1](https://github.com/w-rakeeb/notch-android/releases/tag/v1.1.1)

Adjusted launcher artwork across seven icon colors.

## [1.1.0](https://github.com/w-rakeeb/notch-android/releases/tag/v1.1.0)

Periodic background sync, file backups, local recovery copies and launcher options.

## [1.0.0](https://github.com/w-rakeeb/notch-android/releases/tag/v1.0.0)

First signed release with capture, projects, reminders and sharing.
