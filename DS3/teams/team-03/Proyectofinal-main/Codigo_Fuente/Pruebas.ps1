param(
    [string]$Jdk = $env:JAVA_HOME,
    [string]$Python = 'python',
    [switch]$SinInterfaz,
    [switch]$Medir
)
$ErrorActionPreference = 'Stop'
$codificacionPythonAnterior = $env:PYTHONIOENCODING
$env:PYTHONIOENCODING = 'utf-8'
Push-Location -LiteralPath $PSScriptRoot
try {
    & ./Compilar.ps1 -Jdk $Jdk -Python $Python -SoloMotor
    $javac = if ($Jdk) { Join-Path $Jdk 'bin/javac.exe' } else { (Get-Command javac.exe).Source }
    New-Item -ItemType Directory -Path evidencias -Force | Out-Null
    $sources = Get-ChildItem -LiteralPath tests/pruebas -Filter '*.java' | ForEach-Object FullName
    & $javac --release 17 -encoding UTF-8 -cp motor.jar -d build/tests $sources
    if ($LASTEXITCODE) { throw 'Falló la compilación de pruebas.' }
    & ./runtime/bin/java.exe '-Dstdout.encoding=UTF-8' -cp 'motor.jar;build/tests' pruebas.PruebasEntrega3 | Tee-Object -FilePath evidencias/motor.txt
    if ($LASTEXITCODE) { throw 'Fallaron las pruebas del motor.' }
    & $Python tests/pruebas_protocolo.py | Tee-Object -FilePath evidencias/protocolo.txt
    if ($LASTEXITCODE) { throw 'Fallaron las partidas por protocolo.' }
    if (-not $SinInterfaz) {
        foreach ($prueba in @('interfaz', 'preferencias')) {
            & $Python "tests/pruebas_$prueba.py" | Tee-Object -FilePath "evidencias/$prueba.txt"
            if ($LASTEXITCODE) { throw "Falló la prueba de $prueba." }
        }
    }
    if ($Medir) {
        & ./runtime/bin/java.exe -cp 'motor.jar;build/tests' pruebas.MedicionesEntrega3
        if ($LASTEXITCODE) { throw 'Falló el experimento.' }
    }
}
finally {
    Pop-Location
    $env:PYTHONIOENCODING = $codificacionPythonAnterior
}
