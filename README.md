# Simple Tasks (Android)

Open this folder in Android Studio (Hedgehog or newer), let Gradle sync, then Run on a phone/emulator.
Or: Build > Build APK(s), copy the APK to your phone.

Using AI to add a plan:
1. Tap "Copy AI prompt", paste into any AI, replace <DESCRIBE YOUR GOAL HERE>.
2. Copy the JSON it returns, tap "Import plan (JSON)", paste, Import.

JSON format:
{"tasks":[{"title":"Drink water","time":"2026-11-29 09:00","repeatMinutes":120},
          {"title":"Call mom","time":"18:30","repeatMinutes":0}]}
time: "yyyy-MM-dd HH:mm" or "HH:mm" (optional). repeatMinutes: 0 = once.
Tap a task in the list to delete it. Allow notifications when asked.
