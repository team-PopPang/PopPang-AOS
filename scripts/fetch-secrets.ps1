# Writes the values of AWS Secrets Manager poppang/prod/aos into local.properties.
# - Never prints the values.
# - Keeps lines that are not in AWS (sdk.dir, API path overrides, ...).
# - Removes the old key names (KAKAO_KEY, ...) that were renamed.
# Usage: .\scripts\fetch-secrets.ps1 [-Target <path>]
param(
    [string]$Target = "",
    [string]$SecretId = "poppang/prod/aos",
    [string]$Region = "ap-northeast-2"
)

$ErrorActionPreference = "Stop"
$projectRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot ".."))
if (-not $Target) { $Target = Join-Path $projectRoot "local.properties" }
$oldKeys = @("KAKAO_KEY", "GOOGLE_KEY", "ADMOB_KEY", "ADMOB_NATIVE_KEY", "NAVER_MAP_KEY")

if (-not (Get-Command aws -ErrorAction SilentlyContinue)) {
    throw "AWS CLI is not installed. Install it, then sign in with 'aws login'."
}

$raw = & aws secretsmanager get-secret-value --secret-id $SecretId --region $Region --query SecretString --output text
if ($LASTEXITCODE -ne 0) {
    throw "Could not read $SecretId. Check that you signed in with 'aws login' and can read this secret."
}
$secret = ($raw -join "`n") | ConvertFrom-Json

$values = [ordered]@{}
foreach ($property in $secret.PSObject.Properties) {
    if (-not ($property.Value -is [string]) -or $property.Value.Contains("`n")) {
        throw "$SecretId has an unexpected format (expected JSON with single-line string values)."
    }
    # A backslash is an escape character in .properties files.
    $values[$property.Name] = $property.Value.Replace("\", "\\")
}

$lines = New-Object System.Collections.Generic.List[string]
$written = @{}
if (Test-Path -LiteralPath $Target) {
    foreach ($line in [IO.File]::ReadAllLines($Target)) {
        if ($line -match '^\s*([#!].*)?$') { $lines.Add($line); continue }
        $key = ($line.TrimStart() -split '\s*[=:]', 2)[0]
        if ($oldKeys -contains $key) { continue }
        if ($values.Contains($key)) {
            if (-not $written.ContainsKey($key)) {
                $lines.Add("$key=$($values[$key])")
                $written[$key] = $true
            }
            continue
        }
        $lines.Add($line)
    }
}
foreach ($key in $values.Keys) {
    if (-not $written.ContainsKey($key)) { $lines.Add("$key=$($values[$key])") }
}

[IO.File]::WriteAllLines($Target, $lines.ToArray(), (New-Object Text.UTF8Encoding $false))
Write-Host "Wrote $($values.Count) keys from $SecretId to ${Target}: $(@($values.Keys) -join ', ')"
