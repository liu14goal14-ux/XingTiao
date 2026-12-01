<p align="center">
  <img src="assets/banner.png" width="100%" alt="星调 XingTiao" />
</p>

<p align="center">
  <a href="https://github.com/liu14goal14-ux/XingTiao/releases/latest"><img src="https://img.shields.io/github/v/release/liu14goal14-ux/XingTiao?include_prereleases&label=%E6%9C%80%E6%96%B0%E7%89%88%E6%9C%AC&style=flat-square&color=EBA42C" alt="最新版本" /></a>
  <img src="https://img.shields.io/badge/One%20UI-7.0%20%E5%8F%8A%E4%BB%A5%E4%B8%8A%20%E5%9B%BD%E8%A1%8C-2760DC?style=flat-square" alt="One UI 7.0 及以上 国行" />
  <img src="https://img.shields.io/badge/%E6%9D%83%E9%99%90-%E5%85%8D%20Root%20%C2%B7%20Shizuku-32A155?style=flat-square" alt="免 Root · Shizuku" />
  <img src="https://img.shields.io/badge/%E8%81%94%E7%BD%91-%E9%9B%B6%E8%81%94%E7%BD%91%E6%9D%83%E9%99%90-3883D1?style=flat-square" alt="零联网权限" />
</p>

<p align="center">
  面向国行三星手机的免Root调校工具：调整系统隐藏设置、管理应用后台、停用预装和广告组件，每项修改都可以撤回。
</p>

<p align="center">
  <a href="https://github.com/liu14goal14-ux/XingTiao/releases/latest"><b>下载最新版本</b></a> &nbsp;·&nbsp;
  <a href="#下载安装">安装说明</a> &nbsp;·&nbsp;
  <a href="#常见问题">常见问题</a>
</p>

<p align="center">
  <img src="assets/showcase.png" width="100%" alt="星调界面预览" />
</p>

---

## 核心能力

<table width="100%">
  <tr>
    <td width="50%" valign="top">
      <h3>概览与电量去向</h3>
      <p>汇总设置、后台和预装三部分的调整进度，读取系统电量统计按应用列出耗电，并显示息屏耗电、网络切换次数和电池健康度。</p>
    </td>
    <td width="50%" valign="top">
      <h3>系统设置与广告清理</h3>
      <p>隐藏设置按广告与推送、屏幕与手势、网络、系统四类整理，每项写明为什么改、改了有什么影响。广告方面可拦截应用跳转、屏蔽摇一摇广告、停用推广组件。</p>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>应用后台三档</h3>
      <p>分后台常驻、系统托管、禁止后台三档，修改前记下系统原有状态，批量调整前先列出清单勾选确认。</p>
    </td>
    <td width="50%" valign="top">
      <h3>预装分级与撤回</h3>
      <p>预装组件按冗余预装、数据上报、功能依赖、系统核心分级，系统核心不允许停用；每次修改记下原值，可单条或全部撤回。</p>
    </td>
  </tr>
</table>

<details>
<summary>展开查看：后台三档的区别</summary>

<br />

| 档位 | 后台运行 | 后台联网 | 不受休眠限制 | 适合的应用 |
| :--- | :--- | :--- | :--- | :--- |
| 后台常驻 | 允许 | 允许 | 是 | 即时通讯、手表联动等需要一直在线的应用 |
| 系统托管 | 允许 | 允许 | 否 | 日常常用的应用，由系统按需唤醒 |
| 禁止后台 | 禁止 | 禁止 | 否 | 用完即走的工具和内容类应用，前台打开不受影响 |

</details>

---

## 下载安装

1. 安装Shizuku并通过「无线调试」启动，电池使用设为「不受限制」。Android 15、16用官方的[RikkaApps/Shizuku](https://github.com/RikkaApps/Shizuku/releases)，Android 17（One UI 9）用[thedjchi/Shizuku](https://github.com/thedjchi/Shizuku/releases)。
2. 在[Releases](https://github.com/liu14goal14-ux/XingTiao/releases/latest)下载星调安装包，安装后按提示授权Shizuku。
3. 每一项先看清说明再改，改错了可以在右上角的「修改记录」里撤回。

| 适用范围 | |
| :--- | :--- |
| **系统** | 主要在国行One UI 7.0及以上（7.0、8.0、8.5、9.0）调试过；更早的版本和其他地区固件也能安装，但没有测试过，使用风险自担 |
| **设备** | 三星Galaxy手机为主，平板也可使用 |
| **实测** | Galaxy Z Fold8（One UI 9）、Galaxy Tab S10 FE（One UI 8.5） |

---

## 四条底线

1. **免Root**：只通过Shizuku执行，不解锁、不熔断Knox、不激活设备所有者。
2. **不联网**：没有联网权限，没有统计和广告，记录只存在手机本地。
3. **只停用不卸载**：预装组件随时可以恢复。
4. **不碰安全文件夹**：安全文件夹和Knox核心组件不在可停用范围内。

---

## 常见问题

**为什么需要Shizuku？** 修改系统设置、调整后台和停用预装都需要系统调试权限，Shizuku通过无线调试提供这个权限，不需要Root。

**重启手机后要做什么？** 重新通过无线调试启动Shizuku，再打开一次星调，已做的修改都还在。

**不想用了怎么还原？** 先在「修改记录」里全部撤回，再卸载星调。

**自己编译？** 需要JDK 17和Android SDK，运行`./gradlew assembleRelease`。没有签名文件时用本机调试密钥签名，编译出的包不能覆盖安装本仓库发布的版本。

---

## 项目背景

我是三星手机的长期用户，不是专业开发者。换机和系统更新时反复处理过耗电、后台唤醒、广告推送和国行预装，就借助AI把这些操作整理成了星调，开源出来供有同样困扰的朋友使用。问题和机型反馈请提[Issues](https://github.com/liu14goal14-ux/XingTiao/issues)。

---

## 免责声明

> [!WARNING]
> 系统大版本更新前，请先在「修改记录」中撤回全部修改。是否使用、如何调整由使用者自行决定并承担风险，作者不承担责任。

本项目以[GPL-3.0](LICENSE)协议开源，为个人项目，与三星电子不存在隶属、合作或授权关系，Samsung、Galaxy、One UI等商标归各自权利人所有。本项目不包含、也不分发Shizuku本体。
