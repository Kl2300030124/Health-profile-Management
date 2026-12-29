param(
    [string]$DbHost = "localhost",
    [string]$DbPort = "3306",
    [string]$DbUsername = "root",
    [string]$DbPassword = "root",
    [int]$AuthPort = 8081,
    [switch]$KeepAlive,
    [switch]$RunCaseStudy
)

$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$logDir = Join-Path $root "logs"
New-Item -ItemType Directory -Force -Path $logDir | Out-Null

$env:DB_HOST = $DbHost
$env:DB_PORT = $DbPort
$env:DB_USERNAME = $DbUsername
$env:DB_PASSWORD = $DbPassword

$services = @(
    @{ Name = "NotificationService";  Port = 8087;      Jar = "NotificationService\target\notification-service-1.0.0.jar" },
    @{ Name = "PatientService";       Port = 8082;      Jar = "PatientService\target\patient-service-1.0.0.jar" },
    @{ Name = "AuthService";          Port = $AuthPort; Jar = "AuthService\target\auth-service-1.0.0.jar" },
    @{ Name = "DoctorService";        Port = 8083;      Jar = "DoctorService\target\doctor-service-1.0.0.jar" },
    @{ Name = "BillingService";       Port = 8086;      Jar = "BillingService\target\billing-service-1.0.0.jar" },
    @{ Name = "MedicalRecordService"; Port = 8085;      Jar = "MedicalRecordService\target\medical-record-service-1.0.0.jar" },
    @{ Name = "AppointmentService";   Port = 8084;      Jar = "AppointmentService\target\appointment-service-1.0.0.jar" }
)

$javaExe = "C:\Program Files\Java\jdk-21\bin\java.exe"
if (-not (Test-Path $javaExe)) {
    $javaExe = "java"
}

$pids = @()
$procs = @()
foreach ($svc in $services) {
    $jarPath = Join-Path $root $svc.Jar
    if (-not (Test-Path $jarPath)) {
        throw "JAR not found: $jarPath. Run 'mvn clean package -DskipTests' first."
    }
    $outLog = Join-Path $logDir "$($svc.Name).out.log"
    $errLog = Join-Path $logDir "$($svc.Name).err.log"
    Remove-Item $outLog, $errLog -Force -ErrorAction SilentlyContinue

    $psi = New-Object System.Diagnostics.ProcessStartInfo
    $psi.FileName = "cmd.exe"
    $psi.Arguments = "/c `"`"$javaExe`" -Xms32m -Xmx128m -XX:MaxMetaspaceSize=112m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -jar `"$jarPath`" --server.port=$($svc.Port) > `"$outLog`" 2> `"$errLog`"`""
    $psi.WorkingDirectory = $root
    $psi.UseShellExecute = $false
    $psi.CreateNoWindow = $true

    Write-Host "Starting $($svc.Name) on port $($svc.Port)..."
    $proc = [System.Diagnostics.Process]::Start($psi)
    $procs += $proc
    $pids += [pscustomobject]@{ Name = $svc.Name; Port = $svc.Port; Pid = $proc.Id }
    $pids | ConvertTo-Json | Set-Content -Path (Join-Path $logDir "pids.json")

    $url = "http://localhost:$($svc.Port)/api/health"
    $ok = $false
    for ($i = 0; $i -lt 45; $i++) {
        if ($proc.HasExited) {
            Write-Host "  [EXITED] $($svc.Name) exited with code $($proc.ExitCode) - check logs\$($svc.Name).out.log and .err.log" -ForegroundColor Red
            break
        }
        try {
            $resp = Invoke-RestMethod -Uri $url -TimeoutSec 2
            if ($resp.status -eq "UP") {
                Write-Host "  [UP] $($svc.Name) ($url) [PID $($proc.Id)]" -ForegroundColor Green
                $ok = $true
                break
            }
        } catch {
            Start-Sleep -Milliseconds 1000
        }
    }
    if (-not $ok -and -not $proc.HasExited) {
        Write-Host "  [TIMEOUT] $($svc.Name) - check logs\$($svc.Name).out.log and logs\$($svc.Name).err.log" -ForegroundColor Yellow
    }
}

if ($RunCaseStudy) {
    Write-Host ""
    & (Join-Path $PSScriptRoot "test-case-study.ps1") -AuthPort $AuthPort
}

if ($KeepAlive) {
    Write-Host ""
    Write-Host "All services started. Keeping open (Ctrl+C or scripts\stop-all.ps1 to stop)."
    while ($true) {
        Start-Sleep -Seconds 30
    }
}
