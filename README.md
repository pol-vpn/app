# پل – Pol VPN

<p align="center"><b>پلی میان تو و عزیزانت</b></p>

اپ اندروید «پل»: یک کلاینت ساده و فارسی برای اتصال به سرویس Pol VPN، با یک دکمهٔ اتصال، راهنمای فارسی و نمایش حجم و روزهای باقی‌ماندهٔ اشتراک.

**طرح و اجرا: مهدی آزاده** · ساخته‌شده با همکاری Claude

## دانلود

آخرین نسخه همیشه از این لینک دانلود می‌شود:

**[⬇️ دانلود آخرین نسخهٔ پل (Pol_VPN.apk)](../../releases/latest/download/Pol_VPN.apk)**

برای گوشی‌های خیلی قدیمی: [Pol_VPN_old-phones.apk](../../releases/latest/download/Pol_VPN_old-phones.apk)

همهٔ نسخه‌ها: [Releases](../../releases)

> برای استفاده، لینک اشتراک خودت را از پشتیبانی پل بگیر، در اپ «افزودن از کپی» را بزن و وصل شو.

---

## English

Pol VPN is an Android client for the Pol VPN service. It is a modified version of
[v2rayNG](https://github.com/2dust/v2rayNG) 2.4.5 by 2dust and contributors, using
[Xray-core](https://github.com/XTLS/Xray-core) and
[hev-socks5-tunnel](https://github.com/heiher/hev-socks5-tunnel).

Changes from v2rayNG include a simplified Persian home screen with one connect button,
a first-run guide, subscription usage (remaining traffic and days, from the
`Subscription-Userinfo` header), HWID device headers for 3x-ui panels with a device
limit, new branding, and application id `com.pol.vpn`. The original v2rayNG README is
kept as [README.v2rayNG.md](README.v2rayNG.md).

### License

Like v2rayNG, this program is licensed under the **GNU General Public License v3.0**,
see [LICENSE](LICENSE). The «پل / Pol VPN» name and logo are the project's branding.

### Building

1. Put `libv2ray.aar` ([AndroidLibXrayLite](https://github.com/2dust/AndroidLibXrayLite/releases),
   v26.12.2) in `V2rayNG/app/libs/`, and `libhev-socks5-tunnel.so` and `libhevsockstun.so` for each
   ABI in `V2rayNG/app/libs/<abi>/` (the same files as in the official v2rayNG 2.4.5 APK).
2. Build with JDK 17: `./gradlew -p V2rayNG :app:assemblePlaystoreRelease`.
   Release signing reads an optional `keystore.properties`. Without it the APK is unsigned.
