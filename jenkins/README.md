# Jenkins Setup Guide (Local & Production)

This folder provides a ready-to-run local Jenkins LTS instance (JDK 21 + Docker CLI + Docker Compose plugin) with the host Docker socket mounted so you can test the root `Jenkinsfile` on your machine.

> **Disclaimer:** This is a **DEMO system**, not connected to IRCTC and does not process real payments.

---

## 1. Required Jenkins Plugins

Install these plugins via **Manage Jenkins -> Plugins -> Available plugins**:

| Plugin | Purpose |
| :--- | :--- |
| **Pipeline** (`workflow-aggregator`) | Declarative `Jenkinsfile` execution |
| **Git** (`git`) | Source checkout & branch detection |
| **Docker Pipeline** (`docker-workflow`) | Docker agent / CLI integration |
| **JUnit** (`junit`) | Publishes `target/surefire-reports/*.xml` |
| **JaCoCo** (`jacoco`) | Publishes coverage from `target/jacoco.exec` |
| **Credentials Binding** (`credentials-binding`) | `withCredentials(...)` for registry & Slack |
| **SSH Agent** (`ssh-agent`) | `sshagent(...)` for remote deployment |
| **Slack Notification** (`slack`) | Optional Slack build status notifications |
| **Workspace Cleanup** (`ws-cleanup`) | `cleanWs()` in `post { always }` |
| **Timestamper** (`timestamper`) | `timestamps()` pipeline option |

---

## 2. Required & Optional Credentials

Configure these under **Manage Jenkins -> Credentials -> System -> Global credentials**:

| Credential ID | Kind | Required? | Purpose |
| :--- | :--- | :--- | :--- |
| `docker-registry-creds` | Username with password | Required for `main` push | Docker Hub or GitHub Container Registry (`ghcr.io` PAT with `write:packages`) |
| `deploy-ssh-key` | SSH Username with private key | Optional (remote deploy) | SSH private key used in `Deploy` stage when `DEPLOY_HOST` & `DEPLOY_USER` env vars are set |
| `SLACK_WEBHOOK_URL` | Secret text | Optional | Incoming Slack webhook URL; skipped automatically if absent |

Optional Jenkins global environment variables (**Manage Jenkins -> System -> Global properties**):
- `DOCKER_REGISTRY`: Defaults to `ghcr.io` (set to `docker.io` if pushing to Docker Hub).
- `DEPLOY_HOST`: Target server hostname/IP for SSH deploy.
- `DEPLOY_USER`: Target SSH user.
- `DEPLOY_PATH`: Remote directory containing `docker-compose.yml` (defaults to `~/railway-booking-system`).

---

## 3. Run Local Jenkins with Docker Compose

From the `jenkins/` directory:

```bash
docker compose up -d --build
```

1. Wait ~30 seconds, then open **http://localhost:8080** (the application itself maps to host port `8081`, so there is no port conflict).
2. Retrieve the initial admin password:
   ```bash
   docker exec railway-jenkins cat /var/jenkins_home/secrets/initialAdminPassword
   ```
3. Complete the setup wizard (Install suggested plugins), then add the remaining plugins listed in Section 1 (`JaCoCo`, `SSH Agent`, `Slack Notification`, `Docker Pipeline`).
4. Create a **Multibranch Pipeline** (or **Pipeline**) pointing to this repository's `Jenkinsfile`.
5. To stop Jenkins later:
   ```bash
   docker compose down
   ```

---

## 4. Windows vs. Linux Jenkins Agent Notes

- **Linux / Docker-based Jenkins (`Jenkinsfile`)**: Uses `sh` steps.
  - **Note on Docker-out-of-Docker (`localhost:27017` / `localhost:8081`)**: When Jenkins runs inside a container on Docker Desktop (Windows/macOS) with `/var/run/docker.sock` mounted, containers started with `-p 27017:27017` or `-p 8081:8080` bind to the **Docker host**, not inside the Jenkins container's loopback (`localhost`). On Linux hosts you can add `network_mode: host` to `jenkins/docker-compose.yml`; on Windows/macOS, connect an external Linux Jenkins agent or run the **Windows agent Jenkinsfile** directly on Windows.
- **Native Windows Jenkins Agent (`jenkins/Jenkinsfile.windows`)**: If your Jenkins agent runs directly on Windows (outside a Linux container), use [`jenkins/Jenkinsfile.windows`](./Jenkinsfile.windows), which replaces `sh` steps with `bat` and `powershell` steps (`mvnw.cmd -B clean verify`, PowerShell health checks).
