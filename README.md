# Jarves — জার্ভিস (ব্যক্তিগত অ্যান্ড্রয়েড AI সহকারী)

**Jarves** is Ayon's personal Android AI assistant, Bengali-first. It listens to voice, answers questions,
remembers important information, and opens apps on the phone.

**Version: 2.0.0 (versionCode 4) • applicationId: `com.ayon.jarves` •
minSdk 24 (Android 7.0+) • targetSdk 34 • compileSdk 34 • Play Store-ready.**

> **v2.0.0 — কী নতুন:** 2026-12-04-এ অয়ন ইন্টারনেট + API ব্যবহারের অনুমতি দিয়েছেন
> (আগের "no API" নিয়ম বদলে গেছে)। নতুন: **Gemini AI** (সাধারণ প্রশ্ন, অনুবাদ, লেখা, সারাংশ —
> API কী সেটিংসে দিতে হয়, কোডে কোথাও কী লেখা নেই), **সেটিংস স্ক্রিন** (নাম, ভাষা, কণ্ঠের
> গতি/সুর/জোর, Gemini কী, একটানা কথা বলা, 'হেই জার্ভিস'), **একটানা কথা বলা** (কলের মতো —
> প্রতিবার মাইক চাপতে হয় না), **'হেই জার্ভিস' ওয়েক ওয়ার্ড** (শুধু অ্যাপ খোলা থাকলে কাজ
> করে — 'হেই গুগল'-এর মতো লক স্ক্রিন থেকে জাগে না), আর **"খোলো" বাগের ফিক্স**
> ("ইউটিউব খোলো" এখন ইউটিউব খোলে, মেমোরি হিসেবে জমা হয় না)। কী ছাড়া আগের সব
> অফলাইন কাজ আগের মতোই চলে। ছবি/গান/ভিডিও বানানো নেই — ওগুলোর জন্য আলাদা API লাগে।

**জার্ভিস** হলো অয়নের ব্যক্তিগত অ্যান্ড্রয়েড AI সহকারী — বাংলায় কথা বলে,
আগে সম্পূর্ণ অফলাইনে চলত; v2.0.0 থেকে Gemini কী থাকলে ইন্টারনেট AI-ও ব্যবহার করে।

## কী করতে পারে (Features)

| ফিচার | কোথায় বাস্তবায়িত |
|---|---|
| ভয়েস শোনা (SpeechRecognizer, কথা শেষ না হওয়া পর্যন্ত শোনে) | `voice/SpeechManager.kt` |
| উত্তর মুখে বলা (Android TextToSpeech, বাংলা) | `voice/SpeechManager.kt` |
| মাইক্রোফোন অনুমতি (রানটাইমে) | `MainActivity.kt` |
| কমান্ড পার্সার (টাইপ + ভয়েস, আলাদা আলাদা উত্তর) | `ui/CommandParser.kt` |
| সঠিক শুভেচ্ছা: "হ্যালো" → "হ্যালো স্যার, আমি আজকে কিভাবে আপনাকে সাহায্য করতে পারি?", "হাই" → "হাই স্যার।" | `ui/CommandParser.kt`, `ai/LocalRuleBasedProvider.kt` |
| মেমোরি: মনে রাখা / জিজ্ঞেস করা / বদলানো / মুছে ফেলা (শুরুতেই: নাম=অয়ন, বাবার নাম=আরিফ খান) | `memory/MemoryStore.kt` |
| নোট: তৈরি / পড়া / মুছে ফেলা | `notes/NoteStore.kt` |
| রিমাইন্ডার: তৈরি / তালিকা / মুছে ফেলা (AlarmManager + নোটিফিকেশন) | `reminders/ReminderStore.kt`, `reminders/ReminderScheduler.kt`, `reminders/ReminderReceiver.kt`, `reminders/BootReceiver.kt` |
| ব্যাটারি % (BatteryManager) | `device/DeviceActions.kt` |
| ফ্ল্যাশলাইট চালু/বন্ধ (CameraManager torch) | `device/DeviceActions.kt` |
| অ্যাপ খোলা: YouTube, Maps, Camera, Settings, Calculator, Chrome, Gmail, Phone, Messages, Gallery, Clock | `device/DeviceActions.kt` |
| মডুলার AI স্তর (`AiProvider` ইন্টারফেস) | `ai/AiProvider.kt`, `ai/LocalRuleBasedProvider.kt` |
| Gemini AI — সাধারণ প্রশ্ন, অনুবাদ, লেখা, সারাংশ (API কী সেটিংসে; কী না থাকলে বাংলায় জানিয়ে অফলাইনে ফিরে যায়) | `ai/GeminiProvider.kt` |
| সেটিংস — নাম, বাবার নাম, ভাষা, TTS গতি/সুর/জোর, Gemini কী, একটানা কথা বলা, ওয়েক ওয়ার্ড | `ui/SettingsActivity.kt`, `settings/JarvesSettings.kt` |
| একটানা কথা বলা (কলের মতো — উত্তরের পর নিজে আবার শোনে) | `voice/SpeechManager.kt`, `MainActivity.kt` |
| 'হেই জার্ভিস' ওয়েক ওয়ার্ড (শুধু অ্যাপ খোলা + একটানা মোডে; লক স্ক্রিন থেকে জাগে না) | `voice/WakeWord.kt`, `voice/WakeWordService.kt` |
| "খোলো" ফিক্স — `ইউটিউব খোলো`, `ক্যামেরা খোলো` ইত্যাদি এখন অ্যাপ খোলে | `ui/CommandParser.kt` (parseOpenApp মেমোরির আগে চলে) |

## উদাহরণ কমান্ড (Example commands)

- `হ্যালো` → হ্যালো স্যার, আমি আজকে কিভাবে আপনাকে সাহায্য করতে পারি?
- `হাই` → হাই স্যার।
- `ইউটিউব খুলুন` / `open YouTube` → ইউটিউব খোলে
- `মানচিত্র খুলুন`, `ক্যামেরা খুলুন`, `সেটিংস খুলুন`, `ক্যালকুলেটর খুলুন`
- `আমার নাম অয়ন` → মনে রাখে; `আমার নাম কি?` → আপনার নাম অয়ন।
- `আমার বাবার নাম আরিফ খান` → মনে রাখে; `আমার বাবা কে?` → আপনার বাবার নাম আরিফ খান।
- `নোট লেখো বাজারে যেতে হবে` / `নোটগুলো দেখাও` / `নোট মুছে দাও ১`
- `রিমাইন্ডার দাও ওষুধ খেতে হবে ৩০ মিনিট পর` / `রিমাইন্ডারগুলো দেখাও`
- `ব্যাটারি কত?` / `ফ্ল্যাশলাইট চালু করো` / `ফ্ল্যাশলাইট বন্ধ করো`
- `এখন কটা বাজে?` / `আজকের তারিখ কি?` / `সাহায্য`
- `তুমি কে?` → শুধুমাত্র তখনই প্রদানকারীর (provider) তথ্য দেখায়

## Android Studio-তে খোলা ও বিল্ড করা (Build)

1. Android Studio (Hedgehog বা নতুন) খুলুন → **Open** → `jarves-android` ফোল্ডারটি বেছে নিন।
2. Gradle sync শেষ হতে দিন (প্রথমবার ইন্টারনেট লাগবে — Android Gradle Plugin ও
   লাইব্রেরি ডাউনলোড হবে)।
3. ফোনে USB debugging চালু করে ফোনটি কম্পিউটারে লাগান, অথবা এমুলেটর চালান।
4. **Run ▶** চাপুন। অথবা টার্মিনালে:
   ```bash
   ./gradlew installDebug
   ```
5. প্রথমবার অ্যাপটি মাইক্রোফোন, ক্যামেরা (ফ্ল্যাশলাইট) ও নোটিফিকেশনের অনুমতি চাইবে —
   সবগুলো **Allow** করুন। রিমাইন্ডারের জন্য সেটিংসে "Alarms & reminders" অনুমতি
   দিতে হতে পারে।

প্রয়োজন: JDK 17, Android SDK 34, minSdk 24 (Android 7.0+ ফোনে চলবে)।

## পরে AI প্রদানকারী যুক্ত করা (Plugging in a real AI provider later)

AI স্তরটি মডুলার — `ai/AiProvider.kt`-তে শুধু একটি ইন্টারফেস আছে:

```kotlin
interface AiProvider {
    val id: String
    val displayName: String
    val description: String
    fun respond(input: String, context: AssistantContext): AssistantResponse
}
```

নতুন প্রদানকারী যুক্ত করতে:

1. `AiProvider` ইমপ্লিমেন্ট করে একটি ক্লাস বানান (যেমন `MyCloudProvider`)।
2. `AiProviderRegistry.register(MyCloudProvider(...))` করুন।
3. `AiProviderRegistry.setActive("my-cloud")` দিয়ে সক্রিয় করুন।

ডিফল্ট প্রদানকারী `LocalRuleBasedProvider` — সম্পূর্ণ অফলাইন, কোনো API কী লাগে না।
শুভেচ্ছার উত্তরে কখনো প্রদানকারীর তথ্য দেখানো হয় না; শুধুমাত্র ব্যবহারকারী
স্পষ্টভাবে সহকারী সম্পর্কে জিজ্ঞেস করলেই (`তুমি কে?`) তা দেখানো হয়।

## Play Store-এ আপলোড (Play Store release)

অ্যাপটি Play Store-এ আপলোডের জন্য তৈরি — কোনো নির্দিষ্ট ডিভাইস বা স্ক্রিন
সাইজের উপর নির্ভর করে না, Android 7.0+ (API 24+) সব ফোনে চলে, adaptive
icon (`res/mipmap-anydpi-v26/`) আছে, আর `QUERY_ALL_PACKAGES` ব্যবহার করা
হয় **না** (শুধু `<queries>`-এ নির্দিষ্ট অ্যাপের package নাম ঘোষণা করা আছে)।

### Signed release AAB বানানো

1. Android Studio-তে **Build → Generate Signed Bundle / APK** খুলুন।
2. **Android App Bundle** বেছে **Next** চাপুন।
3. **Create new…** দিয়ে একটি keystore বানান (পাসওয়ার্ড, alias, validity —
   keystore ফাইল ও পাসওয়ার্ড নিরাপদে সংরক্ষণ করুন; হারিয়ে গেলে একই অ্যাপ
   আর আপডেট করা যাবে না)।
4. **release** build variant বেছে **Finish** চাপুন। তৈরি হবে:
   `app/release/app-release.aab`
5. টার্মিনালে (signing config ছাড়া) unsigned AAB বানাতে:
   ```bash
   ./gradlew bundleRelease
   ```
   ⚠️ এই unsigned `.aab` সরাসরি আপলোড করা যাবে না — Android Studio বা
   `apksigner` দিয়ে সাইন করে নিতে হবে।

Release build-এ `minifyEnabled=true` ও `shrinkResources=true` চালু আছে
(`app/build.gradle.kts` দেখুন) — ProGuard নিয়ম `app/proguard-rules.pro`-তে আছে।

### প্রতিটি permission-এর Play Store যুক্তি

| Permission | যুক্তি (Play Console-এর Declaration-এ লিখবেন) |
|---|---|
| `RECORD_AUDIO` | ভয়েস কমান্ড শোনার জন্য; রেকর্ডিং সংরক্ষণ/আপলোড হয় না। |
| `CAMERA` + `FLASHLIGHT` | ফ্ল্যাশলাইট চালু/বন্ধ করার জন্য; ছবি তোলা হয় না। |
| `POST_NOTIFICATIONS` | রিমাইন্ডারের নোটিফিকেশন দেখানোর জন্য। |
| `SCHEDULE_EXACT_ALARM` | রিমাইন্ডার ঠিক সময়ে বাজানোর জন্য (AlarmManager)। |
| `RECEIVE_BOOT_COMPLETED` | রিস্টার্টের পর বাকি রিমাইন্ডার আবার সেট করার জন্য। |
| `INTERNET` | ডিফল্ট অফলাইন মোডে ব্যবহার হয় না; ভবিষ্যতে AI প্রদানকারী যুক্ত হলে তখনই ব্যবহার হবে। |

### Play Store আপলোড চেকলিস্ট

- [ ] Release AAB (`app-release.aab`) — signed, versionCode 1, versionName 1.0.0
- [ ] Signing: keystore + পাসওয়ার্ড নিরাপদে সংরক্ষিত; Play App Signing চালু
- [ ] App icon: adaptive icon আছে (`mipmap-anydpi-v26`); Play Store-এ 512×512 icon আপলোড করুন
- [ ] Privacy policy URL: `PRIVACY_POLICY.md` হোস্ট করে সেই লিংক Play Console-এ দিন
- [ ] Content rating: Play Console-এর questionnaire পূরণ করুন
- [ ] Target API: targetSdk 34 (Android 14) — Play Store-এর বর্তমান প্রয়োজন মেটায়
- [ ] Data safety form: কোনো তথ্য সংগ্রহ/শেয়ার করা হয় না বলে ঘোষণা করুন
- [ ] Store listing: নাম (Jarves), সংক্ষিপ্ত ও পূর্ণ বিবরণ (বাংলা + ইংরেজি), স্ক্রিনশট
- [ ] Closed testing দিয়ে প্রথমে কয়েকটি ফোনে যাচাই করুন, তারপর production

## টেস্ট (Tests)

```bash
./gradlew testDebugUnitTest
```

টেস্টগুলো `app/src/test/java/com/ayon/jarves/`-এ আছে:

- `CommandParserTest` — গ্রিটিং, অ্যাপ খোলা, মেমোরি মনে রাখা/জিজ্ঞেস করা,
  নোট/রিমাইন্ডার, ব্যাটারি/ফ্ল্যাশলাইট, ভিন্ন ভিন্ন unknown ফলব্যাক।
- `GreetingAndProviderTest` — সঠিক গ্রিটিং উত্তর, গ্রিটিংয়ে provider তথ্য না
  দেখানো, seed করা মেমোরি থেকে সঠিক উত্তর, ব্যাটারি/অ্যাপ অ্যাকশন।
- `MemoryNoteReminderTest` — মেমোরি/নোট/রিমাইন্ডার স্টোরের তৈরি-পড়া-মুছে ফেলা,
  বাংলা সংখ্যা (৩০ মিনিট) পার্স করা।

## প্রজেক্ট কাঠামো (Structure)

```
jarves-android/
├── README.md
├── settings.gradle.kts, build.gradle.kts, gradle.properties
├── gradle/wrapper/
└── app/
    ├── build.gradle.kts
    └── src/main/
        ├── AndroidManifest.xml
        ├── java/com/ayon/jarves/
        │   ├── MainActivity.kt
        │   ├── ai/            AiProvider, LocalRuleBasedProvider, AiProviderRegistry
        │   ├── voice/         SpeechManager (SpeechRecognizer + TTS)
        │   ├── memory/        MemoryStore (SharedPreferences + in-memory)
        │   ├── notes/         NoteStore
        │   ├── reminders/     ReminderStore, ReminderScheduler, ReminderReceiver, BootReceiver
        │   ├── device/        DeviceActions (battery, flashlight, open apps)
        │   └── ui/            CommandParser, MainViewModel, ChatAdapter
        └── res/layout/, res/values/
```

## এই পরিবেশে যাচাই (Verification status)

এই প্রজেক্টটি যে VM-এ তৈরি হয়েছে সেখানে Android Studio ছিল না, তাই সেখানে
JDK 17 + Android SDK 34 ইনস্টল করে যাচাই করা হয়েছে:

- ✅ **কম্পাইল যাচাই:** সব মূল Kotlin সোর্স (`ai/`, `ui/CommandParser`,
  `memory/`, `notes/`, `reminders/`, `device/`, `voice/`) `kotlinc` দিয়ে
  `android.jar` (API 34)-এর বিরুদ্ধে সফলভাবে কম্পাইল হয়েছে।
- ✅ **ইউনিট টেস্ট: ২৭/২৭ পাস** — `CommandParserTest` (১১টি), `GreetingAndProviderTest`
  (১০টি), `MemoryNoteReminderTest` (৬টি), JUnit 4 দিয়ে সরাসরি চালানো হয়েছে।
  টেস্ট চালানোর সময় ৩টি আসল বাগ ধরা পড়ে ঠিক করা হয়েছে (নোট/রিমাইন্ডার মুছে
  ফেলার কমান্ড মেমোরি-মোছা হিসেবে ধরা পড়ছিল, আর একটি টেস্টের প্রত্যাশিত সংখ্যা ভুল ছিল)।
- ⚠️ **Gradle build / APK / AAB এই VM-এ তৈরি করা যায়নি:** Gradle daemon এই
  sandbox-এ তার loopback IPC সংযোগ স্থাপন করতে পারে না
  (`Could not receive a message from the daemon`, `Unexpected type tag 109`) —
  এটা পরিবেশের সীমাবদ্ধতা, কোডের সমস্যা নয়। তাই **APK বা AAB এখানে বিল্ড করা
  হয়নি বলে দাবি করা হচ্ছে না**। Android Studio বা সাধারণ কম্পিউটারে
  `./gradlew testDebugUnitTest`, `./gradlew assembleDebug` ও
  `./gradlew bundleRelease` চালিয়ে নিন।
- ⚠️ `MainActivity` / `MainViewModel` / `ChatAdapter` (AndroidX + viewBinding
  নির্ভর) kotlinc-এ সরাসরি কম্পাইল করা যায়নি — এগুলো ম্যানুয়াল রিভিউ করা হয়েছে
  (লেআউট id, binding ফিল্ড, permission flow মিলিয়ে দেখা হয়েছে), Gradle build-এ
  যাচাই করে নিন।
- ⚠️ ভয়েস রিকগনিশন ও TTS ফোনের Google Speech/TTS ইঞ্জিনের উপর নির্ভরশীল —
  আসল ফোনে চালিয়ে যাচাই করে নিন।

`local.properties`-এ `sdk.dir` এই VM-এর SDK পথে বসানো আছে — নিজের কম্পিউটারে
Android Studio খুললে এটা নিজে থেকেই ঠিক হয়ে যাবে, অথবা নিজের SDK পথ বসিয়ে নিন।

## নোট

- কোনো ফিচার "সম্পূর্ণ" বলে দাবি করা হয়নি যতক্ষণ না সেটি কোডে বাস্তবায়িত হয়েছে।
  ভয়েস রিকগনিশন ও TTS ডিভাইস-নির্ভর (Google Speech Recognition / TTS ইঞ্জিন) —
  ফোনে চালিয়ে যাচাই করে নিন।
- রিমাইন্ডার সঠিক সময়ে বাজার জন্য Android 12+ ফোনে "Alarms & reminders"
  অনুমতি লাগতে পারে।
