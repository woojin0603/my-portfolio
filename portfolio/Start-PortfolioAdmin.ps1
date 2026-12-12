param([ValidateRange(1, 65535)][int]$Port = 8081)

$ErrorActionPreference = 'Stop'
$jar = Join-Path $PSScriptRoot 'portfolio.jar'
if (-not (Test-Path -LiteralPath $jar)) {
    $jar = Join-Path $PSScriptRoot 'target/portfolio-0.1.0.jar'
}
if (-not (Test-Path -LiteralPath $jar)) {
    throw 'Put this script beside portfolio.jar, or build the source project first.'
}

$dataFile = Join-Path $PSScriptRoot 'data/portfolio.json'
$accountFile = Join-Path $PSScriptRoot 'data/admin.properties'

if (-not (Test-Path -LiteralPath $accountFile -PathType Leaf)) {
    Write-Host 'Set up your administrator account (first run only).'
    $username = (Read-Host 'Admin username').Trim()
    $password = Read-Host 'Admin password (12 characters or more)' -AsSecureString
    $previousUsername = $env:PORTFOLIO_ADMIN_USERNAME
    $previousPassword = $env:PORTFOLIO_ADMIN_PASSWORD
    $secret = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($password)
    try {
        if (-not $username -or $password.Length -lt 12) {
            throw 'Enter a username and a password of at least 12 characters.'
        }
        $env:PORTFOLIO_ADMIN_USERNAME = $username
        $env:PORTFOLIO_ADMIN_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($secret)
        & java -jar $jar '--init-admin' $accountFile
        if ($LASTEXITCODE -ne 0) { throw 'Could not save the administrator account.' }
    } finally {
        $env:PORTFOLIO_ADMIN_USERNAME = $previousUsername
        $env:PORTFOLIO_ADMIN_PASSWORD = $previousPassword
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($secret)
        $password.Dispose()
    }
}

Write-Host "Admin: http://127.0.0.1:$Port/admin"
& java -jar $jar '--server.address=127.0.0.1' "--server.port=$Port" "--portfolio-data.file=$dataFile" "--portfolio-admin.file=$accountFile"
if ($LASTEXITCODE -ne 0) { throw "Portfolio exited with code $LASTEXITCODE." }

