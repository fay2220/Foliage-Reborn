# Build from a Forge 52.1.0 client installation with official runtime names.
param([Parameter(Mandatory)][string]$Install, [string]$Jdk = $env:JAVA_HOME)
$ErrorActionPreference = 'Stop'
$Install = (Resolve-Path $Install).Path
Set-Location "$PSScriptRoot/.."
$release = (Get-Content gradle.properties -Raw | ConvertFrom-StringData).forgeVersion
if (!$release) { throw 'Missing forgeVersion' }
$paths = [ordered]@{}
foreach ($id in 'forge-52.1.0','1.21.1') {
    $profile = Get-Content "$Install/versions/$id/$id.json" -Raw | ConvertFrom-Json
    foreach ($entry in $profile.libraries) {
        $artifact = $entry.downloads.artifact.path
        if (!$artifact -or !$artifact.EndsWith('.jar')) { continue }
        if ($entry.name -match 'natives-' -and $entry.name -notmatch 'natives-windows$') { continue }
        $key = $entry.name -replace '^([^:]+:[^:]+):[^:]+', '$1'
        $file = "$Install/libraries/$artifact"
        if (!$paths.Contains($key) -and (Test-Path $file)) { $paths[$key] = $file }
    }
}
$out = "build/1.21.1"
$stage = "$out/stage-$([guid]::NewGuid())"
New-Item -ItemType Directory -Force "$stage/classes","$out/libs" | Out-Null
$files = (Get-ChildItem src/main/java,src/mc1.21.1/java -File -Recurse -Filter *.java).FullName
& "$Jdk/bin/javac.exe" --release 21 -proc:none -encoding UTF-8 -cp ($paths.Values -join ';') -d "$stage/classes" $files
if ($LASTEXITCODE) { throw 'Java compilation failed' }
Copy-Item src/main/resources/* "$stage/classes" -Recurse
Copy-Item src/bop/resources/* "$stage/classes" -Recurse -Force
foreach ($item in 'META-INF/mods.toml','pack.mcmeta') {
    $file = "$stage/classes/$item"
    $text = (Get-Content $file -Raw).Replace('${release}',$release).Replace('${minecraftVersion}','1.21.1').Replace('${packFormat}','34').Replace('${loaderRange}','[52,53)').Replace('${forgeRange}','[52.1.0,53)')
    [IO.File]::WriteAllText((Resolve-Path $file).Path, $text)
}
"MixinConfigs: foliagereborn.mixins.json" | Set-Content "$stage/MANIFEST.MF" -Encoding ascii
& "$Jdk/bin/jar.exe" cfm "$out/libs/foliage-reborn-forge-1.21.1-$release.jar" "$stage/MANIFEST.MF" -C "$stage/classes" .
if ($LASTEXITCODE) { throw 'JAR creation failed' }

$distribution = "build/distributions/1.21.1/forge"
New-Item -ItemType Directory -Force $distribution | Out-Null
Copy-Item "$out/libs/foliage-reborn-forge-1.21.1-$release.jar" -Destination $distribution
