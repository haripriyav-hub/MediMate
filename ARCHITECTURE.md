# MediMate — Architecture

## System Overview

MediMate is a monolithic Spring Boot application that serves both the REST API
and the frontend static files. Reminders are delivered as phone push notifications
via Firebase Cloud Messaging (FCM) — no email or SMS required by default.

```
┌──────────────────────────────────────────────────────────┐
│                  PHONE / BROWSER                         │
│                                                          │
│  HTML + CSS + JS (Bootstrap 5)                           │
│  Pages: Login, Dashboard, Add Medicine,                  │
│         My Medicines, History, Profile                   │
│                                                          │
│  firebase.js  ──► gets FCM token                        │
│  firebase-messaging-sw.js  ──► receives background push │
└──────────────────────┬───────────────────────────────────┘
                       │  REST API  (HTTP/JSON + JWT)
                       │  FCM token POST on login
┌──────────────────────▼───────────────────────────────────┐
│                SPRING BOOT BACKEND                       │
│                                                          │
│  ┌────────────────────────────────────────────────────┐  │
│  │  Spring Security + JWT Auth Filter                 │  │
│  │  (all routes except /api/auth/** require token)    │  │
│  └────────────────────────┬───────────────────────────┘  │
│                           │                              │
│  ┌──────────────────────┐ │ ┌──────────────────────────┐ │
│  │  REST Controllers    │ │ │  Spring Scheduler         │ │
│  │  AuthController      │ │ │  @Scheduled cron          │ │
│  │  MedicineController  │ │ │  fires every minute       │ │
│  │  ScheduleController  │ │ └────────────┬─────────────┘ │
│  │  UserController      │ │              │               │
│  │  ReminderLogController│ │             │               │
│  └──────────┬────────────┘ │             │               │
│             │              │             │               │
│  ┌──────────▼──────────────▼─────────────▼─────────────┐ │
│  │              Service Layer                           │ │
│  │  AuthService  MedicineService  ScheduleService       │ │
│  │  ReminderService ◄── queries schedules, fires FCM   │ │
│  │  ReminderLogService ◄── writes reminder_logs         │ │
│  └──────────────────────────┬───────────────────────────┘ │
│                             │                             │
│  ┌──────────────────────────▼───────────────────────────┐ │
│  │           Repository Layer (Spring Data JPA)         │ │
│  │  UserRepository  MedicineRepository                  │ │
│  │  ScheduleRepository  ReminderLogRepository           │ │
│  └──────────────────────────┬───────────────────────────┘ │
│                             │                             │
│  ┌──────────────────────────▼───────────────────────────┐ │
│  │                MySQL Database                        │ │
│  │  users · medicines · schedules · reminder_logs       │ │
│  └──────────────────────────────────────────────────────┘ │
│                                                           │
│  ┌────────────────────────────────────────────────────┐   │
│  │  PushNotificationService (util)                    │   │
│  │  Wraps FirebaseMessaging.getInstance().send()      │   │
│  └──────────────────────┬─────────────────────────────┘   │
└─────────────────────────┼─────────────────────────────────┘
                          │  HTTPS (Firebase Admin SDK)
                          ▼
               ┌──────────────────────┐
               │  Firebase Cloud      │
               │  Messaging (FCM)     │
               └──────────┬───────────┘
                          │  Push notification
                          ▼
                    User's Phone 📱
```

---

## Data Model

### Entity Relationship

```
users
  └── medicines     (one user → many medicines)        FK: medicines.user_id
        └── schedules   (one medicine → many schedules) FK: schedules.medicine_id
              └── reminder_logs  (one schedule → many logs) FK: reminder_logs.schedule_id
```

All FK relationships use `ON DELETE CASCADE`.

### Table Definitions

#### `users`
| Column     | Type           | Notes                              |
|------------|----------------|------------------------------------|
| id         | BIGINT PK      | Auto-increment                     |
| name       | VARCHAR(100)   | Display name                       |
| email      | VARCHAR(150)   | Unique — used as login             |
| password   | VARCHAR(255)   | BCrypt-hashed                      |
| fcm_token  | VARCHAR(255)   | Firebase device token for push     |
| phone      | VARCHAR(15)    | Optional SMS fallback              |
| role       | ENUM           | USER \| ADMIN                      |
| created_at | DATETIME       | Auto-set on insert                 |

#### `medicines`
| Column     | Type           | Notes                              |
|------------|----------------|------------------------------------|
| id         | BIGINT PK      | Auto-increment                     |
| user_id    | BIGINT FK      | → users.id                         |
| name       | VARCHAR(100)   | e.g. Paracetamol                   |
| dosage     | VARCHAR(50)    | e.g. 500mg                         |
| frequency  | VARCHAR(50)    | e.g. Twice a day                   |
| start_date | DATE           | Scheduler ignores before this      |
| end_date   | DATE           | Scheduler stops after this         |
| notes      | TEXT           | Optional instructions              |

#### `schedules`
| Column        | Type        | Notes                              |
|---------------|-------------|------------------------------------|
| id            | BIGINT PK   | Auto-increment                     |
| medicine_id   | BIGINT FK   | → medicines.id                     |
| reminder_time | TIME        | Exact minute to fire (e.g. 08:00)  |
| days_of_week  | VARCHAR(50) | MON,WED,FRI — empty = every day    |
| active        | BOOLEAN     | FALSE = paused without deleting    |

#### `reminder_logs`
| Column        | Type        | Notes                              |
|---------------|-------------|------------------------------------|
| id            | BIGINT PK   | Auto-increment                     |
| schedule_id   | BIGINT FK   | → schedules.id                     |
| sent_at       | DATETIME    | Timestamp of push attempt          |
| status        | ENUM        | SENT \| FAILED                     |
| channel       | VARCHAR(20) | PUSH (or SMS if fallback)          |
| error_message | VARCHAR(255)| FCM error reason when FAILED       |

---

## REST API

| Method | Endpoint                     | Auth | Description                        |
|--------|------------------------------|------|------------------------------------|
| POST   | /api/auth/register           | No   | Register new user                  |
| POST   | /api/auth/login              | No   | Login → returns JWT                |
| POST   | /api/users/fcm-token         | JWT  | Save FCM push token for this device|
| GET    | /api/medicines               | JWT  | Get all medicines (current user)   |
| POST   | /api/medicines               | JWT  | Add a medicine                     |
| PUT    | /api/medicines/{id}          | JWT  | Update a medicine                  |
| DELETE | /api/medicines/{id}          | JWT  | Delete a medicine                  |
| GET    | /api/schedules/{medicineId}  | JWT  | Get schedules for a medicine       |
| POST   | /api/schedules               | JWT  | Create a schedule                  |
| PUT    | /api/schedules/{id}          | JWT  | Update a schedule                  |
| DELETE | /api/schedules/{id}          | JWT  | Delete a schedule                  |
| GET    | /api/logs                    | JWT  | Get reminder history               |

---

## Push Notification Flow

```
1. User opens MediMate on phone browser
2. Browser asks: "Allow notifications?" → user accepts
3. firebase.js calls getToken(messaging, { vapidKey }) → FCM token string
4. JS POSTs token to POST /api/users/fcm-token  (with JWT header)
5. Backend stores token in users.fcm_token

── Every minute (server-side cron) ──────────────────────────
6. ReminderService fires @Scheduled(cron = "0 * * * * *")
7. Queries: SELECT * FROM schedules WHERE reminder_time = NOW()
              AND active = true AND days_of_week contains today
              AND medicine.end_date >= today
8. For each match: build FCM Message with title + body
9. FirebaseMessaging.getInstance().send(message)
10. Write row to reminder_logs (status = SENT or FAILED)

── On the phone ─────────────────────────────────────────────
11. FCM delivers push to browser's service worker
12. firebase-messaging-sw.js shows notification:
      "💊 Time to take Paracetamol — 500mg"
13. Notification appears even if browser is minimised/closed
```

---

## Authentication Flow

```
Register:  POST /api/auth/register  { name, email, password }
           → BCrypt hashes password → saves User → returns 201

Login:     POST /api/auth/login     { email, password }
           → verifies BCrypt hash
           → JwtUtil.generateToken(email)
           → returns { token: "eyJ..." }

Protected: Any /api/** request (except /api/auth/**)
           → JwtAuthFilter extracts token from Authorization header
           → JwtUtil.validateToken()
           → sets SecurityContext with user's email
           → controller fetches User by email from DB
```

---

## Frontend Pages

| Page            | File                 | What it does                                      |
|-----------------|----------------------|---------------------------------------------------|
| Login/Register  | index.html           | Auth forms, stores JWT in localStorage            |
| Dashboard       | dashboard.html       | Today's medicines + delivery status               |
| Add Medicine    | add-medicine.html    | Form: name, dosage, frequency, dates, schedules   |
| My Medicines    | medicines.html       | Table: list, edit, delete                         |
| Reminder History| history.html         | Log table: time, medicine, status                 |
| Profile         | profile.html         | Update name/phone, change password                |

All pages use `fetch()` with `Authorization: Bearer <token>` header.
JWT stored in `localStorage` under key `medimate_token`.

---

## Build & Deployment

### Local
```bash
mvn spring-boot:run
# → http://localhost:8080
```

### Production JAR
```bash
mvn clean package
java -jar target/medimate-0.0.1-SNAPSHOT.jar
```

### Deploy to Railway.app
1. Push repo to GitHub
2. Create new Railway project → Deploy from GitHub repo
3. Set environment variables (DB URL, JWT secret, Firebase path)
4. Railway auto-detects Maven and runs `mvn package`

### Key Maven Dependencies
```xml
spring-boot-starter-web
spring-boot-starter-data-jpa
spring-boot-starter-security
spring-boot-starter-validation
spring-boot-devtools
mysql-connector-j
jjwt-api / jjwt-impl / jjwt-jackson  (version 0.11.5)
firebase-admin  (version 9.2.0)
lombok
spring-boot-starter-test
```

---

## Security Notes
- Passwords hashed with BCrypt (strength 12)
- JWT secret must be ≥ 32 characters in production
- `firebase-service-account.json` must be **gitignored** — contains private key
- FCM tokens are per-device; if a user logs in from a new device, the old token is replaced
- CORS should be configured in `SecurityConfig` to only allow the app's own domain in production
