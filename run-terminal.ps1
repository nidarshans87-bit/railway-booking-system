param([switch]$Rebuild)

$envFile = Join-Path $PSScriptRoot ".env"
if (Test-Path $envFile) {
    Get-Content $envFile | ForEach-Object {
        $line = $_.Trim()
        if ($line -and -not $line.StartsWith("#") -and $line -match "^([^=]+)=(.*)$") {
            [Environment]::SetEnvironmentVariable($matches[1].Trim(), $matches[2].Trim(), "Process")
        }
    }
}

$jarPath = Join-Path $PSScriptRoot "target\railway-booking-system-1.0.0.jar"
if ($Rebuild -or -not (Test-Path $jarPath)) {
    Write-Host "Building application JAR..." -ForegroundColor Cyan
    & "$PSScriptRoot\mvnw.cmd" -q package -DskipTests
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}
java -jar $jarPath
