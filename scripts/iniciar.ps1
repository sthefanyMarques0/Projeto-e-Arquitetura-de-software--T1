<#
  Inicia o ambiente completo, cada aplicação numa janela própria do PowerShell.
  Uso (na raiz do repositório, com o JDK 25 no JAVA_HOME):
      .\scripts\iniciar.ps1
  Ordem: RabbitMQ (Docker) -> Eureka -> cadastro e registro -> gestão -> gateway.
  As aplicações que ainda não existirem nesta versão são ignoradas.
#>
param(
    [int]$EsperaEurekaSegundos = 25
)
$raiz = Split-Path -Parent $PSScriptRoot
Set-Location $raiz

function Iniciar([string]$modulo, [string]$titulo) {
    if (-not (Test-Path (Join-Path $raiz "$modulo\pom.xml"))) { return }
    $cmd = "`$host.UI.RawUI.WindowTitle = '$titulo'; Set-Location '$raiz'; .\mvnw.cmd -q -pl $modulo spring-boot:run"
    Start-Process powershell -ArgumentList '-NoExit', '-Command', $cmd | Out-Null
    Write-Host "Iniciando $titulo ($modulo)..."
}

if (Test-Path (Join-Path $raiz 'infra\docker-compose.yml')) {
    Write-Host 'Subindo o RabbitMQ (docker compose)...'
    docker compose -f infra\docker-compose.yml up -d
}

Iniciar 'infra/eureka-server' 'Eureka 8761'
Write-Host "Aguardando $EsperaEurekaSegundos s para o Eureka subir..."
Start-Sleep -Seconds $EsperaEurekaSegundos

Iniciar 'cadastro-rede' 'Cadastro da rede 8092'
Iniciar 'registro-aprovacoes' 'Registro de aprovacoes 8093'
Iniciar 'gestao-planos' 'Gestao dos planos 8091'
Iniciar 'infra/api-gateway' 'Gateway 8081'

Write-Host ''
Write-Host 'Painel do Eureka:   http://localhost:8761'
Write-Host 'Entrada das APIs:   http://localhost:8081  (use esta porta no Postman)'
Write-Host 'Aguarde ~30 s ate todas as instancias aparecerem no painel do Eureka.'
