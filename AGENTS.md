# MGAide 工作区约定

## AI 开发入口

本文件是工作区开发约定的统一入口。开始改动时用 `git status --short --branch` 确认分支和已有改动，然后按[源码地图](docs/architecture.md)找到功能入口、状态所有者和对应测试。

- 页面拿已有的状态与动作。修改有状态的功能前，先在源码地图中找到对应所有者，包括曲库、播放、账号、名片和厦门标记。`MusicViewModel` 负责接线并向现有页面提供接口。
- 新源文件按功能放入与 `package` 对应的目录。共享模型、业务规则和存储放到实际使用它们的业务包，Compose 状态观察留在 `ui/`。
- 删除候选先做全仓符号搜索，再沿实际入口核对。Manifest、路由、Widget、系统回调、Compose 预览、Gson/Room、R8 规则和旧格式迁移都有可能通过普通函数调用以外的方式使用代码。
- 提交前用 JDK 21 执行 `bash tools/check_rules.sh` 和 `./gradlew :app:testDebugUnitTest :app:assembleDebug`。Windows PowerShell 使用 `.\gradlew.bat`。真机交互或系统集成的回归验证放入 `app/src/androidTest`，有设备时运行相关用例。
- 保留既有协议字段、偏好键、Room 迁移与签名约定。移动反射模型时同时检查 `app/proguard-rules.pro`。凭据、签名私钥、运行日志、崩溃转储与本地缓存留在提交之外。
- 视觉组件优先复用现有组件与 Miuix 规范。项目沿用原有的第三方依赖授权约定，新增依赖须避开 GPL/AGPL 许可。

## 改完必做：构建 + 推送

每次代码改动验证通过后，先打包，再按本次任务约定提交和推送。有在线设备时继续装机验证。

### 1. 打包

**先分清两种包**（2026-11-29 用户口径「后面每次只打包 debug 版本让我测试，包名记得和 release 的区分开，
这样我就不用卸载 release 再安装了」）：

| 用途 | 命令 | 产物 | 包名 |
| --- | --- | --- | --- |
| **日常改动，交给用户测**（默认） | `./gradlew :app:assembleDebug` | `app/build/outputs/apk/debug/app-debug.apk` | `com.sennagi.mgaide.debug` |
| 发版 / 正式包 | `./gradlew :app:assembleRelease` | `app/build/outputs/apk/release/app-release.apk` | `com.sennagi.mgaide` |

- 两个包 applicationId 与签名都不同，**可以同时装在机器上**，互不覆盖、互不影响数据；
  debug 包是独立数据目录（设置/登录态要重来一遍），这是并存必须付的代价。
- 用户没明确说要发版时**只打 debug**，不跑 `assembleRelease`（R8 慢，用户也用不上）。
- 发版走 Release：`assembleRelease` 之后打 tag `v<versionName>`，推 GitHub，删掉除最新以外的所有 Release，再把 APK 挂到新 Release 上。执行 `bash tools/publish_release.sh` 一次做完，脚本末尾会校验远端字节数。
- 产物只放 gradle 原生输出路径，**不要复制/移动到别处**（2026-10-30 用户口径：不要 `_apk_share` 那套）。
- versionCode / versionName 在 `app/build.gradle.kts` 静态维护（具体值以该文件为准）：
  覆盖安装依赖 versionCode 单调递增，**不要随意改动或回退**。

### 2. 推送

- 按仓库惯例提交：单次改动单条 commit，中文详细说明。
  - 标题格式：`改动摘要(日期 用户要求/反馈'用户原话')`
  - 正文用 ①②③ 分条列实现要点，结尾注明实际验证方式（如 `:app:assembleDebug 通过`）。
- 主线推送沿用 Gitee 主仓约定。用 `git remote -v` 核对目标，Gitee 主仓对应 `origin` 时执行 `git push origin main`。GitHub 备份按本次任务约定推送：用户要发版或要备份时推 `git push github main`。任务指定本地分支、本地提交或其他目标时，按本次约定交付。
- 提交前 `git status` 核对只包含本次改动相关文件。

### 3. 装机

- 装的是 **debug 包**（`com.sennagi.mgaide.debug`），与设备上的正式包并存，不需要先卸载。
- 设备在线（无线 adb）时直接 `adb install -r app/build/outputs/apk/debug/app-debug.apk`，
  装完 `am force-stop com.sennagi.mgaide.debug`，避免旧代码还在跑。
- 设备不在线时，提醒用户从 `app/build/outputs/apk/debug/app-debug.apk` 自取。

## 其他惯例

- 编辑页内的交互控件一律不震动（「编辑页整体静默」口径，2026-10-26）。
- 涉及视觉/交互的改动，commit 信息里记录用户原话以便回溯口径。
