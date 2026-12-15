param([switch]$Testar, [switch]$TestarInterface, [switch]$TestarCasaVisual, [switch]$Empacotar, [switch]$SomenteCompilar)
$ErrorActionPreference = 'Stop'
$raizProjeto = $PSScriptRoot
$pastaJdk = $env:JAVA_HOME
if (-not $pastaJdk -or -not (Test-Path (Join-Path $pastaJdk 'bin/javac.exe'))) {
    $compilador = Get-Command javac -ErrorAction SilentlyContinue
    if ($compilador) { $pastaJdk = Split-Path (Split-Path $compilador.Source) }
    else {
        $candidatos = @(Get-ChildItem (Join-Path $env:USERPROFILE '.jdks') -Directory -ErrorAction SilentlyContinue | Sort-Object Name -Descending)
        $pastaJdk = $candidatos | Where-Object { Test-Path (Join-Path $_.FullName 'bin/javac.exe') } | Select-Object -First 1 -ExpandProperty FullName
    }
}
if (-not $pastaJdk) { throw 'Instale um JDK 17 ou superior e configure JAVA_HOME.' }
$javacEcos = Join-Path $pastaJdk 'bin/javac.exe'
$javaEcos = Join-Path $pastaJdk 'bin/java.exe'
$classesEcos = Join-Path $raizProjeto 'out/eco-classes'
$testesEcos = Join-Path $raizProjeto 'out/eco-tests'
New-Item -ItemType Directory -Force $classesEcos | Out-Null
$fontesEcos = @(Get-ChildItem (Join-Path $raizProjeto 'src') -Recurse -Filter *.java | ForEach-Object FullName)
& $javacEcos --release 17 -encoding UTF-8 -d $classesEcos @fontesEcos
if ($LASTEXITCODE -ne 0) { throw 'Compilacao falhou.' }
Push-Location $raizProjeto
try {
    if ($Testar -or $TestarInterface -or $TestarCasaVisual) {
        New-Item -ItemType Directory -Force $testesEcos | Out-Null
        $fontesTesteEcos = @(Get-ChildItem (Join-Path $raizProjeto 'tests') -Filter *.java | ForEach-Object FullName)
        & $javacEcos --release 17 -encoding UTF-8 -cp $classesEcos -d $testesEcos @fontesTesteEcos
        if ($LASTEXITCODE -ne 0) { throw 'Compilacao dos testes falhou.' }
        if ($Testar) { foreach ($testeEcos in @('ItensInventarioTeste', 'AcaoTeste', 'CasaLiaTeste', 'ApresentacaoTeste', 'MagoVisualTeste', 'VegetaisTeste', 'SoldadoVisualTeste', 'GromSoloTeste', 'GromCombateTeste', 'GromBalanceamentoTeste')) {
            & $javaEcos '-Dfile.encoding=UTF-8' -cp "$classesEcos;$testesEcos;resources" $testeEcos
            if ($LASTEXITCODE -ne 0) { throw "Falha em $testeEcos" }
        } }
        if ($TestarInterface) {
            & $javaEcos '-Dfile.encoding=UTF-8' -cp "$classesEcos;$testesEcos;resources" InterfaceVisualTeste
            if ($LASTEXITCODE -ne 0) { throw 'Falha no teste grafico.' }
        }
        if ($TestarCasaVisual) {
            & $javaEcos '--enable-native-access=ALL-UNNAMED' '-Dfile.encoding=UTF-8' -cp "$classesEcos;$testesEcos;resources" CasaLiaVisualTeste
            if ($LASTEXITCODE -ne 0) { throw 'Falha no teste grafico da casa de Lia.' }
        }
    }
    if ($Empacotar) {
        $jarEcos = Join-Path $raizProjeto 'out/EcosDoVeu-demo.jar'
        & (Join-Path $pastaJdk 'bin/jar.exe') --create --file $jarEcos --main-class Main -C $classesEcos . -C resources .
        if ($LASTEXITCODE -ne 0) { throw 'Empacotamento falhou.' }
        Write-Output "Demonstracao criada: $jarEcos"
    }
    if (-not $Testar -and -not $TestarInterface -and -not $TestarCasaVisual -and -not $Empacotar -and -not $SomenteCompilar) {
        & $javaEcos '--enable-native-access=ALL-UNNAMED' '-Dfile.encoding=UTF-8' -cp "$classesEcos;resources" Main
        if ($LASTEXITCODE -ne 0) { throw 'O jogo encerrou com erro.' }
    }
} finally { Pop-Location }
