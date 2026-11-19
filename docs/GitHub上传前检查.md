# GitHub上传前检查

生成上传副本：

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\tools\Prepare-GitHub.ps1
```

脚本复制当前工作目录中的最新文件，包括尚未提交的新功能。已有同名上传目录时，生成带时间的新目录，不覆盖以前的副本。上传这个新目录中的内容。

保留代码、测试、说明文档、运行脚本、完整图像音频及素材来源说明。排除个人存档、外部素材文件夹配置、IDE配置、编译结果、日志、性能录制、密钥文件、账号配置以及之前的上传副本。

不复制开发目录的 `.git`，因此旧提交中的本机路径、存档及提交身份不会进入新副本。原开发目录的存档和提交历史仍保留在本机。`.gitignore` 只防止新文件被加入，不能清除已经存在的旧提交，不能把它当作历史脱敏工具。

`tools/Check-Privacy.ps1` 在复制前后检查常见密钥、私人路径、账号名、邮箱、内网地址、学生信息和敏感文件名。检查结果只记录文件、行号和类型，不输出匹配的具体值。第三方许可证中公开的作者署名与联系邮箱保留。新目录中的 `PRIVACY-CHECK.json` 是这次扫描结果；这是规则扫描，不是对所有未知格式或任意编码信息的绝对保证。

在上传副本中运行 `build.cmd` 或 `run.cmd` 即可。运行后产生的 `out/` 和 `save/` 已被忽略，不要手动把它们拖入网页上传区。

发布时在新目录创建新仓库，再用GitHub Desktop或Git推送。当前完整资源有超过25 MiB的音频，因此不要依赖网页逐文件上传；单文件未超过普通Git仓库的100 MiB限制。[GitHub官方大小说明](https://docs.github.com/en/repositories/working-with-files/managing-large-files/about-large-files-on-github)

如果还需要隐藏以后新提交中的个人邮箱，在GitHub账号设置里启用邮箱隐私，并使用账号提供的 `noreply` 邮箱配置提交身份。副本不携带旧提交身份，也不会代替你设置GitHub账号的邮箱隐私。[GitHub提交邮箱设置](https://docs.github.com/en/account-and-profile/how-tos/email-preferences/setting-your-commit-email-address)
