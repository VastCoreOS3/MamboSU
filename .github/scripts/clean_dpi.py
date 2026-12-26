import os
import re
import sys

APP = "manager/app/src"
RES = APP + "/main/res"
JAVA = APP + "/main/java"

# 安全断言：Kotlin 侧 DPI 残留必须已清零
for root, _, fs in os.walk(JAVA):
    for f in fs:
        if not f.endswith(".kt"):
            continue
        src = open(os.path.join(root, f), encoding="utf-8").read()
        for tok in ("dpiScale", "customDensity"):
            if tok in src:
                print("ERROR: %s 仍含 %s" % (f, tok))
                sys.exit(1)

base = set(re.findall(r'<(?:string|plurals)\s+name="([^"]+)"',
                      open(RES + "/values/strings.xml", encoding="utf-8").read()))

ref = set()
for root, _, fs in os.walk(APP):
    r = root.replace(os.sep, "/")
    if "/res/values" in r:
        continue
    for f in fs:
        if not f.endswith((".kt", ".java", ".aidl", ".xml")):
            continue
        t = open(os.path.join(root, f), encoding="utf-8", errors="ignore").read()
        ref |= set(re.findall(r"R\.string\.(\w+)", t))
        ref |= set(re.findall(r"@string/(\w+)", t))

orphan = base - ref
print("孤儿字符串键 %d 个" % len(orphan))

pat = re.compile(r'^\s*<(string|plurals)\s+name="([^"]+)"[^>]*>.*?</\1>\s*$')

removed = 0
files = 0
for d in sorted(os.listdir(RES)):
    if not d.startswith("values"):
        continue
    p = os.path.join(RES, d, "strings.xml")
    if not os.path.exists(p):
        continue
    lines = open(p, encoding="utf-8").read().split("\n")
    keep = []
    for l in lines:
        m = pat.match(l)
        if m and m.group(2) in orphan:
            continue
        keep.append(l)
    if len(keep) != len(lines):
        open(p, "w", encoding="utf-8").write("\n".join(keep))
        removed += len(lines) - len(keep)
        files += 1

print("移除条目 %d 条，涉及 %d 个语言文件" % (removed, files))
