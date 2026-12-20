param(
    [Parameter(Mandatory)][string]$UltimateSource,
    [Parameter(Mandatory)][string]$NeoForgeTarget,
    [Parameter(Mandatory)][string]$JavaBin,
    [string]$AsmCache,
    [string]$ModsDirectory = (Join-Path (Split-Path $PSScriptRoot) 'mods')
)
$ErrorActionPreference = 'Stop'
$compat = Join-Path $PSScriptRoot 'ultimate-compat/prepare.py'
if (!(Test-Path -LiteralPath $compat -PathType Leaf)) {
    $compat = Join-Path (Split-Path $PSScriptRoot) 'tools/ultimate-compat/prepare.py'
}

$mods = (Resolve-Path -LiteralPath $ModsDirectory).Path
$output = Join-Path $mods 'scp-ultimate-1.2.6-neoforge-1.21.11-local.jar'
if (Test-Path -LiteralPath $output) { throw "Ultimate already exists at $output" }
$temporary = Join-Path $mods ('.ultimate-' + [guid]::NewGuid().ToString('N') + '.tmp')
$prepareArgs = @(
    $compat,
    (Resolve-Path -LiteralPath $UltimateSource).Path,
    (Resolve-Path -LiteralPath $NeoForgeTarget).Path,
    $temporary,
    '--java-bin',
    (Resolve-Path -LiteralPath $JavaBin).Path
)
if ($AsmCache) { $prepareArgs += '--asm-cache', (Resolve-Path -LiteralPath $AsmCache).Path }
try {
    & python @prepareArgs
    if ($LASTEXITCODE -ne 0) { throw "Ultimate compatibility tool exited with code $LASTEXITCODE" }
    [IO.File]::Move($temporary, $output)
    Write-Output $output
} finally {
    if (Test-Path -LiteralPath $temporary) { Remove-Item -LiteralPath $temporary }
}
