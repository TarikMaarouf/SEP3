# Starts the whole ShiftMatch system: the database in Docker and the three servers, each in its own window.
#   powershell -ExecutionPolicy Bypass -File start-all.ps1            start with the data that is in the database
#   powershell -ExecutionPolicy Bypass -File start-all.ps1 -FreshData start over with the test data (deletes all changes)
param([switch]$FreshData)

$root = $PSScriptRoot
Set-Location $root

if ($FreshData) {
    docker compose down -v
}
docker compose up -d
Write-Host 'Waiting for the database ...'
for ($i = 0; $i -lt 30; $i++) {
    docker exec shiftmatch-database pg_isready -U shiftmatch -d shiftmatch *> $null
    if ($LASTEXITCODE -eq 0) { break }
    Start-Sleep 1
}

# The logic server uses 8081, or 8082 if another program already uses 8081
$logicPort = 8081
if (Get-NetTCPConnection -LocalPort 8081 -State Listen -ErrorAction SilentlyContinue) { $logicPort = 8082 }
$logicUrl = "http://localhost:$logicPort/"

function Start-Window($title, $folder, $command) {
    Start-Process powershell -WorkingDirectory (Join-Path $root $folder) -ArgumentList '-NoExit', '-Command',
        "`$Host.UI.RawUI.WindowTitle = '$title'; $command"
}

Start-Window 'MATCHINGSERVER (C#, gRPC 5001)' 'matchingserver\ShiftMatch.Matching' 'dotnet run --no-launch-profile'
Start-Window "LOGIKSERVER (Java, REST $logicPort)" 'logikserver' "mvn -q spring-boot:run '-Dspring-boot.run.arguments=--server.port=$logicPort'"
Start-Window 'WEBSERVER (Blazor, http://localhost:5000)' 'webserver\ShiftMatch.Web' "`$env:LogicServer__Url='$logicUrl'; dotnet run --launch-profile http"

Write-Host "Starting ... the logic server uses port $logicPort."
for ($i = 0; $i -lt 90; $i++) {
    $web = Get-NetTCPConnection -LocalPort 5000 -State Listen -ErrorAction SilentlyContinue
    $logic = Get-NetTCPConnection -LocalPort $logicPort -State Listen -ErrorAction SilentlyContinue
    if ($web -and $logic) { break }
    Start-Sleep 2
}
Start-Process 'http://localhost:5000/login'
Write-Host 'ShiftMatch is running on http://localhost:5000 (password for all test users: Test1234)'
