param(
    [Parameter(Mandatory = $true)][string]$SourceDirectory,
    [string]$OutputDirectory = '',
    [string[]]$TrackNames = @(),
    [hashtable]$SourceFiles = @{}
)

# Development utility only. The game ships the generated PCM WAV files.
# Uses Windows Media Foundation via WinRT, without installing a converter.
$ErrorActionPreference = 'Stop'
if (-not $OutputDirectory) { $OutputDirectory = Join-Path $PSScriptRoot '..\resources\audio' }
Add-Type -AssemblyName System.Runtime.WindowsRuntime
[Windows.Storage.StorageFile, Windows.Storage, ContentType = WindowsRuntime] | Out-Null
[Windows.Storage.StorageFolder, Windows.Storage, ContentType = WindowsRuntime] | Out-Null
[Windows.Media.Transcoding.MediaTranscoder, Windows.Media.Transcoding, ContentType = WindowsRuntime] | Out-Null
[Windows.Media.MediaProperties.MediaEncodingProfile, Windows.Media.MediaProperties, ContentType = WindowsRuntime] | Out-Null

function Wait-Operation($Operation, [Type]$ResultType) {
    $method = [System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
        $_.Name -eq 'AsTask' -and $_.IsGenericMethodDefinition -and
        $_.GetParameters().Count -eq 1 -and
        $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1'
    } | Select-Object -First 1
    $task = $method.MakeGenericMethod($ResultType).Invoke($null, @($Operation))
    return $task.GetAwaiter().GetResult()
}

function Wait-Progress($Operation) {
    $method = [System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
        $_.Name -eq 'AsTask' -and $_.IsGenericMethodDefinition -and
        $_.GetParameters().Count -eq 1 -and
        $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncActionWithProgress`1'
    } | Select-Object -First 1
    $task = $method.MakeGenericMethod([double]).Invoke($null, @($Operation))
    $task.GetAwaiter().GetResult() | Out-Null
}

New-Item -ItemType Directory -Force -Path $OutputDirectory | Out-Null
$OutputDirectory = (Resolve-Path -LiteralPath $OutputDirectory).Path
$folder = Wait-Operation ([Windows.Storage.StorageFolder]::GetFolderFromPathAsync($OutputDirectory)) ([Windows.Storage.StorageFolder])
$tracks = [ordered]@{
    'menu' = 'Faster'; 'battle' = 'UraniwaNi';
    'choose' = 'chooseyourseeds'; 'seedremove'='tap';
    'click' = 'buttonclick'; 'select' = 'seedlift'; 'plant' = 'plant1';
    'collect' = 'points'; 'shoot' = 'throw'; 'hit' = 'splat1';
    'bite' = 'chomp'; 'swallow' = 'chompsoft'; 'pause' = 'pause'; 'ready' = 'readysetplant';
    'win' = 'winmusic'; 'lose' = 'scream'
    'armorbreak' = 'plastichit'; 'hugewave' = 'hugewave'; 'finalwave' = 'finalwave'
    'gravebutton' = 'gravebutton'
    'groan1' = 'groan1'; 'groan2' = 'groan2'; 'groan3' = 'groan3'
    'groan4' = 'groan4'; 'groan5' = 'groan5'; 'groan6' = 'groan6'
    # Original mapping: FOLEY_SHOVEL picks up the tool; FOLEY_USE_SHOVEL uses plant2.
    'mower' = 'lawnmower'; 'shovel' = 'plant2'; 'shovelpick' = 'shovel'; 'unlock' = 'plantsgarden'
    'bombarm' = 'reverse_explosion'; 'explosion' = 'cherrybomb'; 'juicy' = 'juicy'
    'defeat' = 'losemusic'; 'brainbite' = 'chomp'
    'bite2' = 'chomp2'; 'dirt_rise' = 'dirt_rise'; 'potato_mine' = 'potato_mine'; 'polevault' = 'polevault'
    'metalhit' = 'shieldhit'
    'iceshoot' = 'snow_pea_sparkles'; 'frozen' = 'frozen'
    'bigchomp' = 'bigchomp'; 'paperhit' = 'paper'; 'paperrip' = 'newspaper_rip'; 'paperrage' = 'newspaper_rarrgh2'
}
foreach ($track in $tracks.GetEnumerator()) {
    if ($TrackNames.Count -gt 0 -and $track.Key -notin $TrackNames) { continue }
    $bundledReferences = @{ 'shovel' = 'plant2.wav'; 'shovelpick' = 'shovel-pick.wav'; 'lose' = 'scream.wav'; 'unlock' = 'plantsgarden.wav' }
    $bundledReferences['bombarm'] = 'reverse_explosion.wav'
    $bundledReferences['explosion'] = 'cherrybomb.wav'
    $bundledReferences['juicy'] = 'juicy.wav'
    $bundledReferences['defeat'] = 'losemusic.wav'
    $bundledReferences['brainbite'] = 'chomp.wav'
    $bundledReferences['bite2'] = 'bite2.wav'
    $bundledReferences['shoot'] = 'pea-throw.wav'
    $bundledReferences['dirt_rise'] = 'dirt_rise.wav'
    $bundledReferences['potato_mine'] = 'potato_mine.wav'
    $bundledReferences['polevault'] = 'polevault.wav'
    $bundledReferences['metalhit'] = 'metalhit.wav'
    $bundledReferences['iceshoot'] = 'iceshoot.wav'
    $bundledReferences['frozen'] = 'frozen.wav'
    $bundledReferences['bigchomp'] = 'bigchomp.wav'
    $bundledReferences['paperhit'] = 'paperhit.wav'
    $bundledReferences['paperrip'] = 'paperrip.wav'
    $bundledReferences['paperrage'] = 'paperrage.wav'
    if ($bundledReferences.ContainsKey($track.Key) -and -not $SourceFiles.ContainsKey($track.Key)) {
        $shovelWav = Join-Path $PSScriptRoot ('audio-reference\' + $bundledReferences[$track.Key])
        if (-not (Test-Path -LiteralPath $shovelWav)) { throw "Missing bundled shovel sound: $shovelWav" }
        Copy-Item -LiteralPath $shovelWav -Destination (Join-Path $OutputDirectory ($track.Key + '.wav')) -Force
        Write-Output "Copied $($bundledReferences[$track.Key]) -> $($track.Key).wav"
        continue
    }
    $gulpWav = Join-Path $PSScriptRoot 'audio-reference\gulp.wav'
    if ($track.Key -eq 'swallow' -and -not $SourceFiles.ContainsKey('swallow') -and (Test-Path -LiteralPath $gulpWav)) {
        Copy-Item -LiteralPath $gulpWav -Destination (Join-Path $OutputDirectory 'swallow.wav') -Force
        Write-Output 'Copied original gulp PCM -> swallow.wav'
        continue
    }
    $inputPath = if ($SourceFiles.ContainsKey($track.Key)) { $SourceFiles[$track.Key] } else { Join-Path $SourceDirectory ($track.Value + '.mp3') }
    $sourcePath = (Resolve-Path -LiteralPath $inputPath).Path
    $source = Wait-Operation ([Windows.Storage.StorageFile]::GetFileFromPathAsync($sourcePath)) ([Windows.Storage.StorageFile])
    $target = Wait-Operation ($folder.CreateFileAsync($track.Key + '.wav', [Windows.Storage.CreationCollisionOption]::ReplaceExisting)) ([Windows.Storage.StorageFile])
    $profile = [Windows.Media.MediaProperties.MediaEncodingProfile]::CreateWav([Windows.Media.MediaProperties.AudioEncodingQuality]::Medium)
    $transcoder = New-Object Windows.Media.Transcoding.MediaTranscoder
    $prepared = Wait-Operation ($transcoder.PrepareFileTranscodeAsync($source, $target, $profile)) ([Windows.Media.Transcoding.PrepareTranscodeResult])
    if (-not $prepared.CanTranscode) { throw "Cannot transcode $sourcePath : $($prepared.FailureReason)" }
    Wait-Progress ($prepared.TranscodeAsync())
    Write-Output "Converted: $($track.Value).mp3 -> $($track.Key).wav"
}
