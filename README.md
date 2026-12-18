<<<<<<< HEAD
# HealthAI — complete student portfolio project

A consolidated version of the existing HealthAI application (Phases 1–12).
Spring Boot 3.5.4, Java 21+, MySQL 8, JWT/BCrypt, HTML/CSS/JavaScript.
Runs locally on Windows without a paid AI, maps, SMS, or hosting subscription.
No API keys, personal records, compiled binaries or large model/map downloads are included.

## 1. Extract safely

1. Close the old backend (Ctrl+C, then Y if Windows asks).
2. Extract this archive into a new folder, e.g. `D:\HealthAI-Final`.
3. Open the extracted **HealthAI** folder in VS Code. Keep both `health-backend` and `healthai-frontend` in the same parent folder.
4. Keep your existing `D:\Healthcare` as a backup. Back up the existing MySQL database with MySQL Workbench > Server > Data Export before starting the upgraded app. The default database is `healthai`; Hibernate uses additive schema updates, not a destructive reset. Review migration results before using any existing records. For a clean portfolio demo, use a separate empty database.

## 2. First-time prerequisites

- JDK 21 or newer (your previously used Java 23 is suitable); `java -version`.
- MySQL 8 running with a database named `healthai` (or your chosen DB).
- Internet for the first Maven dependency download, if not cached.
- Optional: Ollama for local AI; Python 3 for importing maps; a compatible Bluetooth heart-rate sensor and a browser that supports Web Bluetooth.
- Node.js only for the optional frontend tests, not normal application use.

In MySQL Workbench, if the database does not exist:

```sql
CREATE DATABASE IF NOT EXISTS healthai CHARACTER SET utf8mb4;
```

Hibernate creates missing tables on startup. `health-backend/database/healthai.sql` is the reference fresh-database schema. Do not drop or replace your existing tables.

For an isolated synthetic-data demo, create a second database and set the URL before launching:

```sql
CREATE DATABASE IF NOT EXISTS healthai_portfolio CHARACTER SET utf8mb4;
```

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/healthai_portfolio"
```

## 3. Start the application (one command)

From the extracted HealthAI folder in a PowerShell terminal:

```powershell
powershell -ExecutionPolicy Bypass -File .\start-healthai.ps1
```

Enter your existing MySQL username and password. Wait until Spring Boot reports it started, then open **http://localhost:8080**. There is no second frontend server to start and no npm install required for the app. If you already have the old app running, stop it first. If you use a different PORT, open that port.

Register a synthetic test account or sign in with your existing account if you are using the same database. A temporary JWT signing secret is generated if one is not configured. Log in again after restarting. Keep all credentials private. Never send them in screenshots.

Optional health endpoint: http://localhost:8080/api/status should return UP.

## 4. Free local AI (Phase 4)

Install Ollama from https://ollama.com/ if not already installed. It runs on your own computer. For this project use only a local model:

```powershell
ollama pull llama3.2:3b
ollama list
Invoke-RestMethod http://127.0.0.1:11434/api/tags
```

Keep Ollama running. In a new PowerShell terminal at the project root (stop the old app first):

```powershell
$env:AI_MODEL = "llama3.2:3b"
powershell -ExecutionPolicy Bypass -File .\start-healthai.ps1
```

For a lower-memory machine use llama3.2:1b (pull it first). If model download/inference is slow, wait; the backend has a 120-second read timeout. The app calls only the loopback Ollama API. You may disable Ollama cloud features via its local-only settings; no cloud API key is used.

In Symptom Checker, use synthetic symptom text, choose mild severity, and opt in to local AI analysis. The result may be AI_ASSISTED; GENERAL_GUIDANCE is intentional if you decline or choose severe. PROVIDER_UNAVAILABLE means the model/backend connection failed. The system does not diagnose, calculate clinical risk or prescribe treatment. Model output is unvalidated and not clinical advice.

## 5. Hospital search without live Overpass (Phase 5)

If you already imported your real OpenStreetMap snapshot with the earlier Phase 5 offline fix, copy your old `health-backend/data/hospitals.json` into the new matching directory.

Otherwise obtain an OSM extract covering your search area. Example for the Bombay/Mumbai region: https://download.bbbike.org/osm/bbbike/Bombay/ . In the backend folder:

```powershell
cd .\health-backend
curl.exe -L --fail "https://download.bbbike.org/osm/bbbike/Bombay/Bombay.osm.gz" -o Bombay.osm.gz
py .\import_hospitals.py .\Bombay.osm.gz --output .\data\hospitals.json
```

If the provider changes its filenames, choose the .osm.gz file from its download page manually. Restart the backend after importing. No live Overpass service is needed for search. Search around your approximate coordinates, with an optional name/type filter.

The extract is real map data, not a live directory; it may be incomplete/outdated. The result distances are straight-line estimates, not trip times. Confirm addresses, opening hours and service availability directly. Map/directions links open external sites only when clicked. Keep OpenStreetMap attribution and comply with the ODbL when redistributing data. The snapshot is intentionally not included in this ZIP.

## 6. Doctor appointment workflow (Phase 6)

Local provider-managed appointments persist in MySQL. No hospital booking API is assumed. A pending request is not a confirmed booking.

- Register a **test** account with email `provider@example.test`.
- In MySQL Workbench, run `health-backend/database/create-test-provider.sql` (change its USE statement if you chose a different database).
- Sign in as a separate synthetic patient, request an appointment with Test Provider.
- Sign in as the test provider, open the provider portal, confirm or decline the request.
- Sign back into the patient account to view status and notifications. Rescheduling requires new provider confirmation.

Provider access is assigned in the local database, not self-granted by patients. This does not verify clinician licensure or connect to a real clinic; sample/test providers are clearly labelled.

## 7. SOS safety workflow (Phase 7)

Save an emergency contact in Profile. Open SOS from the dashboard. Practice mode builds a TEST ONLY draft with no coordinates, and can save a private history record. Never send a practice message or place a test emergency call. In actual-use mode the user can optionally prepare a location link, review a draft, and use the device's supported dial/share apps. Browser permission is needed to obtain location. The application does not send SOS SMS, dispatch responders, or verify delivery; history records are RECORDED_NOT_SENT. Do not depend on this prototype for emergency response.

## 8. Wearable readings (Phase 8)

On Dashboard choose Manage measurements. On a browser supporting Web Bluetooth, connect a compatible BLE Heart Rate Service (standard 0x180D) device. Turn Bluetooth on, put the sensor in its discoverable state, choose the device, and wait for an actual heart-rate notification. Save the reading explicitly while it is fresh. Disconnect when finished. A compatible external heart-rate strap/sensor is required; many watches use proprietary integrations and will not work. No hardware was available for validation here.

Manual entries are supported for heart rate, steps, sleep minutes, activity minutes and blood oxygen. Manual values are labelled MANUAL. Bluetooth entries are labelled BROWSER_BLE_REPORTED, because the backend cannot independently attest physical hardware. Registering a device name alone does not connect hardware. No simulated measurements are inserted.

## 9. Analytics (Phase 9)

Use Dashboard > Manage measurements to view saved-data analytics. Select 7, 30 or 90 days and a metric. Charts use the authenticated user's real saved values, with count/min/max/mean and no fabricated clinical thresholds. Appointment counts reflect stored statuses. The taken percentage is based only on resolved medication records, not unreported doses. Prior versions may have recorded inferred MISSED statuses; those are not silently rewritten.

## 10. Reminders and notifications (Phase 10)

Create a daily reminder with dates and scheduled time. The backend checks due reminders every minute while running, using Asia/Kolkata by default (keep the default for this frontend, which uses India time). A due reminder creates a persistent in-app notification. Record taken/missed explicitly; unconfirmed past due dates become UNREPORTED, not inferred missed. Data for offline days is not fabricated.

Opt in to desktop reminders from the notification panel and grant browser permission if supported. The signed-in open page polls once per minute; desktop messages are generic and are not a delivery guarantee. The backend and page must be running for these alerts. There is no SMS, push service, closed-browser guarantee or production medication alert system.

## 11. Validation (Phase 11)

The project includes H2-based Spring integration tests for authentication, private records, provider bookings, SOS history, wearable metrics, analytics and reminder ownership. From the backend folder:

```powershell
.\mvnw.cmd clean test
```

These tests create isolated in-memory test databases, not your MySQL database. Then start the app and run the manual checklist in docs/VALIDATION.md. Import the Postman collection from health-backend/docs to test APIs with a synthetic account.

Optional pure JavaScript test, from the root (Node.js installed):

```powershell
node .\tests\ble-packets.test.cjs
```

Optional fixture-based browser smoke test (requires an installed Playwright and browser; uses no real health service):

```powershell
cd .\tests
npm install --no-save playwright
npx playwright install chromium
node browser-smoke.cjs
```

The pure packet test and source syntax checks passed when assembling the ZIP. Maven dependency downloads and the installed browser binary were unavailable in the packaging environment, so the full backend build and browser smoke test could not be completed there. Run these checks locally before treating the app as working.

## 12. Package and portfolio deployment (Phase 12)

This is a local development deployment, not an internet-hosted medical service. To generate a runnable jar:

```powershell
cd .\health-backend
.\mvnw.cmd clean package
```

The frontend assets are packaged into the jar automatically. The launcher uses Maven from source; to run the jar directly, set DB_URL (if non-default), DB_USER, DB_PASSWORD and a securely generated JWT_SECRET in your environment, then run `java -jar target\health-0.0.1-SNAPSHOT.jar` from the backend folder.

For GitHub, use synthetic data only, review `.gitignore`, and ensure no database backups, JPA dumps, model prompts, user records, secrets or private map files are staged. From the root:

```powershell
git init
git add .
git status
git commit -m "Complete HealthAI student portfolio"
```

Create an empty repository manually on GitHub, add its remote URL with `git remote add origin YOUR_REPOSITORY_URL`, set branch `git branch -M main`, and run `git push -u origin main`. No repository or hosting service has been created on your behalf.

Resume example after your local tests pass: "Built a Spring Boot/MySQL healthcare management portfolio app with JWT authentication, local LLM-assisted symptom guidance, offline OpenStreetMap facility search, provider-managed appointments, standard BLE heart-rate capture, and saved-data analytics."

## Project layout

- healthai-frontend/: existing HealthAI screen design + integrations
- health-backend/: Maven project, REST APIs, services, database, Spring integration tests
- health-backend/database/: reference schema, synthetic provider setup
- health-backend/docs/: API guide, Postman collection, architecture and validation checklist
- tests/: synthetic packet and browser tests
- start-healthai.ps1: Windows launcher

**Scope:** educational software, not a clinically validated device or production healthcare system. Requires independent security, clinical, privacy, regulatory, accessibility and operational review before any real patient use. No external booking, emergency delivery, commercial wearable account synchronization or public cloud hosting has been configured.
=======

	AI-Powered Healthcare Management System using Spring Boot, Java and MySQL
>>>>>>> 45298586050b80b5561aa189bcfb587ec3c92b2e
