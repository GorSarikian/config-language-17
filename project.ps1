param([string]$Action = 'run', [Parameter(ValueFromRemainingArguments=$true)][string[]]$CliArgs)
$ErrorActionPreference = 'Stop'
$project = $PSScriptRoot
$build = Join-Path $project 'build'
$classes = Join-Path $build 'classes'
$generated = Join-Path $build 'generated'
$tool = Join-Path $build 'tools/javacc.jar'
$jdk = $env:JAVA_HOME
if (!$jdk -or !(Test-Path "$jdk/bin/javac.exe")) {
    $compiler = Get-Command javac.exe -ErrorAction SilentlyContinue
    if ($compiler) { $jdk = Split-Path (Split-Path $compiler.Source) }
    else {
        $jdk = Get-ChildItem "$env:USERPROFILE/.jdks" -Directory -ErrorAction SilentlyContinue |
            Where-Object { Test-Path "$($_.FullName)/bin/javac.exe" } |
            Sort-Object LastWriteTime -Descending | Select-Object -First 1 -ExpandProperty FullName
    }
}
if (!$jdk) { throw 'Install JDK 17+ and set JAVA_HOME.' }
$java = Join-Path $jdk 'bin/java.exe'
function Build-Project {
    New-Item -Force -ItemType Directory $classes,$generated,(Split-Path $tool) | Out-Null
    if (!(Test-Path $tool)) {
        $url = 'https://repo.maven.apache.org/maven2/net/java/dev/javacc/javacc/7.0.13/javacc-7.0.13.jar'
        (New-Object Net.WebClient).DownloadFile($url, $tool)
    }
    $expected = 'A4EA46021EC567D89CA305763EEDF738BA8A63601445E1AAD08A329A6554502A'
    $sha = [Security.Cryptography.SHA256]::Create()
    try { $digest = [BitConverter]::ToString($sha.ComputeHash([IO.File]::ReadAllBytes($tool))).Replace('-', '') }
    finally { $sha.Dispose() }
    if ($digest -ne $expected) { throw 'Invalid JavaCC checksum.' }
    & $java -cp $tool javacc "-OUTPUT_DIRECTORY=$generated" "$project/src/ConfigParser.jj"
    if ($LASTEXITCODE) { exit $LASTEXITCODE }
    $sources = (Get-ChildItem "$generated/*.java","$project/src/*.java").FullName
    & "$jdk/bin/javac.exe" --release 17 -encoding UTF-8 -d $classes $sources
    if ($LASTEXITCODE) { exit $LASTEXITCODE }
}
switch ($Action) {
    'build' { Build-Project }
    'test' {
        Build-Project
        & "$jdk/bin/javac.exe" --release 17 -encoding UTF-8 -cp $classes -d $classes "$project/tests/TranslatorTest.java"
        if ($LASTEXITCODE) { exit $LASTEXITCODE }
        & $java -cp $classes TranslatorTest $project
        exit $LASTEXITCODE
    }
    'run' {
        if (!(Test-Path "$classes/Main.class")) { Build-Project }
        & $java -cp $classes Main @CliArgs
        exit $LASTEXITCODE
    }
    default { throw 'Usage: run.bat build | test | run --output FILE' }
}
