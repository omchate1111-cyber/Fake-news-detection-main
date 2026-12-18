$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
& .\health-backend\start-backend.ps1
exit $LASTEXITCODE
