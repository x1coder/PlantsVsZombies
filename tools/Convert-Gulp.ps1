param(
    [string]$InputFile = (Join-Path $PSScriptRoot 'audio-reference\gulp.ogg'),
    [string]$OutputFile = (Join-Path $PSScriptRoot '..\resources\audio\swallow.wav')
)
# 开发阶段离线转换。NVorbis仅在此脚本中使用，Java游戏只读取生成的PCM WAV。
$ErrorActionPreference = 'Stop'
Add-Type -Path (Join-Path $PSScriptRoot 'audio-reference\decoder\lib\netstandard2.0\NVorbis.dll')
$reader = [NVorbis.VorbisReader]::new((Resolve-Path -LiteralPath $InputFile).Path)
$pcm = [IO.MemoryStream]::new()
$samples = [single[]]::new(4096)
$data = [IO.BinaryWriter]::new($pcm)
try {
    while (($read = $reader.ReadSamples($samples, 0, $samples.Length)) -gt 0) {
        for ($i = 0; $i -lt $read; $i++) {
            $data.Write([int16][Math]::Clamp([Math]::Round($samples[$i] * 32767), -32768, 32767))
        }
    }
    $bytes = $pcm.ToArray()
    if ($bytes.Length -lt 200) { throw 'Decoded audio is empty.' }
    $output = [IO.BinaryWriter]::new([IO.File]::Create([IO.Path]::GetFullPath($OutputFile)))
    try {
        $output.Write([Text.Encoding]::ASCII.GetBytes('RIFF'));$output.Write([int]($bytes.Length + 36))
        $output.Write([Text.Encoding]::ASCII.GetBytes('WAVEfmt '));$output.Write([int]16)
        $output.Write([int16]1);$output.Write([int16]$reader.Channels);$output.Write([int]$reader.SampleRate)
        $output.Write([int]($reader.SampleRate * $reader.Channels * 2));$output.Write([int16]($reader.Channels * 2));$output.Write([int16]16)
        $output.Write([Text.Encoding]::ASCII.GetBytes('data'));$output.Write([int]$bytes.Length);$output.Write($bytes)
    } finally { $output.Dispose() }
    Write-Output "Converted OGG: $($reader.SampleRate) Hz, $($reader.Channels) channel(s), $($bytes.Length) PCM bytes."
} finally { $reader.Dispose();$data.Dispose();$pcm.Dispose() }
