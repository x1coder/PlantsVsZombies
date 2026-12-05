$ErrorActionPreference='Stop'
$root=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$out=Join-Path $root 'out'
[void][IO.Directory]::CreateDirectory($out)
$fixture=Join-Path $out ('privacy-fixture-'+[Guid]::NewGuid().ToString('N'))
[void][IO.Directory]::CreateDirectory($fixture)
$scanner=Join-Path $root 'tools/Check-Privacy.ps1'
try{
    $file=Join-Path $fixture 'sample.md';$report=Join-Path $fixture 'report.json'
    [IO.File]::WriteAllText($file,'A clean relative-path project file.',[Text.UTF8Encoding]::new($false))
    & $scanner -Root $fixture -ReportFile $report | Out-Null
    $first=[IO.File]::ReadAllText($report)
    & $scanner -Root $fixture -ReportFile $report | Out-Null
    if([IO.File]::ReadAllText($report) -ne $first){throw 'Repeated privacy scan changed its own report.'}
    # 合成测试值由片段组成，项目本身不存储实际凭据或个人路径。
    $fakeToken=('gh'+'p_'+('Z'*40))
    $cases=@(@{Kind='GitHubToken';Value=$fakeToken},@{Kind='LocalPath';Value=('Q'+[char]58+[char]92+'Users'+[char]92+'PRIVATE_SAMPLE')})
    foreach($case in $cases){
        [IO.File]::WriteAllText($file,$case.Value,[Text.UTF8Encoding]::new($false));$rejected=$false
        try{& $scanner -Root $fixture -Files @('sample.md') -ReportFile $report | Out-Null}catch{$rejected=$true}
        if(!$rejected){throw ('Missed synthetic '+$case.Kind)}
        $data=Get-Content -LiteralPath $report -Raw | ConvertFrom-Json
        if($case.Kind -notin @($data.Findings.Kind)){throw 'Wrong finding type.'}
        if([IO.File]::ReadAllText($report).Contains($case.Value)){throw 'The report exposed the matched value.'}
    }
    $rejected=$false
    try{& $scanner -Root $fixture -Files @('../outside.md') | Out-Null}catch{$rejected=$true}
    if(!$rejected){throw 'The scanner allowed a path to escape its root.'}
    $rejected=$false
    try{& (Join-Path $root 'tools/Prepare-GitHub.ps1') -Destination $root | Out-Null}catch{$rejected=$true}
    if(!$rejected){throw 'Publishing allowed overwriting the development source.'}
    [void][IO.Directory]::CreateDirectory((Join-Path $fixture 'save'))
    [IO.File]::WriteAllText((Join-Path $fixture 'save/local.txt'),$fakeToken,[Text.UTF8Encoding]::new($false))
    $rejected=$false
    try{& $scanner -Root $fixture -Files @('save\local.txt') -ReportFile $report | Out-Null}catch{$rejected=$true}
    if(!$rejected){throw 'Explicit Windows-style private path was not rejected.'}
    $preview=Join-Path (Split-Path $root -Parent) ('publishing-preview-'+[Guid]::NewGuid().ToString('N'))
    & (Join-Path $root 'tools/Prepare-GitHub.ps1') -Destination $preview -WhatIf | Out-Null
    if(Test-Path -LiteralPath $preview){throw 'WhatIf created a directory.'}
    Write-Output 'PASS: privacy clean fixture, stable report, synthetic token/path rejection without leaks, Windows private-path normalization, root/self-overwrite guards and read-only publishing preview.'
}finally{
    $resolved=[IO.Path]::GetFullPath($fixture)
    if(!$resolved.StartsWith([IO.Path]::GetFullPath($out)+[IO.Path]::DirectorySeparatorChar,[StringComparison]::OrdinalIgnoreCase)){throw 'Unsafe fixture cleanup path.'}
    Remove-Item -LiteralPath $resolved -Recurse -Force
}