# GamerMatch - MVP

A 1v1 gamer match request & score tracking Android app built with **Kotlin + Jetpack Compose** and **Firebase**.

## Features

- **Google Sign-In** — one-tap authentication
- **Gamer Tags** — unique player identity for search
- **Match Requests** — challenge any player, accept/decline incoming requests
- **Score Reporting** — winner reports, loser confirms or disputes
- **Profile & Stats** — win/loss record and win rate

## Tech Stack

| Layer | Technology |
|-------|-----------|
| UI | Jetpack Compose + Material 3 |
| Navigation | Compose Navigation (single-activity) |
| State | MVVM — ViewModels + StateFlow |
| DI | Hilt |
| Auth | Firebase Auth (Google Sign-In via Credential Manager) |
| Database | Cloud Firestore (real-time listeners) |
| Messaging | Firebase Cloud Messaging (FCM) |
| Images | Coil 3 |

## Project Structure

```
app/src/main/java/com/gamermatch/app/
├── GamerMatchApp.kt          — Hilt application class
├── MainActivity.kt            — Single activity with NavHost
├── di/AppModule.kt            — Hilt providers (Firebase singletons)
├── data/
│   ├── model/User.kt          — User data class (Firestore mapping)
│   ├── model/Match.kt         — Match data class with status constants
│   └── repository/
│       ├── AuthRepository.kt  — Google Sign-In + Firebase Auth
│       ├── UserRepository.kt  — User CRUD, search, stats
│       └── MatchRepository.kt — Match lifecycle, real-time listeners
├── ui/
│   ├── navigation/NavGraph.kt — Sealed routes + NavHost
│   ├── theme/                  — Material 3 theme, colors, typography
│   ├── login/                  — Login screen + ViewModel
│   ├── gamertag/               — Gamer tag setup screen + ViewModel
│   ├── home/                   — Home screen (Incoming / My Matches tabs)
│   ├── search/                 — Player search + challenge flow
│   ├── matchdetail/            — Match detail with status-dependent actions
│   └── profile/                — Profile stats + sign out
└── service/FCMService.kt      — Firebase Cloud Messaging token handler
```

## Setup

### 1. Firebase Project

1. Go to [Firebase Console](https://console.firebase.google.com/)
2. Create a new project (or use an existing one)
3. Add an Android app with package name `com.gamermatch.app`
4. Download `google-services.json` and place it in the `app/` directory
5. Enable **Authentication** → Google sign-in provider
6. Enable **Cloud Firestore** (start in test mode, then apply the security rules from `firestore.rules`)
7. Enable **Cloud Messaging**

### 2. Web Client ID

After enabling Google sign-in in Firebase, find your **Web Client ID** (not Android Client ID) from the Firebase Console under Authentication → Sign-in method → Google. Update `app/src/main/res/values/strings.xml`:

```xml
<string name="default_web_client_id">YOUR_ACTUAL_WEB_CLIENT_ID</string>
```

### 3. Firestore Security Rules

Deploy the security rules from `firestore.rules` to your Firestore instance:

```bash
firebase deploy --only firestore:rules
```

### 4. Build & Run

Open the project in Android Studio, sync Gradle, and run on a device or emulator with Google Play Services.

## Match Flow

```
Challenger searches opponent → Sends challenge (status: pending)
                                    ↓
                            Opponent accepts/declines
                                    ↓ (accepted)
                        Either player reports score
                            (selects winner + scores)
                                    ↓
                        Other player confirms or disputes
                                    ↓ (confirmed)
                    Win/loss counters update, match completed
```

## Firestore Data Model

### `users/{uid}`
| Field | Type | Description |
|-------|------|-------------|
| uid | string | Firebase Auth UID |
| displayName | string | From Google account |
| photoUrl | string? | Google profile photo |
| gamerTag | string | Unique, lowercase |
| wins | int | Confirmed wins |
| losses | int | Confirmed losses |
| fcmToken | string | Push notification token |
| createdAt | timestamp | Account creation time |

### `matches/{matchId}`
| Field | Type | Description |
|-------|------|-------------|
| matchId | string | Auto-generated |
| challengerId | string | UID of challenger |
| challengerName | string | Display name |
| opponentId | string | UID of opponent |
| opponentName | string | Display name |
| status | string | pending/accepted/declined/completed/disputed |
| winnerId | string? | UID of winner |
| reportedBy | string? | UID of player who reported score |
| challengerScore | int? | Challenger's score |
| opponentScore | int? | Opponent's score |
| createdAt | timestamp | Match creation time |
| completedAt | timestamp? | When match was confirmed |

## License

MIT
