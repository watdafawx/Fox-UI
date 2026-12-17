# Run after gradlew bundle. Pass one or more consuming project directories.
$ErrorActionPreference = 'Stop'
if (!$args.Count) { throw 'Pass one or more mod directories.' }
$root = Split-Path $PSScriptRoot
$version = (Get-Content "$root/gradle.properties" | ConvertFrom-StringData).version
if ($version -notmatch '^\d+\.\d+\.\d+$') { throw 'Expected a numeric release version.' }
foreach ($project in $args) {
    $properties = Join-Path $project 'gradle.properties'
    $text = Get-Content -Raw -LiteralPath $properties
    if ($text -notmatch '(?m)^fox_ui_version=[^\r\n]+') { throw "Missing fox_ui_version in $properties" }
    $files = @("fox-ui-$version-source.zip")
    foreach ($loader in 'neoforge','fabric') {
        if ($loader -eq 'fabric' -and !(Test-Path "$project/fabric/build.gradle")) { continue }
        $base = "io/github/watdafawx/fox-ui-$loader/$version/fox-ui-$loader-$version"
        $files += "$base.jar","$base.pom"
    }
    foreach ($file in $files) {
        $dest = "$project/gradle/fox-ui/$file"
        New-Item -ItemType Directory -Force -Path (Split-Path $dest) | Out-Null
        Copy-Item -LiteralPath "$root/build/repo/$file" -Destination $dest
    }
    ($text -replace '(?m)^fox_ui_version=[^\r\n]+', "fox_ui_version=$version") | Set-Content -NoNewline -LiteralPath $properties
    Write-Output "$project uses Fox UI $version"
}
