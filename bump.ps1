# Calcule le prochain numero de version (X.Y.Z -> X.Y.Z+1). Avec -Apply, l'ecrit dans gradle.properties.
param([string]$From = "", [switch]$Apply)
$p = Join-Path $PSScriptRoot 'gradle.properties'
$t = [IO.File]::ReadAllText($p)
if (-not $From) { $From = [regex]::Match($t, '(?m)^versionName=([^\r\n]*)').Groups[1].Value.Trim() }
$v = @($From.Split('.'))
while ($v.Count -lt 3) { $v += '0' }
$v[2] = [int]$v[2] + 1
$n = $v -join '.'
if ($Apply) {
    $t = [regex]::Replace($t, '(?m)^versionName=[^\r\n]*', "versionName=$n")
    [IO.File]::WriteAllText($p, $t, (New-Object Text.UTF8Encoding $false))
}
Write-Output $n
