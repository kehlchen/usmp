$ErrorActionPreference = 'Stop'
$Root = (Resolve-Path $PSScriptRoot).Path
Set-Location $Root
function Require-Command($Name) {
    if (-not (Get-Command $Name -ErrorAction SilentlyContinue)) { throw "Required command not found: $Name" }
}
Require-Command git
Require-Command python
$PythonVersion = & python -c "import sys; print(f'{sys.version_info.major}.{sys.version_info.minor}')"
if ([version]$PythonVersion -lt [version]'3.10') { throw 'Python 3.10+ is required.' }
if (Get-Command java -ErrorAction SilentlyContinue) { & java -version; Write-Host 'Workspace requires JDK 25. Confirm JAVA_HOME and IntelliJ Gradle JVM manually.' -ForegroundColor Yellow }
else { Write-Warning 'Java not found. Install JDK 25 manually.' }
$McpDir = Join-Path $Root 'tools\paper-docs-mcp'
$VenvPython = Join-Path $McpDir '.venv\Scripts\python.exe'
if (-not (Test-Path $VenvPython)) { & python -m venv (Join-Path $McpDir '.venv') }
& $VenvPython -m pip install --upgrade pip
& $VenvPython -m pip install -r (Join-Path $McpDir 'requirements.txt')
$DocsDir = Join-Path $Root 'docs\reference\papermc-docs'
if (Test-Path (Join-Path $DocsDir '.git')) { git -C $DocsDir fetch --depth 1 origin; git -C $DocsDir reset --hard FETCH_HEAD }
else { if (Test-Path $DocsDir) { Remove-Item $DocsDir -Recurse -Force }; New-Item -ItemType Directory -Force -Path (Split-Path $DocsDir) | Out-Null; git clone --depth 1 https://github.com/PaperMC/docs.git $DocsDir }
$GradleCommand = Get-Command gradle -ErrorAction SilentlyContinue
if ($GradleCommand) {
    $GradleExe = $GradleCommand.Source
} else {
    $GradleVersion = '9.2.1'
    $ToolsDir = Join-Path $Root '.tools'
    $GradleHome = Join-Path $ToolsDir "gradle-$GradleVersion"
    $GradleExe = Join-Path $GradleHome 'bin\gradle.bat'
    if (-not (Test-Path $GradleExe)) {
        New-Item -ItemType Directory -Force -Path $ToolsDir | Out-Null
        $Archive = Join-Path $ToolsDir "gradle-$GradleVersion-bin.zip"
        Invoke-WebRequest "https://services.gradle.org/distributions/gradle-$GradleVersion-bin.zip" -OutFile $Archive
        Expand-Archive -Path $Archive -DestinationPath $ToolsDir -Force
        Remove-Item $Archive -Force
    }
}
& $GradleExe --no-daemon downloadPaperJavadocs
if (-not (Test-Path '.\gradlew.bat')) { & $GradleExe --no-daemon wrapper --gradle-version 9.2.1 }
Write-Host 'Setup complete. Copy .mcp.windows.json to .mcp.json, restart Claude Code, and run /mcp.' -ForegroundColor Green
Write-Host 'Read docs/SETUP_MANUAL_STEPS.md for GitHub, JDK, and Claude Code steps.'
