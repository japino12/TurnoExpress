$ErrorActionPreference = "Stop"
$bin = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME "bin" }
elseif (Test-Path "C:\Program Files\Java\jdk-17\bin\javac.exe") { "C:\Program Files\Java\jdk-17\bin" }
else { Split-Path (Get-Command javac).Source }
Push-Location $PSScriptRoot
try {
    & "$bin/javac" --release 17 -encoding UTF-8 -d backend/target backend/src/main/java/turnoexpress/Turno.java backend/src/test/java/turnoexpress/TurnoTest.java
    if ($LASTEXITCODE) { throw "Falló la compilación" }
    & "$bin/java" -cp backend/target turnoexpress.TurnoTest
    if ($LASTEXITCODE) { throw "Fallaron las pruebas" }
} finally { Pop-Location }
