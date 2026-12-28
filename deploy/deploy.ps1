# Builds the program, then starts or updates the containers. Data in the volumes is kept.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$root = Split-Path $PSScriptRoot
$localEnv = Join-Path (Split-Path $root) 'devtools\env.ps1'
if (Test-Path -LiteralPath $localEnv -PathType Leaf) { . $localEnv }

function Invoke-Step([string]$name, [scriptblock]$command) {
    Write-Host "== $name"
    & $command
    if ($LASTEXITCODE -ne 0) { throw "$name failed" }
}

$running = $false
try { $running = [bool](cmd /c 'docker info --format {{.ServerVersion}} 2>nul') } catch { }
if (-not $running) { throw 'Start the Docker service first, then try again.' }

if (-not (Test-Path .env)) {
    $random = [Security.Cryptography.RandomNumberGenerator]::Create()
    function New-Secret { $bytes = New-Object byte[] 24; $random.GetBytes($bytes); -join ($bytes | ForEach-Object { $_.ToString('x2') }) }
    $lines = Get-Content .env.example | ForEach-Object { if ($_ -match '^(\w+)=$') { "$($Matches[1])=$(New-Secret)" } else { $_ } }
    [IO.File]::WriteAllLines("$PSScriptRoot\.env", $lines)
    Write-Host 'Created .env with random passwords'
}

foreach ($tool in 'mvn', 'npm') {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) { throw "$tool not found. Install it or add it to PATH." }
}

$settings = "$root\backend\src\main\resources\application-local.yml"
if (-not (Test-Path $settings)) {
    [IO.File]::WriteAllText($settings, "app:`n  ai:`n    provider: mock`n")
    Write-Host 'No application-local.yml yet: AI replies are simulated and mail codes are written to the log'
}

# Built from a copy, because a backend started from backend\target keeps its jar locked.
# The copy leaves out application-local.yml, so that no key gets into the image.
robocopy "$root\backend" "$PSScriptRoot\build\backend" /MIR /XD target /XF application-local.yml /NFL /NDL /NJH /NJS | Out-Null
Invoke-Step 'Backend' { mvn -q -B -DskipTests -f "$PSScriptRoot\build\backend\pom.xml" package }
Copy-Item "$PSScriptRoot\build\backend\target\ai-english-learning-backend-0.1.0-SNAPSHOT.jar" "$PSScriptRoot\backend\app.jar" -Force

Push-Location "$root\frontend"
# Use npm.cmd so the build keeps the deployment directory in $PSScriptRoot.
if (-not (Test-Path node_modules)) { Invoke-Step 'Frontend packages' { npm.cmd ci } }
Invoke-Step 'Frontend' { npm.cmd run build -- --outDir "$PSScriptRoot\frontend\dist" --emptyOutDir }
Pop-Location

Invoke-Step 'Containers' { docker compose up -d --build --wait }
docker compose ps
$port = (Select-String -Path .env -Pattern '^WEB_PORT=(\d+)').Matches.Groups[1].Value
Write-Host "Ready: http://localhost$(if ($port -ne '80') { ":$port" })"
