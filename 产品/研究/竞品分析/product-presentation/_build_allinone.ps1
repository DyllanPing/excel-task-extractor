$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$enc  = New-Object System.Text.UTF8Encoding($false)

function ReadUtf8([string]$p) { return [System.IO.File]::ReadAllText($p, [System.Text.Encoding]::UTF8) }

$html = ReadUtf8 "$root\product-presentation.html"
$base = ReadUtf8 "$root\_shared\base.css"
$biz  = ReadUtf8 "$root\_shared\themes\bizvision.css"
$anim = ReadUtf8 "$root\_shared\animations\animations.css"
$rt   = ReadUtf8 "$root\_shared\runtime.js"
$es   = ReadUtf8 "$root\_shared\echarts-theme-sync.js"

$html = $html.Replace('<link rel="stylesheet" href="./_shared/fonts.css">', '<!-- fonts: system font stack (zero external dependency) -->')
$html = $html.Replace('<link rel="stylesheet" href="./_shared/base.css">', "<style>`n$base`n</style>")
$html = $html.Replace('<link id="theme-link" rel="stylesheet" href="./_shared/themes/bizvision.css">', "<style id=""theme-link"">`n$biz`n</style>")
$html = $html.Replace('<link rel="stylesheet" href="./_shared/animations/animations.css">', "<style>`n$anim`n</style>")
$html = $html.Replace('<script src="./_shared/runtime.js"></script>', "<script>`n$rt`n</script>")
$html = $html.Replace('<script src="./_shared/echarts-theme-sync.js"></script>', "<script>`n$es`n</script>")

$html = $html.Replace('<title>我们能做什么 — AI商企视界产品能力简报</title>', '<title>我们能做什么 — AI商企视界产品能力简报（单文件版）</title>')
$html = $html.Replace('<body data-themes="bizvision" data-theme-base="./_shared/themes/">', '<body>')

[System.IO.File]::WriteAllText("$root\all-in-one.html", $html, $enc)

$remaining = ([regex]::Matches($html, '_shared/')).Count
Write-Output "OK bytes=$($html.Length) remaining_shared_refs=$remaining"
