# বন্ধুমেলা (Bondhumela) — বাংলাদেশের নিজস্ব সোশ্যাল নেটওয়ার্কিং অ্যাপ

**ট্যাগলাইন:** *বন্ধুদের সাথে, জীবনের গল্প।*

বন্ধুমেলা একটি আধুনিক, নীল ও সাদা (Blue & White) Material Design 3 ভিত্তিক **সম্পূর্ণ বাংলা** অ্যান্ড্রয়েড সোশ্যাল নেটওয়ার্কিং অ্যাপ। এটি মূলত বাংলাদেশি ব্যবহারকারীদের জন্য গল্প, ছবি, আগ্রহের গ্রুপ (প্রযুক্তি, বই ও সাহিত্য, ভ্রমণ, রান্না ও রেসিপি, ক্রিকেট, ক্যারিয়ার ও শিক্ষা, ফটোগ্রাফি) এবং লোকাল ইভেন্ট শেয়ার করার উদ্দেশ্যে তৈরি।

---

## প্রধান বৈশিষ্ট্যসমূহ
- **ব্র্যান্ড ও বাংলা ইউজার ইন্টারফেস:** `Noto Sans Bengali` ও `Plus Jakarta Sans` বান্ডেলড ফন্ট, কাস্টম অ্যাডাপ্টিভ লঞ্চার আইকন, অ্যানিমেটেড স্প্ল্যাশ স্ক্রিন, ৩ ধাপের অনবোর্ডিং এবং লাইট ও ডার্ক থিম।
- **নিরাপদ অথেনটিকেশন:** Jetpack Credential Manager দিয়ে রিয়েল **Google Sign-In**, সেশন পারসিস্টেন্স, প্রটেক্টেড রাউট এবং নিরাপদ রি-অথেনটিকেশনসহ **স্থায়ী অ্যাকাউন্ট ডিলিট** সুবিধা।
- **হোম ফিড ও ক্যাটাগরি ফিল্টার:** সব পোস্ট, আগ্রহের গ্রুপ ও লোকাল ইভেন্ট ফিল্টারিং, পুল-টু-রিফ্রেশ, ইনফিনিট স্ক্রল লোডিং, স্কেলেটন লোডার, অ্যানাউন্সমেন্ট ব্যানার এবং AdMob স্পনসরড স্লট।
- **পোস্ট তৈরি ও মিডিয়া হ্যান্ডলিং:** বাংলা লেখা ও ছবি পোস্ট, Android Photo Picker (গ্যালারি—কোনো স্টোরেজ পারমিশন ছাড়াই), ক্যামেরা ক্যাপচার (রানটাইম `CAMERA` পারমিশন + `FileProvider`), ইমেজ কম্প্রেশন, এবং নিজের পোস্ট এডিট/ডিলিট।
- **রিঅ্যাকশন ও মন্তব্য:** ট্রানজ্যাকশন-সুরক্ষিত **লাইক 👍** ও **ভালোবাসা ❤️** (এক ইউজার প্রতি পোস্টে সর্বোচ্চ ১টি অ্যাক্টিভ রিঅ্যাকশন), রিয়েল-টাইম কমেন্ট যোগ ও ডিলিট।
- **ফলো, সার্চ ও নোটিফিকেশন:** নাম ও ইউজারনেম সার্চ, ফলো/আনফলো, ফলোয়ার ও ফলোয়িং তালিকা, ইন-অ্যাপ নোটিফিকেশন (লাইক, ভালোবাসা, কমেন্ট, ফলো) ও প্রাইভেসি/নোটিফিকেশন প্রিফারেন্স।
- **সেফটি ও অ্যাডমিন মডারেশন:** ৭টি বাংলা কারণে রিপোর্ট, ইউজার ব্লক/আনব্লক, কমিউনিটি নীতিমালা, প্রাইভেসি পলিসি এবং ভেরিফায়েড অ্যাডমিন ড্যাশবোর্ড (রিপোর্ট সমাধান, পোস্ট/কমেন্ট অপসারণ, ইউজার সাসপেন্ড, ঘোষণা প্রকাশ, এবং অপরিবর্তনীয় অডিট লগ)।

---

## টেকনোলজি স্ট্যাক
- **UI & Architecture:** Kotlin, Jetpack Compose, Material Design 3, Navigation Compose (`@Serializable` routes), MVVM + Repository Pattern, StateFlow.
- **Backend (Provisioned & Active):** Firebase Authentication (Google Sign-In via Credential Manager), Cloud Firestore Enterprise Database (`ai-studio-android-cf71e693-629b-4ec7-b2bf-48a82555fc62`), Zero-Trust Security Rules (`firestore.rules`).
- **Local Preferences & Media:** Jetpack DataStore Preferences, Coil, Android Photo Picker, Camera FileProvider + JPEG Compression.

---

## প্রজেক্ট স্ট্রাকচার
- `app/src/main/java/com/example/ui/` — Theme, Components, ViewModels, এবং সব Compose স্ক্রিন।
- `app/src/main/java/com/example/data/` — Firebase Firestore Repositories, DataStore Preferences, Credential Manager Auth Helper, Data Models।
- `firestore.rules` ও `firestore.test.js` — Zero-trust Firestore সিকিউরিটি রুলস ও এমুলেটর ইউনিট টেস্ট।
- `firebase-blueprint.json` ও `firestore.indexes.json` — স্কিমা ও ইন্ডেক্স কনফিগারেশন।
- `functions/` — ঐচ্ছিক Blaze প্ল্যানের জন্য রেফারেন্স Cloud Functions (FCM পুশ, অটো-রিপোর্ট এস্কেলেশন, অ্যাকাউন্ট ডিলিট ক্যাসকেড)।
- `account-deletion.html` — Google Play অ্যাকাউন্ট ডিলিশন ওয়েব লিংকের জন্য স্ট্যাটিক HTML পেজ।
- `docs/` — [ডাটাবেস স্কিমা](docs/DATABASE_SCHEMA.md), [প্যাকেজিং ও AdMob](docs/ANDROID_PACKAGING_AND_ADMOB.md), [Google Play কমপ্লায়েন্স](docs/GOOGLE_PLAY_COMPLIANCE.md), এবং [টেস্টিং রিপোর্ট](docs/TESTING_REPORT.md)।

---

## ঐচ্ছিক Firebase Console ফিচার সক্রিয়করণ (প্রয়োজনে)
AI Studio প্রজেক্টে বর্তমানে **Google Sign-In** ও **Cloud Firestore** স্বয়ংক্রিয়ভাবে প্রোভিশন করা হয়েছে। আপনি যদি প্রোডাকশনে নিচের অতিরিক্ত ফিচারগুলো চালু করতে চান:
1. **Email/Password Registration & Login:** Firebase Console → *Authentication → Sign-in method* থেকে **Email/Password** সক্রিয় করুন।
2. **Firebase Storage (বড় মিডিয়া ফাইলের জন্য):** Firebase Console → *Storage* সক্রিয় করে `firebase-storage-ktx` যোগ করুন (বর্তমানে ছবিগুলো কম্প্রেস হয়ে Firestore-এ নিরাপদভাবে সংরক্ষিত হয়)।
3. **FCM Push Notifications & Cloud Functions:** Firebase প্রজেক্ট **Blaze** প্ল্যানে আপগ্রেড করে `firebase deploy --only functions` চালান (`functions/index.js`) এবং `firebase-messaging` নির্ভরতা যুক্ত করুন।
4. **Google AdMob:** `docs/ANDROID_PACKAGING_AND_ADMOB.md` অনুযায়ী লাইভ AdMob App ID এবং Unit ID সেট করুন।
