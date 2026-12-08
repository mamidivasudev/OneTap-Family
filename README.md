# Thodu (తోడు) – Family Pay

> One tap. Your family is there.

Elderly parents who can't use PhonePe / GPay / Rapido ask a trusted family member for help
with **one big button**. The family member gets a loud notification and does the payment or
booking from their own phone. The app never sees a UPI PIN, bank password or OTP.

This is a first working version (MVP) with three functions:

| Parent taps | What happens |
|---|---|
| **Pay** | Camera opens, scans the shop's UPI QR, (types the amount if the QR has none), sends it. The helper's phone rings, the helper taps **Pay now** (opens PhonePe/GPay/etc. with everything filled in), enters their own UPI PIN, and the parent's phone shows a big green **Payment done ✓** with a beep and vibration for the shopkeeper. |
| **Book Cab** | Parent's GPS location is the pickup; destination is typed or spoken (mic button). The helper sees it, opens Rapido/Uber/Ola, books the ride, and taps **I have booked the cab**. |
| **Call <name>** | Calls the helper directly. |

Parent screens are available in **English, Telugu and Hindi** (follows the phone's language).

---

## 1. One-time Firebase setup (free "Spark" plan is enough)

1. Go to <https://console.firebase.google.com> → **Add project** (any name, e.g. `thodu`). Analytics not needed.
2. **Add an Android app** to the project:
   - Package name: `com.thodu.familyassist`
   - Download **`google-services.json`** and put it in the `app/` folder
     (`Thodu/app/google-services.json`).
3. **Build → Authentication → Get started → Sign-in method → Anonymous → Enable.**
4. **Build → Firestore Database → Create database** (choose a region near you, e.g. `asia-south1` Mumbai; start in *production mode*).
5. **Firestore → Rules** tab → replace everything with the contents of **`firestore.rules`** → **Publish**.
   (Or with the Firebase CLI: `firebase deploy --only firestore:rules`.)

## 2. Build and install

You need **Android Studio** (Koala / 2024.1 or newer) with Android SDK 34.

1. *File → Open* → select the `Thodu` folder. Let Gradle sync finish.
2. Plug in a phone (USB debugging on) → press **Run ▶**, or build an APK:
   `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`
3. Install on **both** phones (yours and your parent's). Android 8.0 or newer.

> The code was written without access to an Android SDK, so it has **not been compiled yet**.
> If Gradle reports an error on first sync/build, copy the message and it can be fixed quickly.
> The pure-Kotlin logic (UPI QR parsing and the amount keypad) has unit tests:
> `./gradlew test`.

## 3. First-time pairing (do this together, 2 minutes)

1. On **your** phone: open Thodu → **I help my parents** → enter your name + phone number →
   **Create family**. You'll see a 6-digit **family code**. Allow notifications when asked.
2. On **Mom/Dad's** phone: open Thodu → **I am Mom / Dad** → type their name, the family code → **Join**.
   (Allow camera, location and phone-call permissions when they are first used.)
3. Test with a small payment (₹1) at a shop or any UPI QR on a screen.

More parents (Mom *and* Dad, each with their own phone) can join with the same code (max 5).

### Make requests ring instantly on your phone
Android may put apps to sleep. On the **helper's** phone, tap the yellow *"Keep requests instant"*
card inside the app and set battery to **Unrestricted / Don't optimise** for Thodu. On some
brands (Xiaomi, Oppo, Vivo, Realme, Samsung) also enable *Autostart / Allow background activity*.

---

## How it works

```
Parent phone                      Firebase (Firestore)              Helper phone
-----------                       --------------------              ------------
Scan QR (ML Kit) ──► request {PAY, vpa, amount, upi link} ──► foreground service listener
                                                                  └► loud notification
                                                              Open request ► "Pay now"
                                                                  └► UPI app (PhonePe/GPay…) + your PIN
"Payment done ✓" ◄── status = DONE ◄──────────────────────────  result / "I have paid"
```

* **Auth:** anonymous Firebase sign-in (no passwords for parents).
* **Pairing:** `families/{6-digit code}` holds the helper's uid + the parents' uids.
* **Requests:** `requests/{id}` with status `PENDING → DONE | REJECTED | CANCELLED`.
  Firestore rules (`firestore.rules`) let only the sender and the addressed helper read a request,
  and let the helper answer a pending request exactly once.
* **Notifications:** a small foreground service on the helper's phone keeps a Firestore listener
  open (works on the free plan, no server). It restarts after reboot.
* **Payment:** the helper's app launches the standard `upi://pay?...` link, keeping every
  parameter of the shop's original QR (merchant code, transaction ref…) and only setting the amount.
  The UPI app returns a status; if it isn't a clear `SUCCESS` the app asks the helper to confirm
  before telling the parent "done".

## Known limits (honest list)

* **Some merchant QR codes refuse to pay from third-party apps** ("declined for security reasons").
  If that happens, tap **Copy UPI ID** and pay manually in your own UPI app, then tap **I have already paid**.
* "Payment done" on the parent's screen means *the helper said it was paid* – the app cannot verify
  bank transfers by itself.
* Parent can only pay QR codes (no shop-photo / bill-photo flow yet). Firebase Storage now needs a
  billing plan, so photos were left out of this version.
* The 6-digit family code is only a pairing code. Anyone who guesses a code could send you
  *requests* (you still approve each one with your own PIN). Before sharing the app widely:
  enable **Firebase App Check**, use longer codes, or make the helper approve new parents.
* Reinstalling the app on a phone creates a new anonymous identity, so that phone has to join again.
* No daily limit, escalation to a second helper, or fraud checks yet.

## Next steps (suggested)

1. Cloud Function + FCM push (more reliable than the background listener; needs the Blaze plan).
2. Escalation: if the helper doesn't answer in 60 s, notify a second family member.
3. Daily spend limit set by the helper; duplicate-payment guard.
4. Voice-to-request ("Speak your request" in Telugu/Hindi) and more services (recharge, bills, medicines).
5. Helper-side approval when a new parent joins.

## Project layout

```
app/src/main/java/com/thodu/familyassist/
  MainActivity.kt           entry point, opens requests from notifications
  AppViewModel.kt           navigation + all actions (pair, send, pay, resolve)
  Screen.kt                 list of screens
  data/                     Models, Prefs (SharedPreferences), Repository (Firebase)
  service/                  RequestListenerService, Notifications, BootReceiver
  util/UpiParser.kt         UPI QR parsing + amount keypad logic (unit-tested)
  util/AndroidHelpers.kt    call, open app, clipboard, UPI result, beep/vibrate
  ui/                       Compose screens (Setup, Parent, Scan, Cab, Son)
app/src/main/res/values{,-te,-hi}/strings.xml     English / Telugu / Hindi texts
firestore.rules             security rules (paste into Firebase console)
```
