param(
    [string]$Root = (Join-Path $PSScriptRoot '..'),
    [string[]]$Files = @(),
    [string]$ReportFile = ''
)

# Report file names and line numbers only. Never echo a matched credential.
$ErrorActionPreference = 'Stop'
$rootPath = [IO.Path]::GetFullPath($Root).TrimEnd([IO.Path]::DirectorySeparatorChar)
$prefix = $rootPath + [IO.Path]::DirectorySeparatorChar
if ($Files.Count -eq 0) {
    $Files = @(Get-ChildItem -LiteralPath $rootPath -Force -Recurse -File | ForEach-Object {
        $_.FullName.Substring($prefix.Length).Replace('\', '/')
    } | Where-Object { $_ -notmatch '(^|/)(\.git|out|save|\.idea|\.vscode|github-upload[^/]*)/' })
}
$textExtensions = @('.java','.md','.txt','.ps1','.cmd','.bat','.sh','.xml','.json','.properties','.cjs','.js',
    '.yml','.yaml','.nuspec','.psmdcp','.reanim','.cpp','.h','.c','.conf','.config','.ini','.html','.css','.csv')
$rules = [ordered]@{
    LocalPath = '(?i)(?<![A-Za-z])[A-Z]:[\\/]|/(?:Users|home)/[^\s/]+|[f]ile://'
    GitHubToken = '\b(?:gh[pousr]_[A-Za-z0-9]{25,}|github_pat_[A-Za-z0-9_]{25,})\b'
    CloudAccessKey = '\b(?:AKIA|ASIA)[A-Z0-9]{16}\b'
    ApiToken = '\bsk-(?:proj-)?[A-Za-z0-9_-]{25,}\b'
    PrivateKey = '-----BEGIN (?:RSA |EC |OPENSSH |DSA )?PRIVATE KEY-----'
    SecretAssignment = '(?i)(?:password|passwd|api[_-]?key|access[_-]?token|client[_-]?secret)\s*[:=]\s*[\x22\x27][^\x22\x27]{8,}[\x22\x27]'
    PrivateAddress = '\b(?:192\.168\.\d{1,3}\.\d{1,3}|10\.\d{1,3}\.\d{1,3}\.\d{1,3}|172\.(?:1[6-9]|2\d|3[01])\.\d{1,3}\.\d{1,3})\b'
    Email = '[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}'
    StudentDetails = '(?:学号|手机号)\s*[:：]\s*\d+|姓名\s*[:：]\s*[^\s]+'
}
if ($env:USERNAME -and $env:USERNAME.Length -ge 3) {
    $rules['LocalAccount'] = '(?i)(?<![A-Za-z0-9_])' + [regex]::Escape($env:USERNAME) + '(?![A-Za-z0-9_])'
}
$findings = [Collections.Generic.List[object]]::new()
$scanned = 0
foreach ($relative in $Files) {
    $relative = $relative.Replace('\', '/')
    $path = [IO.Path]::GetFullPath((Join-Path $rootPath $relative))
    if (!$path.StartsWith($prefix, [StringComparison]::OrdinalIgnoreCase)) { throw 'A file escapes the project directory.' }
    if (!(Test-Path -LiteralPath $path -PathType Leaf)) { continue }
    # 输出报告不是待扫描输入，重复执行时保持扫描数量和报告稳定。
    if ($ReportFile -and $path -eq [IO.Path]::GetFullPath($ReportFile)) { continue }
    if ($relative -match '(^|/)(\.git|save|out|\.idea|\.vscode|\.aws|\.ssh|\.codex|\.agents)/|(^|/)\.env(?:\.|$)|(^|/)\.(?:gitconfig|git-credentials|npmrc|pypirc|netrc|envrc|history)$|(^|/)ConsoleHost_history\.txt$|\.(?:pem|key|p12|pfx|jks|keystore|iml|sav|save|dmp)$') {
        $findings.Add([pscustomobject]@{ File=$relative; Line=0; Kind='PrivateOrGeneratedFile' })
        continue
    }
    if ([IO.Path]::GetExtension($path).ToLowerInvariant() -notin $textExtensions -and
        [IO.Path]::GetFileName($path) -notin @('.gitignore','.gitattributes')) { continue }
    $scanned++
    $content = [IO.File]::ReadAllText($path)
    foreach ($rule in $rules.GetEnumerator()) {
        # Preserve upstream authors' public contact details in third-party licenses.
        if ($rule.Key -eq 'Email' -and $relative -match '(?i)(^|/)(Licenses?|third[-_]?party)/|(^|/)(AUTHORS|COPYRIGHT)(\.|$)') { continue }
        foreach ($match in [regex]::Matches($content, $rule.Value)) {
            $line = 1 + [regex]::Matches($content.Substring(0, $match.Index), "`n").Count
            $findings.Add([pscustomobject]@{ File=$relative; Line=$line; Kind=$rule.Key })
        }
    }
}
$report = [ordered]@{
    TextFilesScanned=$scanned
    Findings=@($findings.ToArray())
    Note='Pattern-based text and file-name checks; upstream license contacts are preserved. Git history is not included in the upload copy.'
}
if ($ReportFile) {
    [IO.File]::WriteAllText([IO.Path]::GetFullPath($ReportFile), ($report | ConvertTo-Json -Depth 5), [Text.UTF8Encoding]::new($false))
}
if ($findings.Count -gt 0) {
    foreach ($finding in $findings) { Write-Output ($finding.File + ':' + $finding.Line + ' [' + $finding.Kind + ']') }
    throw ('Privacy review needed: ' + $findings.Count + ' finding(s). Matched values have not been printed.')
}
Write-Output ('Privacy checks passed: ' + $scanned + ' text files; no findings.')
