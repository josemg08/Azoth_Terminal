# Regenerate app icons from branding/azoth-logo.svg using headless Edge (no extra dependencies).
# Run: powershell -ExecutionPolicy Bypass -File tools\make-icons.ps1
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$root = Split-Path $PSScriptRoot -Parent
$svg  = Join-Path $root 'branding\azoth-logo.svg'
$out  = Join-Path $root 'src\main\resources\icons'
$tmp  = Join-Path $env:TEMP 'azoth-icons'
New-Item -ItemType Directory -Force $tmp, $out | Out-Null
$edge = @("${env:ProgramFiles(x86)}\Microsoft\Edge\Application\msedge.exe","$env:ProgramFiles\Microsoft\Edge\Application\msedge.exe") | Where-Object { Test-Path $_ } | Select-Object -First 1
if (-not $edge) { throw 'msedge.exe not found' }
$svgUri = ([Uri]$svg).AbsoluteUri
$sizes = 16, 32, 48, 64, 128, 256
foreach ($n in $sizes) {
  $html = Join-Path $tmp "i$n.html"
  "<!doctype html><html><body style='margin:0;background:transparent;overflow:hidden'><img src='$svgUri' width='$n' height='$n' style='display:block'></body></html>" | Set-Content -Encoding utf8 $html
  $png = Join-Path $out "azoth-$n.png"
  Remove-Item $png -ErrorAction SilentlyContinue
  foreach ($try in 1..3) {
  $p = Start-Process $edge -PassThru -WindowStyle Hidden -ArgumentList @('--headless=old','--disable-gpu','--hide-scrollbars','--force-device-scale-factor=1',
    "--user-data-dir=$tmp\profile$n",'--default-background-color=00000000',"--window-size=$n,$n","--screenshot=$png",([Uri]$html).AbsoluteUri)
  # Edge can linger after writing the screenshot: wait for the file, then kill only the process tree we started.
  $t = 0; while (-not (Test-Path $png) -and $t -lt 60) { Start-Sleep -Milliseconds 500; $t++ }
  Start-Sleep -Milliseconds 800
  & taskkill /F /T /PID $p.Id 2>&1 | Out-Null
    if (Test-Path $png) { break }
    Get-CimInstance Win32_Process -Filter "Name='msedge.exe'" | Where-Object { $_.CommandLine -like "*$tmp*" } | ForEach-Object { Stop-Process -Id $_.ProcessId -Force -ErrorAction SilentlyContinue }
  }
  if (-not (Test-Path $png)) { throw "render failed for $n" }
  $b = [System.Drawing.Bitmap]::FromFile($png); $w=$b.Width; $h=$b.Height; $b.Dispose()
  if ($w -ne $n -or $h -ne $n) { throw "azoth-$n.png is ${w}x${h}, expected ${n}x${n}" }
}
# ICO with PNG-compressed entries
$ms = New-Object System.IO.MemoryStream
$bw = New-Object System.IO.BinaryWriter($ms)
$bw.Write([uint16]0); $bw.Write([uint16]1); $bw.Write([uint16]$sizes.Count)
$off = 6 + 16 * $sizes.Count
$datas = foreach ($n in $sizes) { ,[System.IO.File]::ReadAllBytes((Join-Path $out "azoth-$n.png")) }
for ($i = 0; $i -lt $sizes.Count; $i++) {
  $n = $sizes[$i]; $d = $datas[$i]; $dim = if ($n -ge 256) { 0 } else { $n }
  $bw.Write([byte]$dim); $bw.Write([byte]$dim); $bw.Write([byte]0); $bw.Write([byte]0)
  $bw.Write([uint16]1); $bw.Write([uint16]32); $bw.Write([uint32]$d.Length); $bw.Write([uint32]$off)
  $off += $d.Length
}
foreach ($d in $datas) { $bw.Write($d) }
$bw.Flush()
[System.IO.File]::WriteAllBytes((Join-Path $out 'azoth.ico'), $ms.ToArray())
Write-Host "Wrote $($sizes.Count) PNGs and azoth.ico in $out"



