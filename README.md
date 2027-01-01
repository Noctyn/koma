<p align="center">
  <img src="docs/icon.jpg" alt="格间 Koma Icon" width="120" style="border-radius: 26px;" />
</p>

<h1 align="center">格间 · Koma</h1>

<p align="center">
  基于 Kotlin 与 Jetpack Compose 构建的现代原生 Android 拷贝漫画客户端<br/>
  漫画 · 轻小说 · 动画番剧 · 写真画集 · 无广告纯净阅读
</p>

---

## 应用截图

<table>
  <tr>
    <td align="center">
      <img src="docs/screenshots/01_home.png" alt="首页精选" width="210" /><br/>
      <sub><b>首页精选</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/02_detail.png" alt="漫画详情" width="210" /><br/>
      <sub><b>漫画详情</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/03_reader.png" alt="沉浸阅读" width="210" /><br/>
      <sub><b>沉浸阅读</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/04_reader_menu.png" alt="阅读器悬浮栏" width="210" /><br/>
      <sub><b>阅读器悬浮栏</b></sub>
    </td>
  </tr>
</table>

---

## 核心特性

### 1. 发现与全介质浏览
- **漫画首页与多维检索**：首页推荐、全新上架、分类筛选、日/周/月/总排行榜、专题合集、作者/题材索引与关键词搜索。
- **全介质内容中心**：原生支持 **漫画**、**轻小说**（卷目录与纯文本阅读器）、**动画番剧**（Media3 ExoPlayer 全屏手势播放器，支持多线路/倍速/选集/锁屏/自动连播）与 **写真画集**。
- **Glass Expressive 自适应界面（`core:design` 统一设计系统）**：App 与漫画阅读器共享同一套 `CmTheme` 色板、`CmAdaptiveSheet`/`CmOptionPickerSheet` 自适应底部弹层/宽屏右侧栏、`CmChip`/`CmSwitchRow`/`CmSurfaceCard` 组件与 `CmFeedback` Snackbar 反馈；手机端底部悬浮导航栏与平板端 `NavigationRail` 双布局适配。
- **现代化外观与可降级动效**：支持浅色/深色/跟随系统三种主题模式、Android 12+ Material You 动态取色开关、毛玻璃效果开关（关闭后顶底栏与弹层 100% 不透明不叠字）、自动隐藏底栏开关，以及“减弱动态”与系统动画缩放降级（关闭位移、自动轮播、闪烁 shimmer 与封面共享飞行）。全站自定义交互控件触控热区 ≥48dp、自定义 Tab/Chip/Rail 补齐 `selected`/角色读屏语义。
- **流畅转场与手势**：前进/返回方向性转场与漫画封面到详情页的共享元素过渡（非共享入口自动降级普通转场），Tab 切换交叉淡化并保留各 Tab 状态，支持重选当前 Tab 平滑回顶；搜索清空回搜索主页、脏词提示、历史清空可撤销，筛选面板草稿编辑确认后一次应用。
- **真实同源骨架与平板大屏打磨**：详情页（漫画/番剧/小说/写真）、列表与首页加载骨架与实际内容布局一一对应，统一扫光效果并支持减弱动态降级；平板端修复大屏展开导航栏显示与点击、手动收起状态在 App 内往返保持，详情/我的页按屏幕宽度智能切换双栏，次级页面顶栏与正文同宽对齐，宽屏搜索限宽居中。

### 2. 专业漫画阅读器（`feature:reader`）
- **四种阅读模式**：条漫连续下拉（Webtoon）、从左到右、从右到左、垂直翻页，支持按漫画独立记忆阅读模式与屏幕方向。
- **原生解码与大图优化**：集成 `image-decoder` + `SubsamplingScaleImageView` 瓦片渲染，支持 GIF 动图、宽图自动切分/旋转、双页拼页与偏移、自动白边裁切、边缘智能背景色、长按查看分辨率/保存相册/系统分享。
- **沉浸交互与护眼**：默认沉浸式进入漫画阅读器，合并式单 Dock 控制面板（页码进度滑条单向同步不被外部回写打断、目录/阅读模式选择/护眼/设置四动作），模式切换弹层勾选确认；5 种点击热区方案、音量键翻页、条漫自动滚动、自定义亮度与低亮压暗蒙层、护眼滤色叠加、灰度/反色模式。
- **章节分组与吐槽体验**：阅读器内目录支持按 `groupPathWord` 分组筛选、关键词搜索、仅看离线、正倒序切换与定位当前章节，未读完有进度章节自动从上次页续读（长按从头读）；前后切章不跨组误串序列；章节吐槽列表展示评论者头像，与 App 评论区共用 `CmCommentComposerBar`（多行换行、外置字数计数、防重复提交、键盘安全避让）；支持可选“章末评论”（默认开启，可在阅读设置开关），在每话最后一页展示本章评论卡片与评论者头像。
- **三级加载与无缝跨章**：离线章节直开 -> 有界磁盘 LRU 缓存 -> 3 并发网络预加载，支持前后章自动预加载与远端会话回收。

### 3. 书架、历史与离线下载
- **统一本地数据库**：基于 SQLDelight + `BundledSQLiteDriver`（开启 WAL 模式），统一管理书架收藏、自定义分组、阅读/观看历史、章节阅读状态与离线下载队列。书架支持自定义分组增删改查、排序、搜索、移除收藏可撤销（无损保留原分组归属）。
- **历史与下载队列体验**：历史记录按日历日期分组、点击漫画记录智能续读对应阅读器、左滑删除可撤销、按当前分类或全部确认清空可恢复；离线下载队列按作品分组展示标题与封面、按状态过滤、离线占用空间摘要、失败一键重试、取消/删除离线文件确认保护，下载作品即使未收藏也能显示完整元数据并直接打开离线章节。
- **云端账号与同步**：支持密码登录/注册与 **Token 快捷登录**（自动清洗前缀，登录失败本地回滚不影响原有会话）、个人资料维护、云端收藏与浏览记录同步；“我的”页精简为账号与阅读记录入口，完整设置统一收纳至右上角应用设置（手机分类列表、宽屏左右两栏）。
- **离线下载引擎**：协程并发下载（每章 3 路并发、单页自动重试、原子落盘与进度节流写入），支持取消删除与进程重启后自动恢复未完成任务。

### 4. 网络与多线路容灾（`core:network`）
- **多线路测速与自动切换**：内置官方与镜像 API 线路池、动态线路发现、自定义 API / CDN 域名配置、210 风控冷却自动轮换设备指纹与跨线路故障转移。
- **画质与格式控制**：支持 `800` / `1200` / `1500` / `raw` 画质重写、WebP 开关及 404 中间尺寸自动回退；旧版 Android 自动注入 Conscrypt 提供 TLS 1.3 支持。

---

## 下载安装

前往本仓库的 **Releases** 页面下载最新安装包：

- `arm64-v8a`：绝大多数现代 64 位 Android 手机（**推荐**，包体最小）
- `armeabi-v7a`：较老的 32 位 ARM 设备
- `universal`：全架构通用包（不确定设备架构时可选）

---

## 项目结构

```text
copymanga-v2/
├── .github/workflows/   # GitHub Actions 自动编译与 Release 发布工作流
├── app/                 # 主应用模块（Compose UI、导航、DI、动画/小说/写真界面）
├── core/
│   ├── network/         # CopyManga v3 API、签名加密、多线路管理、OkHttp 拦截器与 DTO
│   ├── data/            # SQLDelight 数据库、Repositories、偏好设置、离线下载与缓存存储
│   └── design/          # 共享设计系统：CmTheme 色板/令牌、玻璃与动效策略、自适应 Sheet、卡片与反馈组件（附 Compose Preview 画廊）
├── feature/
│   └── reader/          # 独立漫画阅读器（Webtoon / Pager 视图、原生解码、分页加载器）
└── gradle/
    └── libs.versions.toml
```

---

## 技术栈

| 类别 | 选型 |
| :--- | :--- |
| 语言与构建 | Kotlin 2.4、AGP 9.4、Gradle 9.8、Version Catalog |
| UI 与导航 | Jetpack Compose (Material 3)、Haze、Voyager |
| 依赖注入与异步 | Koin 4、Kotlinx Coroutines、Kotlinx Serialization |
| 网络与图片 | OkHttp 5 (Brotli)、Coil 3 (GIF)、Conscrypt |
| 阅读器与视频 | `mihonapp/image-decoder`、`subsampling-scale-image-view`、Media3 ExoPlayer (HLS) |
| 本地存储 | SQLDelight 2 + AndroidX Bundled SQLite (WAL) |
| 测试与日志 | JUnit 6 (Jupiter)、Kotest Assertions、MockK、Timber |

---

## 本地构建与发布

### 环境要求
- **JDK**：17 或以上（推荐 JDK 21）
- **Android SDK**：`minSdk = 26`、`targetSdk = 36`、`compileSdk = 37`

### 常用命令

```bash
# 运行单元测试
./gradlew testDebugUnitTest

# 构建 Debug APK（应用 ID 带 .dev 后缀，可与 Release 共存）
./gradlew assembleDebug

# 构建 Release APK（开启 R8 混淆、资源压缩与 arm64-v8a / armeabi-v7a / universal 分包）
./gradlew assembleRelease
```

### 自动发布（GitHub Actions）
推送 `v*` 格式的 Tag（例如 `v1.0.0`）或在 Actions 页面手动触发 **Build & Release APK** 工作流，将自动执行单元测试、构建多架构 Release APK、上传构建产物并创建 GitHub Release。

> **签名提示**：如需在 CI 中使用正式签名密钥，可在仓库 Secrets 中配置 `KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD`（未配置时默认回退 debug 签名）。

---

## 免责声明

本项目仅用于技术学习与交流，不提供、不托管任何漫画、小说、动画或图片资源。所有内容均来自第三方公开接口，版权归原作者及对应平台所有。
