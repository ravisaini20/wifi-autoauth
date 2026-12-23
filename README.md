# 📶 WiFi AutoAuth

An Android app for institutes and universities whose firewall asks you to sign in through a
FortiGate "magic" link (`https://your-portal:1003/fgtauth?...`). It signs you back in after
the network logs you out.

If your login page link looks like that, this app is made for your network.
So far it has been tested on three big (medical, research, engineering) campuses.

- ⚡ Signs in when Wi-Fi connects, then checks at the interval you choose
- ⏰ Optional active hours
- 🌙 Works with the screen off
- 🔒 No ads, no tracking, no third-party libraries

## Install

**[⬇️ Download WiFiAutoAuth.apk](https://github.com/ravisaini20/wifi-autoauth/releases/latest/download/WiFiAutoAuth.apk)**, then open it on your phone (Android 10 or newer).

## Set up

1. Connect to the Wi-Fi while signed out and open the app. It finds the **portal address** itself;
   check that it is your institute's. You can also type it.
2. Enter your username and password, then tap **Save & start**.
3. Tap **Allow running in background**. On Samsung, also add the app to *Never sleeping apps*.

Android may stretch the check interval to 10-15 minutes while the phone is in deep sleep.

## Your password

It is encrypted with a key held in the Android Keystore and sent only over HTTPS, only to the
portal address you entered. After two rejected sign-ins the app stops trying.

## Limits

Use it only with your own account and where your network's rules allow automatic sign-in.

## Build

Needs JDK 17, Gradle 8.9 and the Android SDK (platform 35): `gradle assembleDebug`.

## ☕ Like the app? Buy me a coffee

If it saves you some logins, you can send a tip 🙏

- 🇮🇳 **In India:** scan the code, or pay UPI ID **ravi0101@kotakbank**
- 🌍 **Outside India:** [paypal.me/ravisaini0101](https://paypal.me/ravisaini0101)

<img src="docs/upi-qr.png" alt="UPI QR code to pay Ravi Saini" width="240">

Made by Ravi Saini.

## License

GPL-3.0. See `LICENSE`.
