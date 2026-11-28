# বন্ধুমেলা (Bondhumela) — Google Play Policy & Data Safety Checklist

This guide summarizes the privacy, permission, moderation, and compliance controls built into Bondhumela to align with Google Play Developer Program policies. *(Note: Final store review and approval are determined solely by Google Play upon submission.)*

## 1. Zero-Permission Media Selection & Least-Privilege Permissions
- **Android Photo Picker**: Gallery image uploads (posts, profile photos, cover banners) use `ActivityResultContracts.PickVisualMedia` (`ImageOnly`). Broad storage permissions (`READ_EXTERNAL_STORAGE`, `READ_MEDIA_IMAGES`, `READ_MEDIA_VIDEO`) are **not declared or requested**.
- **Runtime Camera Flow**: Camera photo capture declares `android.permission.CAMERA` in `AndroidManifest.xml`, uses `FileProvider` (`res/xml/file_paths.xml`) for scoped temporary URIs, and checks/requests permission strictly at the moment the user taps the camera option.
- **No Unnecessary Permissions**: Only `INTERNET` and `CAMERA` are declared in `AndroidManifest.xml`.

## 2. User-Generated Content (UGC) & Safety Controls (Required for Social Apps)
- **In-App Community Guidelines & Privacy Policy**: Accessible from Authentication, Onboarding, and Settings screens in Bangla.
- **Content Reporting (7 Bangla Reasons)**: Users can report posts, comments, or profiles using localized reasons (`হয়রানি`, `স্প্যাম`, `ভুয়া তথ্য`, `ঘৃণামূলক বক্তব্য`, `অনুপযুক্ত কনটেন্ট`, `হুমকি`, `অন্যান্য`).
- **User Blocking**: Users can block and unblock any other user directly from posts or profiles; blocked accounts are filtered from feeds and blocked from commenting, reacting, or following.
- **Admin Moderation Dashboard**: Verified administrators can review pending reports, delete violating posts/comments, suspend/restore offending users, and inspect immutable audit logs (`/adminLogs`).

## 3. Account & Data Deletion Policy Compliance
- **In-App Account Deletion**: Users can permanently delete their account and associated Firestore profile, posts, follows, blocks, and notifications from *সেটিংস -> অ্যাকাউন্ট স্থায়ীভাবে মুছুন*, protected by explicit confirmation and Google Sign-In re-authentication.
- **Web Account Deletion URL**: Deploy `/account-deletion.html` to a public HTTPS URL (e.g., Firebase Hosting or GitHub Pages) and paste that URL into *Google Play Console -> App content -> Data safety -> Account deletion URL*.

## 4. Google Play Data Safety Form Reference Table

| Data Category | Collected? | Shared? | Purpose | User Control |
|---|---|---|---|---|
| **Name & Email** (Google Sign-In) | Yes | No (Email isolated in private doc) | Account creation, authentication, admin access verification | User can edit display name and delete account |
| **Photos** (Avatar, Cover, Post Images) | Yes | Visible to signed-in app users | Social posts & profile customization | User can remove/delete posts and delete account |
| **User-Generated Text** (Bio, Posts, Comments) | Yes | Visible to signed-in app users | Core social networking functionality | User can edit/delete own posts & delete comments |
| **App Interactions** (Likes, Loves, Follows, Reports) | Yes | Visible counts / Moderation | Social engagement & platform safety | User can toggle reactions, unfollow, and delete account |
| **Device / Advertising ID** *(only if AdMob SDK enabled)* | Optional (if AdMob enabled) | Shared with AdMob | Advertising / Monetization | Managed via device Ad ID settings |

## 5. Pre-Submission Release Checklist
- [ ] Replace `AdMobConfig` test IDs with live AdMob IDs (or disable `SponsoredAdCard` if launching ad-free).
- [ ] Add Release Upload Key SHA-1 & SHA-256 (and Play App Signing SHA-1 & SHA-256) to Firebase Project Settings.
- [ ] Host `/account-deletion.html` and Privacy Policy on public HTTPS pages and link both in Google Play Console.
- [ ] Complete Google Play **Content Rating (IARC)** questionnaire and **Target Audience** declaration (`13+` / `Teen & Adult` recommended for UGC social apps).
- [ ] Upload screenshots (Phone + 7"/10" Tablet), feature graphic (`1024x500`), and `app-release.aab`.
