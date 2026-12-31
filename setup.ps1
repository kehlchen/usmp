$ErrorActionPreference = 'Stop'
$Root = (Resolve-Path $PSScriptRoot).Path
Set-Location $Root

function Require-Command($Name) {
    if (-not (Get-Command $Name -ErrorAction SilentlyContinue)) {
        throw "Required command not found: $Name"
    }
}

Require-Command git
Require-Command python
$PythonVersion = & python -c "import sys; print(f'{sys.version_info.major}.{sys.version_info.minor}')"
if ([version]$PythonVersion -lt [version]'3.10') { throw 'Python 3.10+ is required.' }

$Jdk25Available = $false
$JavaCommand = Get-Command java -ErrorAction SilentlyContinue
$JavacCommand = Get-Command javac -ErrorAction SilentlyContinue
if ($JavaCommand -and $JavacCommand) {
    $JavaVersionText = (& java -version 2>&1 | Out-String)
    $JavacVersionText = (& javac -version 2>&1 | Out-String)
    if (($JavaVersionText -match 'version "25') -and ($JavacVersionText -match 'javac 25')) {
        $Jdk25Available = $true
        Write-Host 'JDK 25 detected.' -ForegroundColor Green
    } else {
        Write-Warning 'A full JDK 25 is required. Gradle/Javadoc setup will be skipped until JDK 25 is selected.'
    }
} else {
    Write-Warning 'JDK 25 (java and javac) not found. Documentation setup will continue; install JDK 25 and rerun setup.ps1.'
}

$McpDir = Join-Path $Root 'tools\paper-docs-mcp'
$VenvPython = Join-Path $McpDir '.venv\Scripts\python.exe'
if (-not (Test-Path $VenvPython)) { & python -m venv (Join-Path $McpDir '.venv') }
& $VenvPython -m pip install --upgrade pip
if ($LASTEXITCODE -ne 0) { throw 'pip upgrade failed.' }
& $VenvPython -m pip install -r (Join-Path $McpDir 'requirements.txt')
if ($LASTEXITCODE -ne 0) { throw 'Paper Docs MCP dependency installation failed.' }

$DocsDir = Join-Path $Root 'docs\reference\papermc-docs'
New-Item -ItemType Directory -Force -Path (Split-Path $DocsDir) | Out-Null
if (Test-Path (Join-Path $DocsDir '.git')) {
    git -C $DocsDir fetch --depth 1 origin
    if ($LASTEXITCODE -ne 0) { throw 'Paper docs fetch failed.' }
    git -C $DocsDir reset --hard FETCH_HEAD
    if ($LASTEXITCODE -ne 0) { throw 'Paper docs update failed.' }
} else {
    if (Test-Path $DocsDir) { Remove-Item $DocsDir -Recurse -Force }
    git clone --depth 1 https://github.com/PaperMC/docs.git $DocsDir
    if ($LASTEXITCODE -ne 0) { throw 'Paper docs clone failed.' }
}

$MinecraftVersionLine = Get-Content (Join-Path $Root 'gradle.properties') | Where-Object { $_ -match '^minecraftVersion=' } | Select-Object -First 1
$PaperApiLine = Get-Content (Join-Path $Root 'gradle.properties') | Where-Object { $_ -match '^paperApiVersion=' } | Select-Object -First 1
if (-not $MinecraftVersionLine -or -not $PaperApiLine) { throw 'minecraftVersion or paperApiVersion is missing in gradle.properties.' }
$MinecraftVersion = $MinecraftVersionLine.Substring('minecraftVersion='.Length)
$PaperApiVersion = $PaperApiLine.Substring('paperApiVersion='.Length)

if ($Jdk25Available) {
    $GradleVersion = '9.2.1'
    $GradleCommand = Get-Command gradle -ErrorAction SilentlyContinue
    $GradleExe = $null
    if ($GradleCommand) {
        $CandidateGradle = $GradleCommand.Source
        if (-not $CandidateGradle) { $CandidateGradle = $GradleCommand.Name }
        $GradleVersionLine = (& $CandidateGradle --version | Select-String '^Gradle ' | Select-Object -First 1)
        if ($GradleVersionLine -and $GradleVersionLine.Line -eq "Gradle $GradleVersion") {
            $GradleExe = $CandidateGradle
        } else {
            Write-Warning "System Gradle version differs from $GradleVersion; using the local pinned distribution."
        }
    }
    if (-not $GradleExe) {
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
    if ($LASTEXITCODE -ne 0) { Write-Warning 'Paper Javadoc resolution failed; check the configured Paper API coordinate.' }
    if (-not (Test-Path '.\gradlew.bat')) {
        & $GradleExe --no-daemon wrapper --gradle-version $GradleVersion
        if ($LASTEXITCODE -ne 0) { throw 'Gradle wrapper generation failed.' }
    }
} else {
    Write-Warning 'Skipped Gradle/Javadoc setup. After installing JDK 25, rerun setup.ps1.'
}

git rev-parse --is-inside-work-tree *> $null
if ($LASTEXITCODE -eq 0) {
    git config core.hooksPath .githooks
    Write-Host 'Configured Git pre-commit hook.' -ForegroundColor Green
}

$StatusPath = Join-Path $Root 'docs\reference\SETUP_STATUS.md'
@"
# Local Reference Setup Status

- Paper docs repository: https://github.com/PaperMC/docs.git
- Paper docs path: docs/reference/papermc-docs
- Configured Minecraft version: $MinecraftVersion
- Configured Paper API version: $PaperApiVersion
- Javadocs directory: docs/reference/paper-javadocs
- JDK 25 detected: $Jdk25Available
- Setup time (UTC): $([DateTime]::UtcNow.ToString("yyyy-MM-ddTHH:mm:ssZ"))

If Javadocs or the Gradle wrapper are missing, install/select JDK 25 and rerun .\setup.ps1.
"@ | Set-Content -Path $StatusPath -Encoding UTF8

Write-Host 'Setup complete. Copy .mcp.windows.json to .mcp.json, restart Claude Code, and run /mcp.' -ForegroundColor Green
Write-Host 'Read docs/SETUP_MANUAL_STEPS.md for GitHub, JDK, and Claude Code steps.'
