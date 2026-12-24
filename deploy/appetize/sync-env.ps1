#Requires -Version 5.1
<#
.SYNOPSIS
    Validates local deploy/appetize/.env and uploads it to GitHub Environment Secret
    MOBILE_ENV_FILE in environment `azure-dev` for Tanh1603/homecare-mobile via GitHub CLI stdin.
    Never prints secret values and never passes secrets via command-line arguments.
#>

[CmdletBinding(SupportsShouldProcess = $true)]
param(
    [string]$EnvFile = "",
    [string]$GitHubOwner = "Tanh1603",
    [string]$GitHubRepo = "homecare-mobile",
    [string]$GitHubEnvironment = "azure-dev",
    [string]$SecretName = "MOBILE_ENV_FILE"
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

if (-not $EnvFile) {
    $EnvFile = Join-Path $PSScriptRoot ".env"
}

$RequiredKeys = @(
    "API_BASE_URL",
    "SUPABASE_URL",
    "SUPABASE_PUBLISHABLE_KEY"
)

if (-not (Test-Path -LiteralPath $EnvFile -PathType Leaf)) {
    throw "Local env file not found: $EnvFile. Copy deploy/appetize/.env.example to deploy/appetize/.env and fill real values first."
}

$raw = Get-Content -LiteralPath $EnvFile -Raw -Encoding UTF8
if ([string]::IsNullOrWhiteSpace($raw)) {
    throw "Refusing to upload empty env file: $EnvFile"
}

$normalized = $raw -replace "`r`n", "`n" -replace "`r", "`n"

$parsed = @{}
$lineNo = 0
foreach ($line in ($normalized -split "`n")) {
    $lineNo++
    $trimmed = $line.Trim()
    if ([string]::IsNullOrEmpty($trimmed) -or $trimmed.StartsWith("#")) {
        continue
    }
    $eqIdx = $line.IndexOf("=")
    if ($eqIdx -lt 1) {
        throw "Invalid syntax in $EnvFile at line $lineNo (expected KEY=VALUE)."
    }
    $key = $line.Substring(0, $eqIdx).Trim()
    $val = $line.Substring($eqIdx + 1).Trim().Trim('"').Trim("'")
    if ($key -notmatch '^[A-Za-z_][A-Za-z0-9_]*$') {
        throw "Invalid environment variable name '$key' in $EnvFile at line $lineNo."
    }
    $parsed[$key] = $val
}

$missing = @()
foreach ($k in $RequiredKeys) {
    if (-not $parsed.ContainsKey($k) -or [string]::IsNullOrWhiteSpace($parsed[$k])) {
        $missing += $k
    }
}
if ($missing.Count -gt 0) {
    throw "Missing required keys in ${EnvFile}: $($missing -join ', ')"
}

if ($parsed["API_BASE_URL"] -notmatch '^https://.*/$') {
    throw "API_BASE_URL must start with https:// and end with /"
}
if ($parsed["SUPABASE_URL"] -notmatch '^https://' -or $parsed["SUPABASE_URL"] -match '<project-ref>') {
    throw "SUPABASE_URL must be a real HTTPS Supabase URL"
}
if ($parsed["SUPABASE_PUBLISHABLE_KEY"] -notmatch '^sb_publishable_' -or $parsed["SUPABASE_PUBLISHABLE_KEY"] -match 'replace_me') {
    throw "SUPABASE_PUBLISHABLE_KEY must be a real public sb_publishable_* key (never sb_secret_*)"
}
if ($parsed.ContainsKey("WEB_BASE_URL") -and -not [string]::IsNullOrWhiteSpace($parsed["WEB_BASE_URL"])) {
    if ($parsed["WEB_BASE_URL"] -notmatch '^https://' -or $parsed["WEB_BASE_URL"] -match 'example\.com') {
        throw "WEB_BASE_URL must be a real HTTPS domain (or leave commented out when unused)"
    }
}

Write-Host "Validated $EnvFile ($($parsed.Count) keys; all required mobile demo keys valid)." -ForegroundColor Green

$repoSlug = "$GitHubOwner/$GitHubRepo"
$null = & gh auth status 2>&1
if ($LASTEXITCODE -ne 0) {
    throw "GitHub CLI is not authenticated. Run 'gh auth login' first."
}

if ($PSCmdlet.ShouldProcess("$repoSlug (env: $GitHubEnvironment)", "Upload secret $SecretName from $EnvFile")) {
    $output = $normalized | & gh secret set $SecretName --env $GitHubEnvironment --repo $repoSlug 2>&1
    if ($LASTEXITCODE -ne 0) {
        throw "gh secret set $SecretName failed (exit $LASTEXITCODE): $($output -join "`n")"
    }
    Write-Host "[OK] Uploaded $SecretName to $repoSlug (environment: $GitHubEnvironment)." -ForegroundColor Green
} else {
    Write-Host "[Skipped] Upload of $SecretName to $repoSlug/$GitHubEnvironment (WhatIf)." -ForegroundColor Yellow
}
