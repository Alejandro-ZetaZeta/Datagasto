# Extrae la marca de DGSTicon.jpeg (versiones clara y oscura) y genera los recursos Android.
# Uso: powershell -ExecutionPolicy Bypass -File tools/make_assets.ps1
Add-Type -AssemblyName System.Drawing
$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $PSScriptRoot
$src = Join-Path $root 'DGSTicon.jpeg'
$res = Join-Path $root 'app\src\main\res'
$bmp = [System.Drawing.Bitmap]::new($src)

function Clamp01([double]$v) { if ($v -lt 0) { 0 } elseif ($v -gt 1) { 1 } else { $v } }

# Extrae la marca (392x402 px) con fondo transparente.
# mode = light -> fondo casi blanco; mode = dark -> fondo azul marino.
function Extract-Mark([int]$x0, [int]$y0, [string]$mode) {
    $w = 392; $h = 402
    $out = [System.Drawing.Bitmap]::new($w, $h, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $bgR = 245.0; $bgG = 248.0; $bgB = 253.0
    $dR = 16.0; $dG = 24.0; $dB = 43.0
    for ($y = 0; $y -lt $h; $y++) {
        for ($x = 0; $x -lt $w; $x++) {
            $c = $bmp.GetPixel($x0 + $x, $y0 + $y)
            $r = [double]$c.R; $g = [double]$c.G; $b = [double]$c.B
            if ($mode -eq 'light') {
                $mx = [Math]::Max($r, [Math]::Max($g, $b)); $mn = [Math]::Min($r, [Math]::Min($g, $b))
                $alpha = Clamp01((($mx - $mn) - 16.0) / 34.0)
                $br = $bgR; $bgc = $bgG; $bb = $bgB
            } else {
                $mx = [Math]::Max($r, [Math]::Max($g, $b))
                $alpha = Clamp01(($mx - 58.0) / 42.0)
                $br = $dR; $bgc = $dG; $bb = $dB
            }
            if ($alpha -le 0.0) {
                $out.SetPixel($x, $y, [System.Drawing.Color]::FromArgb(0, 0, 0, 0))
                continue
            }
            # Descontamina el color del borde para evitar halos.
            $nr = [Math]::Min(255, [Math]::Max(0, ($r - (1 - $alpha) * $br) / $alpha))
            $ng = [Math]::Min(255, [Math]::Max(0, ($g - (1 - $alpha) * $bgc) / $alpha))
            $nb = [Math]::Min(255, [Math]::Max(0, ($b - (1 - $alpha) * $bb) / $alpha))
            $a = [int][Math]::Round($alpha * 255)
            $out.SetPixel($x, $y, [System.Drawing.Color]::FromArgb($a, [int]$nr, [int]$ng, [int]$nb))
        }
    }
    return $out
}

$light = Extract-Mark 476 334 'light'
$dark = Extract-Mark 1820 334 'dark'

New-Item -ItemType Directory -Force -Path (Join-Path $res 'drawable-nodpi'), (Join-Path $res 'mipmap-xxxhdpi'), (Join-Path $res 'mipmap-anydpi-v26') | Out-Null
$light.Save((Join-Path $res 'drawable-nodpi\brand_mark_light.png'), [System.Drawing.Imaging.ImageFormat]::Png)
$dark.Save((Join-Path $res 'drawable-nodpi\brand_mark_dark.png'), [System.Drawing.Imaging.ImageFormat]::Png)

# Icono adaptativo: 108dp (432 px a xxxhdpi). La marca cabe dentro de la zona segura circular (66dp).
$fg = [System.Drawing.Bitmap]::new(432, 432, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$g = [System.Drawing.Graphics]::FromImage($fg)
$g.Clear([System.Drawing.Color]::FromArgb(0, 0, 0, 0))
$g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
$g.PixelOffsetMode = [System.Drawing.Drawing2D.PixelOffsetMode]::HighQuality
$mh = 178; $mw = [int][Math]::Round(178.0 * 392.0 / 402.0)
$fgRect = [System.Drawing.Rectangle]::new([int]((432 - $mw) / 2), [int]((432 - $mh) / 2), $mw, $mh)
$g.DrawImage($dark, $fgRect)
$g.Dispose()
$fg.Save((Join-Path $res 'mipmap-xxxhdpi\ic_launcher_foreground.png'), [System.Drawing.Imaging.ImageFormat]::Png)

# Vista previa 512x512 (fondo degradado + marca) para documentación y tienda.
$prev = [System.Drawing.Bitmap]::new(512, 512, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$g = [System.Drawing.Graphics]::FromImage($prev)
$g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::AntiAlias
$rect = New-Object System.Drawing.Rectangle(0, 0, 512, 512)
$brush = New-Object System.Drawing.Drawing2D.LinearGradientBrush($rect, [System.Drawing.Color]::FromArgb(255, 8, 18, 40), [System.Drawing.Color]::FromArgb(255, 16, 36, 68), 45.0)
$g.FillRectangle($brush, $rect)
$halo = New-Object System.Drawing.SolidBrush([System.Drawing.Color]::FromArgb(38, 0, 190, 160))
$g.FillEllipse($halo, 230, -80, 380, 380)
$g.FillEllipse($halo, -120, 300, 320, 320)
$mw = 236; $mh = [int][Math]::Round(236.0 * 402.0 / 392.0)
$prevRect = [System.Drawing.Rectangle]::new([int]((512 - $mw) / 2), [int]((512 - $mh) / 2), $mw, $mh)
$g.DrawImage($dark, $prevRect)
$g.Dispose()
New-Item -ItemType Directory -Force -Path (Join-Path $root 'docs') | Out-Null
$prev.Save((Join-Path $root 'docs\icon-preview.png'), [System.Drawing.Imaging.ImageFormat]::Png)

$light.Dispose(); $dark.Dispose(); $fg.Dispose(); $prev.Dispose(); $bmp.Dispose()
Write-Output 'Assets generados correctamente.'
