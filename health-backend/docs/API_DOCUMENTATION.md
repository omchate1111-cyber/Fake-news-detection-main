# HealthAI API guide

All sample data is synthetic. Base URL: http://localhost:8080. All endpoints except status, registration and login require Authorization: Bearer TOKEN. JSON requests use Content-Type: application/json. Dates: YYYY-MM-DD; local times: HH:mm:ss; timestamps: UTC ISO-8601. IDs are numeric and returned by create endpoints.

## Responses

Registration/logout: `{"success":true,"message":"..."}`. Login: `{"success":true,"message":"Login Successful","token":"JWT"}`. Profile: `{"name":"Demo User","email":"demo@example.test","phone":"9876543210","age":30,"bloodGroup":"O+","allergies":null,"conditions":null,"dateOfBirth":null,"emergencyContactName":null,"emergencyContactPhone":null}`. Lists return JSON arrays, create/update/get endpoints return the stored object (no owner or file content). Errors normally return `{"success":false,"message":"..."}` with 400 validation, 401 authentication, 404 missing/not owned, 409 conflict, 413 oversized file, 503 provider not configured, 502 provider unavailable. Delete returns 204. Auth register, medical record upload, medicine creation and appointment booking return 201; other successful requests return 200.

## Endpoint reference

### GET /api/status

Check backend status. Public.

### POST /api/auth/register

Create account. Public.

```json

{
  "name": "Demo User",
  "email": "demo@example.test",
  "phone": "9876543210",
  "password": "ExamplePass123!"
}

```

### POST /api/auth/login

Get token. Public.

```json

{
  "email": "demo@example.test",
  "password": "ExamplePass123!"
}

```

### POST /api/auth/logout

Client removes token. JWT required.

### GET /api/profile

Get current profile. JWT required.

### PUT /api/profile

Update supplied values. JWT required.

```json

{
  "age": 30,
  "bloodGroup": "O+",
  "allergies": "None",
  "conditions": "None",
  "emergencyContactName": "Test Contact",
  "emergencyContactPhone": "0000000000"
}

```

### GET /api/dashboard

Counts, recent records, appointments, profile, notifications. JWT required.

### GET /api/medical-records?q=&category=LAB

List/search/filter records (all records without filters). JWT required.

### POST /api/medical-records

Upload PDF, PNG or JPEG (choose a test file). JWT required.

Multipart form-data: title (text), category (text), file (file).

### GET /api/medical-records/{{recordId}}

Get metadata. JWT required.

### PUT /api/medical-records/{{recordId}}

Update metadata. JWT required.

```json

{
  "title": "Updated report",
  "category": "LAB"
}

```

### GET /api/medical-records/{{recordId}}/download

Download private file. JWT required.

### DELETE /api/medical-records/{{recordId}}

Delete record. JWT required.

### GET /api/medicine-reminders

List reminders. JWT required.

### POST /api/medicine-reminders

Create daily reminder (example values, not medical advice). JWT required.

```json

{
  "name": "Example medicine",
  "dosage": "As prescribed",
  "instructions": "Follow clinician instructions",
  "startDate": "{{today}}",
  "endDate": "{{endDate}}",
  "scheduledTime": "09:00:00",
  "active": true
}

```

### PUT /api/medicine-reminders/{{reminderId}}

Update reminder. JWT required.

```json

{
  "name": "Example medicine",
  "dosage": "As prescribed",
  "startDate": "{{today}}",
  "endDate": "{{endDate}}",
  "scheduledTime": "10:00:00",
  "active": true
}

```

### POST /api/medicine-reminders/{{reminderId}}/taken?date={{today}}

Record taken dose. JWT required.

### POST /api/medicine-reminders/{{reminderId}}/missed?date={{today}}

Explicitly report a missed dose on a valid schedule date (not before the scheduled time today). JWT required.

### GET /api/medicine-reminders/history

Dose status history. JWT required.

### DELETE /api/medicine-reminders/{{reminderId}}

Delete schedule; retains historical dose log. JWT required.

### GET /api/doctors?q=general

Search active database-provisioned provider profiles; test providers are labelled. JWT required.

### POST /api/appointments

Create appointment request (PENDING until a provider confirms). JWT required.

```json

{
  "doctorId": {{doctorId}},
  "scheduledAt": "{{appointmentDate}}T10:00:00",
  "reason": "Demo"
}

```

### GET /api/appointments

List appointments. JWT required.

### PUT /api/appointments/{{appointmentId}}

Reschedule an active provider appointment; returns PENDING. JWT required.

```json

{
  "doctorId": {{doctorId}},
  "scheduledAt": "{{appointmentDate}}T11:00:00",
  "reason": "Demo"
}

```

### PATCH /api/appointments/{{appointmentId}}/cancel

Cancel and free slot. JWT required.

### GET /api/provider/me

Provider role status; returns {"enabled":false} or enabled plus doctor. JWT required.

### GET /api/provider/appointments

List bookings for current provider only. JWT plus active provider role required.

### PATCH /api/provider/appointments/{{appointmentId}}/confirm

Confirm a pending slot. JWT plus owning provider role required.

### PATCH /api/provider/appointments/{{appointmentId}}/decline

Decline a pending slot and release it. JWT plus owning provider role required.

### POST /api/symptoms/check

Get informational guidance. JWT required. The historical property consentToExternalProcessing now represents consent to local Ollama model processing; true allows inference for mild/moderate, severe always bypasses it.

```json

{
  "symptoms": "Example symptom",
  "duration": "1 day",
  "severity": "MILD",
  "consentToExternalProcessing": false
}

```

### GET /api/symptoms/history

Get symptom check history. JWT required.

### GET /api/hospitals/search?q=&lat=19.08&lng=72.88

Real local OpenStreetMap snapshot search; install imported dataset first. Rounded coordinates, max 5 km radius, up to 50 results. JWT required.

### GET /api/emergency/contact

Get saved emergency contact. JWT required.

### POST /api/emergency/sos

Record event only; no message sent. Use purpose DRILL for practice, PERSONAL_LOG for actual-use log; do not submit location. JWT required.

```json

{"purpose":"DRILL"}

```

### GET /api/emergency/history

Private recorded event history. JWT required.

### DELETE /api/emergency/history/{{sosId}}

Delete own private history record; 204. JWT required.

### GET /api/wearables

List registered device metadata. JWT required.

### POST /api/wearables

Register metadata, not connect hardware. JWT required.

```json

{
  "name": "Example device",
  "provider": "Manual"
}

```

### POST /api/wearables/metrics

Add manual measurement. JWT required.

```json

{
  "metricType": "STEPS",
  "metricValue": 1024,
  "measuredAt": "{{now}}",
  "source": "MANUAL"
}

```

For real supported browser BLE heart-rate packets use metricType HEART_RATE, numeric metricValue, measuredAt, source BROWSER_BLE, and optional deviceName. Other metrics are manual.

### DELETE /api/wearables/metrics/{{metricId}}

Delete own measurement; 204. JWT required.

### GET /api/wearables/metrics?from={{from}}&to={{to}}

Measurement history. JWT required.

### DELETE /api/wearables/{{deviceId}}

Remove registered metadata. JWT required.

### GET /api/analytics?from={{from}}&to={{to}}

Actual measurements, adherence and appointments. JWT required.

### GET /api/notifications

List notifications. JWT required.

### PATCH /api/notifications/{{notificationId}}/read

Mark one notification as read. JWT required.

### PATCH /api/notifications/read-all

Mark all as read. JWT required.

## Example results

Dashboard: `{"name":"Demo User","email":"demo@example.test","initials":"DU","appointments":0,"medicalRecords":0,"medicineReminders":0,"upcomingAppointments":[],"recentMedicalRecords":[],"notifications":[],"profile":{...}}` (counts from DB).

Medical record: `{"id":1,"title":"Example lab report","category":"LAB","fileName":"record-...pdf","contentType":"application/pdf","size":100,"createdAt":"2026-12-06T00:00:00Z"}`.

Medicine: `{"id":1,"name":"Example medicine","dosage":"As prescribed","startDate":"2026-12-06","endDate":"2026-12-13","scheduledTime":"09:00:00","active":true}`.

Appointment: `{"id":1,"doctorId":1,"doctorName":"Test Provider","status":"PENDING","providerBooking":true,"testProvider":true,"scheduledAt":"2026-12-20T10:00:00"}`.

Symptom response mode: GENERAL_GUIDANCE, AI_ASSISTED or PROVIDER_UNAVAILABLE. Includes recorded symptoms, duration and severity and non-diagnostic guidance.

SOS result status: RECORDED_NOT_SENT. Device result status: REGISTERED_NOT_CONNECTED. Metric source: MANUAL or BROWSER_BLE_REPORTED. Client-origin claims are not hardware attestation.

Analytics returns measurements array, taken, missed, unreported, adherencePercent (null if no resolved doses), appointmentCount, appointmentStatusCounts and appointments.

## Testing sequence

Import the collection. Run status, register (change email if account exists), login, profile, dashboard, then each module folder in order. Choose a small test PDF in the upload request. IDs are automatically captured for later requests. DELETE endpoints permanently remove their target, so use dummy records only. Provider calls require an explicitly provisioned local provider account. 403 means not authorized as provider; hospital search can return 503 if dataset is not installed. To verify isolation, create two accounts and try downloading or changing a record with the other account token; expected 404.

Hospital response (empty result example, not a dataset): `{"places":[],"source":"OpenStreetMap","dataMode":"OFFLINE_SNAPSHOT","radiusKm":5.0,"limited":false,"sourceFile":"extract.osm.gz","importedAtUtc":"2026-12-18T00:00:00Z"}`.
