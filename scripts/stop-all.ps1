$root = Split-Path -Parent $PSScriptRoot
$pidFile = Join-Path $root "logs\pids.json"

if (-not (Test-Path $pidFile)) {
    Write-Host "No running pids.json found at $pidFile"
    exit 0
}

$entries = Get-Content $pidFile | ConvertFrom-Json
foreach ($entry in $entries) {
    cmd /c "taskkill /T /F /PID $($entry.Pid) >nul 2>&1"
    if ($LASTEXITCODE -eq 0) {
        Write-Host "Stopped $($entry.Name) tree (PID $($entry.Pid))"
    } else {
        Write-Host "$($entry.Name) (PID $($entry.Pid)) was not running"
    }
}
Remove-Item $pidFile -Force -ErrorAction SilentlyContinue
