# Abre 3 janelas do Chat Multicast na mesma maquina (teste local).
# Cada janela entra no mesmo grupo e troca mensagens com as demais.
#
# Uso:  .\run-local.ps1            (abre Alice, Bob e Carol)
#       .\run-local.ps1 Ana Joao   (abre as janelas com os nicks informados)

param([string[]]$nicknames = @("Alice", "Bob", "Carol"))

$ErrorActionPreference = "Stop"
$classes = Join-Path $PSScriptRoot "out"

if (-not (Test-Path (Join-Path $classes "br/edu/ifsuldeminas/mch/sd/chat/ChatApp.class"))) {
	Write-Host "Compilando o projeto..." -ForegroundColor Cyan
	$sources = Get-ChildItem -Recurse -Filter *.java (Join-Path $PSScriptRoot "src/main/java")
	javac -d $classes $sources.FullName
}

foreach ($nick in $nicknames) {
	Write-Host "Abrindo janela para [$nick]..." -ForegroundColor Green
	Start-Process java -ArgumentList '-cp', $classes, 'br.edu.ifsuldeminas.mch.sd.chat.ChatApp', $nick
}
