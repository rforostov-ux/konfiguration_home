param(
    [ValidateSet('build', 'test', 'doc')]
    [string]$Mode = 'build'
)

$ErrorActionPreference = 'Stop'
$root = $PSScriptRoot
$build = Join-Path $root 'build'
$generated = Join-Path $build 'generated\variant26'
$classes = Join-Path $build 'classes'
$runtime = Join-Path $build 'parser-runtime.jar'
$jar = $env:ANTLR_JAR
$tool = 'antlr.Tool'

if (-not $jar) {
    $jar = Join-Path $root '.deps\antlr-2.7.7.jar'
    if (-not (Test-Path -LiteralPath $jar -PathType Leaf)) {
        $ideRoot = Join-Path $env:ProgramFiles 'JetBrains'
        $idea = Get-ChildItem -LiteralPath $ideRoot -Directory -Filter 'IntelliJ IDEA*' -ErrorAction SilentlyContinue |
            Sort-Object Name -Descending |
            ForEach-Object { Join-Path $_.FullName 'lib\groovy.jar' } |
            Where-Object { Test-Path -LiteralPath $_ -PathType Leaf } |
            Select-Object -First 1
        if ($idea) {
            $jar = $idea
            $tool = 'groovyjarjarantlr.Tool'
        }
    }
}

if (-not (Test-Path -LiteralPath $jar -PathType Leaf)) {
    throw 'ANTLR 2.7.7 not found. See README.md or set ANTLR_JAR to the full path of antlr-2.7.7.jar.'
}

New-Item -ItemType Directory -Force $generated, $classes | Out-Null
Copy-Item -LiteralPath $jar -Destination $runtime -Force
$grammar = Join-Path $root 'src\Config.g'
& java -cp $runtime $tool -o $generated $grammar
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$generatedSources = @(Get-ChildItem -LiteralPath $generated -Filter '*.java' -File | ForEach-Object FullName)
if ($tool -eq 'groovyjarjarantlr.Tool') {
    foreach ($path in $generatedSources) {
        $source = [IO.File]::ReadAllText($path) -creplace '\bantlr\.', 'groovyjarjarantlr.'
        [IO.File]::WriteAllText($path, $source)
    }
}

$sourceFolder = Join-Path $root 'src\variant26'
$sources = @(Get-ChildItem -LiteralPath $sourceFolder -Filter '*.java' -File | ForEach-Object FullName)
& javac -encoding UTF-8 --release 17 -cp $runtime -d $classes @sources @generatedSources
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

$classPath = "$classes;$runtime"
if ($Mode -eq 'test') {
    $testClasses = Join-Path $build 'test-classes'
    $testSource = Join-Path $root 'tests\ConfigCompilerTest.java'
    New-Item -ItemType Directory -Force $testClasses | Out-Null
    & javac -encoding UTF-8 --release 17 -cp $classPath -d $testClasses $testSource
    if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    & java -cp "$testClasses;$classPath" variant26.ConfigCompilerTest
    exit $LASTEXITCODE
}

if ($Mode -eq 'doc') {
    $docs = Join-Path $build 'javadoc'
    & javadoc -quiet -private '-Xdoclint:all' -Werror -encoding UTF-8 -docencoding UTF-8 -charset UTF-8 `
        -cp $classPath -d $docs @sources
    exit $LASTEXITCODE
}
