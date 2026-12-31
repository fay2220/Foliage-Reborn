# Build against a locally installed NeoForge 21.1.247 client.
param([Parameter(Mandatory)][string]$Install, [string]$Jdk = $env:JAVA_HOME)
$ErrorActionPreference = 'Stop'
$Install = (Resolve-Path $Install).Path
Set-Location "$PSScriptRoot/.."
$release = (Get-Content gradle.properties -Raw | ConvertFrom-StringData).foliageVersion
if (!$release) { throw 'Missing foliageVersion' }
$paths = [ordered]@{}
foreach ($id in 'neoforge-21.1.247','1.21.1') {
    $profile = Get-Content "$Install/versions/$id/$id.json" -Raw | ConvertFrom-Json
    foreach ($entry in $profile.libraries) {
        $artifact = $entry.downloads.artifact.path
        if (!$artifact -or !$artifact.EndsWith('.jar')) { continue }
        $key = $entry.name
        $file = "$Install/libraries/$artifact"
        if (!$paths.Contains($key) -and (Test-Path $file)) { $paths[$key] = $file }
    }
}
$cp = ($paths.Values -join ';') +
    ";$Install/libraries/net/neoforged/neoforge/21.1.247/neoforge-21.1.247-client.jar" +
    ";$Install/libraries/net/neoforged/neoforge/21.1.247/neoforge-21.1.247-universal.jar" +
    ";$Install/libraries/net/minecraft/client/1.21.1-20240808.144430/client-1.21.1-20240808.144430-srg.jar"
$out = "build/neoforge"
$stage = "$out/stage-$([guid]::NewGuid())"
New-Item -ItemType Directory -Force "$stage/classes","$out/libs" | Out-Null
python tools/PrepareNeoForge.py "$stage/java"
if ($LASTEXITCODE) { throw 'Source preparation failed' }
$files = (Get-ChildItem "$stage/java",src/neoforge/java -Recurse -File -Filter *.java).FullName
& "$Jdk/bin/javac.exe" --release 21 -proc:none -encoding UTF-8 -cp $cp -d "$stage/classes" $files
if ($LASTEXITCODE) { throw 'Compilation failed' }
Copy-Item src/neoforge/resources/* "$stage/classes" -Recurse
Copy-Item src/bop/resources/* "$stage/classes" -Recurse -Force
$metadata = "$stage/classes/META-INF/neoforge.mods.toml"
[IO.File]::WriteAllText((Resolve-Path $metadata).Path, (Get-Content $metadata -Raw).Replace('${release}', $release))
& "$Jdk/bin/jar.exe" cf "$out/libs/foliage-reborn-neoforge-1.21.1-$release.jar" -C "$stage/classes" . -C src/main/resources assets -C src/main/resources foliagereborn.mixins.json
if ($LASTEXITCODE) { throw 'JAR creation failed' }
python tools/CheckNeoForge121.py "$out/libs/foliage-reborn-neoforge-1.21.1-$release.jar"
if ($LASTEXITCODE) { throw 'NeoForge JAR verification failed' }

$distribution = "build/distributions/1.21.1/neoforge"
New-Item -ItemType Directory -Force $distribution | Out-Null
Copy-Item "$out/libs/foliage-reborn-neoforge-1.21.1-$release.jar" -Destination $distribution
