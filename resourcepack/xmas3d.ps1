# 18I: detailed 3D Christmas Omnitool skins. Dot-sourced by build-pack.ps1 (uses its $tex, $mdl, $itm, $legacy,
# Write-Json, Hex-Color and Shade).
#
# Each tool is built from lots of small boxes (Minecraft model elements). They're authored standing up (handle along +Y,
# front = +Z, centre x = 8) and then turned -45 degrees so they sit in the hand like a normal tool. Minecraft only lets an
# element turn round one axis, by -45/-22.5/0/22.5/45, so every angle here is a multiple of 22.5 (a box turned 67.5 is
# stored as a swapped box turned -22.5). That keeps the models loading on every client from 1.20.6 up.
# All three share one 64x64 palette texture (abyssal:item/xmas_palette): 8x8 cells, each a small shaded swatch.

$X3Inv = [System.Globalization.CultureInfo]::InvariantCulture

# ---------------------------------------------------------------- palette (name = colour, style)
$X3Cells = [ordered]@{
    candy_red = @('C8102E', 'gloss');     candy_white = @('F7F3F0', 'gloss');  candy_stripe = @('9E0B22', 'flat')
    gold = @('E8B730', 'metal');          gold_dark = @('A87A12', 'metal');    gold_light = @('FFE680', 'gloss')
    wood = @('9A6A3C', 'grain');          wood_dark = @('6B4524', 'grain');    leather = @('6A4226', 'stitch')
    fur = @('8B5A2B', 'fur');             fur_dark = @('5E3A1A', 'fur');       cream = @('E9D3A8', 'fur')
    antler = @('D9C29A', 'ridge');        antler_dark = @('A88B5E', 'ridge');  black = @('161616', 'gloss')
    white = @('FFFFFF', 'flat');          nose = @('F0141E', 'glow');          nose_dark = @('9E0B10', 'gloss')
    pink = @('F7B3C0', 'flat');           ribbon = @('1F8A3A', 'satin');       ribbon_dark = @('0F5A24', 'satin')
    holly = @('2E7D32', 'vein');          berry = @('D50000', 'gloss');        snow = @('F4FAFF', 'sparkle')
    lacquer = @('1B5E20', 'gloss');       wire = @('0B3D12', 'flat');          bulb_red = @('FF2A2A', 'glow')
    bulb_yellow = @('FFD600', 'glow');    bulb_blue = @('2979FF', 'glow');     bulb_green = @('00E676', 'glow')
    bulb_pink = @('FF4FD8', 'glow');      silver = @('C9D1D9', 'metal');       silver_dark = @('7D8790', 'metal')
    line = @('E8E8E8', 'flat');           ornament = @('D50032', 'glow');      cork = @('C49A6C', 'speckle')
    star = @('FFE14D', 'glow');           brow = @('3A2412', 'flat')
}
$X3Index = @{}
$x3n = 0
foreach ($key in $X3Cells.Keys) { $X3Index[$key] = $x3n; $x3n++ }

$x3rng = New-Object System.Random 1225
$x3pal = New-Object System.Drawing.Bitmap 64, 64, ([System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
foreach ($key in $X3Cells.Keys) {
    $ci = $X3Index[$key]; $ox = ($ci % 8) * 8; $oy = [math]::Floor($ci / 8) * 8
    $hex = $X3Cells[$key][0]; $style = $X3Cells[$key][1]
    for ($py = 0; $py -lt 8; $py++) {
        for ($px = 0; $px -lt 8; $px++) {
            $n = $x3rng.NextDouble() * 2 - 1
            switch ($style) {
                'gloss'   { $f = 0.22 - $py * 0.05 + $n * 0.03; if ($px + $py -le 2) { $f += 0.3 } }
                'glow'    { $d = [math]::Sqrt(($px - 2.5) * ($px - 2.5) + ($py - 2.5) * ($py - 2.5)); $f = 0.38 - $d * 0.09 + $n * 0.02 }
                'metal'   { $s = $px + $py; $f = $(if ($s -eq 4 -or $s -eq 5) { 0.45 } elseif ($s -eq 3 -or $s -eq 6) { 0.2 } else { -0.05 - $py * 0.02 }) + $n * 0.03 }
                'grain'   { $f = $n * 0.04; if ((($py + [int](1.5 * [math]::Sin($px * 0.9))) % 3) -eq 0) { $f -= 0.18 } }
                'fur'     { $f = $n * 0.12; if ($x3rng.NextDouble() -lt 0.15) { $f -= 0.2 } }
                'ridge'   { $f = $n * 0.06 + $(if ($px % 3 -eq 0) { -0.15 } elseif ($px % 3 -eq 1) { 0.08 } else { 0 }) }
                'stitch'  { $f = $n * 0.05; if ($py -eq 3 -and $px % 2 -eq 0) { $f = 0.35 }; if ($py -eq 4 -and $px % 2 -eq 1) { $f = -0.2 } }
                'satin'   { $f = 0.18 - [math]::Abs($py - 2.5) * 0.08 + $n * 0.02 }
                'vein'    { $f = $n * 0.05; if ($px -eq 3 -or $px -eq 4) { $f += 0.18 } }
                'sparkle' { $f = $n * 0.02; $r = $x3rng.NextDouble(); if ($r -lt 0.08) { $f = 1.0 } elseif ($r -lt 0.2) { $f = -0.07 } }
                'speckle' { $f = $n * 0.05; if ($x3rng.NextDouble() -lt 0.18) { $f = -0.3 } }
                default   { $f = $n * 0.03 }
            }
            $f = [math]::Max(-0.9, [math]::Min(1.0, $f))
            $x3pal.SetPixel($ox + $px, $oy + $py, (Hex-Color (Shade $hex $f)))
        }
    }
}
$x3pal.Save((Join-Path $tex 'xmas_palette.png'), [System.Drawing.Imaging.ImageFormat]::Png)
$x3pal.Dispose()

# ---------------------------------------------------------------- modelling helpers
function X3-New { $script:X3P = New-Object System.Collections.ArrayList }

function X3-Box([double]$cx, [double]$cy, [double]$cz, [double]$sx, [double]$sy, [double]$sz, [string]$cell,
                [double]$ang = 0, [string]$tag = '', [bool]$glob = $false) {
    if (-not $X3Index.ContainsKey($cell)) { throw "xmas3d: unknown palette cell '$cell'" }
    if ($sx -le 0.001 -or $sy -le 0.001 -or $sz -le 0.001) { return }
    [void]$script:X3P.Add(@{cx = $cx; cy = $cy; cz = $cz; sx = $sx; sy = $sy; sz = $sz; cell = $cell; ang = $ang; tag = $tag; glob = $glob})
}

function X3-Snap([double]$a) { return [math]::Round($a / 22.5) * 22.5 }

# a bar from (x1,y1) to (x2,y2): width w across it, depth d along z, centred at cz; its angle snaps to 22.5
function X3-Seg([double]$x1, [double]$y1, [double]$x2, [double]$y2, [double]$w, [double]$cz, [double]$d, [string]$cell,
                [double]$ext = 0, [string]$tag = '', [bool]$glob = $false) {
    $dx = $x2 - $x1; $dy = $y2 - $y1
    $len = [math]::Sqrt($dx * $dx + $dy * $dy) + 2 * $ext
    $ang = X3-Snap ([math]::Atan2($dy, $dx) * 180 / [math]::PI)
    X3-Box (($x1 + $x2) / 2) (($y1 + $y2) / 2) $cz $len $w $d $cell $ang $tag $glob
}

# a rounded bar: a core plus a wider-flatter and a narrower-deeper box, so it reads as round
function X3-Bar([double]$x1, [double]$y1, [double]$x2, [double]$y2, [double]$w, [double]$cz, [double]$d, [string]$cell,
                [double]$ext = 0, [string]$tag = '', [bool]$glob = $false) {
    X3-Seg $x1 $y1 $x2 $y2 $w $cz $d $cell $ext $tag $glob
    X3-Seg $x1 $y1 $x2 $y2 ($w * 1.2) $cz ($d * 0.6) $cell $ext $tag $glob
    X3-Seg $x1 $y1 $x2 $y2 ($w * 0.6) $cz ($d * 1.2) $cell $ext $tag $glob
}

# a box with bevelled edges (three boxes, each pulled in by r on two sides)
function X3-RBox([double]$cx, [double]$cy, [double]$cz, [double]$sx, [double]$sy, [double]$sz, [string]$cell,
                 [double]$ang = 0, [double]$r = 0.15, [string]$tag = '', [bool]$glob = $false) {
    X3-Box $cx $cy $cz $sx ($sy - 2 * $r) ($sz - 2 * $r) $cell $ang $tag $glob
    X3-Box $cx $cy $cz ($sx - 2 * $r) $sy ($sz - 2 * $r) $cell $ang $tag $glob
    X3-Box $cx $cy $cz ($sx - 2 * $r) ($sy - 2 * $r) $sz $cell $ang $tag $glob
}

# a round disc facing the viewer (axis along z)
function X3-Disc([double]$cx, [double]$cy, [double]$cz, [double]$dia, [double]$d, [string]$cell, [string]$tag = '', [bool]$glob = $false) {
    X3-Box $cx $cy $cz $dia ($dia * 0.45) $d $cell 0 $tag $glob
    X3-Box $cx $cy $cz ($dia * 0.45) $dia $d $cell 0 $tag $glob
    X3-Box $cx $cy $cz ($dia * 0.74) ($dia * 0.74) $d $cell 0 $tag $glob
}

# points on a circle at 11.25 + 22.5k degrees (k0..k1), so the chords between them are all multiples of 22.5
function X3-Arc([double]$ox, [double]$oy, [double]$r, [int]$k0, [int]$k1) {
    $pts = New-Object System.Collections.ArrayList
    for ($k = $k0; $k -le $k1; $k++) {
        $a = (11.25 + 22.5 * $k) * [math]::PI / 180
        [void]$pts.Add(@(($ox + $r * [math]::Cos($a)), ($oy + $r * [math]::Sin($a))))
    }
    return , $pts
}

# copies every part added since index $from, mirrored left-right round x = $mx
function X3-Mirror([int]$from, [double]$mx) {
    $n = $script:X3P.Count
    for ($j = $from; $j -lt $n; $j++) {
        $q = $script:X3P[$j].Clone()
        $q.cx = 2 * $mx - $q.cx
        $q.ang = -$q.ang
        [void]$script:X3P.Add($q)
    }
}

# local (standing up) -> model position once turned by $G degrees round (8,8)
function X3-L2G([double]$x, [double]$y, [double]$G = -45) {
    $c = [math]::Cos($G * [math]::PI / 180); $s = [math]::Sin($G * [math]::PI / 180)
    return @((8 + ($x - 8) * $c - ($y - 8) * $s), (8 + ($x - 8) * $s + ($y - 8) * $c))
}

# turns the parts into model elements. Returns how far the model reaches from the centre (to fit the inventory slot).
function X3-Emit([string]$file, [double]$G, [double]$k, [string]$display, [string]$skipTag) {
    $cg = [math]::Cos($G * [math]::PI / 180); $sg = [math]::Sin($G * [math]::PI / 180)
    $els = New-Object System.Collections.Generic.List[string]
    $maxDev = 0.0
    foreach ($p in $script:X3P) {
        if ($skipTag -and $p.tag -eq $skipTag) { continue }
        if ($p.glob) {
            $gx = 8 + $k * ($p.cx - 8); $gy = 8 + $k * ($p.cy - 8); $T = $p.ang
        } else {
            $rx = $p.cx - 8; $ry = $p.cy - 8
            $gx = 8 + $k * ($rx * $cg - $ry * $sg); $gy = 8 + $k * ($rx * $sg + $ry * $cg); $T = $p.ang + $G
        }
        $gz = 8 + $k * ($p.cz - 8)
        $sx = $p.sx * $k; $sy = $p.sy * $k; $sz = $p.sz * $k
        $T = X3-Snap $T
        while ($T -gt 45) { $T -= 90; $tmp = $sx; $sx = $sy; $sy = $tmp }
        while ($T -lt -45) { $T += 90; $tmp = $sx; $sx = $sy; $sy = $tmp }
        $rad = $T * [math]::PI / 180; $c = [math]::Cos($rad); $s = [math]::Sin($rad)
        foreach ($ux in @(-0.5, 0.5)) {
            foreach ($uy in @(-0.5, 0.5)) {
                $px = $gx + $ux * $sx * $c - $uy * $sy * $s
                $py = $gy + $ux * $sx * $s + $uy * $sy * $c
                $maxDev = [math]::Max($maxDev, [math]::Max([math]::Abs($px - 8), [math]::Abs($py - 8)))
            }
        }
        if (-not $file) { continue }
        $lo = @(($gx - $sx / 2), ($gy - $sy / 2), ($gz - $sz / 2))   # (not $t: PowerShell names ignore case, $T is the angle)
        $hi = @(($gx + $sx / 2), ($gy + $sy / 2), ($gz + $sz / 2))
        foreach ($v in ($lo + $hi)) { if ($v -lt -16 -or $v -gt 32) { throw "xmas3d: $file has an element outside -16..32" } }
        $ci = $X3Index[$p.cell]; $u = ($ci % 8) * 2; $w = [math]::Floor($ci / 8) * 2
        $face = [string]::Format($X3Inv, '{{"uv":[{0},{1},{2},{3}],"texture":"#t"}}', ($u + 0.25), ($w + 0.25), ($u + 1.75), ($w + 1.75))
        $el = [string]::Format($X3Inv, '{{"from":[{0:0.###},{1:0.###},{2:0.###}],"to":[{3:0.###},{4:0.###},{5:0.###}]',
                $lo[0], $lo[1], $lo[2], $hi[0], $hi[1], $hi[2])
        if ($T -ne 0) {
            $el += [string]::Format($X3Inv, ',"rotation":{{"angle":{0},"axis":"z","origin":[{1:0.###},{2:0.###},{3:0.###}]}}', $T, $gx, $gy, $gz)
        }
        $el += ',"faces":{"north":' + $face + ',"east":' + $face + ',"south":' + $face + ',"west":' + $face + ',"up":' + $face + ',"down":' + $face + '}}'
        $els.Add($el)
    }
    if ($file) {
        Write-Json (Join-Path $mdl "$file.json") ('{"textures":{"t":"abyssal:item/xmas_palette","particle":"abyssal:item/xmas_palette"},' +
            '"gui_light":"side","display":{' + $display + '},"elements":[' + ($els -join ',') + ']}')
        $script:X3Count = $els.Count
    }
    return $maxDev
}

# in the hand: the hoe and pickaxe a bit bigger than a normal tool, the rod like a normal rod
$X3Big = '"thirdperson_righthand":{"rotation":[0,-90,55],"translation":[0,4.5,0.5],"scale":[1.05,1.05,1.05]},' +
    '"thirdperson_lefthand":{"rotation":[0,90,-55],"translation":[0,4.5,0.5],"scale":[1.05,1.05,1.05]},' +
    '"firstperson_righthand":{"rotation":[0,-90,25],"translation":[1.13,3.6,1.13],"scale":[0.85,0.85,0.85]},' +
    '"firstperson_lefthand":{"rotation":[0,90,-25],"translation":[1.13,3.6,1.13],"scale":[0.85,0.85,0.85]}'
$X3Rod = '"thirdperson_righthand":{"rotation":[0,90,55],"translation":[0,4,2.5],"scale":[0.9,0.9,0.9]},' +
    '"thirdperson_lefthand":{"rotation":[0,-90,-55],"translation":[0,4,2.5],"scale":[0.9,0.9,0.9]},' +
    '"firstperson_righthand":{"rotation":[0,90,25],"translation":[0,1.6,0.8],"scale":[0.72,0.72,0.72]},' +
    '"firstperson_lefthand":{"rotation":[0,-90,-25],"translation":[0,1.6,0.8],"scale":[0.72,0.72,0.72]}'
$X3GuiRot = '[12,-20,0]'

# writes the model (and the cast model for a rod), the item definition and the old-client override
function X3-Write([string]$name, [string]$hand, [bool]$rod) {
    $dev = X3-Emit '' -45 1 '' ''
    $k = [math]::Min(1.0, 8.8 / $dev)
    $gs = [math]::Round([math]::Min(1.0, 7.4 / ($dev * $k)), 3)
    $disp = [string]::Format($X3Inv, '"gui":{{"rotation":{0},"translation":[0,0,0],"scale":[{1},{1},{1}]}},' +
        '"ground":{{"rotation":[0,0,0],"translation":[0,2,0],"scale":[0.45,0.45,0.45]}},' +
        '"fixed":{{"rotation":[0,180,0],"translation":[0,0,0],"scale":[{2},{2},{2}]}},' +
        '"head":{{"rotation":[0,180,0],"translation":[0,13,7],"scale":[1,1,1]}},', $X3GuiRot, $gs, [math]::Round($gs * 0.95, 3)) + $hand
    [void](X3-Emit $name -45 $k $disp '')
    $count = $script:X3Count
    if ($rod) {
        [void](X3-Emit "${name}_cast" -45 $k $disp 'line')
        Write-Json (Join-Path $itm "$name.json") ('{"model":{"type":"minecraft:condition","property":"minecraft:fishing_rod/cast",' +
            "`"on_true`":{`"type`":`"minecraft:model`",`"model`":`"abyssal:item/${name}_cast`"}," +
            "`"on_false`":{`"type`":`"minecraft:model`",`"model`":`"abyssal:item/$name`"}}}")
        [void]$legacy.Add(@{key = "abyssal:$name"; model = "abyssal:item/$name"; cast = "abyssal:item/${name}_cast"})
    } else {
        Write-Json (Join-Path $itm "$name.json") "{`"model`":{`"type`":`"minecraft:model`",`"model`":`"abyssal:item/$name`"}}"
        [void]$legacy.Add(@{key = "abyssal:$name"; model = "abyssal:item/$name"; cast = $null})
    }
    "  $name : $count elements (scale $([math]::Round($k, 2)), inventory $gs)"
}

# ================================================================ the Candy Cane Hoe
# A big striped candy cane (red, white, a thin dark pinstripe) whose hook is the blade, with a glossy shine, sugar
# sparkles, snow on top of the hook, a green satin bow with holly and berries, and a gold ferrule and pommel with a gem.
X3-New
$W = 2.3; $D = 2.3; $cx0 = 9.2
$hr = 2.5; $hox = $cx0 - $hr * [math]::Cos(11.25 * [math]::PI / 180); $hoy = 12.2
$hook = X3-Arc $hox $hoy $hr 0 9                       # 11.25 .. 213.75 degrees round the hook
$path = New-Object System.Collections.ArrayList        # x1, y1, x2, y2, overlap at the ends, 1 = straight shaft
[void]$path.Add(@($cx0, 0.6, $cx0, $hook[0][1], 0.0, 1))
for ($j = 0; $j -lt $hook.Count - 1; $j++) { [void]$path.Add(@($hook[$j][0], $hook[$j][1], $hook[$j + 1][0], $hook[$j + 1][1], 0.24, 0)) }
$hl = $hook[$hook.Count - 1]
[void]$path.Add(@($hl[0], $hl[1], $hl[0], ($hl[1] - 0.9), 0.24, 0))
$stripes = @(@(1.0, 'candy_red'), @(0.45, 'candy_white'), @(0.3, 'candy_stripe'), @(0.65, 'candy_white'))
$period = 2.4
$sDone = 0.0; $piece = 0
foreach ($sg in $path) {
    $x1 = $sg[0]; $y1 = $sg[1]; $x2 = $sg[2]; $y2 = $sg[3]; $ext = $sg[4]
    $L = [math]::Sqrt(($x2 - $x1) * ($x2 - $x1) + ($y2 - $y1) * ($y2 - $y1)); $ux = ($x2 - $x1) / $L; $uy = ($y2 - $y1) / $L
    $t = 0.0
    while ($t -lt $L - 0.001) {
        $m = ($sDone + $t) % $period
        if ($m -gt $period - 0.001) { $m = 0.0 }          # rounding: right at the end of a stripe counts as the next
        $acc = 0.0; $idx = 0
        for ($q = 0; $q -lt $stripes.Count; $q++) { $acc += $stripes[$q][0]; if ($m -lt $acc - 0.0001) { $idx = $q; break } }
        $run = $acc - $m
        # no slivers: a stripe that would only show a hair here hands over to the next one
        if ($run -lt 0.12 -and $t + $run -lt $L - 0.001) { $idx = ($idx + 1) % $stripes.Count; $run += $stripes[$idx][0] }
        $cell = $stripes[$idx][1]
        $t2 = [math]::Min($L, $t + $run)
        if ($L - $t2 -lt 0.12) { $t2 = $L }
        $a = $t; $b = $t2
        if ($t -eq 0) { $a -= $ext }
        if ($t2 -ge $L - 0.001) { $b += $ext }
        $dd = $D + 0.03 * ($piece % 4)                  # neighbours differ a hair in depth so their faces never fight
        X3-Bar ($x1 + $ux * $a) ($y1 + $uy * $a) ($x1 + $ux * $b) ($y1 + $uy * $b) $W 8 $dd $cell
        if ($sg[5] -eq 1 -and $cell -eq 'candy_red' -and ($t2 - $t) -gt 0.4) {
            $ym = $y1 + $uy * ($t + $t2) / 2
            if ($ym -lt 9.0 -or $ym -gt 10.4) { X3-Box ($cx0 - 0.42) $ym (8 + 0.6 * $dd + 0.03) 0.3 ($t2 - $t - 0.15) 0.06 'pink' }
        }
        $piece++; $t = $t2
    }
    $sDone += $L
}
# round end of the hook
X3-RBox $hl[0] ($hl[1] - 1.0) 8 ($W * 0.9) 0.5 ($D * 0.9) 'candy_white' 0 0.2
# sugar sparkles on the front
foreach ($sp in @(@(-0.3, 2.2), @(0.35, 3.6), @(-0.2, 5.3), @(0.3, 7.0), @(-0.35, 8.4), @(0.25, 11.3))) {
    X3-Box ($cx0 + $sp[0]) $sp[1] 9.47 0.22 0.22 0.1 'snow'
}
foreach ($deg in @(45, 101, 157, 200)) {
    $a = $deg * [math]::PI / 180
    X3-Box ($hox + $hr * [math]::Cos($a)) ($hoy + $hr * [math]::Sin($a)) 9.47 0.22 0.22 0.1 'snow'
}
# snow on top of the hook (the top once the tool is turned) with lumps and drips
$snowR = $hr + 0.6 * $W + 0.28
$sn = X3-Arc $hox $hoy $snowR 4 7
for ($j = 0; $j -lt $sn.Count - 1; $j++) { X3-Bar $sn[$j][0] $sn[$j][1] $sn[$j + 1][0] $sn[$j + 1][1] 0.62 (8 + 0.02 * ($j % 2)) ($D * 0.95) 'snow' 0.25 }
foreach ($deg in @(112, 135, 158)) {
    $a = $deg * [math]::PI / 180
    X3-RBox ($hox + ($snowR + 0.35) * [math]::Cos($a)) ($hoy + ($snowR + 0.35) * [math]::Sin($a)) 8 0.75 0.55 ($D * 0.75) 'snow' 0 0.12
}
foreach ($deg in @(97, 172)) {
    $a = $deg * [math]::PI / 180
    X3-RBox ($hox + ($snowR - 0.2) * [math]::Cos($a)) ($hoy + ($snowR - 0.2) * [math]::Sin($a)) 8 0.5 0.7 ($D * 0.7) 'snow' 0 0.1
}
# gold ferrule and pommel with a red gem
X3-Bar $cx0 0.55 $cx0 1.45 ($W * 1.22) 8 ($D * 1.22) 'gold'
X3-Bar $cx0 0.55 $cx0 0.72 ($W * 1.32) 8 ($D * 1.32) 'gold_dark'
X3-Bar $cx0 1.28 $cx0 1.45 ($W * 1.32) 8 ($D * 1.32) 'gold_dark'
X3-RBox $cx0 -0.05 8 ($W * 1.15) 1.2 ($D * 1.15) 'gold' 0 0.35
X3-RBox $cx0 -0.85 8 ($W * 0.65) 0.45 ($D * 0.65) 'gold_dark' 0 0.12
X3-RBox $cx0 -0.05 (8 + $D * 0.575 + 0.18) 0.75 0.75 0.4 'berry' 0 0.12
X3-Box ($cx0 - 0.15) 0.1 (8 + $D * 0.575 + 0.4) 0.18 0.18 0.05 'white'
# green satin bow where the hook starts: a band, two loops, two tails, a knot with holly and berries
$by = 9.7
X3-Bar $cx0 ($by - 0.45) $cx0 ($by + 0.45) ($W * 1.12) 8 ($D * 1.12) 'ribbon'
$bz = 8 + 0.6 * $D * 1.12 + 0.28
$bowFrom = $script:X3P.Count
$lx = $cx0 - 3.0 * [math]::Cos(22.5 * [math]::PI / 180); $ly = 3.0 * [math]::Sin(22.5 * [math]::PI / 180)
X3-Bar $cx0 $by $lx ($by + $ly) 0.72 $bz 0.55 'ribbon' 0.25
X3-Bar $lx ($by + $ly) $lx ($by - $ly) 0.72 ($bz + 0.02) 0.55 'ribbon' 0.25
X3-Bar $lx ($by - $ly) $cx0 $by 0.72 ($bz + 0.04) 0.55 'ribbon' 0.25
X3-Box (($cx0 + 2 * $lx) / 3 + 0.1) $by ($bz - 0.2) 1.5 1.3 0.3 'ribbon_dark'
$tx = $cx0 - 2.9 * [math]::Cos(67.5 * [math]::PI / 180); $ty = $by - 2.9 * [math]::Sin(67.5 * [math]::PI / 180)
X3-Bar $cx0 $by $tx $ty 0.68 ($bz - 0.05) 0.35 'ribbon' 0.1
X3-Seg ($cx0 + ($tx - $cx0) * 0.86) ($by + ($ty - $by) * 0.86) $tx $ty 0.7 ($bz - 0.02) 0.4 'ribbon_dark' 0.1
X3-Mirror $bowFrom $cx0
X3-RBox $cx0 $by ($bz + 0.3) 1.25 1.15 0.9 'ribbon' 0 0.2
$kz = $bz + 0.75
X3-Seg ($cx0 - 0.15) ($by + 0.25) ($cx0 - 1.45) ($by + 0.79) 0.62 ($kz + 0.06) 0.18 'holly' 0.1
X3-Seg ($cx0 + 0.15) ($by + 0.25) ($cx0 + 1.45) ($by + 0.79) 0.62 ($kz + 0.08) 0.18 'holly' 0.1
X3-Seg $cx0 ($by + 0.3) ($cx0 - 0.45) ($by + 1.39) 0.55 ($kz + 0.1) 0.18 'holly' 0.05
foreach ($bb in @(@(-0.32, 0.05, 0.32), @(0.3, 0.1, 0.34), @(-0.02, 0.5, 0.4))) {
    X3-RBox ($cx0 + $bb[0]) ($by + $bb[1]) ($kz + $bb[2]) 0.55 0.55 0.5 'berry' 0 0.1
    X3-Box ($cx0 + $bb[0] - 0.12) ($by + $bb[1] + 0.12) ($kz + $bb[2] + 0.27) 0.15 0.15 0.05 'white'
}
X3-Write 'xmas_candy_cane_hoe' $X3Big $false

# ================================================================ the Rudolph Pickaxe
# Rudolph's head is the pick head: his antlers (with tines, burrs, pale tips and a dusting of snow) sweep out and down as
# the two blades, and his face looks out from where it meets the handle - big eyes, brows, ears, a cream muzzle with a
# smile and the shiny red nose. He wears a red collar with gold studs, a jingle bell and a holly sprig. The handle is
# wood with grain, a leather grip with a criss-cross wrap, a gold band and a gold pommel.
X3-New
X3-RBox 8 -2.45 8 2.5 0.9 2.5 'gold' 0 0.3
X3-RBox 8 -3.05 8 1.5 0.4 1.5 'gold_dark' 0 0.2
X3-Bar 8 -2.0 8 2.6 2.05 8 2.05 'leather'
foreach ($wy in @(-1.6, -0.95, -0.3, 0.35, 1.0, 1.65, 2.3)) { X3-Box 8 $wy 8 2.45 0.3 2.45 'wood_dark' 22.5 }
X3-Bar 8 2.6 8 3.2 2.45 8 2.45 'gold'
X3-Bar 8 3.2 8 8.6 1.7 8 1.7 'wood'
X3-Box 7.62 5.9 9.05 0.14 5.0 0.06 'wood_dark'
X3-Box 8.35 5.6 9.05 0.12 3.8 0.06 'wood_dark'
# neck, collar, studs and the jingle bell
X3-RBox 8 9.0 8 3.2 2.6 3.0 'fur' 0 0.4
X3-Bar 8 7.85 8 8.75 3.7 8 3.4 'candy_red'
foreach ($sx in @(6.55, 7.25, 8.75, 9.45)) {
    $sz = $(if ([math]::Abs($sx - 8) -lt 1.1) { 10.11 } else { 9.77 })
    X3-Box $sx 8.3 $sz 0.32 0.32 0.14 'gold'
}
X3-RBox 8 7.15 10.35 1.4 1.3 1.4 'gold' 0 0.25
X3-Box 8 7.15 10.35 1.05 1.05 1.3 'gold' 45
X3-Box 8 6.95 11.08 1.0 0.14 0.08 'black'
X3-Box 8 7.9 10.35 0.5 0.35 0.5 'gold_dark'
X3-Box 8 6.4 10.35 0.4 0.4 0.4 'gold_dark'
X3-Box 7.7 7.45 11.07 0.22 0.22 0.06 'white'
# head, muzzle, nose, mouth
X3-RBox 8 11.7 8 5.4 4.8 4.6 'fur' 0 0.6
X3-RBox 8 10.55 10.9 3.8 2.5 1.6 'cream' 0 0.35
X3-RBox 8 11.0 12.15 1.8 1.5 1.3 'nose' 0 0.3
X3-Box 8 11.0 12.15 1.2 1.2 1.1 'nose' 45
X3-Box 8 10.3 12.0 1.2 0.2 0.9 'nose_dark'
X3-Box 7.6 11.4 12.84 0.35 0.3 0.08 'white'
X3-Box 8 10.0 11.73 0.14 0.5 0.06 'brow'
# hair tuft
X3-Seg 7.5 13.8 7.1 14.9 0.55 9.0 1.6 'fur_dark'
X3-Seg 8.0 13.9 8.0 15.15 0.55 9.0 1.6 'fur_dark'
X3-Seg 8.5 13.8 8.9 14.9 0.55 9.0 1.6 'fur_dark'
# left side (mirrored for the right): eye, brow, smile, ear, antler
$side = $script:X3P.Count
X3-Box 6.75 12.55 10.45 1.15 1.45 0.3 'white'
X3-Box 6.9 12.4 10.725 0.75 0.95 0.25 'black'
X3-Box 6.72 12.68 10.89 0.28 0.28 0.08 'white'
X3-Seg 6.15 13.3 7.35 13.8 0.3 10.125 0.85 'brow'
X3-Seg 7.0 9.95 7.95 9.75 0.14 11.73 0.06 'brow'
X3-Bar 5.5 12.9 3.7 13.65 0.95 8.6 1.0 'fur'
X3-Seg 5.2 13.03 3.95 13.55 0.48 9.22 0.06 'pink'
X3-RBox 3.6 13.7 8.6 0.75 0.7 0.85 'fur' 0 0.12
$ant = X3-Arc 4.6 10.0 4.3 2 8
$aw = @(1.45, 1.35, 1.25, 1.15, 1.05, 0.95)
$ad = @(1.35, 1.3, 1.2, 1.1, 1.0, 0.9)
for ($j = 0; $j -lt 6; $j++) { X3-Bar $ant[$j][0] $ant[$j][1] $ant[$j + 1][0] $ant[$j + 1][1] $aw[$j] (8 + 0.03 * ($j % 2)) $ad[$j] 'antler' 0.3 }
$tipA = 292.5 * [math]::PI / 180
$t1x = $ant[6][0] + 1.3 * [math]::Cos($tipA); $t1y = $ant[6][1] + 1.3 * [math]::Sin($tipA)
X3-Bar $ant[6][0] $ant[6][1] $t1x $t1y 0.75 8 0.8 'cream' 0.15
X3-Seg $t1x $t1y ($t1x + 0.5 * [math]::Cos($tipA)) ($t1y + 0.5 * [math]::Sin($tipA)) 0.42 8 0.5 'cream' 0.1
X3-Box 5.75 14.05 8 0.55 1.95 1.8 'antler_dark' 157.5
X3-Bar 3.76 14.22 3.76 15.95 0.7 8 0.8 'antler' 0.1
X3-Bar 3.76 15.95 3.45 16.7 0.5 8 0.6 'cream' 0.1
X3-Bar 2.21 13.58 1.15 14.64 0.65 8 0.75 'antler' 0.1
X3-Bar 1.15 14.64 0.5 14.91 0.45 8 0.55 'cream' 0.1
X3-Bar 5.2 14.25 4.9 15.0 0.55 9.3 1.6 'antler' 0.05
X3-RBox 4.85 15.1 9.9 0.45 0.45 0.5 'cream' 0 0.08
X3-Box 4.6 15.18 8 1.3 0.3 0.9 'snow'
X3-RBox 4.3 15.4 8 0.6 0.25 0.6 'snow' 0 0.06
X3-Box 1.6 13.65 8 0.9 0.3 0.8 'snow' 45
X3-Mirror $side 8
# a holly sprig tucked in the collar
X3-Seg 6.5 8.4 5.55 8.79 0.5 10.1 0.15 'holly' 0.05
X3-Seg 6.5 8.4 5.85 7.75 0.45 10.12 0.15 'holly' 0.05
X3-RBox 6.6 8.5 10.3 0.42 0.42 0.42 'berry' 0 0.08
X3-RBox 6.25 8.25 10.32 0.38 0.38 0.38 'berry' 0 0.08
X3-Write 'xmas_reindeer_pickaxe' $X3Big $false

# ================================================================ the Christmas Lights Rod
# A dark green lacquered rod with gold joints, a cork grip with a rubber butt cap, a silver reel seat and a gold fly reel
# (wound line, hub and a red crank knob), line guides, and a string of coloured bulbs zig-zagging up it. A gold star
# sits on the tip, and the line hangs a red glass bauble with a gold band, cap and hanger (gone when the rod is cast).
X3-New
X3-RBox 8 -2.65 8 2.25 0.7 2.25 'black' 0 0.3
X3-Bar 8 -2.3 8 3.3 2.05 8 2.05 'cork'
foreach ($cy in @(-1.2, 0.0, 1.2, 2.4)) { X3-Bar 8 ($cy - 0.06) 8 ($cy + 0.06) 2.12 8 2.12 'wood' }
X3-Bar 8 3.3 8 3.8 2.3 8 2.3 'gold'
X3-Bar 8 3.8 8 6.4 1.55 8 1.55 'silver'
X3-Bar 8 3.95 8 4.2 1.75 8 1.75 'silver_dark'
X3-Bar 8 6.0 8 6.25 1.75 8 1.75 'silver_dark'
# the reel (hangs under the rod once it's turned)
X3-Seg 8.6 5.1 9.9 5.1 0.55 8 0.7 'silver_dark'
X3-Disc 10.9 5.1 7.35 2.6 0.4 'gold_dark'
X3-Disc 10.9 5.1 8.05 2.1 1.0 'line'
X3-Disc 10.9 5.1 8.75 2.6 0.4 'gold'
X3-Disc 10.9 5.1 9.05 0.85 0.3 'silver'
foreach ($rk in @(@(-0.75, 0), @(0.75, 0), @(0, -0.75), @(0, 0.75))) { X3-Box (10.9 + $rk[0]) (5.1 + $rk[1]) 9.0 0.18 0.18 0.12 'gold_dark' }
X3-Seg 10.9 5.1 12.0 5.55 0.35 9.25 0.2 'silver_dark' 0.15
X3-RBox 12.05 5.6 9.55 0.55 0.55 0.7 'berry' 0 0.12
# the blank, with gold joints and the tip
X3-Bar 8 6.4 8 10.6 1.15 8 1.15 'lacquer'
X3-Bar 8 10.6 8 14.8 0.95 8 0.95 'lacquer'
X3-Bar 8 14.8 8 19.0 0.75 8 0.75 'lacquer'
X3-Bar 8 10.45 8 10.75 1.3 8 1.3 'gold'
X3-Bar 8 14.65 8 14.95 1.1 8 1.1 'gold'
X3-Bar 8 19.0 8 19.45 0.95 8 0.95 'gold'
# line guides (little gold rings on silver feet)
foreach ($gd in @(@(8.0, 1.15), @(12.0, 0.95), @(16.0, 0.75))) {
    $gy = $gd[0]; $gx = 8 + $gd[1] / 2 + 0.85
    X3-Box (8 + $gd[1] / 2 + 0.25) $gy 8 0.5 0.25 0.3 'silver_dark'
    X3-Box $gx $gy 8.36 0.8 0.22 0.12 'gold'
    X3-Box $gx $gy 7.64 0.8 0.22 0.12 'gold'
    X3-Box ($gx - 0.34) $gy 8 0.12 0.22 0.84 'gold'
    X3-Box ($gx + 0.34) $gy 8 0.12 0.22 0.84 'gold'
}
# the gold star on the tip (turned so it stands upright once the rod is)
X3-Box 8 20.25 8.1 0.5 2.3 0.45 'star' 45
X3-Box 8 20.25 8.1 2.3 0.5 0.45 'star' 45
X3-Box 8 20.25 8.1 0.4 1.5 0.4 'star'
X3-Box 8 20.25 8.1 1.5 0.4 0.4 'star'
X3-RBox 8 20.25 8.1 0.8 0.8 0.6 'gold_light' 0 0.15
X3-Box 7.85 20.4 8.45 0.22 0.22 0.06 'white'
# the string of lights: a wire spiralling round the rod (in front one way, behind the other) with a bulb at every turn
$sock = @(@(7.0, 7.0), @(9.0, 9.0), @(7.0, 11.0), @(9.0, 13.0), @(7.0, 15.0), @(9.0, 17.0))
$bulbs = @('bulb_red', 'bulb_yellow', 'bulb_blue', 'bulb_green', 'bulb_pink', 'bulb_red')
X3-Seg 8.0 6.0 7.0 7.0 0.2 7.15 0.2 'wire' 0.1
for ($j = 0; $j -lt $sock.Count - 1; $j++) {
    $wz = $(if ($j % 2 -eq 0) { 8.85 } else { 7.15 })
    X3-Seg $sock[$j][0] $sock[$j][1] $sock[$j + 1][0] $sock[$j + 1][1] 0.2 $wz 0.2 'wire' 0.1
}
X3-Seg 9.0 17.0 8.0 18.0 0.2 7.15 0.2 'wire' 0.1
for ($j = 0; $j -lt $sock.Count; $j++) {
    $bx = $sock[$j][0]; $byy = $sock[$j][1]
    X3-Box $bx $byy 8 0.2 0.2 1.9 'wire'
    $deg = $(if ($bx -lt 8) { 157.5 } else { 22.5 }); $a = $deg * [math]::PI / 180
    $ux = [math]::Cos($a); $uy = [math]::Sin($a)
    X3-Bar $bx $byy ($bx + 0.45 * $ux) ($byy + 0.45 * $uy) 0.5 8 0.5 'wire'
    X3-Bar ($bx + 0.4 * $ux) ($byy + 0.4 * $uy) ($bx + 1.5 * $ux) ($byy + 1.5 * $uy) 0.72 8 0.72 $bulbs[$j]
    X3-Seg ($bx + 1.5 * $ux) ($byy + 1.5 * $uy) ($bx + 1.85 * $ux) ($byy + 1.85 * $uy) 0.42 8 0.42 $bulbs[$j]
    X3-Seg ($bx + 0.7 * $ux) ($byy + 0.7 * $uy) ($bx + 1.2 * $ux) ($byy + 1.2 * $uy) 0.14 8.46 0.05 'white'
}
# the line and the bauble lure, placed straight in model space so they hang down (left out of the cast model)
$tip = X3-L2G 8 19.45
$tipx = $tip[0]; $tipy = $tip[1]
X3-Box $tipx (($tipy + 5.15) / 2) 8 0.16 ($tipy - 5.15) 0.16 'line' 0 'line' $true
X3-Box ($tipx - 0.2) 4.95 8 0.12 0.45 0.12 'silver' 0 'line' $true
X3-Box ($tipx + 0.2) 4.95 8 0.12 0.45 0.12 'silver' 0 'line' $true
X3-Box $tipx 5.15 8 0.52 0.12 0.12 'silver' 0 'line' $true
X3-RBox $tipx 4.45 8 0.95 0.55 0.95 'gold' 0 0.1 'line' $true
X3-Box $tipx 4.2 8 1.0 0.12 1.0 'gold_dark' 0 'line' $true
X3-RBox $tipx 3.0 8 2.4 2.4 2.4 'ornament' 0 0.45 'line' $true
X3-Box $tipx 3.0 8 2.5 0.3 1.6 'gold' 0 'line' $true
X3-Box $tipx 3.0 8 1.6 0.3 2.5 'gold' 0 'line' $true
X3-Box ($tipx - 0.42) 3.55 9.22 0.4 0.4 0.06 'white' 0 'line' $true
X3-Box ($tipx - 0.6) 3.1 9.22 0.18 0.18 0.06 'white' 0 'line' $true
X3-Write 'xmas_lights_rod' $X3Rod $true

"Christmas tool skins: 3 detailed 3D models (abyssal:xmas_*)"
