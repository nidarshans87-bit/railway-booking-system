$ErrorActionPreference = "Stop"

Write-Host "Starting Automated Railway Ticket Booking Demo via Docker Compose..." -ForegroundColor Cyan
docker compose up -d --build
if ($LASTEXITCODE -ne 0) {
    Write-Host "Failed to start Docker Compose. Ensure Docker Desktop is running." -ForegroundColor Red
    exit 1
}

Write-Host "Waiting for MongoDB container to become healthy..." -ForegroundColor Yellow
$mongoReady = $false
for ($i = 0; $i -lt 30; $i++) {
    $status = docker inspect --format="{{.State.Health.Status}}" railway-mongodb 2>$null
    if ($status -eq "healthy") {
        $mongoReady = $true
        break
    }
    Start-Sleep -Seconds 2
}
if (-not $mongoReady) {
    Write-Host "MongoDB did not become healthy in time." -ForegroundColor Red
    exit 1
}
Write-Host "MongoDB is healthy!" -ForegroundColor Green

Write-Host "Waiting for Spring Boot application to become ready..." -ForegroundColor Yellow
$appReady = $false
for ($i = 0; $i -lt 45; $i++) {
    try {
        $resp = Invoke-RestMethod -Uri "http://localhost:8081/actuator/health" -TimeoutSec 3
        if ($resp.status -eq "UP") {
            $appReady = $true
            break
        }
    } catch {
        # Still starting
    }
    Start-Sleep -Seconds 2
}

if (-not $appReady) {
    Write-Host "Spring Boot app did not become healthy in time. Check 'docker compose logs railway-app'." -ForegroundColor Red
    exit 1
}

Write-Host "Application health check passed (UP)!" -ForegroundColor Green
Write-Host "Opening http://localhost:8081 in your default browser..." -ForegroundColor Cyan
Start-Process "http://localhost:8081"
