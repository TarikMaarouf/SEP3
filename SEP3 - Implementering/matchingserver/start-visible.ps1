# Starts the matching server in its own window, so every assessment can be followed live
$Host.UI.RawUI.WindowTitle = 'MATCHINGSERVER (C#, gRPC port 5001)'
Set-Location (Join-Path $PSScriptRoot 'ShiftMatch.Matching')
Write-Host 'Matchingserveren starter. Hver vurdering vises her.' -ForegroundColor Cyan
dotnet run --no-launch-profile
