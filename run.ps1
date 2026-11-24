# api/run.ps1 — load .env then start Spring Boot
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

$envFile = Join-Path $PSScriptRoot ".env"
if (-not (Test-Path $envFile)) {
    Write-Error ".env not found at $envFile (copy from .env.example)"
}

Get-Content $envFile | ForEach-Object {
    $line = $_.Trim()
    if ($line -eq "" -or $line.StartsWith("#")) { return }
    $i = $line.IndexOf("=")
    if ($i -lt 1) { return }
    $name = $line.Substring(0, $i).Trim()
    $value = $line.Substring($i + 1).Trim()
    # strip optional surrounding quotes
    if (($value.StartsWith('"') -and $value.EndsWith('"')) -or
        ($value.StartsWith("'") -and $value.EndsWith("'"))) {
        $value = $value.Substring(1, $value.Length - 2)
    }
    # Skip blanks so application-*.yml defaults still apply
    if ($value -eq "") { return }
    Set-Item -Path "Env:$name" -Value $value
}

Write-Host "Starting medichannel-api (profile=$($env:SPRING_PROFILES_ACTIVE), port=$($env:SERVER_PORT))..."
& .\mvnw.cmd spring-boot:run