# Prepare the distribution copy with the JDK manifest first for streaming JAR readers.
[CmdletBinding()]
param([Parameter(Mandatory=$true)][string]$Bundletool)
$Bundletool = (Resolve-Path -LiteralPath $Bundletool -ErrorAction Stop).Path
$ErrorActionPreference = 'Stop'
$dir = Join-Path $HOME '.android\testudio-play'
$jdk = "$HOME\.gradle\jdks\jetbrains_s_r_o_-21-amd64-windows.2"
if (!(Test-Path "$jdk\bin\jarsigner.exe")) { $jdk = $env:JAVA_HOME }
$jarSigner = Join-Path $jdk 'bin\jarsigner.exe'
$key = Join-Path $dir 'upload.p12'
$protected = Get-Content -LiteralPath (Join-Path $dir 'password.dpapi') | ConvertTo-SecureString
$aliasName = 'testudio-upload'
Push-Location (Join-Path $PSScriptRoot '..')
try {
    $source = 'app/build/outputs/bundle/release/app-release.aab'
    $version = Get-Content 'app/build/outputs/apk/release/output-metadata.json' -Raw | ConvertFrom-Json
    if ($version.applicationId -ne 'io.github.yeiner00.testudio') { throw 'Paquete inesperado.' }
    $name = 'Testudio-{0}-{1}.aab' -f $version.elements[0].versionName, $version.elements[0].versionCode
    New-Item -ItemType Directory -Path 'build/play' -Force | Out-Null
    $dest = Join-Path 'build/play' $name
    $env:TESTUDIO_PASSWORD = [PSCredential]::new($aliasName,$protected).GetNetworkCredential().Password
    $opts = @('-J-Duser.language=en','-keystore',$key,'-storepass:env','TESTUDIO_PASSWORD')
    & $jarSigner @opts -verify -strict $source $aliasName *> 'build/play/gradle-signature.txt'
    if ($LASTEXITCODE) { throw 'Verifica la clave de subida y el AAB original.' }
    & $jarSigner @opts -signedjar $dest $source $aliasName
    if ($LASTEXITCODE) { throw 'Fallo de firma de la copia.' }
    & $jarSigner @opts -verify -strict $dest $aliasName *> 'build/play/verified.txt'
    if ($LASTEXITCODE -or (Select-String -Quiet -Path 'build/play/verified.txt' -Pattern 'internal inconsistencies|unsigned entries')) {
        throw 'Comprueba el informe de firma.'
    }
    Get-Content 'build/play/verified.txt'
    Remove-Item Env:TESTUDIO_PASSWORD -ErrorAction SilentlyContinue
    & "$jdk\bin\java.exe" -jar $Bundletool validate "--bundle=$dest" > 'build/play/validation.txt'
    if ($LASTEXITCODE) { throw 'Bundletool no pudo validar el AAB.' }
    & "$jdk\bin\java.exe" -jar $Bundletool dump manifest "--bundle=$dest" --module=base | Set-Content 'build/play/manifest.xml' -Encoding utf8
    if ($LASTEXITCODE) { throw 'No se pudo extraer el manifiesto.' }
    & python -X utf8 tools/verify_bundle.py build/play/manifest.xml $dest
    if ($LASTEXITCODE) { throw 'Fallo al comparar el AAB y los dos APK.' }
} finally {
    Remove-Item Env:TESTUDIO_PASSWORD -ErrorAction SilentlyContinue
    Pop-Location
}
