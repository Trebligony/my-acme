# support-desk

Backend API for the Acme customer support desk (tickets, agents, SLA tracking).

## Run

    ./mvnw spring-boot:run        # Windows: .\mvnw.cmd spring-boot:run

Serves on http://localhost:8080 (e.g. `/api/tickets`, `/api/agents`).
Uses an in-memory DB that is re-seeded with demo data on each start.

## Test

    ./mvnw test                   # Windows: .\mvnw.cmd test

Requires JDK 21. Maven is downloaded by the wrapper on first run.

Owner: platform-team@acme.example
