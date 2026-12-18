$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot
if (-not $env:DB_USER) { $env:DB_USER = Read-Host "MySQL username (usually root)"; if (-not $env:DB_USER) { $env:DB_USER = "root" } }
if (-not (Test-Path Env:DB_PASSWORD)) {
    $secure = Read-Host "MySQL password" -AsSecureString
    $ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
    try { $env:DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
    finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
}
if (-not $env:JWT_SECRET) {
    $bytes = New-Object byte[] 48
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    try { $rng.GetBytes($bytes); $env:JWT_SECRET = [Convert]::ToBase64String($bytes) } finally { $rng.Dispose() }
    Write-Host "Generated a temporary JWT signing secret. Log in again after restarting in a new terminal."
}
if (-not $env:AI_MODEL) { $env:AI_MODEL = "llama3.2:3b" }
$port = if ($env:PORT) { $env:PORT } else { "8080" }
Write-Host "After Spring Boot starts, open http://localhost:$port in your browser."
& .\mvnw.cmd spring-boot:run
exit $LASTEXITCODE
