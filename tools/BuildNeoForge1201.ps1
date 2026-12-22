# Requires an installed NeoForge 47.1.106 client, Python and Java 17.
param(
    [Parameter(Mandatory)][string]$Install,
    [string]$Jdk = $env:JAVA_HOME,
    [string]$Renamer = "$env:USERPROFILE/.gradle/caches/forge_gradle/maven_downloader/net/minecraftforge/ForgeAutoRenamingTool/1.0.2/ForgeAutoRenamingTool-1.0.2-all.jar"
)
$ErrorActionPreference = 'Stop'
$Install = (Resolve-Path $Install).Path
Set-Location "$PSScriptRoot/.."
$release = (Get-Content gradle.properties -Raw | ConvertFrom-StringData).foliageVersion
if (!$release) { throw 'Missing foliageVersion' }
if (!(Test-Path $Renamer)) { throw 'Supply -Renamer with a ForgeAutoRenamingTool all.jar.' }
$out = "build/neoforge-legacy"
$stage = "$out/stage-$([guid]::NewGuid())"
New-Item -ItemType Directory -Force "$stage/classes","$out/libs" | Out-Null
$out = (Resolve-Path $out).Path
python tools/PrepareNeoForgeLegacy.py $stage $release
if ($LASTEXITCODE) { throw 'Source preparation failed' }

$paths = [ordered]@{}
foreach ($id in '1.20.1-forge-47.1.106','1.20.1') {
    $profile = Get-Content "$Install/versions/$id/$id.json" -Raw | ConvertFrom-Json
    foreach ($entry in $profile.libraries) {
        $artifact = $entry.downloads.artifact.path
        $key = $entry.name
        if ($artifact -and (Test-Path "$Install/libraries/$artifact") -and !$paths.Contains($key)) {
            $paths[$key] = "$Install/libraries/$artifact"
        }
    }
}
$neo = "$Install/libraries/net/neoforged/forge/1.20.1-47.1.106"
$game = "$Install/libraries/net/minecraft/client/1.20.1-20230612.114412"
$mcp = "$Install/libraries/de/oceanlabs/mcp/mcp_config/1.20.1-20230612.114412"
$srg = "$Install/libraries/net/minecraftforge/srgutils/0.4.11/srgutils-0.4.11.jar"
& "$Jdk/bin/java.exe" -cp $srg tools/NeoForgeLegacyMappings.java "$mcp/mcp_config-1.20.1-20230612.114412-mappings-merged.txt" "$game/client-1.20.1-20230612.114412-mappings.txt" $out
if ($LASTEXITCODE) { throw 'Mapping preparation failed' }

$raw = @("$neo/forge-1.20.1-47.1.106-client.jar",
         "$neo/forge-1.20.1-47.1.106-universal.jar",
         "$game/client-1.20.1-20230612.114412-srg.jar")
$libraries = @()
foreach ($file in @($paths.Values) + $raw) { $libraries += @('--lib', $file) }
for ($index = 0; $index -lt $raw.Count; $index++) {
    & "$Jdk/bin/java.exe" -jar $Renamer --input $raw[$index] --output "$out/named-$index.jar" --names "$out/to-named.tsrg" @libraries *> "$out/remap-$index.log"
    if ($LASTEXITCODE) { throw "Remap failed. See $out/remap-$index.log" }
}
$cp = "$out/named-0.jar;$out/named-1.jar;$out/named-2.jar;" + ($paths.Values -join ';')
$files = (Get-ChildItem "$stage/java" -Recurse -Filter *.java).FullName
& "$Jdk/bin/javac.exe" --release 17 -proc:none -encoding UTF-8 -cp $cp -d "$stage/classes" $files
if ($LASTEXITCODE) { throw 'Compilation failed' }
& "$Jdk/bin/jar.exe" cfm "$out/named-mod.jar" "$stage/MANIFEST.MF" -C "$stage/classes" . -C src/main/resources assets -C src/main/resources foliagereborn.mixins.json -C "$stage/resources" .
if ($LASTEXITCODE) { throw 'JAR creation failed' }
& "$Jdk/bin/java.exe" -jar $Renamer --input "$out/named-mod.jar" --output "$out/libs/foliage-reborn-neoforge-1.20.1-$release.jar" --names "$out/to-srg.tsrg" --lib "$out/named-0.jar" --lib "$out/named-1.jar" --lib "$out/named-2.jar" *> "$out/release.log"
if ($LASTEXITCODE) { throw "Release remap failed. See $out/release.log" }

$distribution = "build/distributions/1.20.1/neoforge"
New-Item -ItemType Directory -Force $distribution | Out-Null
Copy-Item "$out/libs/foliage-reborn-neoforge-1.20.1-$release.jar" -Destination $distribution
