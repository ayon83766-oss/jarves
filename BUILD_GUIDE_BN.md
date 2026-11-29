# Jarves APK / AAB বানানোর পুরো গাইডলাইন (বাংলা)

আয়নের জন্য — Jarves অ্যাপ (applicationId `com.ayon.jarves`, version 1.0.0, minSdk 24, targetSdk 34, compileSdk 34)।
এই গাইডলাইনটি প্রজেক্টের `README.md`, `app/build.gradle.kts` ও `AndroidManifest.xml` মিলিয়ে লেখা।
শেষ কথা প্রথমে: এই কম্পিউটারে Gradle চালু হয়নি বলে APK/AAB এখানে বানানো যায়নি — নিচের ধাপগুলো
নিজের কম্পিউটারে Android Studio দিয়ে করতে হবে।

## যা যা লাগবে

1. একটি কম্পিউটার (Windows / Mac) — ফোন দিয়ে APK বানানো যাবে না, কম্পিউটার লাগবেই।
2. Android Studio — Hedgehog বা তার চেয়ে নতুন সংস্করণ। ভেতরে JDK 17 থাকে, আলাদা করে JDK লাগে না।
3. প্রথমবার ইন্টারনেট — Gradle sync-এর সময় Android Gradle Plugin 8.5.2, Gradle 8.7 ও লাইব্রেরি ডাউনলোড হবে।
4. একটি USB কেবল ও তোমার ফোন (realme C53) — ফোনে সরাসরি চালিয়ে পরীক্ষা করার জন্য।
5. প্রজেক্ট ফোল্ডার — চ্যাটের Jarves project লিংক থেকে পুরো `jarves-android` ফোল্ডারটি
   কম্পিউটারে কপি/ডাউনলোড করে নাও। ফোল্ডারের ভেতরে `app`, `gradle`, `build.gradle.kts`,
   `settings.gradle.kts`, `gradlew`, `README.md`, `PRIVACY_POLICY.md` থাকতে হবে।

## ধাপ ১ — Android Studio-তে প্রজেক্ট খোলা

1. Android Studio খোলো → **Open** চাপো → `jarves-android` ফোল্ডারটি বেছে **OK** চাপো।
2. Gradle sync নিজে থেকে শুরু হবে। প্রথমবার ১০–২০ মিনিট লাগতে পারে — শেষ না হওয়া পর্যন্ত অপেক্ষা করো।
3. Sync শেষে নিচে **BUILD SUCCESSFUL** দেখা গেলে বুঝবে প্রজেক্ট ঠিকমতো খুলেছে।
4. একটা জরুরি কথা: প্রজেক্টে থাকা `local.properties` ফাইলে `sdk.dir=/home/hatch/android-sdk`
   লেখা আছে — এটা এই সার্ভারের পথ, তোমার কম্পিউটারের নয়। Android Studio খুললে এটা নিজে
   থেকেই ঠিক হয়ে যাবে। তুমি নিজে থেকে ওই পথ বসিয়ো না।

## ধাপ ২ — টেস্ট চালানো (আগে এটা, তারপর APK)

Android Studio-র নিচে **Terminal** খোলো। Windows হলে `gradlew.bat`, Mac/Linux হলে `./gradlew` লিখবে:

```bash
./gradlew testDebugUnitTest
```

সবুজ/পাস হলে বুঝবে ২৭টা ইউনিট টেস্ট ঠিক আছে। লাল হলে টেস্টের নাম আর ভুলের লাইনটি আমাকে পাঠাও।

## ধাপ ৩ — ফোনে চালিয়ে দেখা (Debug APK, এটাই প্রথমে করো)

1. ফোনে **Settings → About phone → Build number**-এ ৭ বার চাপ দিয়ে **Developer options** চালু করো।
2. **Developer options → USB debugging** চালু করো।
3. USB কেবলে ফোন কম্পিউটারে লাগাও → ফোনে **Allow USB debugging**-এ **Allow** চাপো।
4. Android Studio-র ওপরে ফোনের নাম দেখা গেলে সবুজ **Run ▶** চাপো।
   অথবা টার্মিনালে:
   ```bash
   ./gradlew installDebug
   ```
5. ফোনে অ্যাপ খুললে মাইক্রোফোন, ক্যামেরা (ফ্ল্যাশলাইট) ও নোটিফিকেশনের অনুমতি চাইবে — সব **Allow** করো।
   Android 12+ ফোনে রিমাইন্ডারের জন্য সেটিংসে **Alarms & reminders** অনুমতিও দিতে হতে পারে।

### ফোনে যা যা পরীক্ষা করবে

- `হ্যালো` বললে: "হ্যালো স্যার, আমি আজকে কিভাবে আপনাকে সাহায্য করতে পারি?"
- `হাই` বললে: "হাই স্যার।"
- `আমার নাম কি?` → "আপনার নাম অয়ন।" | `আমার বাবা কে?` → "আপনার বাবার নাম আরিফ খান।"
- `ইউটিউব খুলুন`, `মানচিত্র খুলুন`, `ক্যামেরা খুলুন`, `সেটিংস খুলুন`, `ক্যালকুলেটর খুলুন`
- নোট লেখা/দেখা/মোছা, রিমাইন্ডার দেওয়া, `ব্যাটারি কত?`, `ফ্ল্যাশলাইট চালু করো / বন্ধ করো`
- ভয়েস না শুনলে: ফোনের Google Speech Recognition ও Text-to-Speech আপডেট আছে কি না দেখো।

## ধাপ ৪ — শুধু APK ফাইল বানানো (ফোনে পাঠানোর জন্য)

টার্মিনালে:

```bash
./gradlew assembleDebug
```

তৈরি হবে: `app/build/outputs/apk/debug/app-debug.apk`

এই APK ফোনে কপি করে ইনস্টল করতে পারো (ফোনে **Install unknown apps** অনুমতি লাগতে পারে)।
এটা শুধু পরীক্ষার জন্য — Play Store-এ এই debug APK আপলোড করা যাবে না।

## ধাপ ৫ — Play Store-এর জন্য Signed AAB বানানো (সবচেয়ে গুরুত্বপূর্ণ ধাপ)

Play Store-এ শুধু **signed AAB** চলে। শুধু `./gradlew bundleRelease` চালালে unsigned AAB
তৈরি হয়, সেটা আপলোড করা যাবে না — তাই Android Studio-র মেনু দিয়ে সাইন করে বানাও:

1. Android Studio-তে **Build → Generate Signed Bundle / APK** খোলো।
2. **Android App Bundle** বেছে **Next** চাপো।
3. **Create new…** চাপো → keystore ফাইল বানাও:
   - Key store path: কম্পিউটারে নিরাপদ জায়গায় রাখো (যেমন Documents-এ `jarves-keystore.jks`)
   - Password, Key alias, Key password — তিনটাই লিখে নিরাপদে সংরক্ষণ করো
   - Validity: 25 বছর বা তার বেশি দাও
   - ⚠️ এই keystore ফাইল ও পাসওয়ার্ড হারিয়ে গেলে একই অ্যাপ আর কখনো আপডেট করা যাবে না।
     কাউকে পাঠিয়ো না, Git-এও তুলো না।
4. **release** build variant বেছে **Finish** চাপো।
5. তৈরি হবে: `app/release/app-release.aab` — এটাই Play Store-এ আপলোড করবে।

## ধাপ ৬ — Play Store-এ আপলোডের চেকলিস্ট

- [ ] Signed release AAB (`app-release.aab`), versionCode 1, versionName 1.0.0
- [ ] Play App Signing চালু রাখা
- [ ] App icon 512×512 আপলোড (adaptive icon প্রজেক্টে আছে)
- [ ] Privacy policy: `PRIVACY_POLICY.md` কোনো ওয়েবসাইটে হোস্ট করে তার লিংক Play Console-এ দেওয়া
- [ ] Content rating questionnaire পূরণ করা
- [ ] Data safety form: কোনো তথ্য সংগ্রহ/শেয়ার করা হয় না বলে ঘোষণা করা
- [ ] Store listing: নাম Jarves, বাংলা + ইংরেজি বিবরণ, স্ক্রিনশট
- [ ] প্রথমে Closed testing দিয়ে কয়েকটি ফোনে যাচাই, তারপর Production

### অনুমতিগুলোর Play Store যুক্তি (Declaration-এ লিখবে)

| Permission | কেন লাগে |
|---|---|
| `RECORD_AUDIO` | ভয়েস কমান্ড শোনার জন্য; রেকর্ডিং সংরক্ষণ/আপলোড হয় না |
| `CAMERA` + `FLASHLIGHT` | ফ্ল্যাশলাইট চালু/বন্ধ করার জন্য; ছবি তোলা হয় না |
| `POST_NOTIFICATIONS` | রিমাইন্ডারের নোটিফিকেশন দেখানোর জন্য |
| `SCHEDULE_EXACT_ALARM` | রিমাইন্ডার ঠিক সময়ে বাজানোর জন্য |
| `RECEIVE_BOOT_COMPLETED` | রিস্টার্টের পর বাকি রিমাইন্ডার আবার সেট করার জন্য |
| `INTERNET` | ডিফল্ট অফলাইন মোডে ব্যবহার হয় না; ভবিষ্যতে AI প্রদানকারী যুক্ত হলে তখনই ব্যবহার হবে |

## আটকে গেলে যা করবে

- **Gradle sync ব্যর্থ হলে:** ইন্টারনেট আছে কি না দেখো, Android Studio-তে **File → Sync Project with Gradle Files** চাপো।
- **SDK 34 পাওয়া যাচ্ছে না বললে:** **Tools → SDK Manager → SDK Platforms** থেকে Android 14 (API 34) ইনস্টল করো।
- **ফোন দেখা যাচ্ছে না:** USB debugging চালু আছে কি না, কেবল ঠিক আছে কি না, ফোনে Allow চাপা হয়েছে কি না দেখো।
- **কোনো ধাপে লাল ভুল (error) এলে:** ভুলের পুরো লাইনটি কপি করে আমাকে পাঠাও — আমি বলে দেব কী ঠিক করতে হবে।

কোনো ধাপে আটকে গেলে বলো, আমি এখানেই আছি।
