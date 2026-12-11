# Second local test profile for multiplayer checks (squad, contacts, messenger).
# Runs a separate game folder (run-ysm-2) as another offline player, next to the usual run-ysm / Dev client.
# Uses the jar that prepareYsmClient / runYsmClient last copied to run-ysm\mods, so both clients run the same build.
#
#   1. Build and start the first client as usual (gradle runYsmClient, or prepareYsmClient + launch).
#   2. In another terminal: powershell -ExecutionPolicy Bypass -File tools\Start-SecondClient.ps1
#   3. First client: open a world, Esc > Open to LAN (pick a port, e.g. 25565).
#      Second client: Multiplayer > the LAN world, or Direct Connection > localhost:<port>.
param(
    [string]$Username = 'Dev2',
    [string]$GameDir = 'run-ysm-2'
)
$ErrorActionPreference = 'Stop'
$projectRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$jar = Join-Path $projectRoot 'run-ysm\mods\minecrafteft-test.jar'
if (!(Test-Path -LiteralPath $jar)) { throw "Build first (gradlew17.bat --offline prepareYsmClient): $jar not found" }
$gameRoot = Join-Path $projectRoot $GameDir
[IO.Directory]::CreateDirectory($gameRoot) | Out-Null

# Offline-mode UUID, the same one a LAN/offline server derives from the name: UUID v3 of "OfflinePlayer:<name>".
$md5 = [Security.Cryptography.MD5]::Create().ComputeHash([Text.Encoding]::UTF8.GetBytes("OfflinePlayer:$Username"))
$md5[6] = ($md5[6] -band 0x0f) -bor 0x30
$md5[8] = ($md5[8] -band 0x3f) -bor 0x80
$uuid = -join ($md5 | ForEach-Object { $_.ToString('x2') })

# First run only: start from the main profile's settings (language, key bindings, video).
$options = Join-Path $gameRoot 'options.txt'
$mainOptions = Join-Path $projectRoot 'run-ysm\options.txt'
if (!(Test-Path -LiteralPath $options) -and (Test-Path -LiteralPath $mainOptions)) { Copy-Item -LiteralPath $mainOptions -Destination $options }

Write-Output "Second profile: $Username ($uuid) in $gameRoot"
& (Join-Path $PSScriptRoot 'Start-YsmClient.ps1') -ModJar $jar -GameDir $GameDir -Username $Username -Uuid $uuid
exit $LASTEXITCODE
