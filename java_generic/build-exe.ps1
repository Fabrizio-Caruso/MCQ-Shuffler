# Build a self-contained Windows MCQManager.exe (no Java installation needed
# on the target machine). A JDK is needed only to *build*; the produced
# dist\MCQManager folder bundles its own JRE (runtime\).
#
# Usage:  .\build-exe.ps1
# Result: dist\MCQManager\MCQManager.exe, dist\MCQManager\app\, dist\MCQManager\runtime\
# Distribute the whole dist\MCQManager folder (zip it) - the .exe alone
# is not enough, it needs app\ and runtime\ next to it.

$ErrorActionPreference = 'Stop'

foreach ($tool in @('javac', 'jar', 'jpackage')) {
    if (-not (Get-Command $tool -ErrorAction SilentlyContinue)) {
        throw "Required tool '$tool' was not found on PATH. Install a JDK (17+) and retry."
    }
}

# Clean previous build outputs (paths are relative to this script's folder).
if (Test-Path .\build) { Remove-Item .\build -Recurse -Force }
if (Test-Path .\dist)  { Remove-Item .\dist -Recurse -Force }
New-Item -ItemType Directory -Path .\build\app | Out-Null

# 1. Compile the application.
javac MCQManager.java FileHandler.java Question.java LatinSquare.java
if ($LASTEXITCODE -ne 0) { throw "javac failed." }

# 2. Make the app JAR (manifest.txt declares Main-Class: MCQManager).
jar cfm build\app\MCQManager.jar manifest.txt *.class
if ($LASTEXITCODE -ne 0) { throw "jar failed." }

# 3. Package with jpackage as a portable app-image. jpackage runs jlink
#    to create the bundled runtime\ (a local JRE). This does NOT need
#    WiX, unlike --type exe / --type msi installers.
jpackage --type app-image `
         --name MCQManager `
         --input build\app `
         --main-jar MCQManager.jar `
         --main-class MCQManager `
         --app-version 1.0 `
         --dest dist
if ($LASTEXITCODE -ne 0) { throw "jpackage failed." }

# 4. Verify the result.
$exe = '.\dist\MCQManager\MCQManager.exe'
$runtimeDll = '.\dist\MCQManager\runtime\bin\java.dll'
if (-not (Test-Path $exe)) { throw "Missing $exe" }
if (-not (Test-Path $runtimeDll)) { throw "Missing bundled runtime: $runtimeDll" }

$sizeMB = [math]::Round(((Get-ChildItem .\dist\MCQManager -Recurse |
    Measure-Object -Property Length -Sum).Sum / 1MB), 1)
Write-Host "Built: $exe ($sizeMB MB total, including bundled runtime\)"
Write-Host "Run it with:  $exe"
Write-Host "To distribute, zip the whole dist\MCQManager folder."
