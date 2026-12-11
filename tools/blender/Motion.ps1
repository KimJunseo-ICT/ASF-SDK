[CmdletBinding()]
param(
    [ValidateSet('create','render','export','still','blockbench')]
    [string]$Action='create',
    [string]$Scene,
    [string]$Blender='C:\Program Files\Blender Foundation\Blender 5.3\blender.exe',
    [string]$Item='propital',
    [ValidateSet('classic','slim')]
    [string]$Arms='classic',
    [switch]$Grey,
    [int]$Frame=36
)
$ErrorActionPreference='Stop'
if (-not $Scene) {
    $Scene=Join-Path $PSScriptRoot '..\..\out\blender\Injector.blend'
}
if (-not (Test-Path -LiteralPath $Blender -PathType Leaf)) {
    throw "Blender executable not found at $Blender. Provide -Blender."
}
$scenePath=$ExecutionContext.SessionState.Path.GetUnresolvedProviderPathFromPSPath($Scene)
if ([IO.Path]::GetExtension($scenePath) -ne '.blend') { throw 'Use a .blend scene path.' }
$run=@('--background','--factory-startup','--disable-autoexec','--python-exit-code','1')
if ($Action -eq 'create') {
    if (Test-Path -LiteralPath $scenePath) { throw 'This scene already exists. Choose a new path with -Scene to preserve edits.' }
} else {
    if (-not (Test-Path -LiteralPath $scenePath -PathType Leaf)) { throw "Scene not found at $scenePath" }
    $run+=$scenePath
}
$run+=@('--python',(Join-Path $PSScriptRoot 'motion.py'),'--',$Action,$scenePath,'--item',$Item,'--arms',$Arms,'--frame',$Frame)
if ($Grey) { $run+='--grey' }
$previousResources=$env:BLENDER_USER_RESOURCES
try {
    $env:BLENDER_USER_RESOURCES=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..\..\build\blender-profile'))
    [IO.Directory]::CreateDirectory($env:BLENDER_USER_RESOURCES) | Out-Null
    & $Blender @run
    if ($LASTEXITCODE -ne 0) { throw "Blender exited with code $LASTEXITCODE" }
} finally {
    $env:BLENDER_USER_RESOURCES=$previousResources
}
