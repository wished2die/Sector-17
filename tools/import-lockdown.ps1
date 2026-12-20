# Rebuild the converted resources. A normal Gradle build uses src/main/resources directly.
param(
    [Parameter(Mandatory=$true)][string]$Archive,
    [string]$Cfr = (Join-Path $PSScriptRoot '..\build\cfr-0.152.jar')
)
$ErrorActionPreference = 'Stop'
$Archive = (Resolve-Path -LiteralPath $Archive).Path
$Cfr = (Resolve-Path -LiteralPath $Cfr).Path
if ((Get-FileHash -LiteralPath $Archive).Hash -ne 'B23EEA049F14879549F40225B08BC448A9BD7065006FA55802E6CFCE79C7C069') {
    throw 'This importer targets the supplied SCP Lockdown 2.4.3 archive.'
}
if ((Get-FileHash -LiteralPath $Cfr).Hash -ne 'F686E8F3DED377D7BC87D216A90E9E9512DF4156E75B06C655A16648AE8765B2') {
    throw 'Expected CFR 0.152.'
}
Push-Location (Split-Path $PSScriptRoot)
try {
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $assets = [IO.Directory]::CreateDirectory((Join-Path $PWD 'build\lockdown-assets')).FullName
    $zip = [IO.Compression.ZipFile]::OpenRead($Archive)
    try {
        foreach ($entry in $zip.Entries) {
            if ($entry.FullName -cnotmatch '^assets/scp/([a-zA-Z0-9_ /-]+\.(?:png|json|ogg|lang|nbt|txt|png.mcmeta))$') { continue }
            $target = [IO.Path]::GetFullPath([IO.Path]::Combine($assets, $Matches[1]))
            if (!$target.StartsWith($assets + [IO.Path]::DirectorySeparatorChar)) { throw 'Invalid asset path.' }
            [IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($target)) | Out-Null
            [IO.Compression.ZipFileExtensions]::ExtractToFile($entry,$target,$true)
        }
    } finally { $zip.Dispose() }
    $java = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\java.exe' } else { 'java' }
    & $java -jar $Cfr $Archive --outputdir build/lockdown-inspection --silent true
    if ($LASTEXITCODE -ne 0) { throw 'CFR failed.' }
    & node tools/lockdown.mjs
    if ($LASTEXITCODE -ne 0) { throw 'Asset conversion failed.' }
    & node tools/lockdown-stats.mjs
    if ($LASTEXITCODE -ne 0) { throw 'Entity attributes conversion failed.' }
    & node tools/lockdown-motion.mjs
    if ($LASTEXITCODE -ne 0) { throw 'Motion conversion failed.' }
} finally { Pop-Location }
