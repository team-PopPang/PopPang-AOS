param(
    [Parameter(Mandatory = $true)]
    [string]$Archive,
    [string]$Version = "1.6.0",
    [string]$Sha256 = ""
)

$ErrorActionPreference = "Stop"
$projectRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot ".."))
$archivePath = (Resolve-Path -LiteralPath $Archive).Path
if ($Sha256) {
    $algorithm = [Security.Cryptography.SHA256]::Create()
    $stream = [IO.File]::OpenRead($archivePath)
    try {
        $actualHash = [BitConverter]::ToString($algorithm.ComputeHash($stream)).Replace("-", "")
        if ($actualHash -ne $Sha256) { throw "The SDK archive checksum does not match." }
    } finally {
        $stream.Dispose()
        $algorithm.Dispose()
    }
}

Add-Type -AssemblyName System.IO.Compression.FileSystem
$stage = Join-Path $projectRoot ("build/rn-nativepiece-install-" + [guid]::NewGuid().ToString("N"))
New-Item -ItemType Directory -Path $stage -Force | Out-Null
$stagePrefix = [IO.Path]::GetFullPath($stage).TrimEnd('\') + '\'
$zip = [IO.Compression.ZipFile]::OpenRead($archivePath)
try {
    foreach ($entry in $zip.Entries) {
        $entryPath = [IO.Path]::GetFullPath((Join-Path $stage $entry.FullName))
        if (-not $entryPath.StartsWith($stagePrefix, [StringComparison]::OrdinalIgnoreCase)) {
            throw "The SDK archive contains an invalid path."
        }
    }
} finally {
    $zip.Dispose()
}
[IO.Compression.ZipFile]::ExtractToDirectory($archivePath, $stage)
$repository = Join-Path $stage "repository"
foreach ($artifact in @("poppang-rn-android", "poppang-rn-android-compose")) {
    foreach ($variant in @("debug", "release")) {
        $aar = Join-Path $repository "com/poppang/$artifact/$Version/$artifact-$Version-$variant.aar"
        if (-not (Test-Path -LiteralPath $aar -PathType Leaf)) { throw "Missing SDK artifact: $artifact ($variant)" }
    }
}

$vendor = Join-Path $projectRoot "Vendor/PopPangRN"
New-Item -ItemType Directory -Path $vendor -Force | Out-Null
Copy-Item -LiteralPath $repository -Destination $vendor -Recurse -Force

# Preserve obsolete loose bundles and resources in build/, rather than shipping both SDK generations.
$legacyFiles = @()
$bundle = Join-Path $projectRoot "app/src/main/assets/index.android.bundle"
if (Test-Path -LiteralPath $bundle) { $legacyFiles += Get-Item -LiteralPath $bundle }
$resources = Join-Path $projectRoot "app/src/main/res"
$legacyFiles += @(Get-ChildItem -LiteralPath $resources -Directory |
    Where-Object { $_.Name -like "drawable-*" } |
    ForEach-Object { Get-ChildItem -LiteralPath $_.FullName -File } |
    Where-Object { $_.Name -like "node_modules_*" -or $_.Name -like "src_assets_*" })
$keep = Join-Path $resources "raw/keep.xml"
if (Test-Path -LiteralPath $keep) { $legacyFiles += Get-Item -LiteralPath $keep }
$sourcePrefix = [IO.Path]::GetFullPath((Join-Path $projectRoot "app/src/main")).TrimEnd('\') + '\'
$backup = Join-Path $stage "legacy-backup"
$backupPrefix = [IO.Path]::GetFullPath($backup).TrimEnd('\') + '\'
foreach ($file in $legacyFiles) {
    $source = [IO.Path]::GetFullPath($file.FullName)
    if (-not $source.StartsWith($sourcePrefix, [StringComparison]::OrdinalIgnoreCase)) { throw "Invalid legacy resource path." }
    $tracked = & git -C $projectRoot ls-files -- $source
    if ($tracked) { continue }
    $relative = $source.Substring($sourcePrefix.Length)
    $destination = [IO.Path]::GetFullPath((Join-Path $backup $relative))
    if (-not $destination.StartsWith($backupPrefix, [StringComparison]::OrdinalIgnoreCase)) { throw "Invalid backup path." }
    New-Item -ItemType Directory -Path (Split-Path -Parent $destination) -Force | Out-Null
    Move-Item -LiteralPath $source -Destination $destination
}
Write-Output "Installed PopPang Nativepiece Android SDK $Version from a local archive. GitHub Packages authentication is not required."
