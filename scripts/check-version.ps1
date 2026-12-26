# Fails unless the given tag equals "v" + version in build.gradle.kts.
# Usage: scripts\check-version.ps1 v1.0.0   (prints the version when it matches)
param([Parameter(Mandatory)][string]$Tag)
$ErrorActionPreference = 'Stop'
$gradle = Join-Path $PSScriptRoot '..\build.gradle.kts'
$m = Select-String -Path $gradle -Pattern '^version = "(\d+\.\d+\.\d+)"' | Select-Object -First 1
if (-not $m) { Write-Error 'No `version = "X.Y.Z"` line in build.gradle.kts'; exit 1 }
$version = $m.Matches[0].Groups[1].Value
if ($Tag -ne "v$version") { Write-Error "Tag '$Tag' does not match build.gradle.kts version 'v$version'"; exit 1 }
Write-Output $version
