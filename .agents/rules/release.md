---
trigger: model_decision
description: "发版、打 tag、升级版本号、构建 Release APK、触发 release-build.yml 并发布到 GitHub Releases 时阅读"
---

# 发版规则（每次发版一步不漏）

完整命令与注意点见 `HANDOVER.md` 第 4 节「版本发布 SOP」，此处只列检查清单：

1. 改 `android/app/build.gradle.kts`：`versionName` 补丁位 +1，`versionCode` +1。
2. 先构建 debug 并实测用户提到的每一项，再 `assembleRelease`；本地留存 `dist/dafeiyu-toolbox-<版本>.apk`。
3. 写 `dist/release-notes-<版本>.md`（改动要点 + 实测记录；大小与 SHA-256 先留待 CI 出包后回填）。
4. git 提交并推送 `main`，打 tag 推送：`git tag vX.Y.Z` → `git push origin vX.Y.Z`。
   本机代理可能导致 git/gh 走代理 502：执行前 `env -u HTTP_PROXY -u HTTPS_PROXY -u http_proxy -u https_proxy -u ALL_PROXY -u all_proxy`，git 再加 `-c http.proxy= -c https.proxy=`（Git Bash）；PowerShell 可先清空对应环境变量。
5. 建草稿 Release（**不带 `--target`**）：`gh release create vX.Y.Z --draft --title "vX.Y.Z" --notes-file dist/release-notes-<版本>.md`。
6. 触发云端构建（3 个 inputs 必须显式传）：
   `gh workflow run release-build.yml -f tag=vX.Y.Z -f asset_name=dafeiyu-toolbox-X.Y.Z.apk -f title=vX.Y.Z`
   再 `gh run watch <run_id> --exit-status` 等成功（runner 紧张时可能 20~30 分钟，用后台任务/轮询查看，不要反复重跑）。
7. 校验：`gh api repos/qbclex/dafeiyu-toolbox/releases/latest --jq '{tag:.tag_name,draft:.draft}'` 为新版本且 `draft=false`；`gh release download vX.Y.Z -p dafeiyu-toolbox-X.Y.Z.apk -D work/_rel -R qbclex/dafeiyu-toolbox --clobber` 后核对字节数与 SHA-256（**以 CI 资产为准**，本地构建哈希会略有差异）；下载站 `https://via-it-to-download.app.workbuddy.host/api/release?app=toolbox&sharecode=7UVTPGOSX7` 应已同步（有缓存，可用浏览器/WebFetch 查，curl 在 Windows 可能报证书错误）。
8. 把 CI 资产真实大小与 SHA-256 回填进 `dist/release-notes-<版本>.md` → `gh release edit vX.Y.Z --notes-file …` → 再 commit/push。
9. 在 `.workbuddy/memory/YYYY-MM-DD.md` 追加当日进展（改动要点、实测、发布数据）。
10. 测完关闭模拟器；汇报时给出发布数据与实测结论。
