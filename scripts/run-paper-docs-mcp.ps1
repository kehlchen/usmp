$ErrorActionPreference = 'Stop'
$Root = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$Python = Join-Path $Root 'tools\paper-docs-mcp\.venv\Scripts\python.exe'
if (-not (Test-Path $Python)) {
    throw 'Paper Docs MCP is not installed. Run .\setup.ps1 first.'
}
Set-Location $Root
& $Python (Join-Path $Root 'tools\paper-docs-mcp\server.py')
