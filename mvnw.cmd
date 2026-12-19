<# :
@echo off
@REM Licensed to the Apache Software Foundation (ASF) under one
@REM or more contributor license agreements.  See the NOTICE file
@REM distributed with this work for additional information
@REM regarding copyright ownership.  The ASF licenses this file
@REM to you under the Apache License, Version 2.0 (the
@REM "License"); you may not use this file except in compliance
@REM with the License.  You may obtain a copy of the License at
@REM
@REM   http://www.apache.org/licenses/LICENSE-2.0
@REM
@REM Unless required by applicable law or agreed to in writing,
@REM software distributed under the License is distributed on an
@REM "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
@REM KIND, either express or implied.  See the License for the
@REM specific language governing permissions and limitations
@REM under the License.

setlocal

if not defined MAVEN_PROJECTBASEDIR (
  if defined MAVEN_BASEDIR (
    set "MAVEN_PROJECTBASEDIR=%MAVEN_BASEDIR%"
  ) else (
    for %%i in ("%~dp0.") do set "MAVEN_PROJECTBASEDIR=%%~fi"
  )
)

set "WRAPPER_LAUNCHER=org.apache.maven.wrapper.MavenWrapperMain"

powershell -NoProfile -ExecutionPolicy Bypass -Command "& { $scriptDir = '%~dp0'; $env:MAVEN_PROJECTBASEDIR = '%MAVEN_PROJECTBASEDIR%'; & ([scriptblock]::Create((Get-Content -Raw '%~f0'))) %* }"
exit /b %ERRORLEVEL%
: #>

$ErrorActionPreference = "Stop"

$scriptDir = $env:MAVEN_PROJECTBASEDIR
if (-not $scriptDir -and $MyInvocation.MyCommand.Path) {
    $scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
}
if (-not $scriptDir) { $scriptDir = (Get-Location).Path }
$wrapperProps = Join-Path $scriptDir ".mvn\wrapper\maven-wrapper.properties"

$distributionUrl = "https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.9/apache-maven-3.9.9-bin.zip"
if (Test-Path $wrapperProps) {
    Get-Content $wrapperProps | ForEach-Object {
        if ($_ -match "^distributionUrl=(.+)$") {
            $distributionUrl = $matches[1].Trim()
        }
    }
}

$m2Home = if ($env:MAVEN_USER_HOME) { $env:MAVEN_USER_HOME } else { Join-Path $env:USERPROFILE ".m2" }
$wrapperDistDir = Join-Path $m2Home "wrapper\dists\apache-maven-3.9.9-bin"
$mavenHome = Join-Path $wrapperDistDir "apache-maven-3.9.9"
$mvnCmd = Join-Path $mavenHome "bin\mvn.cmd"

if (-not (Test-Path $mvnCmd)) {
    New-Item -ItemType Directory -Force -Path $wrapperDistDir | Out-Null
    $zipPath = Join-Path $wrapperDistDir "apache-maven-3.9.9-bin.zip"
    Write-Host "Downloading Maven 3.9.9 from $distributionUrl ..."
    [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
    Invoke-WebRequest -Uri $distributionUrl -OutFile $zipPath -UseBasicParsing
    Expand-Archive -Path $zipPath -DestinationPath $wrapperDistDir -Force
    Remove-Item $zipPath -Force -ErrorAction SilentlyContinue
}

& $mvnCmd $args
exit $LASTEXITCODE
