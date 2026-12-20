param([switch]$Offline, [switch]$ModsOnly)
$ErrorActionPreference='Stop'
Push-Location (Split-Path $PSScriptRoot)
try {
    $out=Join-Path $PWD 'build/distributions'
    $stage=Join-Path $out ('stage-'+[guid]::NewGuid().ToString('N'))
    $instance=Join-Path $stage minecraft
    New-Item "pack/api" -ItemType Directory -Force | Out-Null
    if (!$ModsOnly) {
        New-Item "$instance/config","pack/cache" -ItemType Directory -Force | Out-Null
        Copy-Item pack/instance.cfg,pack/mmc-pack.json $stage
        Copy-Item pack/options.txt $instance
        Copy-Item pack/iris.properties "$instance/config"
    }
    foreach($entry in (Get-Content pack/files.json -Raw|ConvertFrom-Json)){
        if ($entry.path -notmatch '^(mods|resourcepacks|shaderpacks)/[^/\\:]+\.(jar|zip)$' -or $entry.url -notmatch '^https://cdn\.modrinth\.com/') {throw 'Invalid manifest'}
        if ($ModsOnly -and $entry.path -notmatch '^mods/.+\.jar$') {continue}
        $file=Split-Path $entry.path -Leaf
        $dir=if($file.EndsWith('.jar')){'pack/api'}else{'pack/cache'}
        $local=Join-Path $dir $file
        if(!(Test-Path -LiteralPath $local)){
            curl.exe -fsSL --retry 2 $entry.url -o "$local.part"
            if($LASTEXITCODE -ne 0 -or (Get-FileHash -LiteralPath "$local.part" -Algorithm SHA512).Hash -ne $entry.sha512){throw "Download error $file"}
            Move-Item -LiteralPath "$local.part" -Destination $local
        }
        if((Get-FileHash -LiteralPath $local -Algorithm SHA512).Hash -ne $entry.sha512){throw "Digest error $file"}
        if ($ModsOnly) {continue}
        $dest=Join-Path $instance $entry.path
        New-Item -ItemType Directory -Path (Split-Path $dest) -Force|Out-Null
        Copy-Item -LiteralPath $local -Destination $dest
    }
    if ($ModsOnly) {return}
    if($Offline){& .\gradlew.bat jar --offline --console plain}else{& .\gradlew.bat jar --console plain}
    if($LASTEXITCODE -ne 0){throw 'Gradle failed'}
    Copy-Item build/libs/scpsurvival-neoforge-1.21.11-0.3.0.jar "$instance/mods"
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip=Join-Path $out 'Sector17-Archive-Prism-0.3.0.zip'
    [IO.Compression.ZipFile]::CreateFromDirectory($stage,"$stage.zip",[IO.Compression.CompressionLevel]::Fastest,$false)
    Move-Item -LiteralPath "$stage.zip" -Destination $zip -Force
    Write-Output $zip
}finally{Pop-Location}

