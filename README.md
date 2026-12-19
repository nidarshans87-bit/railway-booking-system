# Automated Railway Ticket Booking & Passenger Management System (Demo)

[![CI](https://github.com/nidarshans87-bit/railway-booking-system/actions/workflows/ci.yml/badge.svg)](https://github.com/nidarshans87-bit/railway-booking-system/actions/workflows/ci.yml)
[![CD](https://github.com/nidarshans87-bit/railway-booking-system/actions/workflows/cd.yml/badge.svg)](https://github.com/nidarshans87-bit/railway-booking-system/actions/workflows/cd.yml)
[![CodeQL](https://github.com/nidarshans87-bit/railway-booking-system/actions/workflows/codeql.yml/badge.svg)](https://github.com/nidarshans87-bit/railway-booking-system/actions/workflows/codeql.yml)

> **IMPORTANT:** This is a **DEMO reservation system** built for academic and DevOps demonstration. It does **not** connect to IRCTC, bypass CAPTCHAs, or process real payments. All generated PDF tickets clearly state: `DEMO TICKET - NOT VALID FOR RAILWAY TRAVEL.`

## Tech Stack
- **Backend:** Java 21, Spring Boot 3.4.5, Spring Data MongoDB, OpenPDF, Spring Mail, Actuator
- **Database:** MongoDB (`railway_db`, Docker Compose uses `mongo:7.0`)
- **Frontend:** HTML5, CSS3, Vanilla JavaScript (IRCTC-inspired Navy/Royal Blue/Orange UI)
- **DevOps & CI/CD:** Maven Wrapper (`mvnw` / `mvnw.cmd`), JaCoCo, Docker, Docker Compose, GitHub Actions (`ci.yml`, `cd.yml`, `codeql.yml`), Dependabot, Jenkins (`Jenkinsfile`), Trivy
- **Testing:** JUnit 5 (`BookingEngineIntegrationTest`, `PassengerServiceTest`)

---

## Quick Start

### Windows

#### Option 1: Docker Compose (Recommended)
1. Ensure **Docker Desktop** is running.
2. Run:
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\run-demo.ps1
   ```
   This builds and starts MongoDB (host port `27018`) + the Spring Boot app (host port `8081`), waits for `/actuator/health` = `UP`, and opens `http://localhost:8081`.
3. To stop safely:
   ```powershell
   powershell -ExecutionPolicy Bypass -File .\stop-demo.ps1
   ```

#### Option 2: Local Development (with MongoDB on `localhost:27017`)
```powershell
docker run -d --name railway-mongo -p 27017:27017 mongo:7.0
.\mvnw.cmd -B clean verify
.\mvnw.cmd spring-boot:run
```
Then open `http://localhost:8082` (default `SERVER_PORT` in `application.yml`).
Note: When running locally via `.\mvnw.cmd spring-boot:run`, terminal-based passenger entry is active in the console!

### Linux / macOS

#### Option 1: Docker Compose (Recommended)
1. Ensure **Docker Engine** / **Docker Desktop** is running.
2. Start the stack and run the smoke test:
   ```bash
   docker compose up -d --build
   chmod +x scripts/smoke-test.sh
   ./scripts/smoke-test.sh http://localhost:8081/actuator/health
   ```
3. Open `http://localhost:8081`.
4. To stop safely:
   ```bash
   docker compose down
   ```
   *(Add `-v` to also remove the MongoDB data volume.)*

#### Option 2: Local Development (with MongoDB on `localhost:27017`)
```bash
docker run -d --name railway-mongo -p 27017:27017 mongo:7.0
chmod +x mvnw
./mvnw -B clean verify
./mvnw spring-boot:run
```
Then open `http://localhost:8082` (or set `SERVER_PORT=8080` as needed).

---

## Optional Notifications & Environment Variables
Copy `.env.example` to `.env` and set `SLACK_WEBHOOK_URL` and/or SMTP `MAIL_*` variables. Notification failures never mark a successful booking as failed.

> **Security rule:** Never commit `.env` to Git (it is listed in `.gitignore`). Only `.env.example` belongs in version control.

---

## CI/CD

### Pipeline Overview

```mermaid
flowchart LR
    A["Push / PR to main"] --> B["Build & Test\n(JDK 21 + mongo:7.0\n./mvnw -B clean verify)"]
    B --> C["Publish Artifacts\nSurefire XML, JaCoCo, JAR"]
    B --> D["Docker Build & Smoke Test\ndocker compose up + smoke-test.sh"]
    B --> E["Security Scan\nTrivy FS & Image\n+ CodeQL (Java)"]
    D --> F{"Push to main\nor Tag v*.*.*?"}
    E --> F
    F -- "GitHub Actions CD" --> G["Push to GHCR\nghcr.io/owner/railway-booking-system"]
    G --> H["Production Environment\n(Manual Reviewers + SSH Deploy)"]
    F -- "Jenkinsfile" --> I["Jenkins Push & Manual Approval\n+ SSH / Compose Deploy"]
```

### GitHub Actions Workflows (`.github/workflows/`)

| Workflow | File | Triggers | What It Does |
| :--- | :--- | :--- | :--- |
| **CI** | `.github/workflows/ci.yml` | `push` (`main`), `pull_request` (`main`), `workflow_dispatch` | **`build-test`**: Starts `mongo:7.0` service on `27017`, runs `./mvnw -B clean verify` with JDK 21 Temurin, uploads Surefire & JaCoCo artifacts, publishes test summary, uploads `railway-booking-system-1.0.0.jar`.<br>**`docker-build`**: Builds image with Buildx GHA cache (no push), runs `docker compose up -d --build`, executes `scripts/smoke-test.sh http://localhost:8081/actuator/health`, dumps logs on failure, and always runs `docker compose down -v`.<br>**`security-scan`**: Runs Trivy filesystem and Docker image scans, failing only on `HIGH`/`CRITICAL` vulnerabilities that have fixes available. |
| **CodeQL** | `.github/workflows/codeql.yml` | `push` (`main`), `pull_request` (`main`), weekly `schedule`, `workflow_dispatch` | Runs GitHub CodeQL static security analysis for `java-kotlin` using `./mvnw -B clean compile test-compile -DskipTests`. |
| **CD** | `.github/workflows/cd.yml` | `push` (`main`), tags `v*.*.*`, `workflow_dispatch` | **`build-and-push`**: Logs into `ghcr.io` with `GITHUB_TOKEN`, generates `latest`, short SHA, and semver tags via `docker/metadata-action`, and pushes `ghcr.io/<owner>/railway-booking-system`.<br>**`deploy`**: Targets GitHub Environment `production` (configure required reviewers in GitHub). Runs SSH `docker compose pull && docker compose up -d` if deploy secrets are set; otherwise skips cleanly with a message. |
| **Dependabot** | `.github/dependabot.yml` | Weekly schedule | Checks for updates to `maven`, `docker`, and `github-actions` dependencies. |

### Jenkins Pipeline (`Jenkinsfile`)

The declarative `Jenkinsfile` (for Linux agents; see [`jenkins/Jenkinsfile.windows`](jenkins/Jenkinsfile.windows) for Windows `bat`/`powershell` agents and [`jenkins/README.md`](jenkins/README.md) for local Docker Compose setup) executes:

1. **Checkout**: Checks out source from SCM.
2. **Start Test DB**: Launches a throwaway `mongo:7.0` container on port `27017` and waits for `mongosh` ping.
3. **Build & Unit/Integration Tests**: Runs `./mvnw -B clean verify`, publishes JUnit XML (`target/surefire-reports/*.xml`) and JaCoCo coverage (`target/jacoco.exec`).
4. **Package**: Archives and fingerprints `target/*.jar`.
5. **Static Analysis & Dependency Scan**: Runs Trivy filesystem scan (`HIGH`/`CRITICAL` with fixes) and marks the build `UNSTABLE` on findings.
6. **Docker Build**: Builds `railway-booking-system:${BUILD_NUMBER}` and `:latest`.
7. **Smoke Test**: Runs `docker compose up -d --build` and `./scripts/smoke-test.sh http://localhost:8081/actuator/health`.
8. **Push Image** (`main` branch only): Logs in with `docker-registry-creds` and pushes versioned + `latest` tags.
9. **Deploy** (`main` branch only): Waits for manual `input` approval, then deploys via SSH (`sshagent` + `docker compose pull && docker compose up -d`) or local Compose fallback.
10. **Post Actions**: Always removes the test MongoDB container, runs `docker compose down -v`, cleans workspace, and sends a Slack notification if `SLACK_WEBHOOK_URL` credential exists.

---

## Secrets & Credentials Configuration

### GitHub Actions Secrets & Environment
Configure under **GitHub Repository -> Settings -> Secrets and variables -> Actions** and **Settings -> Environments -> `production`**:

| Name | Where | Required? | Description |
| :--- | :--- | :--- | :--- |
| `GITHUB_TOKEN` | Automatic | Built-in | Used by `cd.yml` to push images to `ghcr.io` (`packages: write`). |
| `production` environment | Settings -> Environments | Recommended | Create an environment named `production` and add **Required reviewers** for manual approval before deploy. |
| `DEPLOY_HOST` | Environment/Repo Secret | Optional (for SSH deploy) | Hostname or IP of the target deployment server. If omitted, `deploy` skips cleanly. |
| `DEPLOY_USER` | Environment/Repo Secret | Optional (for SSH deploy) | SSH username on the target host. |
| `DEPLOY_SSH_KEY` | Environment/Repo Secret | Optional (for SSH deploy) | Private SSH key matching the user's `authorized_keys` on `DEPLOY_HOST`. |
| `DEPLOY_PORT` | Environment/Repo Secret | Optional | SSH port (defaults to `22`). |
| `DEPLOY_PATH` | Environment/Repo Secret | Optional | Remote directory for `docker-compose.yml` (defaults to `~/railway-booking-system`). |

### Jenkins Credentials
Configure under **Manage Jenkins -> Credentials -> System -> Global credentials**:

| Credential ID | Kind | Required? | Description |
| :--- | :--- | :--- | :--- |
| `docker-registry-creds` | Username with password | For `main` push | Registry username and token/password (e.g., GitHub username + PAT with `write:packages` for `ghcr.io`, or Docker Hub creds). |
| `deploy-ssh-key` | SSH Username with private key | Optional (remote deploy) | SSH private key used with `sshagent` when `DEPLOY_HOST` & `DEPLOY_USER` env vars are set. |
| `SLACK_WEBHOOK_URL` | Secret text | Optional | Slack incoming webhook URL for build notifications (skipped if absent). |
