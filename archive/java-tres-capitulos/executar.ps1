param([switch]$Testar, [switch]$TestarInterface, [switch]$Empacotar, [switch]$SomenteCompilar)
$ErrorActionPreference = 'Stop'
$raizProjeto = $PSScriptRoot
$pastaJdk = $env:JAVA_HOME
if (-not $pastaJdk -or -not (Test-Path (Join-Path $pastaJdk 'bin/jar.exe'))) {
    $compilador = Get-Command javac -ErrorAction SilentlyContinue
    $caminhos = @()
    if ($compilador) { $caminhos += Split-Path (Split-Path $compilador.Source) }
    $pastas = @((Join-Path $env:USERPROFILE '.jdks'), (Join-Path $env:ProgramFiles 'Java'))
    $caminhos += Get-ChildItem -LiteralPath $pastas -Directory -ErrorAction SilentlyContinue |
        Sort-Object Name -Descending | Select-Object -ExpandProperty FullName
    $pastaJdk = $caminhos | Where-Object {
        (Test-Path (Join-Path $_ 'bin/javac.exe')) -and (Test-Path (Join-Path $_ 'bin/jar.exe'))
    } | Select-Object -First 1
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
    if ($Testar -or $TestarInterface) {
        New-Item -ItemType Directory -Force $testesEcos | Out-Null
        $fontesTesteEcos = @(Get-ChildItem (Join-Path $raizProjeto 'tests') -Filter *.java | ForEach-Object FullName)
        & $javacEcos --release 17 -encoding UTF-8 -cp $classesEcos -d $testesEcos @fontesTesteEcos
        if ($LASTEXITCODE -ne 0) { throw 'Compilacao dos testes falhou.' }
        if ($Testar) { foreach ($testeEcos in @('ItensInventarioTeste', 'AcaoTeste', 'ApresentacaoTeste', 'MagoVisualTeste', 'JogabilidadeTeste')) {
            & $javaEcos '-Dfile.encoding=UTF-8' -cp "$classesEcos;$testesEcos;resources" $testeEcos
            if ($LASTEXITCODE -ne 0) { throw "Falha em $testeEcos" }
        } }
        if ($TestarInterface) {
            # O executor de comandos pode herdar SW_HIDE. Robot exige janela nativa visível.
            $saidaRobotEcos = Join-Path $raizProjeto 'out/robot-saida.log'
            $erroRobotEcos = Join-Path $raizProjeto 'out/robot-erro.log'
            $argumentosRobotEcos = @('-Dfile.encoding=UTF-8', '-cp',
                ('"{0};{1};{2}"' -f $classesEcos, $testesEcos, (Join-Path $raizProjeto 'resources')),
                'InterfaceVisualTeste')
            $robotEcos = Start-Process -FilePath $javaEcos -ArgumentList $argumentosRobotEcos -WorkingDirectory $raizProjeto -WindowStyle Normal -PassThru -RedirectStandardOutput $saidaRobotEcos -RedirectStandardError $erroRobotEcos
            try {
                # Mantém o handle aberto para o PowerShell recuperar ExitCode após o término.
                $null = $robotEcos.Handle
                if (-not $robotEcos.WaitForExit(120000)) {
                    $robotEcos.Kill()
                    throw 'O roteiro Robot excedeu 120 segundos. Consulte os logs em out.'
                }
                $robotEcos.WaitForExit()
                Get-Content -LiteralPath $saidaRobotEcos -Encoding UTF8
                Get-Content -LiteralPath $erroRobotEcos -Encoding UTF8
                $codigoRobotEcos = $robotEcos.ExitCode
                if ($null -eq $codigoRobotEcos -or $codigoRobotEcos -ne 0) {
                    throw "Falha no teste grafico (codigo '$codigoRobotEcos'). Consulte out/robot-erro.log."
                }
            } finally { $robotEcos.Dispose() }
        }
    }
    if ($Empacotar) {
        $jarEcos = Join-Path $raizProjeto 'out/EcosDoVeu-demo.jar'
        & (Join-Path $pastaJdk 'bin/jar.exe') --create --file $jarEcos --main-class Main -C $classesEcos . -C resources .
        if ($LASTEXITCODE -ne 0) { throw 'Empacotamento falhou.' }
        Write-Output "Demonstracao criada: $jarEcos"
    }
    if (-not $Testar -and -not $TestarInterface -and -not $Empacotar -and -not $SomenteCompilar) {
        & $javaEcos '-Dfile.encoding=UTF-8' -cp "$classesEcos;resources" Main
        if ($LASTEXITCODE -ne 0) { throw 'O jogo encerrou com erro.' }
    }
} finally { Pop-Location }
