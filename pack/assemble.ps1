param(
    [switch]$Offline,
    [switch]$Development,
    [ValidateSet('smooth_gui','camera','hands','particles','mouse_tweaks','memory','video','mobs','guideme')]
    [string]$Experiment,
    [switch]$InstallToPrism,
    [string]$UltimateSource,
    [string]$JavaBin,
    [string]$PrismInstances = (Join-Path $env:APPDATA 'PrismLauncher/instances')
)
$ErrorActionPreference='Stop'
if ($InstallToPrism) {
    if (!$UltimateSource -or !$JavaBin) { throw 'Use -UltimateSource and -JavaBin with -InstallToPrism. See pack/ULTIMATE-INSTALL.md.' }
    $UltimateSource = (Resolve-Path -LiteralPath $UltimateSource).Path
    $JavaBin = (Resolve-Path -LiteralPath $JavaBin).Path
    $PrismInstances = (Resolve-Path -LiteralPath $PrismInstances).Path
}
Push-Location (Split-Path $PSScriptRoot)
$stage = $null
try {
    if ($Experiment -and !$Development) { throw 'Use -Development for an experimental variant.' }
    $suffix = if ($Development) { 'Dev' } else { 'Integrated' }
    if ($Experiment) { $suffix += "-$Experiment" }
    $profileId = "SCP-Archive-03-$suffix"
    if ($InstallToPrism) {
        $prismTarget = Join-Path $PrismInstances $profileId
        if (Test-Path -LiteralPath $prismTarget) { throw "A Prism instance already exists at $prismTarget" }
    }
    $out=Join-Path $PWD 'build/distributions'
    New-Item -ItemType Directory -Path $out -Force | Out-Null
    $stageParent = if ($InstallToPrism) { Split-Path $PrismInstances } else { $out }
    $stage=Join-Path $stageParent ('sector17-stage-'+[guid]::NewGuid().ToString('N'))
    $instance=Join-Path $stage minecraft
    New-Item "$instance/config","pack/api","pack/cache" -ItemType Directory -Force | Out-Null
    Copy-Item pack/instance.cfg,pack/mmc-pack.json $stage
    $instanceSettings = Join-Path $stage 'instance.cfg'
    $settings = Get-Content -LiteralPath $instanceSettings -Raw -Encoding UTF8
    $settings = $settings -replace '(?m)^name=([^\r\n]+)', "name=`$1 [$suffix]"
    [IO.File]::WriteAllText($instanceSettings, $settings)
    Copy-Item pack/options.txt $instance
    Copy-Item pack/iris.properties "$instance/config"
    Copy-Item -LiteralPath 'pack/config/fancymenu' -Destination "$instance/config" -Recurse
    $menuOptions = Join-Path $instance 'config/fancymenu/options.txt'
    $packMode = if ($Development) { 'false' } else { 'true' }
    $overlay = if ($Development) { 'true' } else { 'false' }
    $menuSettings = Get-Content -LiteralPath 'pack/config/fancymenu/options.txt' -Raw
    $menuSettings = $menuSettings.Replace("modpack_mode = 'false'", "modpack_mode = '$packMode'")
    $menuSettings = $menuSettings.Replace("show_customization_overlay = 'true'", "show_customization_overlay = '$overlay'")
    [IO.File]::WriteAllText($menuOptions, $menuSettings)
    $aux = Get-Content pack/auxiliary-mods.json -Raw | ConvertFrom-Json
    $entries = @(Get-Content pack/files.json -Raw | ConvertFrom-Json) + @($aux.release)
    $runtimeTools = @()
    if ($Development) { $runtimeTools += @($aux.development) }
    if ($Experiment) { $runtimeTools += @($aux.PSObject.Properties[$Experiment].Value) }
    foreach($entry in ($entries + $runtimeTools)){
        if ($entry.path -notmatch '^(mods|resourcepacks|shaderpacks)/[^/\\:]+\.(jar|zip)$' -or $entry.url -notmatch '^https://cdn\.modrinth\.com/') {throw 'Invalid manifest'}
        $file=Split-Path $entry.path -Leaf
        $dir=if($file.EndsWith('.jar') -and $entry.path -notin $runtimeTools.path){'pack/api'}else{'pack/cache'}
        $local=Join-Path $dir $file
        if(!(Test-Path -LiteralPath $local)){
            if ($Offline) { throw "Missing cached file $file" }
            curl.exe -fsSL --retry 2 --max-time 150 $entry.url -o "$local.part"
            if($LASTEXITCODE -ne 0 -or (Get-FileHash -LiteralPath "$local.part" -Algorithm SHA512).Hash -ne $entry.sha512){throw "Download error $file"}
            Move-Item -LiteralPath "$local.part" -Destination $local
        }
        if((Get-FileHash -LiteralPath $local -Algorithm SHA512).Hash -ne $entry.sha512){throw "Digest error $file"}
        $dest=Join-Path $instance $entry.path
        New-Item -ItemType Directory -Path (Split-Path $dest) -Force|Out-Null
        Copy-Item -LiteralPath $local -Destination $dest
    }
    if($Offline){& .\gradlew.bat jar --offline --console plain}else{& .\gradlew.bat jar --console plain}
    if($LASTEXITCODE -ne 0){throw 'Gradle failed'}
    Copy-Item build/libs/scpsurvival-neoforge-1.21.11-0.3.0.jar "$instance/mods"
    $installer = Join-Path $instance 'sector17-install'
    $compat = Join-Path $installer 'ultimate-compat'
    New-Item -ItemType Directory -Path $compat | Out-Null
    Copy-Item -LiteralPath pack/install-ultimate.ps1,pack/ULTIMATE-INSTALL.md -Destination $installer
    Copy-Item -Path tools/ultimate-compat/*.py,tools/ultimate-compat/Ultimate*.java,tools/ultimate-compat/README.md -Destination $compat
    Copy-Item -LiteralPath tools/ultimate-compat/support-src -Destination $compat -Recurse
    Add-Type -AssemblyName System.IO.Compression.FileSystem
    $zip=Join-Path $out "Sector17-Archive-Prism-0.3.0-$suffix.zip"
    [IO.Compression.ZipFile]::CreateFromDirectory($stage,"$stage.zip",[IO.Compression.CompressionLevel]::Fastest,$false)
    Move-Item -LiteralPath "$stage.zip" -Destination $zip -Force
    if ($InstallToPrism) {
        & "$installer/install-ultimate.ps1" -UltimateSource $UltimateSource -JavaBin $JavaBin -NeoForgeTarget 'build/moddev/artifacts/neoforge-21.11.48.jar'
        [IO.Directory]::Move($stage, $prismTarget)
        Write-Output $prismTarget
    }
    Write-Output $zip
} finally {
    try {
        if ($stage -and (Test-Path -LiteralPath $stage)) {
            $stagePath = (Resolve-Path -LiteralPath $stage).Path
            $stageRoot = (Resolve-Path -LiteralPath $stageParent).Path
            if ((Split-Path $stagePath) -eq $stageRoot -and (Split-Path $stagePath -Leaf) -match '^sector17-stage-[0-9a-f]{32}$') {
                Remove-Item -LiteralPath $stagePath -Recurse -Force
            }
        }
    } finally { Pop-Location }
}

