<#
  ElderCare Connect - Test-then-Deploy pipeline (Windows PowerShell)

  Stage 1  Check the local app is running (http://localhost:5000/api/health)
  Stage 2  Run the full Selenium regression suite locally
           -> if ANY test fails, deployment is BLOCKED
  Stage 3  Deploy with Ansible (runs inside WSL Ubuntu)
  Stage 4  Run the Selenium smoke suite against the deployed VM

  Usage (from the repo root, in PowerShell):
    .\scripts\pipeline.ps1
    .\scripts\pipeline.ps1 -VmIp 192.168.56.10 -Headless
    .\scripts\pipeline.ps1 -SkipTests            # deploy only (not recommended)

  If scripts are blocked:  Set-ExecutionPolicy -Scope CurrentUser RemoteSigned
#>
param(
    [string]$VmIp = "192.168.56.10",
    [int]$Port = 5000,
    [string]$LocalUrl = "http://localhost:5000",
    [string]$WslRepoPath = "~/eldercare-connect",
    [switch]$Headless,
    [switch]$SkipTests
)

$ErrorActionPreference = "Stop"
$RepoRoot = Split-Path -Parent $PSScriptRoot
$TestsDir = Join-Path $RepoRoot "selenium-tests"
$LogDir   = Join-Path $RepoRoot "pipeline-logs"
New-Item -ItemType Directory -Force -Path $LogDir | Out-Null
$Stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$Log   = Join-Path $LogDir "pipeline-$Stamp.log"
Start-Transcript -Path $Log | Out-Null

function Stage($n, $text) { Write-Host "`n==== STAGE $n : $text ====" -ForegroundColor Cyan }
function Fail($text) {
    Write-Host "`n[PIPELINE FAILED] $text" -ForegroundColor Red
    Write-Host "Log: $Log"
    Stop-Transcript | Out-Null
    exit 1
}

$commit = (git -C $RepoRoot log -1 --pretty="%h %s") 2>$null
Write-Host "ElderCare Connect pipeline  |  commit: $commit  |  target: http://${VmIp}:$Port"

$headlessFlag = if ($Headless) { "-Dheadless=true" } else { "-Dheadless=false" }

if (-not $SkipTests) {
    Stage 1 "Check local application"
    try {
        $h = Invoke-RestMethod -Uri "$LocalUrl/api/health" -TimeoutSec 5
        Write-Host "Local app health: $($h.status) / database $($h.database)" -ForegroundColor Green
    } catch {
        Fail "Local app is not running at $LocalUrl. Start it first: cd backend; npm start"
    }

    Stage 2 "Selenium regression tests (local)"
    Push-Location $TestsDir
    mvn -q test "-DbaseUrl=$LocalUrl" $headlessFlag
    $testExit = $LASTEXITCODE
    Pop-Location
    if ($testExit -ne 0) {
        Fail "Selenium tests failed - deployment BLOCKED. See selenium-tests\target\surefire-reports\index.html and target\screenshots"
    }
    Write-Host "All regression tests passed." -ForegroundColor Green
}

Stage 3 "Ansible deployment to the Ubuntu VM (via WSL)"
# Pull the same commit into the WSL copy of the repo, then run the deploy playbook.
wsl bash -lc "cd $WslRepoPath && git pull --ff-only && cd ansible && ansible-playbook deploy.yml --ask-vault-pass"
if ($LASTEXITCODE -ne 0) { Fail "Ansible deployment failed." }

Stage 4 "Post-deployment smoke tests against the VM"
Push-Location $TestsDir
mvn -q test "-DsuiteXml=smoke.xml" "-DbaseUrl=http://${VmIp}:$Port" $headlessFlag
$smokeExit = $LASTEXITCODE
Pop-Location
if ($smokeExit -ne 0) { Fail "Smoke tests failed on the deployed server." }

Write-Host "`n[PIPELINE PASSED] ElderCare Connect is deployed and verified at http://${VmIp}:$Port" -ForegroundColor Green
Write-Host "Nagios: http://$VmIp/nagios4"
Write-Host "Log: $Log"
Stop-Transcript | Out-Null
