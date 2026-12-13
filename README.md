## 集成

```sh
curl -LSs "https://raw.githubusercontent.com/VastCoreOS3/MamboSU/xxksu/kernel/setup.sh" | bash -s xxksu
```

## 说明

- 移除所有手动实现的 hook（钩子）
- 禁用 `CONFIG_KPROBES`
- 启用 `CONFIG_KSU` 和 `CONFIG_KSU_TAMPER_SYSCALL_TABLE`
- 如需添加 AVC 日志欺骗（avc log spoofing），请启用 `CONFIG_KSU_EXTRAS`
