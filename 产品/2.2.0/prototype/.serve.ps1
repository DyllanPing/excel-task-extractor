$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$listener = New-Object System.Net.HttpListener
$listener.Prefixes.Add('http://+:8000/')
$listener.Start()
Write-Host "Server started at http://localhost:8000/"
Write-Host "Root: $root"
while ($listener.IsListening) {
    try { $ctx = $listener.GetContext() } catch { break }
    $url = $ctx.Request.Url.AbsolutePath
    if ($url -eq '/') { $url = '/index.html' }
    $rel = $url.TrimStart('/')
    $path = [System.IO.Path]::Combine($root, $rel)
    if ([System.IO.File]::Exists($path)) {
        $ext = [System.IO.Path]::GetExtension($path).ToLower()
        $mime = switch ($ext) {
            '.html' { 'text/html; charset=utf-8' }
            '.css'  { 'text/css; charset=utf-8' }
            '.js'   { 'application/javascript; charset=utf-8' }
            '.json' { 'application/json; charset=utf-8' }
            '.png'  { 'image/png' }
            '.jpg'  { 'image/jpeg' }
            '.jpeg' { 'image/jpeg' }
            '.gif'  { 'image/gif' }
            '.svg'  { 'image/svg+xml' }
            '.ico'  { 'image/x-icon' }
            default { 'application/octet-stream' }
        }
        $bytes = [System.IO.File]::ReadAllBytes($path)
        $ctx.Response.ContentType = $mime
        $ctx.Response.ContentLength64 = $bytes.Length
        $ctx.Response.OutputStream.Write($bytes, 0, $bytes.Length)
        Write-Host "200 $url"
    } else {
        $ctx.Response.StatusCode = 404
        $msg = [System.Text.Encoding]::UTF8.GetBytes("404 Not Found: $path")
        $ctx.Response.OutputStream.Write($msg, 0, $msg.Length)
        Write-Host "404 $url -> $path"
    }
    $ctx.Response.Close()
}
