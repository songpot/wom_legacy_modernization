Add-Type -AssemblyName System.Drawing
$src = "D:\Workspace\OTHER\legacy_modernization\legacy\ui\1.png"
$dst = "$env:TEMP\wom-legacy-1-small.png"
$img = [System.Drawing.Image]::FromFile($src)
$ratio = 1400 / $img.Width
$w = [int]($img.Width * $ratio)
$h = [int]($img.Height * $ratio)
$bmp = New-Object System.Drawing.Bitmap($w, $h)
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.InterpolationMode = [System.Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
$g.DrawImage($img, 0, 0, $w, $h)
$bmp.Save($dst, [System.Drawing.Imaging.ImageFormat]::Png)
$g.Dispose(); $bmp.Dispose(); $img.Dispose()
Write-Output $dst
