<p align="center">
  <img src="assets/banner.png" width="100%" alt="星调 XingTiao" />
</p>

<p align="center">
  <a href="https://github.com/liu14goal14-ux/XingTiao/releases/latest"><img src="https://img.shields.io/github/v/release/liu14goal14-ux/XingTiao?include_prereleases&label=%E6%9C%80%E6%96%B0%E7%89%88%E6%9C%AC&style=flat-square&color=EBA42C" alt="最新版本" /></a>
  <img src="https://img.shields.io/badge/One%20UI-7.0%20%E5%8F%8A%E4%BB%A5%E4%B8%8A%20%E5%9B%BD%E8%A1%8C-2760DC?style=flat-square" alt="One UI 7.0 及以上 国行" />
  <img src="https://img.shields.io/badge/%E6%9D%83%E9%99%90-%E5%85%8D%20Root%20%C2%B7%20Shizuku-32A155?style=flat-square" alt="免 Root · Shizuku" />
  <img src="https://img.shields.io/badge/%E8%81%94%E7%BD%91-%E9%9B%B6%E8%81%94%E7%BD%91%E6%9D%83%E9%99%90-3883D1?style=flat-square" alt="零联网权限" />
  <a href="LICENSE"><img src="https://img.shields.io/badge/%E5%8D%8F%E8%AE%AE-GPL--3.0-6E6E73?style=flat-square" alt="GPL-3.0" /></a>
</p>

<p align="center">
  星调是一款面向国行三星手机的免Root调校工具，通过Shizuku调整系统隐藏设置、管理应用后台、停用预装和广告组件，每一项修改都记录原值，可以随时撤回。
</p>

<p align="center">
  <a href="https://github.com/liu14goal14-ux/XingTiao/releases/latest"><b>下载最新版本</b></a>
</p>

<p align="center">
  <a href="#界面预览">界面预览</a> &nbsp;·&nbsp;
  <a href="#核心能力">核心能力</a> &nbsp;·&nbsp;
  <a href="#下载安装">下载安装</a> &nbsp;·&nbsp;
  <a href="#适用范围">适用范围</a> &nbsp;·&nbsp;
  <a href="#四条底线">四条底线</a> &nbsp;·&nbsp;
  <a href="#常见问题">常见问题</a> &nbsp;·&nbsp;
  <a href="#从源码编译">从源码编译</a> &nbsp;·&nbsp;
  <a href="#免责声明">免责声明</a>
</p>

---

## 界面预览

<p align="center">
  <img src="assets/showcase.png" width="100%" alt="星调四屏界面预览" />
</p>

<p align="center">
  <sub>暖灰卡片界面 · 主题色跟随系统壁纸 · 每一项修改都有记录，可以随时撤回</sub>
</p>

---

## 核心能力

<table width="100%">
  <tr>
    <td width="50%" valign="top">
      <h3>概览与电量去向</h3>
      <p>首页汇总设置调整、应用后台和预装组件三部分的进度，并读取系统自带的电量统计，按应用列出耗电分布，同时显示息屏耗电占比、网络切换次数和电池健康度。</p>
    </td>
    <td width="50%" valign="top">
      <h3>系统设置与广告清理</h3>
      <p>隐藏设置按广告与推送、屏幕与手势、网络、系统四类整理，每一项都写明为什么改、改了有什么影响，并列出对应系统设置的当前值和目标值。广告方面可以拦截应用之间的跳转、屏蔽摇一摇跳转广告、停用推广组件，并附有系统自带应用逐个关闭广告的路径，另外提供RAM Plus和预编译两个维护入口。</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>应用后台三档管控</h3>
      <p>应用后台分为后台常驻、系统托管、禁止后台三档，每一档对后台运行、联网和休眠的影响都写在说明里。修改前会记下系统原有的受限状态和待机分组，批量调整时先列出清单，勾选确认后再执行。</p>
    </td>
    <td width="50%" valign="top">
      <h3>预装分级与原值撤回</h3>
      <p>预装组件按冗余预装、数据上报、功能依赖、系统核心分为四级，系统核心组件只列出、不允许停用。每次修改前的原值都记在右上角的修改记录里，可以单条或全部撤回，撤回失败时会如实提示并保留这条记录。</p>
    </td>
  </tr>
</table>

<details>
<summary>展开查看：后台三档的区别和预装分级明细</summary>

<br />

**应用后台三档的区别**

| 档位 | 后台运行 | 后台联网 | 不受休眠限制 | 适合的应用 |
| :--- | :--- | :--- | :--- | :--- |
| 后台常驻 | 允许 | 允许 | 是 | 即时通讯、手表联动等需要一直在线的应用 |
| 系统托管 | 允许 | 允许 | 否 | 日常常用的应用，由系统按需唤醒 |
| 禁止后台 | 禁止 | 禁止 | 否 | 用完即走的工具和内容类应用，前台打开不受影响 |

**预装组件怎么分级**

- **冗余预装 / 数据上报**：推广应用安装器、用不到的贴纸和AR素材、系统诊断与质量统计、广告归因和运营商上报等，可以批量停用，只停用不卸载。
- **功能依赖**：三星生活助手、三星云、游戏优化服务（GOS）、三星智能建议等，停用后对应功能会失效，例如三星智能建议在One UI 7.0及以上关联实时简报和键盘联想，停用前会单独弹窗确认。
- **系统核心**：即圈即搜入口、智能管理器底座、微信和支付宝指纹支付、银联NFC安全服务、网络定位、国行Wear OS同步、相册编辑、三星账户、查找我的手机等，停用后支付、定位、找回手机等功能会出问题，因此只列出、不允许停用。

</details>

---

## 下载安装

1. 先安装Shizuku，并通过「无线调试」启动。Android 15、16（One UI 7.0至8.5）使用官方的[RikkaApps/Shizuku](https://github.com/RikkaApps/Shizuku/releases)；Android 17（One UI 9）上官方版可能无法启动，可改用社区维护的[thedjchi/Shizuku](https://github.com/thedjchi/Shizuku/releases)。建议把Shizuku的电池使用设为「不受限制」，避免后台被系统停掉。
2. 在[Releases](https://github.com/liu14goal14-ux/XingTiao/releases/latest)下载最新的星调安装包并安装，打开后按提示授权Shizuku。
3. 每一项先看清说明和影响再改，改错了可以在右上角的「修改记录」里撤回。

---

## 适用范围

| 项目 | 说明 |
| :--- | :--- |
| **系统版本** | One UI 7.0及以上（7.0、8.0、8.5、9.0），更早的版本不做专门适配 |
| **地区固件** | 中国大陆行货（国行），其他地区的固件不做专门适配 |
| **设备类型** | 以三星Galaxy手机为主，平板也可以使用，能调整的项目以本机实际读取到的为准 |
| **实测设备** | Galaxy Z Fold8（One UI 9 / Android 17）、Galaxy Tab S10 FE（One UI 8.5 / Android 16） |

---

## 四条底线

1. **全程免Root**：只通过Shizuku的本地调试通道执行命令，不解锁Bootloader，不熔断Knox，不激活设备所有者（Device Owner）。
2. **不联网、不收集**：软件没有申请联网权限，没有统计和广告，设置和修改记录都只保存在手机本地。
3. **只停用、不卸载**：预装组件一律用系统停用，不删除安装包，随时可以恢复原样。
4. **不碰安全文件夹**：所有读取和修改只作用于主空间（用户0），不涉及安全文件夹（`user 150`）。

---

## 常见问题

**为什么需要Shizuku？**

修改系统设置、调整应用后台和停用预装组件都需要系统调试权限，Shizuku通过无线调试把这个权限提供给星调，不需要Root。

**重启手机后要做什么？**

免Root方式启动的Shizuku在重启后会停止，需要重新通过无线调试启动。已经做的修改不受影响，其中摇一摇广告屏蔽会被系统清掉，Shizuku启动后打开一次星调即可自动恢复。

**不想用了怎么还原？**

先在「修改记录」里全部撤回，再卸载星调。如果已经卸载，手机上的修改仍然保留，重新安装星调后，设置页和预装页仍能看到当前状态并逐项改回，只是原值记录没有了。

---

## 从源码编译

需要JDK 17和Android SDK，在项目根目录执行：

```
./gradlew assembleRelease
```

没有配置签名文件时，会自动用本机的调试密钥签名，这样编译出的安装包不能覆盖安装本仓库发布的版本。

---

## 反馈与更新

各版本的改动见[Releases](https://github.com/liu14goal14-ux/XingTiao/releases)。目前仍在1.0之前的完善阶段，后续会在更多机型和One UI版本上实测，并继续精简开关清单。遇到问题请在[Issues](https://github.com/liu14goal14-ux/XingTiao/issues)里写明机型、One UI版本、Android版本和操作步骤。

---

## 项目背景

我是三星手机的长期用户，并非专业的Android开发者。这些年换机和系统更新时，反复处理过息屏耗电、后台唤醒、系统自带的广告推送、隐藏的切网开关和国行预装组件，也踩过误停核心组件导致功能异常的坑。

每次都要重新查命令、翻菜单，比较麻烦，所以我借助AI，把这些零散的操作按自己的使用习惯整理成了「星调」这个小工具。后来发现不少三星用户也有类似的困扰，就把它整理出来开源，供有需要的朋友使用和参考。

---

## 开源协议

本项目以[GPL-3.0](LICENSE)协议开源，可以自由使用、修改和再发布，但再发布的版本同样须以GPL-3.0协议公开源码。

---

## 免责声明

> [!WARNING]
> 系统大版本更新前，请先在「修改记录」中撤回全部修改。是否使用、如何调整手机设置，由使用者自行决定并承担风险。

1. **风险自担**：不同型号、地区固件以及系统大版本更新后，部分设置的行为和依赖关系可能发生变化。由此产生的功能异常、通知延迟、耗电变化、数据丢失或其他损失，本人不承担责任，也不提供适配支持。
2. **非官方及商标声明**：本项目为个人开源项目，与三星电子（Samsung Electronics）不存在任何隶属、合作或授权关系。文中提及的Samsung、Galaxy、One UI、Knox、Android、Shizuku等名称和商标归各自权利人所有，仅用于说明适用环境。本项目不包含、也不分发Shizuku本体。
