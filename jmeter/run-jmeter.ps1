param(
    [string]$HostName = "localhost",
    [int]$Port = 8080,
    [string]$Protocol = "http",
    [string]$JMeterBin = "C:\apache-jmeter-5.6.3\bin\jmeter.bat"
)

$ErrorActionPreference = "Stop"
$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$TestPlan = Join-Path $ScriptDir "equipment_rental_test_plan.jmx"
$ResultsFile = Join-Path $ScriptDir "results.jtl"
$ReportDir = Join-Path $ScriptDir "html-report"

if (Test-Path $ResultsFile) { Remove-Item $ResultsFile -Force }
if (Test-Path $ReportDir) { Remove-Item $ReportDir -Recurse -Force }

Write-Host "Running JMeter Test Plan against ${Protocol}://${HostName}:${Port} ..."
& $JMeterBin -n -t $TestPlan -l $ResultsFile -e -o $ReportDir

Write-Host "JMeter execution finished."
Write-Host "Results JTL : $ResultsFile"
Write-Host "HTML Report : $(Join-Path $ReportDir 'index.html')"
