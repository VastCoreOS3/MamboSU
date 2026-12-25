# HyperSU

HyperSU 是 [KernelSU](https://github.com/tiann/KernelSU) 官方管理器的定制分支。本仓库只保留 Android 管理端（`manager/`），界面与功能按自用需求做了大幅裁剪，内核侧补丁单独放在 `xxksu` 分支。

| 项目 | 值 |
| --- | --- |
| 应用名 | HyperSU |
| 包名（applicationId） | `com.rapli.hypersu` |
| 支持架构 | 仅 `arm64-v8a` |
| minSdk / targetSdk / compileSdk | 26 / 36 / 36 |
| 构建 JDK | 21 |
| 许可 | GPL-3.0（沿用上游 KernelSU） |

> 与官方 KernelSU、原 MamboSU 包名均不同，可共存安装，但同一台设备上请只保留一个管理器。

## 与上游的差异

**包与品牌**

- 应用名、`applicationId` 改为 HyperSU / `com.rapli.hypersu`，多语言文案同步替换；LKM 变体标签保留 `\xx ksu`
- 保留上游 namespace `me.weishu.kernelsu` 不变（避免大面积改动 JNI / AIDL 路径）

**界面精简**

- 首页顶栏去掉版本号显示
- 首页删除「支持开发」「了解 KernelSU」两张卡片，以及对应的设置项
- 首页安装入口（安装页）整页删除，未安装时只提示「未检测到 KernelSU」
- 信息卡取消折叠，默认全部展开；新增「OS 版本」行，Android 行附带安全更新日期
- 设置页删除「检查更新」「自动越狱」等自用不需要的开关

**功能移除**

- 移除自动越狱（Magica）整套逻辑：`magica/` 包、`AppZygotePreload`、`MagicaService`、`BootCompletedReceiver`、设置页开关、首页越狱按钮、刷入时的越狱警告弹窗、重启前的越狱确认
- 保留 `Natives.isLateLoadMode`：它仍用于给脚本注入 `KSU_LATE_LOAD=1` 环境变量

**构建：只出一个包**

- `splits.abi` 与根工程的 `cmaker.abiFilters` 都只保留 `arm64-v8a`，一次构建只产出一个 APK

## 构建

需要 Android SDK（compileSdk 36、build-tools 36.1.0）、NDK 与 CMake（版本见 `gradle/libs.versions.toml`）、JDK 21。

```bash
cd manager
./gradlew assembleRelease
```

产物：

```
manager/app/build/outputs/apk/release/HyperSU_<versionName>_<versionCode>-arm64-v8a.apk
```

**版本号规则**

- `versionCode` = `30000` + 当前分支提交数
- `versionName` = `git describe --tags --always`
- 可在命令行覆盖：`./gradlew assembleRelease -PVERSION_CODE=30025 -PVERSION_NAME=1.0.0`

**签名**

签名参数从 `gradle.properties` 读取，工程内提供模板 `manager/sign.example.properties`：

```properties
KEYSTORE_FILE=key.jks
KEYSTORE_PASSWORD=***
KEY_ALIAS=***
KEY_PASSWORD=***
```

## CI

`.github/workflows/build-manager.yml` 在 `master` 分支 push（且改动落在 `manager/**` 或 `README.md`）时构建 release APK，产物以 `manager` 为名上传到 Actions Artifacts。

签名优先使用仓库 secrets：`KEYSTORE`（base64 的 jks）、`KEYSTORE_PASSWORD`、`KEY_ALIAS`、`KEY_PASSWORD`；未配置时会临时生成一套随机密钥签名，这类产物每次安装签名都不同，只适合临时试用。

## 内核侧（`xxksu` 分支）

`xxksu` 分支只包含 `kernel/`（KernelSU 内核补丁，hookless 方式）和说明文档，通过 `kernel/setup.sh` 挂进内核源码树的 `drivers/kernelsu`。

管理器相关配置在 `kernel/Makefile`：

```make
KSU_PACKAGE_NAME := com.rapli.hypersu
KSU_EXPECTED_SIZE := 0x316
KSU_EXPECTED_HASH := 559db72d...
```

- `KSU_PACKAGE_NAME` 用于 `throne_tracker.c` 扫描管理器安装包、识别管理器 uid，包名改了这里必须一起改，否则管理器会显示「未安装」
- `KSU_EXPECTED_SIZE` / `KSU_EXPECTED_HASH` 是管理器签名证书的 DER 长度与 SHA-256，`apk_sign.c` 用它校验管理器签名。**换了签名证书必须重算**，否则内核会判定签名不符

重算方式（对实际签名的 APK 或 keystore）：

```bash
keytool -exportcert -keystore key.jks -alias <alias> -storepass <pwd> -file cert.der
wc -c cert.der                    # -> KSU_EXPECTED_SIZE
openssl dgst -sha256 cert.der     # -> KSU_EXPECTED_HASH
```

内核编译由 [VastCoreOS3/kernel-build-scripts](https://github.com/VastCoreOS3/kernel-build-scripts) 驱动，其中 `scripts/env.sh` 的 `MAMBOSU_SETUP_URL` / `MAMBOSU_BRANCH` 指向本仓库的 `xxksu` 分支。

## 注意

- 换包名意味着这是「另一个应用」：从官方 KernelSU / MamboSU 切换过来需先卸载旧管理器；内核侧已授权的 root 名单保存在 `/data/adb`，不受管理器包名影响，但新管理器首次启动需要重新授权 su 请求
- FileProvider authority 随包名变成 `com.rapli.hypersu.fileprovider`，依赖旧 authority 的模块或脚本需要相应调整
- 本项目与 KernelSU 官方无隶属关系，刷写内核与提权操作有风险，请自行备份

## 许可

沿用上游 KernelSU 的 [GPL-3.0](LICENSE)。
