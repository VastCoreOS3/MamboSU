# MamboSU（xxksu 分支）

内核侧 KernelSU 实现，基于 [Backslashxx/KernelSU](https://github.com/backslashxx/KernelSU)，
与 [RapliVx/KernelSU](https://github.com/RapliVx/KernelSU) 的 `xxksu` 分支同源。

## 集成

在内核源码根目录（含 `drivers/` 或 `common/drivers/` 的层级）执行：

```sh
curl -LSs "https://raw.githubusercontent.com/VastCoreOS3/MamboSU/xxksu/kernel/setup.sh" | bash -s xxksu
```

脚本默认克隆本仓库的 `xxksu` 分支，可用环境变量覆盖：

```sh
KSU_REPO=https://github.com/<you>/<fork> KSU_REF=<ref> bash kernel/setup.sh <commit-or-tag>
```

脚本会建立 `drivers/kernelsu` 软链接，并在 `drivers/Makefile`、`drivers/Kconfig`
中追加编译项；命令中的参数为目标 tag/commit，不存在时回落到默认分支。

回滚改动：

```sh
curl -LSs "https://raw.githubusercontent.com/VastCoreOS3/MamboSU/xxksu/kernel/setup.sh" | bash -s --cleanup
```

## 编译配置要求

- 移除所有手动 hook 实现（不再依赖手动 patch 的 hook 点）
- 关闭 `CONFIG_KPROBES`
- 开启 `CONFIG_KSU`
- 开启 `CONFIG_KSU_TAMPER_SYSCALL_TABLE`（以篡改 syscall 表的方式挂载）

AVC 日志伪装不需要额外开关：关闭 `CONFIG_KPROBES` 后，`selinux_hide` 会自动改走
`arm64_bl_patch` 改写 `avc_has_perm*` 的调用点（见 `downstream/slow_avc_audit_defs.h`）。
此前的 `CONFIG_KSU_EXTRAS` 在 Kconfig 中并不存在，仅影响启动日志里的特性字符串。

Redmi K40 / alioth 的推荐配置片段见 [`configs/alioth-k40.config`](configs/alioth-k40.config)。

## 说明

本仓库仅包含内核侧代码，权限策略、模块加载等逻辑均在 `kernel/` 下实现；
用户态请使用与 `xxksu` 分支配套的 KernelSU 管理器版本，
管理器版本与内核模块不匹配时会出现无法授权或模块列表为空的情况。
