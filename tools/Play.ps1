[CmdletBinding()]
param([switch]$CreateKey, [switch]$KeyOnly, [switch]$Backup)
$ErrorActionPreference = 'Stop'
$dir = Join-Path $HOME '.android\testudio-play'
$key = Join-Path $dir 'upload.p12'
$secret = Join-Path $dir 'password.dpapi'
$aliasName = 'testudio-upload'
$jdk = "$HOME\.gradle\jdks\jetbrains_s_r_o_-21-amd64-windows.2"
if (Test-Path "$jdk\bin\java.exe") { $env:JAVA_HOME = $jdk }
$keytool = Join-Path $env:JAVA_HOME 'bin\keytool.exe'
Push-Location (Join-Path $PSScriptRoot '..')
try {
    if ($CreateKey) {
        if (Test-Path -LiteralPath $dir) { throw "Ya existe $dir. No se reemplazara la clave." }
        New-Item -ItemType Directory -Path $dir | Out-Null
        $random = [byte[]]::new(36)
        $rng = [Security.Cryptography.RandomNumberGenerator]::Create()
        try { $rng.GetBytes($random) } finally { $rng.Dispose() }
        $env:TESTUDIO_PASSWORD = [Convert]::ToBase64String($random)
        ConvertTo-SecureString $env:TESTUDIO_PASSWORD -AsPlainText -Force | ConvertFrom-SecureString | Set-Content -LiteralPath $secret
        & $keytool -genkeypair -keystore $key -storetype PKCS12 -alias $aliasName -keyalg RSA -keysize 4096 -validity 11000 -storepass:env TESTUDIO_PASSWORD -dname 'CN=Yeiner Castro, OU=Testudio'
        if ($LASTEXITCODE) { throw 'No se pudo generar la clave.' }
    }
    $protected = Get-Content -LiteralPath $secret | ConvertTo-SecureString
    $env:TESTUDIO_PASSWORD = [PSCredential]::new($aliasName, $protected).GetNetworkCredential().Password
    $env:TESTUDIO_STORE = $key
    & $keytool -list -keystore $key -alias $aliasName -storepass:env TESTUDIO_PASSWORD
    if ($LASTEXITCODE) { throw 'No se pudo comprobar la clave.' }
    if ($Backup) {
        $destination = Read-Host 'Ruta completa para una copia nueva .p12 en un almacenamiento seguro'
        if (Test-Path -LiteralPath $destination) { throw 'El destino ya existe.' }
        & $keytool -importkeystore -srckeystore $key -srcstorepass:env TESTUDIO_PASSWORD -srcalias $aliasName -destkeystore $destination -deststoretype PKCS12
        if ($LASTEXITCODE) { throw 'Error al copiar la clave.' }
        return
    }
    if ($KeyOnly) { return }
    & .\gradlew.bat --no-daemon --no-configuration-cache --console=plain --max-workers=1 "-Dorg.gradle.jvmargs=-Xmx2304m -XX:ActiveProcessorCount=3 -Dfile.encoding=UTF-8" :app:assemblePrueba :app:testDebugUnitTest :app:bundleRelease :app:assembleRelease :app:lintRelease
    if ($LASTEXITCODE) { throw 'Revisa los resultados de Gradle.' }
} finally {
    Remove-Item Env:TESTUDIO_PASSWORD, Env:TESTUDIO_STORE -ErrorAction SilentlyContinue
    Pop-Location
}
