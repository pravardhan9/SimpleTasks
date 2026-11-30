# PROJECT ME — Android task and consistency app

A simple offline-first personal execution app designed to turn plans into daily action.

## What's included

- **Today:** see tasks due today, check them off, and track daily completion.
- **Upcoming:** future-dated tasks appear separately and can be opened to edit.
- **Add / edit / delete:** use the + button to add tasks. Use the ⋮ menu on a task to edit or delete it.
- **Future scheduling:** choose the exact date and time for a task, and choose whether it is one-time or repeats daily from that date.
- **Reminders:** choose a first reminder time and an optional repeat interval. Marking a task done stops its reminders for that day.
- **AI plan import:** copy the prompt from the menu, generate JSON in ChatGPT, then import it. Imported plans automatically open the Today screen. One-time tasks dated in the past are moved to today so an old plan does not silently disappear; future dates remain unchanged.
- **Progress report:** completion rate, daily chart, task totals and streaks for 7 or 30 days.
- **Offline storage:** tasks and completion history are stored locally on the device.

## AI plan JSON format

```json
{
  "tasks": [
    {"title": "Morning walk", "time": "06:30", "repeatMinutes": 0, "daily": true},
    {"title": "Book dentist appointment", "time": "2026-12-02 15:30", "repeatMinutes": 0, "daily": false}
  ]
}
```

- `time`: `HH:mm` for a daily task starting today, or `yyyy-MM-dd HH:mm` for a dated task.
- `repeatMinutes`: `0` for one reminder, or a repeat interval in minutes until marked done that day.
- `daily`: `true` repeats daily from the selected date; `false` is a one-time task.

## Build the APK without Android Studio

1. Create a GitHub repository and upload the contents of this folder, including the hidden `.github` folder.
2. Open the repository's **Actions** tab.
3. Select **Build APK** and choose **Run workflow** (or push a commit).
4. When the workflow succeeds, download the `SimpleTasks-apk` artifact.
5. Extract it and install `app-debug.apk` on your Android phone. Allow installation from your browser or file manager if Android asks.

The project source has been updated, but the APK still needs to be built by GitHub Actions and tested on a physical Android device. Allow notification permission when the app first opens.
