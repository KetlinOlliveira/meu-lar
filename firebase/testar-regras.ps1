# Roda os testes das regras no Firebase Emulator.
# O emulador do Firestore exige Java 25 ou mais novo. Este script usa o JDK indicado em
# JDK25_HOME, ou o primeiro jdk-25* em D:\ketli\Java, só durante o teste (não muda o Java do sistema).
$ErrorActionPreference = 'Stop'
$jdk = $env:JDK25_HOME
if (-not $jdk) {
    $achado = Get-ChildItem 'D:\ketli\Java' -Directory -Filter 'jdk-25*' -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($achado) { $jdk = $achado.FullName }
}
if (-not $jdk -or -not (Test-Path "$jdk\bin\java.exe")) {
    Write-Error 'Não achei o JDK 25. Instale um e aponte a variável JDK25_HOME para a pasta dele.'
}
$env:PATH = "$jdk\bin;$env:PATH"
Set-Location $PSScriptRoot
if (-not (Test-Path 'node_modules')) { npm install --no-audit --no-fund }
npm test
