# Compila original y refactor en carpetas temporales, ejecuta ambos y compara byte a byte.
$ErrorActionPreference = 'Stop'
$base = Split-Path -Parent $MyInvocation.MyCommand.Path
$tmp = Join-Path ([IO.Path]::GetTempPath()) ("verificar_" + [guid]::NewGuid().ToString('N'))
New-Item -ItemType Directory -Path "$tmp\orig", "$tmp\ref" | Out-Null
try {
    $fuentes = (Get-ChildItem "$base\src\equipo\*.java").FullName
    & javac -d "$tmp\orig" "$base\original\Equipo.java"
    if ($LASTEXITCODE -ne 0) { exit 2 }
    & javac -d "$tmp\ref" @fuentes
    if ($LASTEXITCODE -ne 0) { exit 2 }
    # Start-Process redirige los bytes tal cual, sin recodificar.
    foreach ($c in @(@('orig', 'Equipo'), @('ref', 'equipo.Main'))) {
        Start-Process -FilePath java -ArgumentList '-cp', "`"$tmp\$($c[0])`"", $c[1] `
            -RedirectStandardOutput "$tmp\$($c[0]).txt" -NoNewWindow -Wait
    }
    $a = [IO.File]::ReadAllBytes("$tmp\orig.txt")
    $b = [IO.File]::ReadAllBytes("$tmp\ref.txt")
    $igual = ($a.Length -eq $b.Length)
    if ($igual) {
        for ($i = 0; $i -lt $a.Length; $i++) { if ($a[$i] -ne $b[$i]) { $igual = $false; break } }
    }
    if ($igual) {
        Write-Output "Salida idéntica"
        exit 0
    }
    Write-Output "Las salidas difieren (original vs refactor):"
    Compare-Object (Get-Content "$tmp\orig.txt") (Get-Content "$tmp\ref.txt") | Out-String | Write-Output
    exit 1
} finally {
    Remove-Item -Recurse -Force $tmp -ErrorAction SilentlyContinue
}
