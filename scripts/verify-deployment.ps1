param(
    [switch]$SkipDockerBuild
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$dockerfilePath = Join-Path $root "Dockerfile"
$renderPath = Join-Path $root "render.yaml"
$dockerfile = Get-Content -Raw $dockerfilePath
$render = Get-Content -Raw $renderPath

function Assert-Match {
    param(
        [string]$Content,
        [string]$Pattern,
        [string]$Description
    )

    if ($Content -notmatch $Pattern) {
        throw "Deployment configuration check failed: $Description"
    }
    Write-Output "PASS: $Description"
}

Assert-Match $dockerfile '(?m)^FROM eclipse-temurin:21-jdk-alpine AS build\r?$' "Java 21 build stage is present"
Assert-Match $dockerfile '(?m)^FROM eclipse-temurin:21-jre-alpine AS runtime\r?$' "Java 21 runtime stage is present"
Assert-Match $dockerfile '(?m)^EXPOSE 8080\r?$' "Container exposes the Render default port"
Assert-Match $dockerfile '\$\{PORT:-8080\}' "Application binds to Render's dynamic PORT with a 8080 fallback"
Assert-Match $dockerfile '(?i)-jar\s+/app/app\.jar' "Container launches the compiled Spring Boot jar"
Assert-Match $dockerfile '(?m)^USER spring\r?$' "Runtime uses the non-root spring user"

Assert-Match $render '(?m)^\s+dockerfilePath:\s*\./Dockerfile\s*\r?$' "Render uses the repository Dockerfile"
Assert-Match $render '(?m)^\s+branch:\s*dev\s*\r?$' "Render staging service tracks dev"
Assert-Match $render '(?m)^\s+databaseName:\s*ugop_staging_db\s*\r?$' "Render staging database name is correct"
Assert-Match $render '(?ms)key:\s*SPRING_PROFILES_ACTIVE\s*\r?\n\s+value:\s*staging\b' "Render activates the staging profile"

if (-not $SkipDockerBuild) {
    if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
        throw "Docker CLI was not found. Install Docker or rerun with -SkipDockerBuild for static checks only."
    }
    Push-Location $root
    try {
        & docker build --file Dockerfile --tag ugop-app:deployment-validation .
        if ($LASTEXITCODE -ne 0) {
            throw "Docker image build failed with exit code $LASTEXITCODE."
        }
    }
    finally {
        Pop-Location
    }
    Write-Output "PASS: Docker image builds successfully"
}
