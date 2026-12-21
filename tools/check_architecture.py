"""Check production package paths, dependencies and ownership of shared music state."""

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SOURCE_ROOTS = [ROOT / "app/src/main" / directory for directory in ("java", "kotlin")]
STAR_BASELINE = ROOT / "tools/star_import_baseline.txt"
PACKAGE = "com.sennagiapp.mgaide"
QUALIFIED = re.compile(r"\bcom\s*\.\s*sennagiapp\s*\.\s*mgaide(?:\s*\.\s*\w+)+")
DOTTED_NAME = r"\w+(?:\s*\.\s*\w+)*"
DECLARATION = re.compile(r"(?m)^[ \t]*package\s+(" + DOTTED_NAME + ")")
STAR_IMPORT = re.compile(r"(?m)^[ \t]*import\s+(" + DOTTED_NAME + r")\s*\.\s*\*")
PACKAGE_PATH = Path(*PACKAGE.split("."))
CODE = re.compile(r'''//[^\n]*|/\*|"""|["'{}]''')
BLOCK = re.compile(r"/\*|\*/")
MUSIC_OWNERS = {
    "runCloudSync": "sync/MusicCloudSync",
    "runWebDavSync": "sync/MusicWebDavSync",
    "applyLanPulled": "sync/MusicLanSync",
    "loadFavorites": "MusicFavorites",
    "saveFavorites": "MusicFavorites",
    # 收藏合并规则（含墓碑）的唯一出处。三条同步链路共用，别在 VM/收藏类里重新实现。
    "resolveFavoriteMerge": "data/sync/FavoriteMerge",
    "migrateLegacyHistoryIfNeeded": "MusicPlaybackHistory",
    "startPlaybackTimer": "MusicPlaybackHistory",
    "setupControllerListener": "viewmodel/playback",
    "syncCurrentSongFromMediaItem": "viewmodel/playback",
    "reorderPlayerTimeline": "viewmodel/playback",
    "applyLoggedInProfile": "viewmodel/account/MusicAccountSession",
    "loadBaseMgProfileFromPrefs": "viewmodel/account",
    "fetchMgMaobaPostsPage": "viewmodel/account/MaobaPostSource",
    "fetchQukuList": "viewmodel/library/MusicLibraryCatalog",
    "loadContentSnapshotIntoEmptyLists": "viewmodel/library/MusicLibraryCatalog",
    "drainSongFieldSync": "viewmodel/library/LibrarySongCache",
    "saveCardWithRetry": "viewmodel/cards/ExchangedCardHistory",
    "loadExchangedCardDeletes": "viewmodel/cards/CardDeletionLedger",
    "resolveCurrentExchangeGeoInfoOrNull": "viewmodel/cards/ExchangeLocationResolver",
    "loadXiamenMarks": "viewmodel/xiamen/XiamenMarksController",
    "awaitXiamenMarksLoaded": "viewmodel/xiamen/XiamenMarksController",
    "executeMusicDownload": "download/MusicDownloads",
}


def visible_code(source):
    """Keep lines and code inside string templates; ignore text, chars and nested comments."""
    result = list(source)

    def hide(start, end):
        result[start:end] = re.sub(r"[^\n]", " ", source[start:end])

    def skip_string(start, quote):
        # Multi-line raw strings have interpolation but no backslash escapes.
        pattern = string_patterns[quote]
        pos = start + len(quote)
        hidden = start
        while match := pattern.search(source, pos):
            token = match[0]
            pos = match.end()
            if token == quote:
                break
            if token == "${":
                hide(hidden, pos)
                pos = scan_code(pos, nesting=1)
                hidden = pos
        else:
            pos = len(source)
        hide(hidden, pos)
        return pos

    def scan_code(pos, nesting=0):
        while match := CODE.search(source, pos):
            token = match[0]
            pos = match.end()
            if token.startswith("//"):
                hide(match.start(), pos)
            elif token == "/*":
                depth = 1
                for delimiter in BLOCK.finditer(source, pos):
                    depth += 1 if delimiter[0] == "/*" else -1
                    if depth == 0:
                        pos = delimiter.end()
                        break
                else:
                    pos = len(source)
                hide(match.start(), pos)
            elif token in string_patterns:
                pos = skip_string(match.start(), token)
            elif nesting:
                nesting += 1 if token == "{" else -1
                if nesting == 0:
                    return pos
        return len(source)

    string_patterns = {
        '"': re.compile(r'\\.|\$\{|"'),
        '"""': re.compile(r'\$\{|"""'),
        "'": re.compile(r"\\.|'"),
    }
    scan_code(0)
    return "".join(result)


def favorite_merge_violations(relative_path, code):
    """收藏合并规则只允许在 data/sync/FavoriteMerge.kt 里实现。

    判据 D（收口必须交付拦截）：把逻辑搬到唯一出处这个动作本身不产生任何可观测差异，
    编译绿、测试绿。不配检查的话，下一个人在收藏类里重新写一份并集逻辑，没有任何信号 ——
    这正是 2026-12-01 之前三条链路各写一套判据、彼此不一致的成因。
    """
    owner = PACKAGE_PATH / "data/sync/FavoriteMerge.kt"
    if relative_path == owner:
        return
    if relative_path.suffix != ".kt":
        return
    for match in re.finditer(r"\bfun\s+(resolveFavoriteMerge|pruneFavoriteTombstones)\s*\(", code):
        yield (
            code.count("\n", 0, match.start()) + 1,
            f"{match[1]} 的实现归 data/sync/FavoriteMerge，请从那里调用（三条同步链路共用一套判据）",
        )


def violations(relative_path, code):
    """relative_path is measured from the Java/Kotlin source root, code has trivia masked."""
    declaration = DECLARATION.search(code)
    package = re.sub(r"\s+", "", declaration[1]) if declaration else ""
    in_app_dir = relative_path.parts[:len(PACKAGE_PATH.parts)] == PACKAGE_PATH.parts
    if not (in_app_dir or package == PACKAGE or package.startswith(PACKAGE + ".")):
        return

    if package != ".".join(relative_path.parent.parts):
        line = code.count("\n", 0, declaration.start()) + 1 if declaration else 1
        yield line, f"声明的包 {package!r} 和源码目录 {relative_path.parent.as_posix()!r} 不匹配"

    # Derive dependency direction from the declared package even when a file is misplaced.
    subpackage = package[len(PACKAGE) + 1:].split(".")
    feature = subpackage[0]
    blocked = []
    if feature in ("data", "download", "viewmodel"):
        blocked.append(f"{PACKAGE}.ui")
    if feature in ("data", "download"):
        blocked.append(f"{PACKAGE}.viewmodel")
    if feature == "viewmodel" and len(subpackage) > 1:
        blocked.append(f"{PACKAGE}.viewmodel.MusicViewModel")

    if blocked:
        for match in QUALIFIED.finditer(code):
            name = re.sub(r"\s+", "", match[0])
            if any(name == prefix or name.startswith(prefix + ".") for prefix in blocked):
                yield code.count("\n", 0, match.start()) + 1, f"业务代码反向依赖 {name}，请使用对应功能的数据模型、规则或接口"

    is_vm = relative_path == PACKAGE_PATH / "viewmodel/MusicViewModel.kt"
    if is_vm:
        for match in re.finditer(r"\bfun\s+(\w+)\s*\(", code):
            owner = MUSIC_OWNERS.get(match[1])
            if owner:
                yield code.count("\n", 0, match.start()) + 1, f"{match[1]} 的实现归 {owner}，请从 VM 调用现有入口"

    if "MusicViewModel" in code:
        yield from instance_violations(relative_path, code, is_vm)


def violations_entry(relative_path, code):
    """组合入口：把各条独立检查串起来，避免主循环里堆一长串调用。"""
    yield from violations(relative_path, code)
    yield from favorite_merge_violations(relative_path, code)


def instance_violations(path, code, is_vm):
    aliases = re.findall(r"\bimport\s+com\.sennagiapp\.mgaide\.viewmodel\.MusicViewModel\s+as\s+(\w+)", code)
    vm_type = r"(?:com\.sennagiapp\.mgaide\.viewmodel\.)?(?:" + "|".join(["MusicViewModel", *aliases]) + ")"
    factories = ["viewModel", "viewModels", "activityViewModels"]
    aliases = re.findall(r"\bimport\s+androidx\.(?:\w+\.)*(?:viewModels?|activityViewModels)\s+as\s+(\w+)", code)
    factory = "(?:" + "|".join(factories + aliases) + ")"
    creation = "|".join((
        rf"(?P<constructor>\b{vm_type}\s*\()",
        rf"\b{factory}\s*<\s*{vm_type}\s*>",
        rf":\s*{vm_type}\s*(?:=|by)\s*(?:[\w.]+\.)?{factory}\s*\(",
    ))
    for match in re.finditer(creation, code):
        if match["constructor"]:
            if path == PACKAGE_PATH / "MGAideApplication.kt":
                continue
            if is_vm and re.search(r"\bclass\s+$", code[:match.start()]):
                continue
        yield code.count("\n", 0, match.start()) + 1, "请从 MGAideApplication 取得共享音乐 VM，或传入所需状态与动作"


def main():
    errors = 0
    files = 0
    stars = set()
    for root in SOURCE_ROOTS:
        for path in sorted(root.rglob("*")):
            if path.suffix not in (".kt", ".java"):
                continue
            files += 1
            relative = path.relative_to(root)
            code = visible_code(path.read_text(encoding="utf-8-sig"))
            if path.suffix == ".kt":
                for match in STAR_IMPORT.finditer(code):
                    name = re.sub(r"\s+", "", match[1])
                    stars.add(f"{relative.as_posix()}:import {name}.*")
            for line, message in violations_entry(relative, code):
                print(f"{path.relative_to(ROOT).as_posix()}:{line}: {message}")
                errors += 1
    if not files:
        sys.exit("找不到应用生产源码")
    baseline = set(STAR_BASELINE.read_text(encoding="utf-8-sig").splitlines())
    for new in sorted(stars - baseline):
        print(f"{new}  请改为显式导入")
    for stale in sorted(baseline - stars):
        print(f"{stale}  请从 tools/star_import_baseline.txt 删除已消化的豁免")
    if stars != baseline:
        errors += 1
    if not errors:
        print(f"  ✓ 已核对 {files} 个生产源码文件，现有星号导入豁免 {len(stars)} 条")
    return int(bool(errors))


if __name__ == "__main__":
    sys.exit(main())
