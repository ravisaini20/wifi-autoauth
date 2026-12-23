# GAuth WiFi

An Android app for institutes and universities whose firewall asks you to sign in through a
FortiGate "magic" link (`https://your-portal:1003/fgtauth?...`). It signs you back in after
the network logs you out.

If your login page link looks like that, this app is made for your network.
So far it has been tested on one campus.

- Signs in when Wi-Fi connects, then checks at the interval you choose
- Optional active hours
- Works with the screen off
- No ads, no tracking, no third-party libraries

## Install

Download `GauthWifi.apk` from the Releases page and open it on your phone (Android 10 or newer).
Samsung phones may need Auto Blocker turned off for the install.

## Set up

1. **Portal address:** the server shown on your login page, for example `login.example.edu:1003`.
2. Enter your username and password, then tap **Save & start**.
3. Tap **Allow running in background**. On Samsung, also add the app to *Never sleeping apps*.

Android may stretch the check interval to 10-15 minutes while the phone is in deep sleep.

## Your password

It is encrypted with a key held in the Android Keystore and sent only over HTTPS, only to the
portal address you entered. After two rejected sign-ins the app stops trying.

## Limits

Tested on one campus network with a Samsung Galaxy M35. Other FortiGate setups may differ.
Use it only with your own account and where your network's rules allow automatic sign-in.

## Build

Needs JDK 17, Gradle 8.9 and the Android SDK (platform 35): `gradle assembleDebug`.

## Support this app

If it saves you some logins, you can send a tip by UPI to **ravi0101@kotakbank**.

## License

GPL-3.0. See `LICENSE`.
