# Validation and manual checklist

## Checks during assembly

- Java source syntax parsing, JavaScript syntax, Python importer syntax, HTML ID checks, synthetic OSM importer test and synthetic heart-rate parser tests.
- Full Maven build/test unavailable in the packaging environment (Maven dependency download failed).
- Playwright smoke execution unavailable (installed Chromium launcher could not locate its executable).
- No physical Bluetooth sensor, real Ollama inference, live provider or emergency delivery was tested in this environment.
- Run the included tests on your own machine; do not interpret this file as a runtime certification.

## Test locally with synthetic data only

1. Start backend; GET /api/status returns UP; open localhost:8080. Register/login; edit profile and refresh. Sign out, verify protected API 401.
2. Add a small synthetic PDF, list/download it, test second account cannot access it, remove it.
3. Create daily reminder and mark taken. Test today after scheduled time or a past date within schedule for explicit missed. Check history and notification read status. Let the backend run until a due time; verify at most one notification per dose day.
4. Test local Ollama with mild synthetic symptoms + consent. Repeat with consent off and severe selection, both should show GENERAL_GUIDANCE rather than call inference. Stop Ollama and verify PROVIDER_UNAVAILABLE for consented mild request.
5. Import a real local OSM snapshot and search within its coverage. Check attribution and map links. Try missing snapshot: app should report unavailable rather than display invented locations.
6. Create the labelled test-provider account and a separate patient. Request appointment, verify pending, confirm via provider portal, verify patient notification; test cancellation and rescheduling.
7. SOS: practice mode draft and private record, then delete. Do not call emergency numbers or send test distress messages. Verify an alternate account cannot see drill records.
8. With a compatible physical BLE heart-rate device, connect in supported browser, observe a real packet and explicitly record it. Disconnect. Try without device; use manual entry. No fabricated readings expected.
9. Save two synthetic manual readings, switch date range/metric, check displayed values and counts. Delete one. Check separate account sees no records.
10. Enable desktop reminders only if desired, grant browser permission, keep page open and backend running, and verify a generic alert for a new due reminder. Test blocking permission and in-app fallback.
11. Run Maven tests; test both normal and narrow viewport. Ensure no credentials/health data are committed. Package the jar and validate localhost launch.

## Production gaps

Actual hardware and device/browser behavior, clinical AI safety and real-world accuracy, production key handling, HTTPS, privacy and retention controls, authorization review, rate limits, file malware scanning, backups, monitoring, accessibility, real provider onboarding, reliable notification delivery, and regulatory review remain required before real-world healthcare use.
