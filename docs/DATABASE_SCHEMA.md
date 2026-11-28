# বন্ধুমেলা (Bondhumela) — Firestore Database Schema & Security Architecture

- **Firebase Project ID**: `ai-studio-applet-webapp-6377c`
- **Named Enterprise Firestore Database ID**: `ai-studio-android-cf71e693-629b-4ec7-b2bf-48a82555fc62`
- **Source of Truth**: `firebase-blueprint.json`, `firestore.rules`, and `firestore.indexes.json`

## 1. Zero-Trust Security Principles
1. **Default Deny**: Root match `/{document=**}` denies all reads and writes unless explicitly matched.
2. **PII Separation**: Public profile metadata (`fullName`, `username`, `bio`, `photoData`, `coverData`, counts) lives in `/users/{userId}`, while private fields (`email`, `profileVisibility`, `darkMode`, notification preferences) are isolated under `/users/{userId}/private/info` readable only by the account owner or an admin.
3. **Authentication Gate**: All reads and writes require a verified Google Sign-In Firebase Auth session (`request.auth != null`). Anonymous auth is strictly disabled.
4. **Admin Verification**: Admin privileges are verified either via `/admins/{uid}` existence or the verified bootstrapped admin claim (`request.auth.token.email_verified == true && request.auth.token.email == 'abidabone2020@gmail.com'`). Client apps cannot write to `/admins`.
5. **Immutable Audit Trail**: Every admin moderation action creates an append-only log in `/adminLogs/{logId}` (`allow update, delete: if false`).
6. **Block Enforcement & Self-Action Prevention**: Users cannot follow or block themselves (`followerId != followingId`, `blockerId != blockedId`), and blocked actors cannot react, comment, follow, or send notifications to the blocker.

## 2. Collections Overview

| Collection Path | Document ID | Purpose | Access Control |
|---|---|---|---|
| `/admins/{adminId}` | Auth UID | Server/Console-managed admin markers | Owner `get` only; no client writes |
| `/users/{userId}` | Auth UID | Public profile & social counters | Signed-in `get`; active users `list`; owner profile edits; admin status moderation |
| `/users/{userId}/private/info` | `"info"` | Email, privacy visibility, theme & notification toggles | Owner & Admin only |
| `/posts/{postId}` | Auto ID | General, Interest Group & Local Event posts | Signed-in read (`public` or owner/admin); owner create/edit/delete; atomic counter updates |
| `/posts/{postId}/reactions/{userId}` | Reactor UID | One active reaction (`like` / `love`) per user per post | Signed-in read; owner create/update/delete (blocked users prevented) |
| `/posts/{postId}/comments/{commentId}` | Auto ID | Post comments | Signed-in read active comments; author create/delete; admin moderate/delete |
| `/follows/{followId}` | `{followerId}_{followingId}` | Directed follow relationship + denormalized display info | Signed-in `get`; participants `list`/delete; follower create (respects blocks) |
| `/notifications/{notificationId}` | Auto ID | In-app notifications (`like`, `love`, `comment`, `follow`) | Recipient `get`/`list`/mark-read/delete; non-blocked actor create |
| `/blocks/{blockId}` | `{blockerId}_{blockedId}` | User block relationships | Participants `get`; blocker `list`/create/delete |
| `/reports/{reportId}` | Auto ID | Content/user moderation reports (7 Bangla reasons) | Reporter or Admin `get`/`list`; signed-in create (`pending`); Admin resolve/ignore |
| `/announcements/{announcementId}` | Auto ID | Official platform notices pinned to the Home feed | Signed-in read published; Admin full CRUD |
| `/adminLogs/{logId}` | Auto ID | Immutable admin moderation audit logs | Admin `get`/`list`/`create`; updates & deletes forbidden |

## 3. Single-Field & Composite Indexes
To guarantee zero unprovisioned composite index failures on first launch, Kotlin repositories query using single-field equality filters (`visibility == 'public'`, `accountStatus == 'active'`, `status == 'active'`, `recipientId == uid`, `authorId == uid`) and perform chronological sorting in memory. Recommended composite indexes for high-scale production growth are declared in `firestore.indexes.json` and can be deployed with:
```bash
firebase deploy --only firestore:indexes
```
