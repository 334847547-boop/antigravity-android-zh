# Antigravity Android 汉化助手（无障碍悬浮层方案）

面向官方原生 Android 客户端 **Google Antigravity**（`com.google.android.apps.antigravity`，Android 14+）的非侵入式离线汉化辅助插件。

## 核心特点

- **不改官方 APK / 免 Root**：基于 Android `AccessibilityService` + `TYPE_ACCESSIBILITY_OVERLAY`，不破坏 Google 原生签名，无需额外申请 `SYSTEM_ALERT_WINDOW` 权限。
- **零联网权限**：`AndroidManifest.xml` 中不声明 `INTERNET` 权限，所有词典查询与渲染 100% 在本机离线完成。
- **防误翻内容隔离 (`ContentGuard`)**：自动跳过输入框、WebView、代码块/Diff、文件路径、Shell 命令、URL 以及超过 88 字符的长正文，避免误翻代码或 AI 对话内容。
- **单画布渲染 + 滚动防残影**：使用单个 `TranslationOverlayView` 一次性绘制所有标签（支持**覆盖模式**与**双语角标模式**），滚动时立刻隐藏旧标签并在停止后重绘。
- **悬浮切换球 + 自定义词条 + 未翻译词条采集**：可在 Antigravity 内一键切换中/英，也可随时在主界面补充自定义词条或导出未收录短 UI 词条的 JSON 模板。

## 目录结构

```text
antigravity-android-zh/
├── app/src/main/
│   ├── AndroidManifest.xml
│   ├── assets/dictionaries/
│   │   ├── zh_cn.json                # 离线静态词典
│   │   └── dynamic_rules.json        # 动态参数正则规则
│   ├── res/xml/accessibility_service_config.xml
│   └── java/io/antigravity/zhhelper/
│       ├── data/                     # 偏好设置与未翻译采集器
│       ├── engine/                   # 纯 Kotlin 翻译引擎与防误翻过滤
│       ├── service/                  # AccessibilityService、单画布浮层与悬浮球
│       └── ui/                       # 主控制面板
└── app/src/test/                     # 翻译引擎与防误翻单元测试
```

## 构建与使用

1. 使用 Android Studio 打开 `antigravity-android-zh` 目录，或在终端执行：
   ```bash
   gradle testDebugUnitTest assembleDebug
   ```
2. 将生成的 `app/build/outputs/apk/debug/app-debug.apk` 安装到 Android 14+ 手机。
3. 打开 **Antigravity 汉化助手**，点击「前往开启无障碍服务」，在系统无障碍列表中启用「Antigravity 界面中文浮层服务」。
   - **Android 14/15 侧载提示**：如果系统提示“受限设置”，可在系统 **设置 → 应用 → Antigravity 汉化助手 → 右上角更多（⋮）→ 允许受限设置** 后再开启无障碍权限。
4. 打开官方 Google Antigravity App，即可看到离线中文浮层与右上角「中 / EN」切换球。
