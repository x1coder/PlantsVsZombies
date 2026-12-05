# GitHub完整可运行版上传说明

本次沿用并更新项目旁的`PlantsVsZombies-GitHub`，保留代码、测试、说明、开发工具和完整图片音频。以后更新同一目录，不再生成新的带时间副本。

## 更新与检查

在开发项目中执行：

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\Prepare-GitHub.ps1 -WhatIf
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\Prepare-GitHub.ps1
```

第一条仅查看目标和检查计划；第二条按最新工作文件增量合并。无需先提交代码；未提交的新功能也会包含。脚本按Git忽略规则筛选，仅同步`src`、`tests`、`resources`、`docs`、`tools`及必要根文件，核对每个文件的SHA-256，并移除已被当前版本替代的旧项目文件。输出目录必须与开发目录分开，不允许覆盖自己或父子目录；链接路径会被拒绝。

脚本保留上传目录自己可能已有的`.git`及本地数据，不会把开发目录的历史复制过去，也不做强制推送或历史重写。本次交付的上传目录不含个人存档、编译物和旧Git历史。以后在上传目录运行产生的`out`和`save`由`.gitignore`排除。

上传目录中：

- `PRIVACY-CHECK.json`：规则扫描结果，不记录匹配到的敏感值。
- `UPLOAD-MANIFEST.sha256`：源码、素材和其他发布文件的逐文件哈希清单。
- `README.md`与`docs/游戏说明.md`：当前完整玩法与启动方法。

在上传目录运行`build.cmd`、`test.cmd source`或`run.cmd`即可复验。`run.cmd`会创建新的`out`，游戏会建立自己的存档。

## 扫描与排除范围

排除开发目录的`.git`、个人`save`、外部素材目录配置、IDE设置、编译结果、截图、日志、性能记录、密钥文件、账号配置及旧发布副本。扫描常见令牌、私钥、密码赋值、个人绝对路径、本机账号、邮箱、内网地址与学生信息。上游许可证中公开的作者署名和联系信息保留。

规则扫描不等于检查任意未知编码的所有二进制信息，也不清理已经存在的远端历史。若过去已经把敏感内容上传，删除当前文件或新增`.gitignore`并不能清除旧提交，处理流程见[GitHub官方说明](https://docs.github.com/en/authentication/keeping-your-account-and-data-secure/removing-sensitive-data-from-a-repository)。

## 上传方法

建议使用GitHub Desktop：先在GitHub创建仓库，再把该完整上传目录作为本地项目添加，检查变更列表后提交并发布。已经用此目录建过仓库时，继续提交更新即可，避免重复建立同一项目。

也可在**上传目录**使用Git：

```powershell
git init
git add .
git status --short
git commit -m "Update Plants vs Zombies course project"
```

随后按你创建的GitHub仓库页面指引配置远端并推送；已有仓库可直接使用现有远端。提交身份请在自己的Git环境中设置，需要隐藏个人邮箱时使用GitHub账号提供的`noreply`邮箱。本项目不会代替你配置账号或自动推送。

完整音频中最大文件约33.86 MiB，超过网页逐文件上传的25 MiB限制，但未超过普通Git单文件100 MiB限制；使用Git或GitHub Desktop上传完整版本，见[GitHub文件大小说明](https://docs.github.com/en/repositories/working-with-files/managing-large-files/about-large-files-on-github)。素材来源说明随项目保留。