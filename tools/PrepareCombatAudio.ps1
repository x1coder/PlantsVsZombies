# 开发期重新生成本轮13份PCM；正常运行只需JDK，无需执行此脚本。
$ErrorActionPreference='Stop'
$combatInputs=[ordered]@{shoot='../survival10-reference/throw';hit='splat1';hit2='splat2';hit3='splat3';plastichit='plastichit';plastichit2='plastichit2';ignite='ignite';ignite2='ignite2';firepea='firepea';throw2='throw2';kernelhit2='kernelpult2';melonhit2='melonimpact2';bitesoft='chompsoft'}
foreach($entry in $combatInputs.GetEnumerator()){
    $source=Join-Path $PSScriptRoot ('combat-polish-reference/'+$entry.Value+'.ogg')
    & (Join-Path $PSScriptRoot 'Convert-Gulp.ps1') -InputFile $source -OutputFile (Join-Path $PSScriptRoot ('../resources/audio/'+$entry.Key+'.wav'))
}
Copy-Item -LiteralPath (Join-Path $PSScriptRoot '../resources/audio/shoot.wav') -Destination (Join-Path $PSScriptRoot 'audio-reference/pea-throw.wav') -Force
