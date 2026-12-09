# OneTap Family (Thodu / తోడు)

> One tap. Your family is there.

Elderly parents who can't use PhonePe / GPay / Rapido ask a trusted family member for help
with **one big button**. The app hands the request to the helper over **WhatsApp** (or SMS when
offline). No backend, no accounts, and the app never sees a UPI PIN, bank password or OTP.

| Parent taps | What happens |
|---|---|
| **Pay** | Camera scans the shop's UPI QR (or takes a photo). Amount is typed on a big keypad if the QR has none. Shared to the helper's WhatsApp with shop, UPI ID and amount. |
| **Book Cab** | Pickup = GPS location, destination = quick tiles, typed or spoken. Shared to the helper. |
| **Send Photo** | Medicine / bill / phone screen photo with an optional spoken or typed note. |
| **My Location** | Sends a Google Maps link + battery level. |
| **SOS** | Calls the helper or 112, or WhatsApps location + battery. |
| **WhatsApp / phone call** | Opens the helper's chat or dials directly. |

Screens are available in **Telugu (default), Hindi and English**, with optional voice guidance (TTS).
Home buttons can be switched on/off in *Settings*.

## Build

Android Studio (2024.1+) with Android SDK 34, then *Run ▶*, or:

```
./gradlew assembleDebug      # app/build/outputs/apk/debug/
./gradlew test               # UPI parsing + amount keypad unit tests
```

Release signing reads `THODU_STORE_PASS` / `THODU_KEY_PASS` from the environment and expects
`app/thodu-release.jks` (git-ignored). Set real values before publishing; the built-in fallback
passwords are for local builds only.

## First-time setup (on the parent's phone)

1. Open the app → enter your own name and the helper's name + phone number → **Save**.
2. Add a second family member to enable the *backup call* button; pick who is the active helper.
3. Allow camera, location and phone-call permissions when asked.

## Known limits

* WhatsApp sharing opens the helper's chat; the parent still taps WhatsApp's **Send**.
* Image shares need WhatsApp installed; text shares fall back to SMS when offline.
* "Payment" is done by the helper in their own UPI app; the app cannot verify it.
* Telugu voice guidance needs a Telugu TTS voice installed on the phone.

## Layout

```
app/src/main/java/com/thodu/familyassist/
  MainActivity.kt / AppViewModel.kt / Screen.kt   entry point, navigation state machine
  data/        Models, Prefs (SharedPreferences)
  ui/          Compose screens (Parent*, Scan, Cab, Extra, Family, Settings)
  util/        UpiParser (unit-tested), AndroidHelpers (WhatsApp/SMS/call), VoiceGuide, LocaleHelper
app/src/main/res/values{,-te,-hi}/strings.xml
```
