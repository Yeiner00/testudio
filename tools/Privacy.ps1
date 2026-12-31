$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
[xml]$policy = Get-Content "$root/app/src/main/res/values/privacy.xml" -Raw -Encoding utf8
$parts = $policy.resources.'string-array'.item
$date = $policy.resources.string.InnerText
$sections = for ($i=0; $i -lt $parts.Count; $i+=2) {
    $heading = [Net.WebUtility]::HtmlEncode($parts[$i])
    $body = [Net.WebUtility]::HtmlEncode($parts[$i+1]).Replace('yeiner00@gmail.com','<a href="mailto:yeiner00@gmail.com">yeiner00@gmail.com</a>')
    "<section><h2>$heading</h2><p>$body</p></section>"
}
New-Item -ItemType Directory -Force "$root/docs" | Out-Null
@"
<!doctype html>
<html lang="es">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<meta name="referrer" content="no-referrer">
<title>Política de privacidad de Testudio</title>
<style>
:root{color-scheme:light dark;--bg:#f8faff;--fg:#122039;--copy:#3a4964;--accent:#145ac6;--rule:#dbe3f2}
@media(prefers-color-scheme:dark){:root{--bg:#090c11;--fg:#f8faff;--copy:#c3cfe3;--accent:#79bcff;--rule:#252e40}}
body{margin:0 auto;padding:clamp(24px,6vw,72px) 6vw;max-width:43rem;background:var(--bg);color:var(--fg);font:1.08rem/1.7 system-ui,sans-serif}
header{border-bottom:1px solid var(--rule);padding-bottom:1.4rem}
strong,a{color:var(--accent)}h1,h2{line-height:1.18;letter-spacing:-.03em}
h1{font-size:clamp(2rem,5vw,3rem);margin:.55em 0}
h2{margin:1.65em 0 .45em;font-size:1.32rem}p{margin:0;color:var(--copy)}
small{color:var(--copy)}a{overflow-wrap:anywhere;text-underline-offset:.2em}
</style>
</head>
<body><main>
<header><strong>Testudio</strong><h1>Política de privacidad de Testudio</h1><small>$date</small></header>
$($sections -join [Environment]::NewLine)
</main></body>
</html>
"@ | Set-Content -LiteralPath "$root/docs/privacidad.html" -Encoding utf8
