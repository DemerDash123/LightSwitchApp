# Room Light

Android app for the ESP8266 + MG996R light switch bot.

- Big **Turn ON / Turn OFF** buttons and a live light status
- Sleep timer: turn off in 5, 15 or 30 minutes
- **Quick Settings tile**: swipe down the notification shade and tap "Room light" to toggle it without opening the app
- Set the board's address once with the gear icon (for example `http://192.168.1.200`)

The phone must be on the same Wi-Fi as the board.

## Build

GitHub Actions builds the APK on every push (Actions tab → latest run → `RoomLight-apk`).
Or open the folder in Android Studio and run **Build → Build APK(s)**.
