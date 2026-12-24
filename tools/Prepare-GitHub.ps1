[CmdletBinding(SupportsShouldProcess=$true)]
param([string]$Destination='')

# 增量维护同一个完整上传目录；只使用项目文件，不携带开发仓库历史。
$ErrorActionPreference='Stop'
$previousPipelineEncoding=$OutputEncoding
$previousConsoleEncoding=[Console]::OutputEncoding
$OutputEncoding=[Text.UTF8Encoding]::new($false)
[Console]::OutputEncoding=$OutputEncoding
$projectRoot=[IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..')).TrimEnd([IO.Path]::DirectorySeparatorChar)
if(!$Destination){$Destination=Join-Path (Split-Path $projectRoot -Parent) 'PlantsVsZombies-GitHub'}
$uploadRoot=[IO.Path]::GetFullPath($Destination).TrimEnd([IO.Path]::DirectorySeparatorChar)
$separator=[IO.Path]::DirectorySeparatorChar
if($uploadRoot -eq $projectRoot -or $uploadRoot.StartsWith($projectRoot+$separator,[StringComparison]::OrdinalIgnoreCase) -or $projectRoot.StartsWith($uploadRoot+$separator,[StringComparison]::OrdinalIgnoreCase)){
    throw '上传目录必须与开发项目分开。请在开发项目中运行此脚本，不能覆盖自身或其父子目录。'
}
$allowedRoots=@('src','tests','resources','docs','tools')
$allowedFiles=@('README.md','HISTORY.md','build.cmd','run.cmd','test.cmd','pvz.sh','.gitignore','.gitattributes')
function Safe-FilePath([string]$root,[string]$relative){
    $path=[IO.Path]::GetFullPath((Join-Path $root $relative))
    if(!$path.StartsWith($root+$separator,[StringComparison]::OrdinalIgnoreCase)){throw '文件路径越出指定目录。'}
    return $path
}
function Assert-NoLink([string]$root,[string]$path){
    $node=Get-Item -LiteralPath $path -Force
    while($node -and $node.FullName -ne $root){
        if($node.Attributes -band [IO.FileAttributes]::ReparsePoint){throw '发布目录或项目文件中存在链接，已停止，避免复制或改动目录外的数据。'}
        $node=if($node -is [IO.DirectoryInfo]){$node.Parent}else{$node.Directory}
    }
}
Push-Location -LiteralPath $projectRoot
try{
    $gitRoot=git rev-parse --show-toplevel
    if($LASTEXITCODE -ne 0 -or [IO.Path]::GetFullPath($gitRoot) -ne $projectRoot){throw '请在已有Git仓库的开发项目中运行。'}
    $paths=@(git -c core.quotepath=false ls-files --cached --others --exclude-standard --deduplicate)
    if($LASTEXITCODE -ne 0){throw '无法取得最新工作文件。'}
    $ignoredPaths=@($paths | git -c core.quotepath=false check-ignore --no-index --stdin)
    if($LASTEXITCODE -gt 1){throw '无法检查忽略规则。'}
    $ignored=[Collections.Generic.HashSet[string]]::new([StringComparer]::OrdinalIgnoreCase)
    foreach($path in $ignoredPaths){[void]$ignored.Add($path)}
    $exportPaths=@($paths | Where-Object {
        $top=($_ -split '/')[0]
        !$ignored.Contains($_) -and ($top -in $allowedRoots -or $_ -in $allowedFiles) -and (Test-Path -LiteralPath (Join-Path $projectRoot $_) -PathType Leaf)
    } | Sort-Object)
    if(!$exportPaths.Count){throw '没有可导出的项目文件。'}
    & (Join-Path $PSScriptRoot 'Check-Privacy.ps1') -Root $projectRoot -Files $exportPaths
    if(!$PSCmdlet.ShouldProcess($uploadRoot,'增量同步完整可运行版并移除被新版本替代的旧项目文件')){return}
    # 在修改目标前完成源文件检查与哈希，不复制链接或旧导出目录。
    $entries=[Collections.Generic.List[object]]::new()
    foreach($relative in $exportPaths){
        $source=Safe-FilePath $projectRoot $relative;Assert-NoLink $projectRoot $source
        $entries.Add([pscustomobject]@{Path=$relative;Source=$source;Hash=(Get-FileHash -LiteralPath $source -Algorithm SHA256).Hash.ToLowerInvariant()})
    }
    if(Test-Path -LiteralPath $uploadRoot){Assert-NoLink (Split-Path $uploadRoot -Parent) $uploadRoot}
    [void][IO.Directory]::CreateDirectory($uploadRoot)
    $expected=[Collections.Generic.HashSet[string]]::new([StringComparer]::OrdinalIgnoreCase)
    $copied=0;$unchanged=0;$removed=0
    foreach($entry in $entries){
        [void]$expected.Add($entry.Path)
        $target=Safe-FilePath $uploadRoot $entry.Path
        if(Test-Path -LiteralPath $target){Assert-NoLink $uploadRoot $target}
        else{
            $parent=[IO.Path]::GetDirectoryName($target)
            while(!(Test-Path -LiteralPath $parent)){$parent=[IO.Path]::GetDirectoryName($parent)}
            Assert-NoLink (Split-Path $uploadRoot -Parent) $parent
        }
        if((Test-Path -LiteralPath $target -PathType Leaf) -and (Get-FileHash -LiteralPath $target -Algorithm SHA256).Hash -eq $entry.Hash){$unchanged++;continue}
        [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($target))
        [IO.File]::Copy($entry.Source,$target,$true);$copied++
    }
    # 只修剪受管理的项目目录；目标自己的Git历史、存档和编辑器设置不参与此操作。
    foreach($part in $allowedRoots){
        $folder=Safe-FilePath $uploadRoot $part
        if(!(Test-Path -LiteralPath $folder)){continue}
        Assert-NoLink $uploadRoot $folder
        foreach($file in @(Get-ChildItem -LiteralPath $folder -File -Recurse -Force)){
            Assert-NoLink $uploadRoot $file.FullName
            $relative=$file.FullName.Substring($uploadRoot.Length+1).Replace('\','/')
            if(!$expected.Contains($relative)){Remove-Item -LiteralPath (Safe-FilePath $uploadRoot $relative) -Force;$removed++}
        }
    }
    # 逐文件核对，确保增量合并后没有缺素材或改变文件内容。
    foreach($entry in $entries){
        if((Get-FileHash -LiteralPath (Safe-FilePath $uploadRoot $entry.Path) -Algorithm SHA256).Hash -ne $entry.Hash){throw '上传文件校验失败。'}
    }
    $manifest=($entries | ForEach-Object {$_.Hash+'  '+$_.Path}) -join "`n"
    [IO.File]::WriteAllText((Join-Path $uploadRoot 'UPLOAD-MANIFEST.sha256'),$manifest+"`n",[Text.UTF8Encoding]::new($false))
    & (Join-Path $uploadRoot 'tools/Check-Privacy.ps1') -Root $uploadRoot -ReportFile (Join-Path $uploadRoot 'PRIVACY-CHECK.json')
    Write-Output ('完整上传目录：'+$uploadRoot)
    Write-Output ('文件='+$entries.Count+'；更新='+$copied+'；未改动='+$unchanged+'；清理旧项目文件='+$removed+'。已核对全部SHA-256。')
}finally{
    Pop-Location
    $OutputEncoding=$previousPipelineEncoding
    [Console]::OutputEncoding=$previousConsoleEncoding
}
