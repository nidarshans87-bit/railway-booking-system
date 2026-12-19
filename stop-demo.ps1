$ErrorActionPreference = "Stop"

Write-Host "Stopping Automated Railway Ticket Booking Demo..." -ForegroundColor Yellow
docker compose down
if ($LASTEXITCODE -eq 0) {
    Write-Host "Containers stopped safely. MongoDB volume preserved." -ForegroundColor Green
} else {
    Write-Host "Error stopping Docker Compose." -ForegroundColor Red
    exit 1
}
