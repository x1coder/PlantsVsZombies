# 复制当前工作文件，按 .gitignore 排除个人数据；新目录不携带旧提交历史。
$ErrorActionPreference = 'Stop'
$previousPipelineEncoding = $OutputEncoding
$previousConsoleEncoding = [Console]::OutputEncoding
$OutputEncoding = [Text.UTF8Encoding]::new($false)
[Console]::OutputEncoding = $OutputEncoding
$projectRoot = [IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$uploadRoot = Join-Path $projectRoot 'github-upload'
if (Test-Path -LiteralPath $uploadRoot) {
    $uploadRoot += '-' + [DateTime]::Now.ToString('yyyyMMdd-HHmmss-fff')
}

Push-Location -LiteralPath $projectRoot
try {
    $gitRoot = git rev-parse --show-toplevel
    if ($LASTEXITCODE -ne 0 -or [IO.Path]::GetFullPath($gitRoot) -ne $projectRoot) {
        throw '请先在当前项目目录中创建 Git 仓库，再生成上传副本。'
    }
    $paths = @(git -c core.quotepath=false ls-files --cached --others --exclude-standard --deduplicate)
    if ($LASTEXITCODE -ne 0) {
        throw '无法读取项目文件清单。请在已有 Git 仓库中运行此脚本。'
    }
    # --no-index 也检查已经被跟踪的文件，避免旧存档绕过忽略规则。
    $ignoredPaths = @($paths | git -c core.quotepath=false check-ignore --no-index --stdin)
    if ($LASTEXITCODE -gt 1) {
        throw '无法检查项目的忽略规则。'
    }
    $ignored = [Collections.Generic.HashSet[string]]::new([StringComparer]::OrdinalIgnoreCase)
    foreach ($path in $ignoredPaths) {
        [void]$ignored.Add($path)
    }
    $exportPaths = @($paths | Where-Object { !$ignored.Contains($_) })
    # Check before copying; findings never print the matched value.
    & (Join-Path $PSScriptRoot 'Check-Privacy.ps1') -Root $projectRoot -Files $exportPaths
    [void][IO.Directory]::CreateDirectory($uploadRoot)
    $copied = 0
    foreach ($path in $paths) {
        if ($ignored.Contains($path)) {
            continue
        }
        $source = Join-Path $projectRoot $path
        if (!(Test-Path -LiteralPath $source -PathType Leaf)) {
            continue
        }
        $destination = Join-Path $uploadRoot $path
        $fullSource = [IO.Path]::GetFullPath($source)
        $fullDestination = [IO.Path]::GetFullPath($destination)
        if (!$fullSource.StartsWith($projectRoot + [IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase) -or
            !$fullDestination.StartsWith($uploadRoot + [IO.Path]::DirectorySeparatorChar, [StringComparison]::OrdinalIgnoreCase)) {
            throw 'A file escapes the source or upload directory.'
        }
        [void][IO.Directory]::CreateDirectory([IO.Path]::GetDirectoryName($destination))
        [IO.File]::Copy($source, $destination, $false)
        $copied++
    }
    & (Join-Path $uploadRoot 'tools\Check-Privacy.ps1') -Root $uploadRoot -ReportFile (Join-Path $uploadRoot 'PRIVACY-CHECK.json')
    Write-Output "已准备 $copied 个文件。上传目录为 $uploadRoot"
} finally {
    Pop-Location
    $OutputEncoding = $previousPipelineEncoding
    [Console]::OutputEncoding = $previousConsoleEncoding
}
