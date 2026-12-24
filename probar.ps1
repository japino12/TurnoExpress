$ErrorActionPreference = "Stop"
$bin = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME "bin" }
$jdk25 = if ($env:LOCALAPPDATA) {
    Get-ChildItem (Join-Path $env:LOCALAPPDATA "jdks") -Directory -Filter "jdk-25*" -ErrorAction SilentlyContinue |
        Sort-Object Name -Descending | Select-Object -First 1
}
if (-not $env:JAVA_HOME -and $jdk25) { $bin = Join-Path $jdk25.FullName "bin" }
elseif (-not $env:JAVA_HOME -and (Test-Path "C:\Program Files\Java\jdk-25\bin\javac.exe")) { $bin = "C:\Program Files\Java\jdk-25\bin" }
elseif (-not $env:JAVA_HOME) { $bin = Split-Path (Get-Command javac).Source }
Push-Location $PSScriptRoot
try {
    & "$bin/javac" --release 25 -encoding UTF-8 -d backend/target backend/src/main/java/turnoexpress/Turno.java backend/src/test/java/turnoexpress/TurnoTest.java
    if ($LASTEXITCODE) { throw "Falló la compilación" }
    & "$bin/java" -cp backend/target turnoexpress.TurnoTest
    if ($LASTEXITCODE) { throw "Fallaron las pruebas" }
} finally { Pop-Location }
