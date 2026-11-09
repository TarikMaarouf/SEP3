# Starts the web server in its own window. The logic server's address can be given as the first argument.
param([string]$LogicServerUrl = 'http://localhost:8081/')
$Host.UI.RawUI.WindowTitle = 'WEBSERVER (Blazor, http://localhost:5000)'
$env:LogicServer__Url = $LogicServerUrl
Set-Location (Join-Path $PSScriptRoot 'ShiftMatch.Web')
dotnet run --launch-profile http
