# Cerca nella rete di casa la TV Samsung con Developer mode attivo (porta 26101)
$trovate = @()
$basi = Get-NetIPAddress -AddressFamily IPv4 | Where-Object { $_.IPAddress -match '^(192\.168|10\.|172\.(1[6-9]|2\d|3[01]))' } | ForEach-Object { $_.IPAddress -replace '\.\d+$','' } | Select-Object -Unique
foreach ($b in $basi) {
  $l = 1..254 | ForEach-Object { $c = New-Object Net.Sockets.TcpClient; [pscustomobject]@{ ip="$b.$_"; c=$c; r=$c.BeginConnect("$b.$_",26101,$null,$null) } }
  Start-Sleep -Seconds 3
  foreach ($x in $l) { if ($x.c.Connected) { $trovate += $x.ip }; $x.c.Close() }
}
if ($trovate.Count) { $trovate[0] | Out-File -Encoding ascii "$PSScriptRoot\tv.txt" }
