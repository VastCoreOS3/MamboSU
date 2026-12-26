import os
import re
import sys

ROOT = "manager/app/src/main/java/me/weishu/kernelsu"

WHITELIST = {
    "getValue", "setValue", "provideDelegate", "plus", "minus", "times", "div",
    "rem", "mod", "unaryMinus", "unaryPlus", "not", "inc", "dec", "contains",
    "invoke", "get", "set", "iterator", "hasNext", "next", "compareTo",
    "equals", "hashCode", "toString", "component1", "component2", "component3",
    "component4", "component5", "rangeTo", "compareValuesBy",
}

IMPORT_RE = re.compile(r"^import\s+([\w.`]+)(?:\s+as\s+(\w+))?\s*$")
PREF_DECL = re.compile(r'^\s*val prefs = remember \{ context\.getSharedPreferences\("settings"')


def skip_str(s, j):
    if s.startswith('"""', j):
        k = s.find('"""', j + 3)
        return len(s) if k < 0 else k + 3
    k = j + 1
    while k < len(s):
        c = s[k]
        if c == '\\':
            k += 2
            continue
        if c == '"':
            return k + 1
        if c == '$' and k + 1 < len(s) and s[k + 1] == '{':
            d = 1
            k += 2
            while k < len(s) and d > 0:
                if s[k] == '{':
                    d += 1
                elif s[k] == '}':
                    d -= 1
                elif s[k] == '"':
                    k = skip_str(s, k)
                    continue
                k += 1
            continue
        k += 1
    return len(s)


def scan_braces(s, depth, started):
    j, n = 0, len(s)
    while j < n:
        c = s[j]
        if c == '"':
            j = skip_str(s, j)
            continue
        if c == '/' and j + 1 < n and s[j + 1] == '/':
            break
        if c == '{':
            depth += 1
            started = True
        elif c == '}':
            depth -= 1
        j += 1
    return depth, started


def find_close(lines, start):
    depth, started = 0, False
    for i in range(start, len(lines)):
        depth, started = scan_braces(lines[i], depth, started)
        if started and depth == 0:
            return i
    return -1


def balance(lines):
    depth, started = 0, False
    for s in lines:
        depth, started = scan_braces(s, depth, started)
    return depth


def dedent(line, n=4):
    if line.strip() == "":
        return ""
    if line.startswith("//"):
        return line[n:] if line.startswith(" " * n) else line
    if line.startswith(" " * n):
        return line[n:]
    raise AssertionError("缩进不足: %r" % line)


def strip_dpi(lines):
    """移除 DPI 缩放：状态变量、density 块、provider 包装（含 body 回退）。"""
    if not any(l.strip() == "val dpiScale = 1.0f" for l in lines):
        return lines, False

    del_set, dedent_set = set(), set()

    opens = []
    for idx, s in enumerate(lines):
        st = s.strip()
        if st.startswith("CompositionLocalProvider(") and "LocalDensity" in s:
            opens.append((idx, idx))
        elif st.startswith("CompositionLocalProvider(") and idx + 1 < len(lines) \
                and "LocalDensity provides customDensity" in lines[idx + 1]:
            opens.append((idx, idx + 2))

    for (o, o_end) in opens:
        c = find_close(lines, o)
        assert c > 0, "provider 未闭合"
        assert len(lines[o]) - len(lines[o].lstrip()) == 4, lines[o]
        assert lines[c].strip() == "}", lines[c]
        assert c + 1 < len(lines) and lines[c + 1].strip() == "}", "闭合后不是函数结尾"
        body = range(o_end + 1, c)
        assert len(body) > 0
        del_set.update(range(o, o_end + 1))
        del_set.add(c)
        dedent_set.update(body)

    sd_list = [i for i, s in enumerate(lines) if s.strip() == "val systemDensity = LocalDensity.current"]
    for sd in sd_list:
        assert lines[sd + 1].strip().startswith("val customDensity = remember(systemDensity, dpiScale)")
        end = None
        for k in range(sd + 2, sd + 10):
            if lines[k].strip() == "}":
                end = k
                break
        assert end is not None and end - sd + 1 == 7, "density 块形态不符"
        del_set.update(range(sd, end + 1))

    for d in [i for i, s in enumerate(lines) if s.strip() == "val dpiScale = 1.0f"]:
        del_set.add(d)

    assert not (del_set & dedent_set)

    out = []
    for i, line in enumerate(lines):
        if i in del_set:
            continue
        out.append(dedent(line) if i in dedent_set else line)

    assert "dpiScale" not in "\n".join(out), "dpiScale 残留"
    assert "customDensity" not in "\n".join(out), "customDensity 残留"
    return out, True


def strip_orphan_prefs(lines):
    di = [i for i, l in enumerate(lines) if PREF_DECL.match(l)]
    if not di:
        return lines, False
    drop = set()
    for i in reversed(di):
        used_after = any("prefs" in lines[j] for j in range(i + 1, len(lines)))
        if not used_after:
            drop.add(i)
    if not drop:
        return lines, False
    out = []
    for i, l in enumerate(lines):
        if i in drop:
            if out and "Injeksi DPI" in out[-1]:
                out.pop()
            continue
        out.append(l)
    return out, True


def strip_unused_imports(lines):
    body = "\n".join(l for l in lines if not l.lstrip().startswith("import "))
    drop = {}
    for i, l in enumerate(lines):
        m = IMPORT_RE.match(l.strip())
        if not m:
            continue
        fq, alias = m.group(1), m.group(2)
        if fq.endswith(".*"):
            continue
        name = alias or fq.split(".")[-1].strip("`")
        if name in WHITELIST:
            continue
        if re.search(r"\b" + re.escape(name) + r"\b", body):
            continue
        drop[i] = True

    seen = {}
    for i, l in enumerate(lines):
        m = IMPORT_RE.match(l.strip())
        if not m or m.group(2):
            continue
        fq = m.group(1)
        if fq in seen and i not in drop:
            drop[i] = True
        else:
            seen.setdefault(fq, i)

    if not drop:
        return lines, False
    return [l for i, l in enumerate(lines) if i not in drop], True


def squash_blank(lines):
    out = []
    run = 0
    for l in lines:
        if l.strip() == "":
            run += 1
            if run == 1:
                out.append("")
        else:
            run = 0
            out.append(l)
    return out


def strip_material2_optin(lines):
    token = "androidx.compose.material.ExperimentalMaterialApi::class, "
    changed = False
    out = []
    for l in lines:
        if token in l:
            l = l.replace(token, "", 1)
            changed = True
        out.append(l)
    return out, changed


def main():
    changed_files = []
    for dp, _, fs in os.walk(ROOT):
        for f in sorted(fs):
            if not f.endswith(".kt"):
                continue
            path = os.path.join(dp, f)
            raw = open(path, encoding="utf-8").read()
            original = raw
            lines = raw.split("\n")

            lines, c1 = strip_dpi(lines)
            lines, c2 = strip_orphan_prefs(lines)
            lines, c3 = strip_unused_imports(lines)
            lines, c4 = strip_material2_optin(lines)
            if c1 or c2 or c3:
                lines = squash_blank(lines)

            new_raw = "\n".join(lines)
            if new_raw == original:
                continue

            b = balance(lines)
            if b != 0:
                print("ERROR: 括号不平衡 %s -> %d，已中止" % (path, b))
                sys.exit(1)

            open(path, "w", encoding="utf-8").write(new_raw)
            changed_files.append(path)

    print("已修改 %d 个文件" % len(changed_files))
    for p in changed_files:
        print("  " + p)


if __name__ == "__main__":
    main()
