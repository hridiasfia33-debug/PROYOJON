# PROYOJON — Community Support Web Application

A responsive browser-based prototype built with Java 17, Spring Boot, JDBC and SQLite.

## Run on Windows
1. Install **JDK 17 or newer** and **Apache Maven 3.8+**.
2. Extract this ZIP.
3. Double-click `run.bat` (or run `mvn spring-boot:run` in this folder).
4. Open Chrome at http://localhost:8080

The first run needs an internet connection so Maven can download project dependencies. After dependencies are downloaded, the application can run locally without internet.

## Database
SQLite file: `data/proyojon.db` (created automatically on first run).

Tables:
- `users`: id, name, email, password, role, created_at
- `requests`: id, module, title, details, contact, status, created_at

## Features in this starter project
- Responsive dashboard for desktop and mobile browsers
- Four community modules: KrishiBondhu, BloodConnect, ResourceShare, SkillShare
- Create, view, close and delete module requests
- Basic registration and login REST endpoints (`/api/register`, `/api/login`)
- SQLite database initialization and JDBC connection

## Important
This is a working starter/MVP, not a finished production service. The current UI does not yet include a visible sign-in screen, secure password hashing, role-based admin controls, file uploads, donor verification, or real-time notifications. Do not use real sensitive personal or medical information in this demo. Add authentication security and teacher-approved requirements before public deployment.

## API examples
- `GET /api/requests`
- `GET /api/requests?module=BloodConnect`
- `POST /api/requests` JSON: `{"module":"BloodConnect","title":"Need O+ blood","details":"Please contact urgently","contact":"01XXXXXXXXX"}`
- `PUT /api/requests/1/status` JSON: `{"status":"Closed"}`
- `DELETE /api/requests/1`
