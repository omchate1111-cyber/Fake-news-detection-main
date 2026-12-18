# HealthAI backend

Read [the complete Windows setup guide](../README.md) first. Keep this folder next to healthai-frontend. Spring Boot packages the existing frontend with the API.

Start from the project root with start-healthai.ps1, or from this folder with start-backend.ps1. Maven wrapper builds Java 21+; MySQL is needed for local runtime, H2 for isolated tests. Environment variables are listed in .env.example (not auto-loaded). No passwords or API keys are included.
