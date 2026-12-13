# Builds the Abyssal Gens resource pack: 28 skins each for the Omnitool's pickaxe, hoe and rod (one per tool upgrade tool).
# Original 16x16 pixel art, recoloured per theme. Run:  powershell -File resourcepack\build-pack.ps1
# Output: resourcepack\AscendingGens-Pack.zip and its SHA-1 (paste both into config.yml -> resource-pack).
# Your own art goes in resourcepack\custom\ (kept between builds) - see CUSTOM_ART_GUIDE.md.
param([string]$Root = $PSScriptRoot)
Add-Type -AssemblyName System.Drawing
Add-Type -AssemblyName System.IO.Compression
Add-Type -AssemblyName System.IO.Compression.FileSystem
$ErrorActionPreference = 'Stop'

# 2026-12-14: SUPERSEDED as a full build. resourcepack\pack now also holds the original 3D art made by the art\
# pipeline (armour, tools, assets, generators, companions, pets: art\**\*.py, see docs\VISUAL_OVERHAUL.md), and this
# script starts by deleting resourcepack\pack. Regenerate one part instead (e.g. java resourcepack\icons\BoardGen.java
# resourcepack\pack .) and re-zip with py resourcepack\zip-pack.py. To run the old full build anyway (it will delete
# that art; restore it with git), set $env:AG_LEGACY_FULL_BUILD = '1'.
if ($env:AG_LEGACY_FULL_BUILD -ne '1') {
    throw 'build-pack.ps1 would delete the 3D art in resourcepack\pack; regenerate single parts instead (see the note at the top).'
}

# ---------------------------------------------------------------- shapes
# . = clear  O = outline  A/B/C = head light/mid/dark  H/D = handle light/dark  G = accent  L = fishing line
$pickaxe = @(
'................',
'....OOOOOO......',
'...OAAABBBOO....',
'....OOOCCCBBO...',
'..........OCBO..',
'.........OHOCBO.',
'........OHDOOBO.',
'.......OHDO.OBO.',
'......OHDO..OBO.',
'.....OGGO...OAO.',
'....OHDO....OAO.',
'...OHDO......O..',
'..OHDO..........',
'.OHDO...........',
'.OOO............',
'................')
$hoe = @(
'................',
'...OOOOOOOO.....',
'..OAAABBBBBO....',
'..OCCCOOOBBO....',
'...OOO..OHBO....',
'.......OHDOO....',
'......OHDO......',
'.....OGGO.......',
'....OHDO........',
'...OHDO.........',
'..OHDO..........',
'.OHDO...........',
'.ODO............',
'..O.............',
'................',
'................')
$rod = @(
'...........OO...',
'..........OAAO..',
'.........OABO.L.',
'........OABO..L.',
'.......OABO...L.',
'......OHDO....L.',
'.....OHDO.....L.',
'....OGGO......L.',
'...OGGGO......L.',
'...OHDO.......L.',
'..OHDO........L.',
'.OHDO........OAO',
'.ODO.........OBO',
'..O...........O.',
'................',
'................')

# ---------------------------------------------------------------- themes (same order as tools.yml)
$themes = @(
 @{id='driftwood'; A='C8A97E'; B='A07D55'; C='6E5236'; H='8B6A45'; D='5C4430'; O='2B1E14'; G='A07D55'},
 @{id='coral';     A='FFB3C8'; B='FF6F91'; C='C2416A'; H='E8D9C0'; D='B8A68A'; O='3A1420'; G='FF6F91'},
 @{id='kelp';      A='9BE37A'; B='4CAF50'; C='2E7D32'; H='6D8B3A'; D='445A22'; O='10240E'; G='9BE37A'},
 @{id='prismarine';A='A8F0E0'; B='4FC3B5'; C='2A8C84'; H='6D9F98'; D='3F6B66'; O='0E2A28'; G='A8F0E0'},
 @{id='pearl';     A='FFFFFF'; B='EADCF0'; C='BFA7C9'; H='D9C3A5'; D='A68C6D'; O='3A2E40'; G='F8BBD0'},
 @{id='glacier';   A='E8FBFF'; B='8FD8F5'; C='4FA3D1'; H='B0C8D8'; D='7896AA'; O='102838'; G='E8FBFF'},
 @{id='gilded';    A='FFF3A0'; B='FFD54F'; C='C79A1E'; H='2E6FA8'; D='1C4A73'; O='3A2A08'; G='4FC3F7'},
 @{id='amethyst';  A='E1B5FF'; B='B388FF'; C='7C4DFF'; H='4A3A6B'; D='2E2447'; O='1A0F2E'; G='E1B5FF'},
 @{id='magma';     A='FFD180'; B='FF6D00'; C='B33C00'; H='3B2A2A'; D='241818'; O='1A0A05'; G='FFD180'},
 @{id='leviathan'; A='7CFFF5'; B='00BFA5'; C='00695C'; H='263238'; D='11181C'; O='000000'; G='D500F9'}
)

# tools 11-28 (added with Tool Upgrades page 2-5): shades made from one main colour, a handle and an accent.
# gem = little accent gems on the head (the fancier tools).
function Shade([string]$hex, [double]$f) {
    $r = [Convert]::ToInt32($hex.Substring(0,2),16); $g = [Convert]::ToInt32($hex.Substring(2,2),16); $b = [Convert]::ToInt32($hex.Substring(4,2),16)
    if ($f -ge 0) { $r += (255 - $r) * $f; $g += (255 - $g) * $f; $b += (255 - $b) * $f }
    else { $r *= (1 + $f); $g *= (1 + $f); $b *= (1 + $f) }
    return ('{0:X2}{1:X2}{2:X2}' -f [int][math]::Round($r), [int][math]::Round($g), [int][math]::Round($b))
}
function New-Theme($id, $main, $handle, $accent, [bool]$gem) {
    return @{id=$id; A=(Shade $main 0.45); B=$main; C=(Shade $main -0.4); H=$handle; D=(Shade $handle -0.4);
             O=(Shade $main -0.85); G=$accent; gem=$gem}
}
$themes += @(
 (New-Theme 'sunken_bronze'  'B87333' '6D4C41' 'FFCC80' $false),
 (New-Theme 'barnacle'       '9E9D89' '5D6D5B' 'E0E0D0' $false),
 (New-Theme 'seafoam'        '7FEFD0' '8D9E8C' 'FFFFFF' $false),
 (New-Theme 'riptide'        '26C6DA' '37474F' 'B2EBF2' $false),
 (New-Theme 'moonlit'        'B0B8E0' '3F4A78' 'FFF9C4' $false),
 (New-Theme 'abyssal_iron'   '78909C' '263238' '4DD0E1' $false),
 (New-Theme 'sapphire'       '2962FF' 'B0BEC5' '82B1FF' $true),
 (New-Theme 'obsidian'       '5E35B1' '1A1026' 'EA80FC' $true),
 (New-Theme 'kraken_bone'    'E8E0D8' '4E342E' 'FF5252' $false),
 (New-Theme 'siren'          'F48FB1' 'F5E6D3' '18FFFF' $true),
 (New-Theme 'stormcaller'    '90A4AE' '37474F' 'FFEB3B' $true),
 (New-Theme 'frostbite'      '80D8FF' 'ECEFF1' 'FFFFFF' $true),
 (New-Theme 'hydrothermal'   'FF3D00' '212121' 'FFC400' $true),
 (New-Theme 'bioluminescent' '18FFFF' '102027' '76FF03' $true),
 (New-Theme 'atlantean'      'FFD740' '00838F' '00E5FF' $true),
 (New-Theme 'tidelord'       '00E676' 'FFD740' '00B0FF' $true),
 (New-Theme 'void_current'   '7C4DFF' '0D0221' 'FF4081' $true),
 (New-Theme 'eternal_abyss'  'D500F9' '000000' '00FFF0' $true)
)

# the head pixels (A/B/C) of a shape; for gem themes every third mid-tone head pixel becomes an accent gem
function Gem-Shape($shape) {
    $n = 0
    return @($shape | ForEach-Object {
        $chars = $_.ToCharArray()
        for ($i = 0; $i -lt $chars.Length; $i++) { if ($chars[$i] -ceq 'B') { $n++; if ($n % 3 -eq 0) { $chars[$i] = 'G' } } }
        -join $chars
    })
}

function Save-Texture($shape, $theme, $path, [bool]$noLine) {
    $bmp = New-Object System.Drawing.Bitmap 16, 16, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    for ($y = 0; $y -lt 16; $y++) {
        $row = $shape[$y].PadRight(16, '.')
        for ($x = 0; $x -lt 16; $x++) {
            $ch = [string]$row[$x]
            $hex = $null
            if ($ch -ceq 'L') { if (-not $noLine) { $hex = 'E0E0E0' } }
            elseif ($ch -ne '.') { $hex = $theme[$ch] }
            # the lure at the end of the line goes too when the rod is cast
            if ($noLine -and $y -ge 11 -and $x -ge 13) { $hex = $null }
            if ($hex) { $bmp.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(255,
                    [Convert]::ToInt32($hex.Substring(0,2),16), [Convert]::ToInt32($hex.Substring(2,2),16), [Convert]::ToInt32($hex.Substring(4,2),16))) }
            else { $bmp.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(0, 0, 0, 0)) }
        }
    }
    $bmp.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
}

function Write-Json($path, $text) {
    [IO.File]::WriteAllText($path, $text, (New-Object Text.UTF8Encoding $false))
}

# ---------------------------------------------------------------- build
$work = Join-Path $Root 'pack'
if (Test-Path $work) { Remove-Item -Recurse -Force $work }
$tex = Join-Path $work 'assets\abyssal\textures\item'
$mdl = Join-Path $work 'assets\abyssal\models\item'
$itm = Join-Path $work 'assets\abyssal\items'
New-Item -ItemType Directory -Force $tex, $mdl, $itm | Out-Null

# Works on 1.20.6 (format 32) up to the newest versions. Clients before 1.21.9 read pack_format/supported_formats;
# 1.21.9+ read min_format/max_format, so both are written. 1.21.4+ use assets/abyssal/items (item_model);
# 1.20.6-1.21.3 (formats 32-45) also load the "legacy" overlay: custom_model_data overrides on the vanilla tools.
Write-Json (Join-Path $work 'pack.mcmeta') ('{"pack":{"description":"AscendingGens - From Mortal to Divine","pack_format":32,"supported_formats":[32,99],"min_format":32,"max_format":99},' +
    '"overlays":{"entries":[{"formats":[32,45],"min_format":32,"max_format":45,"directory":"legacy"},' +
    '{"formats":[64,64],"min_format":64,"max_format":64,"directory":"chatfx_64"},' +
    '{"formats":[69,75],"min_format":69,"max_format":75,"directory":"chatfx_69"}]}}')

# Same number the plugin puts in custom_model_data (CustomModels.legacyId): Java String.hashCode -> 1,000,000-8,999,999
function Legacy-Id([string]$s) {
    [long]$h = 0
    foreach ($ch in $s.ToCharArray()) {
        $h = ($h * 31 + [int]$ch) -band 0xFFFFFFFFL
    }
    if ($h -ge 0x80000000L) { $h -= 0x100000000L }
    return (([long]$h -band 0x7FFFFFFFL) % 8000000) + 1000000
}
# every model the plugin can ask for: key (item_model), model path, cast model (rods only)
$legacy = New-Object System.Collections.ArrayList

$tools = @(@{key='pickaxe'; shape=$pickaxe}, @{key='hoe'; shape=$hoe}, @{key='rod'; shape=$rod})
foreach ($tool in $tools) {
    foreach ($t in $themes) {
        $name = "$($t.id)_$($tool.key)"
        $shape = if ($t.gem) { Gem-Shape $tool.shape } else { $tool.shape }
        Save-Texture $shape $t (Join-Path $tex "$name.png") $false
        if ($tool.key -eq 'rod') {
            Save-Texture $shape $t (Join-Path $tex "${name}_cast.png") $true
            Write-Json (Join-Path $mdl "$name.json") "{`"parent`":`"minecraft:item/handheld_rod`",`"textures`":{`"layer0`":`"abyssal:item/$name`"}}"
            Write-Json (Join-Path $mdl "${name}_cast.json") "{`"parent`":`"minecraft:item/handheld_rod`",`"textures`":{`"layer0`":`"abyssal:item/${name}_cast`"}}"
            Write-Json (Join-Path $itm "$name.json") ("{`"model`":{`"type`":`"minecraft:condition`",`"property`":`"minecraft:fishing_rod/cast`"," +
                "`"on_true`":{`"type`":`"minecraft:model`",`"model`":`"abyssal:item/${name}_cast`"}," +
                "`"on_false`":{`"type`":`"minecraft:model`",`"model`":`"abyssal:item/$name`"}}}")
            [void]$legacy.Add(@{key="abyssal:$name"; model="abyssal:item/$name"; cast="abyssal:item/${name}_cast"})
        } else {
            Write-Json (Join-Path $mdl "$name.json") "{`"parent`":`"minecraft:item/handheld`",`"textures`":{`"layer0`":`"abyssal:item/$name`"}}"
            Write-Json (Join-Path $itm "$name.json") "{`"model`":{`"type`":`"minecraft:model`",`"model`":`"abyssal:item/$name`"}}"
            [void]$legacy.Add(@{key="abyssal:$name"; model="abyssal:item/$name"; cast=$null})
        }
    }
}

# ---------------------------------------------------------------- 18D: the Christmas Case chest (abyssal:christmas_case)
# A 3D present-chest: red body and lid with gold trim and snowflakes, a green ribbon both ways, a bow on top and
# gold corners. Shown by the plugin as an ItemDisplay at the case warp. Texture: 64x64, four 32x32 parts.
function Hex-Color([string]$hex) {
    return [System.Drawing.Color]::FromArgb(255, [Convert]::ToInt32($hex.Substring(0,2),16), [Convert]::ToInt32($hex.Substring(2,2),16), [Convert]::ToInt32($hex.Substring(4,2),16))
}
function Draw-Snowflake($bmp, [int]$cx, [int]$cy, [int]$r, $col) {
    for ($i = -$r; $i -le $r; $i++) {
        $bmp.SetPixel($cx + $i, $cy, $col); $bmp.SetPixel($cx, $cy + $i, $col)
        if ([math]::Abs($i) -le [int]($r * 0.7)) { $bmp.SetPixel($cx + $i, $cy + $i, $col); $bmp.SetPixel($cx + $i, $cy - $i, $col) }
    }
}
$case = New-Object System.Drawing.Bitmap 64, 64, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$red = Hex-Color 'C62828'; $redDark = Hex-Color '8E1B1B'; $redLight = Hex-Color 'E53935'
$gold = Hex-Color 'FFD54F'; $goldDark = Hex-Color 'C79A1E'; $goldLight = Hex-Color 'FFF59D'
$green = Hex-Color '2E7D32'; $greenLight = Hex-Color '66BB6A'; $greenDark = Hex-Color '1B5E20'
$white = Hex-Color 'FFFFFF'; $snow = Hex-Color 'E3F2FD'
for ($y = 0; $y -lt 64; $y++) {
    for ($x = 0; $x -lt 64; $x++) {
        $lx = $x % 32; $ly = $y % 32
        $edge = [math]::Min([math]::Min($lx, 31 - $lx), [math]::Min($ly, 31 - $ly))
        if ($x -lt 32 -and $y -lt 32) {          # body side: red planks, gold frame
            $c = if ($lx % 8 -eq 0) { $redDark } elseif ((($lx + $ly) % 13) -eq 0) { $redLight } else { $red }
            if ($edge -le 2) { $c = if ($edge -eq 0) { $goldDark } else { $gold } }
        } elseif ($y -lt 32) {                     # lid top: red, gold frame
            $c = if ((($lx * 3 + $ly) % 11) -eq 0) { $redLight } else { $red }
            if ($edge -le 2) { $c = if ($edge -eq 0) { $goldDark } else { $gold } }
        } elseif ($x -lt 32) {                     # ribbon: green with a light stripe and gold edges
            $c = if ($lx -le 2 -or $lx -ge 29) { $gold } elseif ($lx -ge 14 -and $lx -le 17) { $greenLight } elseif ($lx % 6 -eq 0) { $greenDark } else { $green }
        } else {                                   # gold: diagonal shine
            $d = ($lx + $ly) % 10
            $c = if ($d -le 1) { $goldLight } elseif ($d -ge 8) { $goldDark } else { $gold }
        }
        $case.SetPixel($x, $y, $c)
    }
}
foreach ($p in @(@(8, 9), @(23, 8), @(9, 23), @(22, 22), @(16, 15))) { Draw-Snowflake $case $p[0] $p[1] 3 $white }
Draw-Snowflake $case 48 16 9 $white
foreach ($p in @(@(38, 6), @(58, 26), @(38, 26), @(58, 6))) { Draw-Snowflake $case $p[0] $p[1] 2 $snow }
$case.Save((Join-Path $tex 'christmas_case.png'), [System.Drawing.Imaging.ImageFormat]::Png)
$case.Dispose()
$A = '[0,0,8,8]'; $B = '[8,0,16,8]'; $C = '[0,8,8,16]'; $D = '[8,8,16,16]'
function Faces([string]$side, [string]$top) {
    return "{`"north`":{`"uv`":$side,`"texture`":`"#case`"},`"south`":{`"uv`":$side,`"texture`":`"#case`"},`"east`":{`"uv`":$side,`"texture`":`"#case`"},`"west`":{`"uv`":$side,`"texture`":`"#case`"},`"up`":{`"uv`":$top,`"texture`":`"#case`"},`"down`":{`"uv`":$side,`"texture`":`"#case`"}}"
}
$els = @(
    "{`"from`":[1,0,1],`"to`":[15,10,15],`"faces`":$(Faces $A $A)}",
    "{`"from`":[0.5,10,0.5],`"to`":[15.5,14,15.5],`"faces`":$(Faces '[0,0,8,2.5]' $B)}",
    "{`"from`":[6.5,0.01,0.4],`"to`":[9.5,14.2,15.6],`"faces`":$(Faces $C $C)}",
    "{`"from`":[0.4,0.01,6.5],`"to`":[15.6,14.2,9.5],`"faces`":$(Faces $C $C)}",
    "{`"from`":[4.5,14.2,7],`"to`":[11.5,16.5,9],`"rotation`":{`"origin`":[8,15,8],`"axis`":`"y`",`"angle`":45},`"faces`":$(Faces $C $C)}",
    "{`"from`":[4.5,14.2,7],`"to`":[11.5,16.5,9],`"rotation`":{`"origin`":[8,15,8],`"axis`":`"y`",`"angle`":-45},`"faces`":$(Faces $C $C)}",
    "{`"from`":[7,14.2,7],`"to`":[9,17,9],`"faces`":$(Faces $D $D)}",
    "{`"from`":[0.8,0,0.8],`"to`":[2.2,10.2,2.2],`"faces`":$(Faces $D $D)}",
    "{`"from`":[13.8,0,0.8],`"to`":[15.2,10.2,2.2],`"faces`":$(Faces $D $D)}",
    "{`"from`":[0.8,0,13.8],`"to`":[2.2,10.2,15.2],`"faces`":$(Faces $D $D)}",
    "{`"from`":[13.8,0,13.8],`"to`":[15.2,10.2,15.2],`"faces`":$(Faces $D $D)}"
)
$display = '"display":{"gui":{"rotation":[30,225,0],"scale":[0.625,0.625,0.625]},"ground":{"translation":[0,3,0],"scale":[0.25,0.25,0.25]},' +
    '"fixed":{"scale":[0.5,0.5,0.5]},"thirdperson_righthand":{"rotation":[75,45,0],"translation":[0,2.5,0],"scale":[0.375,0.375,0.375]},' +
    '"firstperson_righthand":{"rotation":[0,45,0],"scale":[0.4,0.4,0.4]},"head":{"translation":[0,14,0],"scale":[1,1,1]}}'
Write-Json (Join-Path $mdl 'christmas_case.json') ("{`"textures`":{`"case`":`"abyssal:item/christmas_case`",`"particle`":`"abyssal:item/christmas_case`"}," +
    $display + ",`"elements`":[" + ($els -join ',') + "]}")
Write-Json (Join-Path $itm 'christmas_case.json') '{"model":{"type":"minecraft:model","model":"abyssal:item/christmas_case"}}'
[void]$legacy.Add(@{key='abyssal:christmas_case'; model='abyssal:item/christmas_case'; cast=$null})
"Christmas Case chest model: abyssal:christmas_case"

# ---------------------------------------------------------------- 18E: a symbol for each of the 10 cosmetic sets
# abyssal:set_<key>, 16x16 pixel art from the maps below ('.' = clear), with a dark outline added round the edge.
# The plugin shows them on paper in the Case, /cosmetics and the Cosmetic AH.
function Set-Icon([string]$name, [string[]]$rows, [hashtable]$pal, [string]$outline) {
    $bmp = New-Object System.Drawing.Bitmap 16, 16, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $filled = New-Object 'bool[,]' 16, 16
    for ($y = 0; $y -lt [math]::Min(16, $rows.Count); $y++) {
        $row = $rows[$y].PadRight(16, '.')
        for ($x = 0; $x -lt 16; $x++) {
            $ch = [string]$row[$x]
            if ($ch -eq '.' -or -not $pal.ContainsKey($ch)) { continue }
            $bmp.SetPixel($x, $y, (Hex-Color $pal[$ch])); $filled[$x, $y] = $true
        }
    }
    $o = Hex-Color $outline
    for ($y = 0; $y -lt 16; $y++) {
        for ($x = 0; $x -lt 16; $x++) {
            if ($filled[$x, $y]) { continue }
            $near = ($x -gt 0 -and $filled[($x - 1), $y]) -or ($x -lt 15 -and $filled[($x + 1), $y]) -or
                    ($y -gt 0 -and $filled[$x, ($y - 1)]) -or ($y -lt 15 -and $filled[$x, ($y + 1)])
            if ($near) { $bmp.SetPixel($x, $y, $o) }
        }
    }
    $bmp.Save((Join-Path $tex "$name.png"), [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
    Write-Json (Join-Path $mdl "$name.json") "{`"parent`":`"minecraft:item/generated`",`"textures`":{`"layer0`":`"abyssal:item/$name`"}}"
    Write-Json (Join-Path $itm "$name.json") "{`"model`":{`"type`":`"minecraft:model`",`"model`":`"abyssal:item/$name`"}}"
    [void]$legacy.Add(@{key="abyssal:$name"; model="abyssal:item/$name"; cast=$null})
}
Set-Icon 'set_yellow' @(                      # a star
    '................', '.......hh.......', '.......hY.......', '......hYYd......', '......hYYd......',
    '.hhhhhYYYYddddd.', '..hYYYYYYYYYYd..', '...hYYYYYYYYd...', '....hYYYYYYd....', '....hYYYYYYd....',
    '...hYYYYYYYYd...', '...hYYd..hYYd...', '..hYd......hYd..', '..hd........dd..') @{h='FFF59D'; Y='FFE600'; d='FFB300'} '7A5200'
Set-Icon 'set_green' @(                       # a plus
    '................', '................', '......hhhd......', '......hGGd......', '......hGGd......', '......hGGd......',
    '..hhhhhhhhhhhd..', '..hGGGGwGGGGGd..', '..hGGGGGGGGGGd..', '..dddddddddddd..',
    '......hGGd......', '......hGGd......', '......hGGd......', '......dddd......') @{h='B9F6CA'; G='00E676'; d='00A152'; w='FFFFFF'} '004D25'
Set-Icon 'set_blue' @(                        # a gem
    '................', '................', '.......hd.......', '......hBBd......', '.....hBBBBd.....', '....hBwBBBBd....',
    '...hBwBBBBBBd...', '..hBwBBBBBBBBd..', '..hBBBBBBBBBBd..', '...dBBBBBBBBd...', '....dBBBBBBd....',
    '.....dBBBBd.....', '......dBBd......', '.......dd.......') @{h='80D8FF'; B='2979FF'; d='0026CA'; w='FFFFFF'} '001064'
Set-Icon 'set_pink' @(                        # a heart
    '................', '................', '................', '...hhh....hhh...', '..hPPPd..hPPPd..', '.hPwPPPPPPPPPPd.',
    '.hPwPPPPPPPPPPd.', '.hPPPPPPPPPPPPd.', '..hPPPPPPPPPPd..', '...hPPPPPPPPd...', '....hPPPPPPd....',
    '.....hPPPPd.....', '......hPPd......', '.......dd.......') @{h='FFB3EC'; P='FF4FD8'; d='C2185B'; w='FFFFFF'} '6A0F3F'
Set-Icon 'set_black' @(                       # a moon with stars
    '................', '......hhhh......', '....hhKKd.......', '...hKKKd........', '..hKKKd.....w...', '..hKKd..........',
    '.hKKKd..........', '.hKKKd......w...', '.hKKKd..........', '.hKKKKd.........', '..hKKKKKd.......',
    '...hKKKKKKKdd...', '....ddKKKKKd....', '......dddd......') @{h='8C8C8C'; K='2B2B2B'; d='0A0A0A'; w='FFFFFF'} '5E5E5E'
Set-Icon 'set_gingerbread' @(                 # a gingerbread man
    '................', '......hCCd......', '.....hCCCCd.....', '.....CwCCwC.....', '.....hCwwCd.....', '......dCCd......',
    '..hCCCCCCCCCCd..', '.hwCCCCrCCCCwd..', '..dd.hCCCCd.dd..', '.....hCrCCd.....', '.....hCCCCd.....',
    '....hCCddCCd....', '....hCd..hCd....', '...hwCd..hCwd...', '...ddd....ddd...') @{h='C47A48'; C='A0522D'; d='6D3A1E'; w='FFFFFF'; r='D50000'} '3E2010'
Set-Icon 'set_candy_cane' @(                  # a candy cane
    '................', '......wRRw......', '.....RwwRRw.....', '....wR....wR....', '....Rw....Rw....', '....d.....wR....',
    '..........Rw....', '..........wR....', '..........Rw....', '..........wR....', '..........Rw....',
    '..........wR....', '..........Rw....', '..........wR....', '..........dd....') @{R='FF1744'; w='FFFFFF'; d='B71C1C'} '6B0000'
Set-Icon 'set_frostbite' @(                   # a snowflake
    '................', '.......F........', '..F...wFw...F...', '...F...F...F....', '....F..F..F.....', '.....F.F.F......',
    '..w...FFF...w...', '.FFFFFFwFFFFFF..', '..w...FFF...w...', '.....F.F.F......', '....F..F..F.....',
    '...F...F...F....', '..F...wFw...F...', '.......F........') @{F='4FC3F7'; w='FFFFFF'} '01579B'
Set-Icon 'set_holly' @(                       # holly leaves and berries
    '................', '................', '................', '......hR.hR.....', '......RR.RR.....', '.......hR.......',
    '..l....RR....l..', '..lGl..dd..lGl..', '.lGGGl.dd.lGGGl.', '..GGGGlddlGGGG..', '.lGGGGGddGGGGGl.',
    '..lGGGG..GGGGl..', '...lGGl..lGGl...', '....ll....ll....') @{h='FF8A80'; R='D50000'; l='66BB6A'; G='2E7D32'; d='1B5E20'} '0B2E0F'
$aurora = New-Object 'System.Collections.Generic.List[string]'
for ($y = 0; $y -lt 16; $y++) {
    $row = ''
    for ($x = 0; $x -lt 16; $x++) {
        $y0 = 4 + [int][math]::Round(2 * [math]::Sin(($x + 1) / 2.2))
        $c = '.'
        if ($x -ge 1 -and $x -le 14) {
            $k = $y - $y0
            if ($k -ge 0 -and $k -le 1) { $c = 'P' } elseif ($k -ge 2 -and $k -le 3) { $c = 'A' } elseif ($k -ge 4 -and $k -le 5) { $c = 'G' }
        }
        $row += $c
    }
    $aurora.Add($row)
}
foreach ($s in @(@(2, 1), @(12, 1), @(7, 13), @(2, 13), @(13, 14))) {   # stars
    $r = $aurora[$s[1]].ToCharArray(); if ($r[$s[0]] -eq '.') { $r[$s[0]] = 'w' }; $aurora[$s[1]] = -join $r
}
Set-Icon 'set_northern_lights' $aurora.ToArray() @{P='D500F9'; A='00E5FF'; G='00E676'; w='FFFFFF'} '1A0B3D'
"Set symbols: 10 (abyssal:set_<key>)"

# ---------------------------------------------------------------- 18H/18I: Christmas Omnitool skins (case prizes)
# abyssal:xmas_<key>: detailed 3D models made of many small boxes, all in resourcepack\xmas3d.ps1.
. (Join-Path $Root 'xmas3d.ps1')

# ---------------------------------------------------------------- 18K: animated chat (text shader overlays)
. (Join-Path $Root 'chatfx.ps1')

# ---------------------------------------------------------------- 18L: Atlantic armor (120 sets, 3D hats)
# abyssal:atl_<theme>_<tier>_hat (the helmet), _chestplate/_leggings/_boots icons and the armor textures
# (equipment abyssal:atl_<theme>_<tier>), all generated by resourcepack\atlantis\AtlantisGen.java (needs JDK 22+).
$atlJava = Join-Path $env:USERPROFILE '.jdks\openjdk-26.0.1\bin\java.exe'
if (-not (Test-Path $atlJava)) { $atlJava = 'java' }
& $atlJava (Join-Path $Root 'atlantis\AtlantisGen.java') $work $Root
if ($LASTEXITCODE -ne 0) { throw 'AtlantisGen failed' }

# ---------------------------------------------------------------- 19B: enchant / perk / ability icons + perk-roll pieces
# abyssal:ench_<id>, perk_<id>, ability_<id>, perkui_<name>: 32x32 pixel art drawn by resourcepack\icons\IconGen.java from
# the plugin's enchants.yml and perks.yml (so new enchants get an icon too).
& $atlJava (Join-Path $Root 'icons\IconGen.java') $work (Split-Path $Root -Parent)
if ($LASTEXITCODE -ne 0) { throw 'IconGen failed' }

# ---------------------------------------------------------------- 43: zone selector icons
# abyssal:zone/<ore|crop|fish>/<tier id>_<locked|open|selected>: an Atlantis water tile per tier, the tier's own item
# (its vanilla model, drawn by the player's game) and a rim for the state, from resourcepack\icons\ZoneGen.java.
# Also rewrites src\main\resources\zone-icons.yml, so build the plugin jar AFTER this.
& $atlJava (Join-Path $Root 'icons\ZoneGen.java') $work (Split-Path $Root -Parent)
if ($LASTEXITCODE -ne 0) { throw 'ZoneGen failed' }

# ---------------------------------------------------------------- 44: textured menus
# A full Atlantis background (frame, title banner, slot sockets, inventory part) for the Perks, Enchants, compass, Pets,
# Rings and Selector menus: one glyph each in the font abyssal:gui, from resourcepack\icons\GuiGen.java.
# Also rewrites src\main\resources\gui-skins.yml (skin -> glyph), so build the plugin jar AFTER this.
& $atlJava (Join-Path $Root 'icons\GuiGen.java') $work (Split-Path $Root -Parent)
if ($LASTEXITCODE -ne 0) { throw 'GuiGen failed' }

# ---------------------------------------------------------------- 45: textured sidebar
# The big animated "ABYSSAL GENS" bubble-letter logo (the sidebar title) and a gold-framed tablet sliced into one glyph
# per line, plus a divider rule, a header plaque and the bottom edge: font abyssal:board, from resourcepack\icons\BoardGen.java.
# Also rewrites src\main\resources\board-skin.yml, so build the plugin jar AFTER this.
& $atlJava (Join-Path $Root 'icons\BoardGen.java') $work (Split-Path $Root -Parent)
if ($LASTEXITCODE -ne 0) { throw 'BoardGen failed' }

# ---------------------------------------------------------------- 20B: 3D pets, egg icons, the 3D Dragon Egg
# abyssal:pet/<id> (3D follower model), pet/<id>_icon (menu picture), egg/<id> (+ _locked) and abyssal:dragon_egg,
# all voxel art from resourcepack\pets\PetGen.java (looks in Designs.java) for every pet and egg in pets.yml.
# Also rewrites src\main\resources\pet-looks.yml (how each pet moves), so build the plugin jar AFTER this.
& $atlJava (Join-Path $Root 'pets\PetGen.java') $work $Root
if ($LASTEXITCODE -ne 0) { throw 'PetGen failed' }

# ---------------------------------------------------------------- 41: 3D tools, one model per upgrade level
# abyssal:tool3d/<theme>_<pickaxe|hoe|rod>_<1-5> (rods also _cast): voxel models from resourcepack\pets\ToolGen.java.
# Each tool skin covers 5 upgrade levels and every level has its own, stronger look.
# Also rewrites src\main\resources\tool-looks.yml (which skins have them), so build the plugin jar AFTER this.
& $atlJava (Join-Path $Root 'pets\ToolGen.java') $work $Root
if ($LASTEXITCODE -ne 0) { throw 'ToolGen failed' }
$t3d = Join-Path $work 'tool3d-legacy.txt'
foreach ($line in [IO.File]::ReadAllLines($t3d)) {
    if (-not $line) { continue }
    $p = $line.Split('|')
    [void]$legacy.Add(@{key=$p[0]; model=$p[1]; cast=$(if ($p[2]) { $p[2] } else { $null })})
}
Remove-Item $t3d

# ---------------------------------------------------------------- your own art (resourcepack\custom\, never deleted)
# custom\tools\     pickaxe_11.png, hoe_3.png, rod_12.png (+ rod_12_cast.png)  -> tool skin #N of that mode
# custom\enchants\  <enchant id>.png                                          -> that enchant's menu picture
# custom\pets\      <pet id>.png (flat)  or  <pet id>.json + its textures (Blockbench Java model) -> that pet
# custom\assets\    copied into the pack as-is (advanced: sounds, fonts, anything)
# Also writes resourcepack\custom-models.yml: copy it to plugins\AbyssalGens\ on the server.
$custom = Join-Path $Root 'custom'
foreach ($sub in 'tools', 'enchants', 'pets', 'assets') { New-Item -ItemType Directory -Force (Join-Path $custom $sub) | Out-Null }
$yml = @{ tools = @{}; enchants = @{}; pets = @{} }

function Add-Custom($cat, $parent) {
    $src = Join-Path $custom $cat
    $texDir = Join-Path $tex $cat; $mdlDir = Join-Path $mdl $cat; $itmDir = Join-Path $itm $cat
    New-Item -ItemType Directory -Force $texDir, $mdlDir, $itmDir | Out-Null
    $models = @{}   # name -> model id
    $usedTex = @{}
    # Blockbench / hand-made 3D models: point their textures at this pack
    foreach ($j in Get-ChildItem $src -Filter *.json -File) {
        $name = $j.BaseName.ToLower()
        $obj = Get-Content $j.FullName -Raw | ConvertFrom-Json
        if ($obj.textures) {
            foreach ($p in @($obj.textures.PSObject.Properties)) {
                $leaf = ($p.Value -split '[/:]')[-1].ToLower()
                $usedTex[$leaf] = $true
                $p.Value = "abyssal:item/$cat/$leaf"
            }
        }
        Write-Json (Join-Path $mdlDir "$name.json") ($obj | ConvertTo-Json -Depth 30 -Compress)
        Write-Json (Join-Path $itmDir "$name.json") "{`"model`":{`"type`":`"minecraft:model`",`"model`":`"abyssal:item/$cat/$name`"}}"
        $models[$name] = "abyssal:$cat/$name"
        [void]$legacy.Add(@{key="abyssal:$cat/$name"; model="abyssal:item/$cat/$name"; cast=$null})
    }
    foreach ($png in Get-ChildItem $src -Filter *.png -File) {
        $name = $png.BaseName.ToLower()
        Copy-Item $png.FullName (Join-Path $texDir "$name.png") -Force
        if ($models.ContainsKey($name) -or $usedTex.ContainsKey($name) -or $name.EndsWith('_cast')) { continue }
        Write-Json (Join-Path $mdlDir "$name.json") "{`"parent`":`"$parent`",`"textures`":{`"layer0`":`"abyssal:item/$cat/$name`"}}"
        $cast = Join-Path $src "${name}_cast.png"
        if ($cat -eq 'tools' -and $name.StartsWith('rod')) {
            $castTex = if (Test-Path $cast) { "${name}_cast" } else { $name }
            Write-Json (Join-Path $mdlDir "${name}_cast.json") "{`"parent`":`"minecraft:item/handheld_rod`",`"textures`":{`"layer0`":`"abyssal:item/$cat/$castTex`"}}"
            Write-Json (Join-Path $mdlDir "$name.json") "{`"parent`":`"minecraft:item/handheld_rod`",`"textures`":{`"layer0`":`"abyssal:item/$cat/$name`"}}"
            Write-Json (Join-Path $itmDir "$name.json") ("{`"model`":{`"type`":`"minecraft:condition`",`"property`":`"minecraft:fishing_rod/cast`"," +
                "`"on_true`":{`"type`":`"minecraft:model`",`"model`":`"abyssal:item/$cat/${name}_cast`"}," +
                "`"on_false`":{`"type`":`"minecraft:model`",`"model`":`"abyssal:item/$cat/$name`"}}}")
            [void]$legacy.Add(@{key="abyssal:$cat/$name"; model="abyssal:item/$cat/$name"; cast="abyssal:item/$cat/${name}_cast"})
        } else {
            Write-Json (Join-Path $itmDir "$name.json") "{`"model`":{`"type`":`"minecraft:model`",`"model`":`"abyssal:item/$cat/$name`"}}"
            [void]$legacy.Add(@{key="abyssal:$cat/$name"; model="abyssal:item/$cat/$name"; cast=$null})
        }
        $models[$name] = "abyssal:$cat/$name"
    }
    return $models
}

foreach ($kv in (Add-Custom 'tools' 'minecraft:item/handheld').GetEnumerator()) {
    if ($kv.Key -match '^(pickaxe|hoe|rod)_(\d+)$') {
        if (-not $yml.tools.ContainsKey($Matches[1])) { $yml.tools[$Matches[1]] = @{} }
        $yml.tools[$Matches[1]][[int]$Matches[2]] = $kv.Value
    } else { Write-Warning "custom\tools\$($kv.Key): name it pickaxe_N, hoe_N or rod_N (N = tool number 1-28)" }
}
foreach ($kv in (Add-Custom 'enchants' 'minecraft:item/generated').GetEnumerator()) { $yml.enchants[$kv.Key] = $kv.Value }
foreach ($kv in (Add-Custom 'pets' 'minecraft:item/generated').GetEnumerator()) { $yml.pets[$kv.Key] = $kv.Value }
if ((Get-ChildItem (Join-Path $custom 'assets') -Force | Measure-Object).Count -gt 0) {
    Copy-Item (Join-Path $custom 'assets\*') (Join-Path $work 'assets') -Recurse -Force
}

$lines = @('# Made by resourcepack\build-pack.ps1 from resourcepack\custom\. Copy to plugins\AbyssalGens\ and /abyss reload.',
           '# Only used while config.yml resource-pack.enabled is true.')
$lines += 'tools:'
foreach ($m in ($yml.tools.Keys | Sort-Object)) {
    $lines += "  ${m}:"
    foreach ($n in ($yml.tools[$m].Keys | Sort-Object)) { $lines += "    ${n}: `"$($yml.tools[$m][$n])`"" }
}
foreach ($cat in 'enchants', 'pets') {
    $lines += "${cat}:"
    foreach ($k in ($yml[$cat].Keys | Sort-Object)) { $lines += "  ${k}: `"$($yml[$cat][$k])`"" }
}
[IO.File]::WriteAllLines((Join-Path $Root 'custom-models.yml'), $lines, (New-Object Text.UTF8Encoding $false))
"Custom art: $($yml.tools.Values | ForEach-Object { $_.Count } | Measure-Object -Sum | Select-Object -ExpandProperty Sum) tool skins, $($yml.enchants.Count) enchant icons, $($yml.pets.Count) pets"

# ---------------------------------------------------------------- legacy overlay (1.20.6 - 1.21.3)
# Those clients don't know item_model, so the plugin also sends custom_model_data = Legacy-Id(model key).
# Every vanilla tool the skins are built on gets the same override list (the numbers are unique, so any base works).
# Overrides match "custom_model_data >= N" and the LAST match wins, so they're sorted from low to high.
$entries = @($legacy | ForEach-Object { $_.id = Legacy-Id $_.key; $_ } | Sort-Object { $_.id })
$dupes = $entries | Group-Object { $_.id } | Where-Object Count -gt 1
foreach ($d in $dupes) { Write-Warning "Legacy id clash ($($d.Name)): $(($d.Group | ForEach-Object { $_.key }) -join ', ') - rename one" }
$legDir = Join-Path $work 'legacy\assets\minecraft\models\item'
New-Item -ItemType Directory -Force $legDir | Out-Null
$bases = @()
foreach ($metal in 'wooden', 'stone', 'iron', 'golden', 'diamond', 'netherite') {
    foreach ($kind in 'pickaxe', 'hoe') { $bases += @{name="${metal}_$kind"; parent='minecraft:item/handheld'} }
}
$bases += @{name='fishing_rod'; parent='minecraft:item/handheld_rod'}
$bases += @{name='paper'; parent='minecraft:item/generated'}   # 18D: the Christmas Case chest is shown on paper
foreach ($b in $bases) {
    $ov = New-Object System.Collections.ArrayList
    if ($b.name -eq 'fishing_rod') { [void]$ov.Add('{"predicate":{"cast":1},"model":"minecraft:item/fishing_rod_cast"}') }
    foreach ($e in $entries) {
        [void]$ov.Add("{`"predicate`":{`"custom_model_data`":$($e.id)},`"model`":`"$($e.model)`"}")
        if ($e.cast) { [void]$ov.Add("{`"predicate`":{`"custom_model_data`":$($e.id),`"cast`":1},`"model`":`"$($e.cast)`"}") }
    }
    Write-Json (Join-Path $legDir "$($b.name).json") ("{`"parent`":`"$($b.parent)`",`"textures`":{`"layer0`":`"minecraft:item/$($b.name)`"},`"overrides`":[" + ($ov -join ',') + "]}")
}
"Legacy (1.20.6-1.21.3): $($entries.Count) models on $($bases.Count) vanilla tools"

# pack icon: the Leviathan pickaxe, scaled up
$icon = [System.Drawing.Image]::FromFile((Join-Path $tex 'leviathan_pickaxe.png'))
$big = New-Object System.Drawing.Bitmap 128, 128
$g = [System.Drawing.Graphics]::FromImage($big)
$g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::NearestNeighbor
$g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::Half
$g.Clear([System.Drawing.Color]::FromArgb(255, 8, 20, 40))
$g.DrawImage($icon, 0, 0, 128, 128)
$g.Dispose(); $icon.Dispose()
$big.Save((Join-Path $work 'pack.png'), [System.Drawing.Imaging.ImageFormat]::Png); $big.Dispose()

$zip = Join-Path $Root 'AscendingGens-Pack.zip'
if (Test-Path $zip) { Remove-Item -Force $zip }
# Write entries by hand: Windows PowerShell's CreateFromDirectory stores "assets\..." with backslashes,
# which Minecraft can't read (every model shows as the purple/black missing texture).
$workFull = (Resolve-Path $work).Path.TrimEnd('\') + '\'
$archive = [System.IO.Compression.ZipFile]::Open($zip, [System.IO.Compression.ZipArchiveMode]::Create)
try {
    Get-ChildItem -Path $work -Recurse -File | Sort-Object FullName | ForEach-Object {
        $entryName = $_.FullName.Substring($workFull.Length).Replace('\', '/')
        [System.IO.Compression.ZipFileExtensions]::CreateEntryFromFile($archive, $_.FullName, $entryName,
            [System.IO.Compression.CompressionLevel]::Optimal) | Out-Null
    }
} finally { $archive.Dispose() }
$sha = (Get-FileHash $zip -Algorithm SHA1).Hash.ToLower()
Set-Content -Path (Join-Path $Root 'AscendingGens-Pack.sha1.txt') -Value $sha -Encoding ascii
"Built $zip"
"SHA-1: $sha"
