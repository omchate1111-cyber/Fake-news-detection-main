# Architecture

Browser (HTML/CSS/JS) → same-origin REST API → Spring Security JWT filter → controllers + validated DTOs → services → Spring Data repositories → MySQL 8.

- Authentication: BCrypt hashes, per-user bearer JWT, one-hour expiration, local token removed at logout; database ownership checks.
- Medical records: validated size/type, metadata and bytes stored in database; download requires authenticated owner.
- AI: optional consent, loopback Ollama requests, severe reports bypass inference, informational clinician-question output only.
- Hospitals: Python import of regional OSM XML extract → local JSON → nearby search and external map/directions links. No runtime Overpass requirement.
- Appointments: local doctor profiles, provider authorization, pending/confirmed/declined/cancelled states and conflict checks.
- SOS: user-reviewed draft, optional browser coordinates, device call/share handoff, private history; never claims delivery.
- Wearables: standard heart-rate GATT notifications → explicit save → validated metrics. Other metric types are manual. Server cannot attest hardware.
- Analytics: owner-only readings and date range, reported dose statuses and actual appointment statuses.
- Reminders: scheduled database records and in-app notifications. Optional open-page desktop notifications.
- Deployment: local loopback default, same-origin static resources embedded by Maven; no public host configured. No production clinical or security assurance.
