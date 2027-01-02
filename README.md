<p align="center">
  <picture>
    <source media="(prefers-color-scheme: dark)" srcset="docs/logo-dark.png" />
    <source media="(prefers-color-scheme: light)" srcset="docs/logo-light.png" />
    <img src="docs/logo-light.png" alt="Koma" width="280" />
  </picture>
</p>

<h1 align="center">Koma</h1>

<p align="center">
  一个用 Kotlin + Jetpack Compose 写的第三方拷贝漫画 Android 客户端<br/>
  漫画 · 轻小说 · 动画番剧 · 写真画集 · 纯净无广告
</p>

<p align="center">
  <a href="https://github.com/Noctyn/koma/actions/workflows/ci.yml"><img src="https://github.com/Noctyn/koma/actions/workflows/ci.yml/badge.svg" alt="CI" /></a>
  <a href="https://github.com/Noctyn/koma/releases/latest"><img src="https://img.shields.io/github/v/release/Noctyn/koma?label=Release" alt="Latest Release" /></a>
  <a href="https://github.com/Noctyn/koma/releases"><img src="https://img.shields.io/github/downloads/Noctyn/koma/total?label=Downloads" alt="Downloads" /></a>
  <a href="https://noctyn.github.io/koma/"><img src="https://img.shields.io/badge/Website-noctyn.github.io%2Fkoma-6E9D26" alt="Website" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/github/license/Noctyn/koma?label=License" alt="License" /></a>
</p>

---

## 截图预览

### 手机

<table>
  <tr>
    <td align="center">
      <img src="docs/screenshots/01_home.jpg" alt="首页精选" width="210" /><br/>
      <sub><b>首页</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/02_detail.jpg" alt="漫画详情" width="210" /><br/>
      <sub><b>详情页</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/03_reader.jpg" alt="沉浸阅读" width="210" /><br/>
      <sub><b>漫画阅读</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/04_reader_menu.jpg" alt="阅读器菜单" width="210" /><br/>
      <sub><b>阅读器菜单</b></sub>
    </td>
  </tr>
  <tr>
    <td align="center">
      <img src="docs/screenshots/05_discover.jpg" alt="精选发现卡片" width="210" /><br/>
      <sub><b>精选发现</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/06_novel.jpg" alt="影音轻小说" width="210" /><br/>
      <sub><b>轻小说</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/07_search.jpg" alt="搜索首屏" width="210" /><br/>
      <sub><b>搜索与热词</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/08_search_result.jpg" alt="搜索结果" width="210" /><br/>
      <sub><b>搜索结果</b></sub>
    </td>
  </tr>
</table>

### 平板与大屏

<table>
  <tr>
    <td align="center">
      <img src="docs/screenshots/tablet_home.jpg" alt="宽屏导航与多列榜单" width="420" /><br/>
      <sub><b>宽屏导航</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/tablet_detail.jpg" alt="左右双栏详情" width="420" /><br/>
      <sub><b>双栏详情</b></sub>
    </td>
  </tr>
  <tr>
    <td align="center">
      <img src="docs/screenshots/tablet_settings.jpg" alt="左右两栏设置" width="420" /><br/>
      <sub><b>两栏设置</b></sub>
    </td>
    <td align="center">
      <img src="docs/screenshots/tablet_spread.jpg" alt="横屏双页阅读" width="420" /><br/>
      <sub><b>横屏双页阅读</b></sub>
    </td>
  </tr>
</table>

---

## 主要功能

### 浏览与内容支持
- **漫画发现**：首页推荐、最近更新、排行榜（日/周/月/总）、分类筛选、专题、作者索引和关键词搜索。
- **多内容支持**：除了漫画，也顺手把**轻小说**（卷目录 + 纯文本阅读）、**动画番剧**（ExoPlayer 播放，支持倍速、选集、多线路、锁屏和自动连播）和**写真画集**一起做了。
- **界面与大屏适配**：支持深色模式、Material You 动态取色（Android 12+），毛玻璃效果和动画都可以按需关闭；骨架屏跟实际页面布局保持一致，加载完不会突然跳一下。手机端底部导航、平板端自动切侧边栏和双栏布局；设置统一收在右上角齿轮里，手机按分类分页，宽屏左右两栏。

### 漫画阅读器
- **阅读模式**：条漫下拉、从左到右、从右到左、垂直翻页，每本漫画可以单独记住自己的阅读方向和横竖屏设置。
- **图片与大图优化**：基于原生解码与瓦片渲染，长图和大图滑动不卡顿；支持 GIF、宽图自动切分/旋转、双页拼接、自动切白边（翻页与条漫模式独立控制）、智能边缘背景色，长按可看原图分辨率、保存或分享。
- **操作与护眼**：支持自定义点击热区、四向热区反转、放大时点击优先平移、音量键翻页、条漫自动滚动，以及亮度调节、护眼滤镜、灰度/反色模式。
- **目录与吐槽**：阅读器内支持按分组筛选章节、搜索、仅看离线章节和倒序切换；章节吐槽列表和每话末尾的章末评论卡片（默认开启，可在阅读设置关闭）都会显示评论者头像。
- **预加载与缓存**：本地离线优先，配合磁盘缓存、动态预加载（含跳转取消远距离任务）、可调并发线程数和前后章节自动预加载，翻页切章更流畅。

### 书架、历史与离线下载
- **书架与历史**：本地 SQLite 存储，支持自定义书架分组、排序、搜索，误删收藏和清空历史都支持撤销；历史记录按日期归类，点开直接续读。
- **离线下载**：支持多图并发下载、单页失败自动重试和重启恢复任务；下载列表按作品归类，可以看到离线空间占用，没收藏的作品也能直接看已下载的章节。
- **账号同步**：支持账号密码登录、注册和 Token 登录（直接粘贴带 `Bearer` 或 `token=` 的串也能自动提取），可同步云端书架与浏览记录。

### 网络与画质
- **多线路与自定义域名**：内置官方和镜像线路，支持测速、自动切线和风控自动重试，也可以手动填自定义 API / CDN 地址。
- **画质控制**：可选 `800` / `1200` / `1500` / `raw` 画质和 WebP 开关，遇到缺失尺寸会自动回退；老版本 Android 内置 Conscrypt 支持 TLS 1.3。

---

## 下载安装

直接去 [Releases](../../releases) 页面下载最新 APK：

- `arm64-v8a`：现在绝大多数 64 位 Android 手机选这个（体积最小，**推荐**）
- `armeabi-v7a`：较老的 32 位设备
- `universal`：通用包，不确定架构直接下这个

---

## 项目结构

```text
copymanga-v2/
├── .github/workflows/   # GitHub Actions 自动构建与发布
├── app/                 # 主模块（UI、导航、DI、动画/小说/写真页面）
├── core/
│   ├── network/         # CopyManga API、签名加密、多线路管理与拦截器
│   ├── data/            # SQLDelight 数据库、Repository、设置与下载管理
│   └── design/          # 公共主题、基础组件与动效配置
├── feature/
│   └── reader/          # 独立漫画阅读器模块（Webtoon/Pager、解码、分页加载）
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

## 本地构建

### 环境要求
- **JDK**：17 及以上（推荐 JDK 21）
- **Android SDK**：`minSdk = 26`、`targetSdk = 36`、`compileSdk = 37`

### 常用命令

```bash
# 运行单元测试
./gradlew testDebugUnitTest

# 构建 Debug 包（包名带 .dev 后缀，可和 Release 共存）
./gradlew assembleDebug

# 构建 Release 包（启用 R8 混淆、资源压缩与多架构分包）
./gradlew assembleRelease
```

### CI 自动发布
推一个 `v*` 格式的 Tag（比如 `v1.0.0`），或者在 Actions 里手动跑 **Build & Release APK**，就会自动跑单测、打包多架构 APK 并创建 Release。

> 如果需要用正式签名打包，在仓库 Secrets 里配上 `KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD` 即可，不配默认用 debug 签名。

---

## 免责声明

- 本应用为非官方第三方客户端，仅用于技术学习与交流，不生产、上传、托管或修改任何漫画、轻小说、动画、写真或图片资源。
- 应用内展示的所有内容均来源于第三方公开接口，版权归原作者及对应平台所有。
- 离线缓存与下载的图片、文本资源仅供个人学习测试使用，请在合理期限内自行清理，不得用于任何商业用途或未经授权的二次传播。
- 请在遵守当地法律法规的前提下使用本应用；继续使用即表示您已阅读并同意上述说明。

---

## 开源协议

本项目基于 [GNU General Public License v3.0 (GPL-3.0)](LICENSE) 协议开源。
