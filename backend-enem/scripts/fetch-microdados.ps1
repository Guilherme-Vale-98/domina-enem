[CmdletBinding()]
param(
  [int[]]$Years = (2009..2023),
  [string]$OutDir,
  [string]$BaseUrl = "https://download.inep.gov.br/microdados",
  [switch]$KeepZip
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.IO.Compression.FileSystem | Out-Null

if (-not $OutDir) {
  $OutDir = Join-Path (Split-Path -Parent $PSScriptRoot) 'data/microdados'
}

if (-not (Test-Path $OutDir)) {
  New-Item -ItemType Directory -Path $OutDir -Force | Out-Null
}
$OutDir = (Resolve-Path $OutDir).Path
Write-Host "output directory: $OutDir" -ForegroundColor DarkGray

$summary = @()

foreach ($year in $Years) {
  $csvPath = Join-Path $OutDir "itens_prova_$year.csv"

  if (Test-Path $csvPath) {
    $valid = $false
    try {
      $head = Get-Content $csvPath -TotalCount 1 -ErrorAction Stop
      $valid = ($head -like 'CO_POSICAO;*') -and ((Get-Item $csvPath).Length -gt 1024)
    } catch { $valid = $false }

    if ($valid) {
      Write-Host "[$year] already extracted, skipping" -ForegroundColor DarkGray
      $summary += [pscustomobject]@{ Year = $year; Status = 'skipped'; Size = (Get-Item $csvPath).Length }
      continue
    }
    Write-Host "[$year] existing CSV is truncated or invalid, re-extracting" -ForegroundColor Yellow
    Remove-Item $csvPath -Force -ErrorAction SilentlyContinue
  }

  $url = "$BaseUrl/microdados_enem_$year.zip"
  $zipPath = Join-Path $env:TEMP "microdados_enem_$year.zip"

  Write-Host "[$year] downloading $url" -ForegroundColor Cyan
  try {
    $curl = Get-Command curl.exe -ErrorAction SilentlyContinue
    if ($curl) {
      & curl.exe -L --fail --progress-bar --output $zipPath $url
      if ($LASTEXITCODE -ne 0) { throw "curl exited with code $LASTEXITCODE" }
    } else {
      $prev = $ProgressPreference
      $ProgressPreference = 'SilentlyContinue'
      try { Invoke-WebRequest -Uri $url -OutFile $zipPath -TimeoutSec 3600 }
      finally { $ProgressPreference = $prev }
    }
  } catch {
    Write-Host "[$year] DOWNLOAD FAILED: $($_.Exception.Message)" -ForegroundColor Red
    if (Test-Path $zipPath) { Remove-Item $zipPath -Force -ErrorAction SilentlyContinue }
    $summary += [pscustomobject]@{ Year = $year; Status = 'download-failed'; Size = 0 }
    continue
  }

  $zipSize = [math]::Round((Get-Item $zipPath).Length / 1GB, 2)
  Write-Host "[$year] downloaded ${zipSize} GB, looking for ITENS_PROVA" -ForegroundColor Cyan

  $zip = $null
  try {
    $zip = [System.IO.Compression.ZipFile]::OpenRead($zipPath)
    $entry = $zip.Entries | Where-Object { $_.FullName -match '(?i)itens[_ ]?prova.*\.csv$' } | Select-Object -First 1

    if ($null -eq $entry) {
      $hits = @($zip.Entries | Where-Object { $_.FullName -match '(?i)iten' })
      Write-Host "[$year] ITENS_PROVA NOT FOUND." -ForegroundColor Yellow
      if ($hits.Count -gt 0) {
        Write-Host "    entries matching 'iten':" -ForegroundColor Yellow
        $hits | ForEach-Object { Write-Host "    $($_.FullName)" }
      } else {
        Write-Host "    no 'iten' entries; first 20 of $(@($zip.Entries).Count):" -ForegroundColor Yellow
        $zip.Entries | Select-Object -First 20 | ForEach-Object { Write-Host "    $($_.FullName)" }
      }
      $summary += [pscustomobject]@{ Year = $year; Status = 'itens-not-found'; Size = 0 }
    } else {
      [System.IO.Compression.ZipFileExtensions]::ExtractToFile($entry, $csvPath, $true)
      $csvSize = [math]::Round((Get-Item $csvPath).Length / 1KB, 1)
      Write-Host "[$year] extracted $($entry.FullName) -> $csvPath (${csvSize} KB)" -ForegroundColor Green
      $summary += [pscustomobject]@{ Year = $year; Status = 'ok'; Size = (Get-Item $csvPath).Length }
    }
  } catch {
    Write-Host "[$year] EXTRACT FAILED: $($_.Exception.Message)" -ForegroundColor Red
    $summary += [pscustomobject]@{ Year = $year; Status = 'extract-failed'; Size = 0 }
  } finally {
    if ($null -ne $zip) { $zip.Dispose() }
    if ((Test-Path $zipPath) -and (-not $KeepZip)) {
      Remove-Item $zipPath -Force -ErrorAction SilentlyContinue
    }
  }
}

Write-Host ""
Write-Host "==== summary ====" -ForegroundColor White
$summary | Format-Table -AutoSize
$ok = @($summary | Where-Object { $_.Status -eq 'ok' -or $_.Status -eq 'skipped' }).Count
Write-Host "$ok of $(@($Years).Count) years available in $OutDir"
