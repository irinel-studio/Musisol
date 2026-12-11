# Cria (uma unica vez) a chave de assinatura do app e a envia aos segredos do GitHub.
# Se a chave ja existir, ela e reaproveitada; nunca e sobrescrita.
# Sem acentos de proposito: o Windows PowerShell 5.1 os exibiria errado.
$ErrorActionPreference = 'Stop'

$repo  = 'irinel-studio/PlayerDeMusica'
$alias = 'playerdemusica'
$dir   = Join-Path ([Environment]::GetFolderPath('MyDocuments')) 'PlayerDeMusica-chave'
$ks    = Join-Path $dir 'playerdemusica.keystore'

$keytool = (Get-Command keytool -ErrorAction SilentlyContinue).Source
if (-not $keytool) { $keytool = Join-Path $env:JAVA_HOME 'bin\keytool.exe' }

function Read-Secret($prompt) {
    $secure = Read-Host $prompt -AsSecureString
    (New-Object System.Net.NetworkCredential('', $secure)).Password
}

function Assert-Ok($step) {
    if ($LASTEXITCODE -ne 0) { throw "Falhou: $step" }
}

$exists = Test-Path -LiteralPath $ks
if ($exists) {
    Write-Host "Chave encontrada em $ks"
    $pass = Read-Secret 'Digite a senha dessa chave'
} else {
    $pass = Read-Secret 'Crie uma senha (8 ou mais caracteres, sem espacos nem acentos)'
    if ($pass -cnotmatch '^[\x21-\x7E]{8,}$') { throw 'Senha curta ou com espaco/acento.' }
    if ($pass -cne (Read-Secret 'Repita a senha')) { throw 'As senhas nao conferem.' }
}

$env:KS_PASS = $pass
try {
    if ($exists) {
        & $keytool -list -keystore $ks -alias $alias '-storepass:env' KS_PASS | Out-Null
        Assert-Ok 'abrir a chave (senha errada?)'
    } else {
        New-Item -ItemType Directory -Force -Path $dir | Out-Null
        & $keytool -genkeypair -keystore $ks -storetype PKCS12 -alias $alias -keyalg RSA -keysize 4096 -validity 10000 -dname 'CN=PlayerDeMusica' '-storepass:env' KS_PASS
        Assert-Ok 'gerar a chave'
    }

    [Convert]::ToBase64String([IO.File]::ReadAllBytes($ks)) | gh secret set ANDROID_KEYSTORE_BASE64 --repo $repo
    Assert-Ok 'enviar a chave ao GitHub'
    $pass | gh secret set ANDROID_KEYSTORE_PASSWORD --repo $repo
    Assert-Ok 'enviar a senha ao GitHub'
    gh workflow run build.yml --repo $repo
    Assert-Ok 'iniciar a build'
} finally {
    Remove-Item Env:KS_PASS -ErrorAction SilentlyContinue
}

Write-Host ''
Write-Host "Pronto. Guarde uma copia de $ks e a senha em local seguro."
Write-Host 'Sem os dois, nao da para atualizar o app instalado.'
