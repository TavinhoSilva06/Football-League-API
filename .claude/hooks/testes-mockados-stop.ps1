# Hook Stop: ao fim de uma resposta, verifica todas as classes de lógica do backend
# (service e external, sem dto/exception) que ainda não têm teste mockado.
# Se houver alguma, bloqueia o fim da resposta, lembra de usar a skill testes-mockados
# e mostra o lembrete ao usuário.

$raw = [Console]::In.ReadToEnd()
$data = $raw | ConvertFrom-Json

# Já bloqueamos uma vez nesta resposta: deixa terminar para não entrar em loop.
if ($data.stop_hook_active) { exit 0 }

$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$main = Join-Path $root 'backend\src\main\java'
$test = Join-Path $root 'backend\src\test\java'

$pendentes = @()
$arquivos = Get-ChildItem -Path $main -Recurse -Filter *.java
foreach ($arq in $arquivos) {
    if ($arq.FullName -notmatch '\\(service|external)\\') { continue }
    if ($arq.FullName -match '\\(dto|exception)\\') { continue }
    if ($arq.Name -eq 'FootballLeagueApiApplication.java') { continue }

    $rel = $arq.FullName.Substring($main.Length).TrimStart('\')
    $testePath = Join-Path $test ($rel -replace '\.java$', 'Test.java')
    if (-not (Test-Path $testePath)) { $pendentes += $arq.BaseName }
}

if ($pendentes.Count -gt 0) {
    $lista = $pendentes -join ', '
    $motivo = "Antes de encerrar, use a skill testes-mockados para criar os testes mockados das classes de logica que ainda nao tem teste: $lista. Rode cada teste com ./mvnw.cmd test -Dtest=NomeDaClasseTest e confirme o resultado antes de responder."
    $aviso = "Lembrete: $($pendentes.Count) classe(s) de logica sem teste mockado. Use a skill testes-mockados."
    @{ decision = 'block'; reason = $motivo; systemMessage = $aviso } | ConvertTo-Json -Compress
}

exit 0
