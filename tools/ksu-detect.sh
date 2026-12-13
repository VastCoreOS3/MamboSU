#!/system/bin/sh
# MamboSU 上机自检（Redmi K40 / alioth 优先）
#
# 用法（需 root）:
#   adb push tools/ksu-detect.sh /data/local/tmp/ && adb shell su -c "sh /data/local/tmp/ksu-detect.sh"
# 或直接在终端模拟器里: su -c "sh /data/local/tmp/ksu-detect.sh"
#
# 退出码: 0 全部关键项通过；1 有 FAIL；2 无法读取 dmesg

PKG="com.rapli.mambosu"
PASS=0
FAIL=0
WARN=0

ok()   { PASS=$((PASS+1)); echo "  [ OK ] $1"; }
bad()  { FAIL=$((FAIL+1)); echo "  [FAIL] $1"; }
warn() { WARN=$((WARN+1)); echo "  [WARN] $1"; }
probe() { # probe <描述> <匹配串>
	if echo "$DMESG" | grep -q "$2"; then ok "$1"; else bad "$1"; fi
}

if [ "$(id -u)" != "0" ]; then
	echo "[-] 需要 root（su）执行"
	exit 1
fi

echo "== 平台 =="
echo "  kernel : $(uname -r)"
echo "  device : $(getprop ro.product.device) / $(getprop ro.build.version.release)"
echo "  zygote : $(getprop ro.zygote)"

DMESG=$(dmesg 2>/dev/null)
if [ -z "$DMESG" ]; then
	echo "[-] dmesg 不可读，无法完成内核侧校验（部分 ROM 限制了 dmesg_restrict）"
	echo "    可尝试: echo 0 > /proc/sys/kernel/dmesg_restrict"
	exit 2
fi

echo "== 内核侧 =="
if echo "$DMESG" | grep -q "welcome to KernelSU"; then
	ok "模块已加载: $(echo "$DMESG" | grep -m1 -o 'KernelSU version [0-9]*')"
else
	bad "未找到 KernelSU 启动日志（未刷入 / 未启用 CONFIG_KSU / 内核不匹配）"
fi

FEAT=$(echo "$DMESG" | grep -m1 -o 'Initialized on: .*')
[ -n "$FEAT" ] && echo "  特性: $FEAT"
case "$FEAT" in
	*syscall_table_hook*) ok "syscall 表劫持已编译进去" ;;
	*arm64_branch_link*) warn "走的是 branch-link 而非 syscall 表" ;;
	*) warn "特性串里既无 syscall_table_hook 也无 arm64_branch_link" ;;
esac

probe "syscall 表镜像命中 (adrp patched)" "table mirrored! adrp insn patched!"
if ! echo "$DMESG" | grep -q "table mirrored! adrp insn patched!"; then
	echo "        ↳ 若同时没有 'insn not found'，则是 -ERANGE，检查内核地址布局"
fi

if echo "$DMESG" | grep -q "iterate_dir found"; then
	ok "4.19 兼容探测: iterate_dir"
else
	warn "iterate_dir 探测未命中（Makefile grep 路径与实际内核对不上？）"
fi
if echo "$DMESG" | grep -q "f_op->read_iter found"; then
	ok "4.19 兼容探测: read_iter"
else
	warn "read_iter 探测未命中"
fi

AVC_OK=$(echo "$DMESG" | grep -c "avc_spoof: .* verified")
AVC_BAD=$(echo "$DMESG" | grep -cE "avc_spoof: .*(patch FAILED|VERIFY FAILED)")
if [ "$AVC_OK" -gt 0 ] && [ "$AVC_BAD" -eq 0 ]; then
	ok "AVC 伪装已验证 ${AVC_OK}/3 个调用点"
elif [ "$AVC_BAD" -gt 0 ]; then
	bad "AVC 伪装有 ${AVC_BAD} 个失败调用点（看 dmesg 里的 ret 码）"
else
	warn "无 avc_spoof 日志（CONFIG_AUDIT/ARM64/KALLSYMS 未全开？）"
fi

if echo "$DMESG" | grep -q "preinit: runner staged"; then
	ok "preinit runner 已注入"
else
	warn "preinit 未触发（ROM 的 init 路径可能不是 /system/bin/init）"
fi

if echo "$DMESG" | grep -q "Input: ksu"; then
	ok "安全模式按键监听已注册"
else
	warn "未注册输入监听（CONFIG_INPUT？）"
fi

echo "== 用户态 =="
if pm list packages 2>/dev/null | grep -q "package:$PKG"; then
	ok "管理器已安装: $PKG"
else
	bad "未安装管理器 $PKG（或改过包名但未同步 Makefile）"
fi

if command -v su >/dev/null 2>&1; then
	SV=$(su -v 2>/dev/null)
	KV=$(echo "$DMESG" | grep -m1 -o 'KernelSU version [0-9]*' | grep -o '[0-9]*')
	if [ -n "$SV" ]; then
		ok "su 可用: $SV"
		[ -n "$KV" ] && [ "$SV" != "$KV" ] && warn "su 版本($SV) 与内核版本($KV) 不一致"
	else
		warn "su 存在但无响应"
	fi
else
	bad "PATH 中找不到 su"
fi

if mount 2>/dev/null | grep -qi "kernelsu\|KSU"; then
	ok "已存在 KernelSU 相关挂载点"
else
	warn "未见挂载点（未装模块时正常）"
fi

echo
echo "== 结果: OK=$PASS  FAIL=$FAIL  WARN=$WARN =="
[ "$FAIL" -eq 0 ] && exit 0 || exit 1
