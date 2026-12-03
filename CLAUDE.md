# MediMate — CLAUDE.md

## Project Overview
MediMate is a Java Spring Boot web application for medicine reminders.
Users register medicines with dosages and schedules, and receive push
notifications on their phone via Firebase Cloud Messaging (FCM) when
it is time to take them.

## Tech Stack
- **Backend:** Java 17, Spring Boot 3.x, Maven
- **Database:** Supabase Postgres (Spring Data JPA / Hibernate, PostgreSQL driver)
- **Auth:** Spring Security + JWT (jjwt 0.11.5)
- **Push Notifications:** Firebase Admin SDK 9.2.0 (FCM)
- **Frontend:** HTML5 + CSS3 + Vanilla JS + Bootstrap 5
- **Build:** Maven (`mvn clean package` → runnable JAR)

## Project Structure
```
MediMate/
├── CLAUDE.md
├── ARCHITECTURE.md
├── pom.xml
└── src/
    ├── main/
    │   ├── java/com/medimate/
    │   │   ├── MediMateApplication.java      ← @SpringBootApplication + @EnableScheduling
    │   │   ├── config/
    │   │   │   ├── SecurityConfig.java       ← JWT filter, BCrypt bean, route rules
    │   │   │   └── FcmConfig.java            ← FirebaseApp initialisation from service account JSON
    │   │   ├── controller/
    │   │   │   ├── AuthController.java       ← POST /api/auth/register, /api/auth/login
    │   │   │   ├── MedicineController.java   ← CRUD /api/medicines/**
    │   │   │   ├── ScheduleController.java   ← CRUD /api/schedules/**
    │   │   │   ├── UserController.java       ← POST /api/users/fcm-token
    │   │   │   └── ReminderLogController.java← GET  /api/logs
    │   │   ├── model/
    │   │   │   ├── User.java                 ← id, name, email, password, fcm_token, phone, role
    │   │   │   ├── Medicine.java             ← id, user_id, name, dosage, frequency, start/end_date, notes
    │   │   │   ├── Schedule.java             ← id, medicine_id, reminder_time, days_of_week, active
    │   │   │   └── ReminderLog.java          ← id, schedule_id, sent_at, status, channel, error_message
    │   │   ├── repository/
    │   │   │   ├── UserRepository.java
    │   │   │   ├── MedicineRepository.java
    │   │   │   ├── ScheduleRepository.java   ← findByReminderTime(LocalTime) used by scheduler
    │   │   │   └── ReminderLogRepository.java
    │   │   ├── service/
    │   │   │   ├── AuthService.java          ← register, login, JWT issue
    │   │   │   ├── MedicineService.java      ← CRUD, ownership check
    │   │   │   ├── ScheduleService.java      ← CRUD
    │   │   │   ├── ReminderService.java      ← @Scheduled cron, FCM dispatch, log write
    │   │   │   └── ReminderLogService.java   ← save log entries
    │   │   ├── dto/
    │   │   │   ├── LoginRequest.java
    │   │   │   ├── RegisterRequest.java
    │   │   │   ├── MedicineDTO.java
    │   │   │   └── FcmTokenRequest.java
    │   │   └── util/
    │   │       ├── JwtUtil.java              ← generate + validate JWT
    │   │       └── PushNotificationService.java ← wraps FirebaseMessaging.send()
    │   └── resources/
    │       ├── application.properties        ← DB, JWT, Firebase config
    │       ├── firebase-service-account.json ← download from Firebase Console (gitignored)
    │       └── static/                       ← frontend served by Spring Boot
    │           ├── index.html                ← Login / Register
    │           ├── dashboard.html            ← Today's medicines
    │           ├── add-medicine.html
    │           ├── medicines.html
    │           ├── history.html
    │           ├── profile.html
    │           ├── firebase-messaging-sw.js  ← MUST be at root path for background push
    │           ├── css/style.css
    │           └── js/
    │               ├── auth.js
    │               ├── medicines.js
    │               ├── reminders.js
    │               └── firebase.js           ← FCM token fetch + POST to /api/users/fcm-token
    └── test/
        └── java/com/medimate/
            └── MediMateApplicationTests.java
```

## Key Conventions
- All REST endpoints are prefixed `/api/`
- Every endpoint except `/api/auth/**` requires a valid JWT in the `Authorization: Bearer <token>` header
- Users can only read/write their own medicines and schedules — enforced in the service layer
- The `@Scheduled(cron = "0 * * * * *")` in `ReminderService` fires every minute; it queries `schedules` by `reminder_time` and checks `days_of_week` before sending
- FCM token is saved per-session; the frontend POSTs it after login (or on page load if already logged in)
- `firebase-messaging-sw.js` must be served from `/firebase-messaging-sw.js` (root) — Spring Boot's `static/` folder handles this automatically

## Database
- Supabase Postgres (`postgres` database), connected via the Session pooler JDBC URL
- Schema: `supabase/schema.sql` (run once in the Supabase SQL Editor; enables RLS so the public REST API can't read tables). Hibernate `ddl-auto=update` adds missing columns.
- All FK relationships cascade on delete
- Credentials live in `.env` (project root, gitignored), loaded via `spring.config.import`; see `.env.example`

## Running Locally
```bash
# 1. Copy .env.example to .env and fill in Supabase DB credentials + JWT_SECRET
# 2. Run supabase/schema.sql in the Supabase SQL Editor
# 3. Place firebase-service-account.json in src/main/resources/ (optional, for push)
# 4. Run from the project root (so .env is found)
mvn spring-boot:run

# App available at http://localhost:8080 — always open pages via this URL, not by double-clicking files
```

## Building for Deployment
```bash
mvn clean package
java -jar target/medimate-0.0.1-SNAPSHOT.jar
```
Deploy the JAR to Railway.app or Render.com (both support Java/Maven free tier).

## Environment Variables (production)
Override `application.properties` values with env vars:
- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `JWT_SECRET`
- (same names as in `.env`)
- `FIREBASE_CONFIG_PATH`

## Files to Gitignore
```
firebase-service-account.json
application-local.properties
target/
*.class
```
