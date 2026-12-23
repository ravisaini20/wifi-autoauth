# 📶 WiFi AutoAuth: FortiGate firewall auto login app for Android

**Auto login to your campus Wi-Fi firewall** (FortiGate / Fortinet "Firewall Authentication"
captive portal, `fgtauth`). Stop typing your username and password every time the network
logs you out.

**[⬇️ Download the APK](https://github.com/ravisaini20/wifi-autoauth/releases/latest/download/WiFiAutoAuth.apk)** · Free · Open source · Android 10+

## Is this for my institute?

It is for students, PhD scholars, faculty and staff at any institute or university whose
Wi-Fi login page is a FortiGate firewall. That can include IITs, NITs, IIITs, AIIMS, CSIR labs,
ICMR institutes, IISERs, central and state universities, colleges, hostels and offices.

Check your login page. This app is made for it if the address looks like this:

`https://<your-portal>:1003/fgtauth?<random code>`

So far it has been tested on three big (medical, research, engineering) campuses.
This is an independent project, not affiliated with or endorsed by Fortinet or any institute.

## Features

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

## 🔒 Privacy: your login stays between your phone and your firewall

There is no developer server, account, analytics or ads. Your password is stored encrypted on
your phone (Android Keystore) and sent only over HTTPS, only to the portal you confirmed.
To check whether you are online, the app requests Google's standard connectivity test page,
which carries no login details. After two rejected sign-ins the app stops trying.

## FAQ

**How do I auto login to a FortiGate captive portal on Android?** Install the app while connected
to your campus Wi-Fi, confirm the portal address it finds, enter your login and tap *Save & start*.

**Why does my college Wi-Fi keep logging me out?** FortiGate firewalls end sessions after a time
limit set by the network administrator. The app signs you in again.

**Does it work with the screen off?** Yes, once you allow it to run in the background.

**Does it work with Sophos, Cyberoam or other firewalls?** No, only FortiGate.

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
