<div align="center">
  <img src="https://github.com/RapliVx/KernelSU/blob/master/docs/mambo.jpg?raw=true" 
       width="100%" 
       style="border-radius: 15px;" 
       alt="Mambo Banner" />
       
  <h1>KernelSU（Rapli 分支）</h1>
  
  <p>
    <a href="https://github.com/raplivx/KernelSU/actions/workflows/build-manager.yml"><img src="https://github.com/raplivx/KernelSU/actions/workflows/build-manager.yml/badge.svg" alt="Build Manager"></a>
    <a href="https://github.com/raplivx/KernelSU/blob/main/LICENSE"><img src="https://img.shields.io/github/license/raplivx/KernelSU" alt="License"></a>
  </p>
  
  <p>一款面向 Android 设备、基于内核的 root 解决方案。</p>
</div>

<div align="center">

> [!NOTE]
> 官方 KernelSU 已终止对非 GKI 内核的支持。
>
> 这是非官方 KernelSU 分支，所有改动均不保证稳定！
>
> 版权归 KernelSU 作者 [@tiann](https://github.com/tiann) 所有。

</div>

## 简介

KernelSU 是一款面向 Android GKI 设备的、基于内核的 root 方案。它以内核模式运行，直接在内核空间中向用户空间应用授予 root 权限。

## 特性

1. 基于内核的 `su` 与 root 权限管理。
2. 基于 [Metamodule](https://kernelsu.org/guide/metamodule.html) 的模块系统。
3. [App Profile](https://kernelsu.org/guide/app-profile.html)：把 root 权限关进笼子里。

## 如何将带 MamboSU App 支持的 xxksu 内核驱动添加到你的内核源码中

- **xxksu 分支**

```sh
curl -LSs "https://raw.githubusercontent.com/RapliVx/KernelSU/xxksu/kernel/setup.sh" | bash -s xxksu
```

## Hook 方式

1. **系统调用 Hook（Syscall hook）：**
    - 用于可加载内核模块（LKM）或使用此 Hook 的 GKI 内核。
    - GKI 内核上的默认 Hook 方式。
    - 不支持 armv7l。
    - 需要 `CONFIG_KSU_SYSCALL_HOOK=y` 以及 `CONFIG_KPROBES=y`、`CONFIG_KRETPROBES=y`、`CONFIG_HAVE_SYSCALL_TRACEPOINTS=y`。
2. **手动 Hook（Manual hook）：**
    - [更多信息请见该仓库](https://github.com/rksuorg/kernel_patches)
    - 非 GKI 内核上的默认 Hook 方式，前提是默认关闭 `CONFIG_KPROBES`。
    - 需要 `CONFIG_KSU_MANUAL_HOOK=y`。
3. **无 Hook / MamboHook（Hookless）：**
    - 与手动 Hook 不同，这种方式无需给内核源码打补丁；只需把 KernelSU 驱动加入内核源码，并启用 `CONFIG_KSU` 和 `CONFIG_KSU_TAMPER_SYSCALL_TABLE` 两项配置。

## 兼容性说明

- **内核兼容性：**
    - Android GKI 2.0（5.10+）：aarch64、armv8l、x86_64
    - Android GKI 1.0（5.4）：aarch64、armv8l、armv7l
    - 非 GKI（4.4–4.19）：aarch64、armv8l、armv7l
- **应用兼容性（ksud/管理器）：**
    - arm64-v8a、armeabi-v7a、x86_64

## 使用

- [安装说明](https://kernelsu.org/guide/installation.html)
- [如何编译？](https://kernelsu.org/guide/how-to-build.html)
- [官方网站](https://kernelsu.org/)

## 交流讨论

- MamboSU Telegram 群组：[@KamiSkizofrenia](https://t.me/KamiSkizofrenia)

## 安全

有关报告 KernelSU 安全漏洞的信息，请参阅 [SECURITY.md](/SECURITY.md)。

## 许可证

- `kernel` 目录下的文件采用 [GPL-2.0-only](https://www.gnu.org/licenses/old-licenses/gpl-2.0.en.html)。
- 除 `kernel` 目录外的其他所有部分采用 [GPL-3.0-or-later](https://www.gnu.org/licenses/gpl-3.0.html)。

## 致谢

- [kernel-assisted-superuser](https://git.zx2c4.com/kernel-assisted-superuser/about/)：KernelSU 的创意来源。
- [Rissu](https://github.com/rsuntk)：基础 KernelSU 源码驱动。
- [Magisk](https://github.com/topjohnwu/Magisk)：强大的 root 工具。
- [genuine](https://github.com/brevent/genuine/)：apk v2 签名校验。
- [Diamorphine](https://github.com/m0nad/Diamorphine)：部分 rootkit 技巧。
- [simonpunk](https://gitlab.com/simonpunk)：susfs 附加组件。
- [rifsxd](https://github.com/rifsxd)：界面设计。
