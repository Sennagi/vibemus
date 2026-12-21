#!/usr/bin/env python
# -*- coding: utf-8 -*-
"""
GitHub Token 录入窗口（本地，无第三方依赖）

用途：把 GitHub 细粒度 PAT 安全地写进 MGAide 的 local.properties，
      不经过任何对话记录、不落 shell history。

用法：
    双击 或
    python set_github_token.py

写入位置：<repo>/local.properties  的 GITHUB_TOKEN / GITHUB_REPO 两行
   - local.properties 已在 .gitignore 第 14 行，不会进版本库
   - 已存在同名键则原地替换，不重复追加

退出码：0 成功 / 1 取消或校验失败
"""
from __future__ import annotations

import json
import os
import re
import sys
import threading
import urllib.error
import urllib.request
from pathlib import Path

try:
    import tkinter as tk
    from tkinter import ttk
except Exception:
    print("缺少 tkinter，无法打开窗口。", file=sys.stderr)
    sys.exit(1)

DEFAULT_REPO = "Sennagi/mgaide"

# 本脚本放在 tools/ 下，仓库根在上一层。
# 向上找 .git 更稳（万一以后挪位置也不会写错地方）。
def _find_repo_root() -> Path:
    here = Path(__file__).resolve().parent
    for cand in (here, *here.parents):
        if (cand / ".git").exists() or (cand / "settings.gradle.kts").exists():
            return cand
    return here.parent


REPO_ROOT = _find_repo_root()
LOCAL_PROPS = REPO_ROOT / "local.properties"

TOKEN_RE = re.compile(r"^(github_pat_[A-Za-z0-9_]{20,}|ghp_[A-Za-z0-9]{20,})$")


# ────────────────────────────── 校验 ──────────────────────────────
def verify(token: str, repo: str) -> tuple[bool, str]:
    """打 GitHub API 确认 token 有效、且能访问目标仓库。"""
    def get(url: str):
        req = urllib.request.Request(
            url,
            headers={
                "Authorization": f"Bearer {token}",
                "Accept": "application/vnd.github+json",
                "X-GitHub-Api-Version": "2022-11-28",
                "User-Agent": "mgaide-token-setup",
            },
        )
        with urllib.request.urlopen(req, timeout=20) as r:
            return r.status, json.loads(r.read().decode("utf-8"))

    try:
        status, user = get("https://api.github.com/user")
        if status != 200:
            return False, f"token 校验失败（HTTP {status}）"
        login = user.get("login", "?")

        status, data = get(f"https://api.github.com/repos/{repo}")
        if status != 200:
            return False, f"token 有效（{login}），但读不到仓库 {repo}（HTTP {status}）\n请检查 Repository access 是否勾选了这个仓库。"
        perms = data.get("permissions", {})
        if not perms.get("push"):
            return False, f"token 有效，也能读 {repo}，但**没有写权限**。\n请检查 Contents 权限是否为 Read and write。"
        return True, f"校验通过：{login} → {repo}（可读写）"
    except urllib.error.HTTPError as e:
        if e.code == 401:
            return False, "token 无效或已被销毁（HTTP 401）"
        if e.code == 403:
            return False, "token 权限不足（HTTP 403）"
        if e.code == 404:
            return False, f"读不到仓库 {repo}（HTTP 404）\n可能没勾选该仓库，或 token 无 repo 访问权。"
        return False, f"HTTP {e.code}：{e.reason}"
    except Exception as e:
        return False, f"网络异常：{type(e).__name__}: {e}"


# ──────────────────────────── 落盘 ────────────────────────────
def write_local_props(token: str, repo: str) -> str:
    lines: list[str] = []
    if LOCAL_PROPS.exists():
        lines = LOCAL_PROPS.read_text(encoding="utf-8").splitlines()

    def upsert(key: str, value: str) -> None:
        nonlocal lines
        for i, ln in enumerate(lines):
            if ln.strip().startswith(key + "=") or ln.strip() == key:
                lines[i] = f"{key}={value}"
                return
        lines.append(f"{key}={value}")

    upsert("GITHUB_TOKEN", token)
    upsert("GITHUB_REPO", repo)

    LOCAL_PROPS.write_text("\n".join(lines).rstrip() + "\n", encoding="utf-8")
    return str(LOCAL_PROPS)


# ──────────────────────────── 窗口 ────────────────────────────
class App:
    def __init__(self, root: tk.Tk) -> None:
        self.root = root
        root.title("GitHub Token 录入")
        root.resizable(False, False)

        frm = ttk.Frame(root, padding=16)
        frm.grid(row=0, column=0)

        ttk.Label(
            frm,
            text="把新 token 粘进来，然后点「校验并保存」。\n"
                 "输入框里的字符会被遮住，也不会发送到任何对话里。",
            justify="left",
        ).grid(row=0, column=0, columnspan=2, sticky="w", pady=(0, 12))

        ttk.Label(frm, text="Token").grid(row=1, column=0, sticky="w")
        self.token_var = tk.StringVar()
        self.entry = ttk.Entry(frm, textvariable=self.token_var, show="•", width=52)
        self.entry.grid(row=1, column=1, sticky="we", pady=2)
        self.token_var.trace_add("write", self._on_change)

        self.show_var = tk.BooleanVar(value=False)
        ttk.Checkbutton(
            frm, text="显示明文", variable=self.show_var, command=self._toggle_show
        ).grid(row=2, column=1, sticky="w")

        ttk.Label(frm, text="仓库").grid(row=3, column=0, sticky="w", pady=(10, 0))
        self.repo_var = tk.StringVar(value=DEFAULT_REPO)
        ttk.Entry(frm, textvariable=self.repo_var, width=52).grid(
            row=3, column=1, sticky="we", pady=(10, 0)
        )

        self.hint = ttk.Label(frm, text="", foreground="#666", wraplength=430, justify="left")
        self.hint.grid(row=4, column=0, columnspan=2, sticky="w", pady=(6, 0))

        self.status = ttk.Label(frm, text="", wraplength=430, justify="left")
        self.status.grid(row=5, column=0, columnspan=2, sticky="w", pady=(10, 0))

        btns = ttk.Frame(frm)
        btns.grid(row=6, column=0, columnspan=2, sticky="e", pady=(16, 0))
        self.save_btn = ttk.Button(btns, text="校验并保存", command=self.on_save)
        self.save_btn.grid(row=0, column=0, padx=(0, 8))
        ttk.Button(btns, text="关闭", command=root.destroy).grid(row=0, column=1)

        self.entry.focus_set()
        root.bind("<Return>", lambda _e: self.on_save())
        root.bind("<Escape>", lambda _e: root.destroy())

    def _toggle_show(self) -> None:
        self.entry.configure(show="" if self.show_var.get() else "•")

    def _on_change(self, *_a) -> None:
        v = self.token_var.get().strip()
        if not v:
            self.hint.configure(text="")
            return
        if TOKEN_RE.match(v):
            self.hint.configure(text=f"格式正常（{len(v)} 字符）", foreground="#1a7f37")
        elif v.startswith("github_pat_") or v.startswith("ghp_"):
            self.hint.configure(text="格式可疑：长度偏短，确认是否粘全。", foreground="#9a6700")
        else:
            self.hint.configure(
                text="格式不对：应以 github_pat_（细粒度）或 ghp_（经典）开头。",
                foreground="#cf222e",
            )

    def _set_status(self, text: str, ok: bool | None = None) -> None:
        color = "#666" if ok is None else ("#1a7f37" if ok else "#cf222e")
        self.status.configure(text=text, foreground=color)

    def on_save(self) -> None:
        token = self.token_var.get().strip()
        repo = self.repo_var.get().strip() or DEFAULT_REPO

        if not TOKEN_RE.match(token):
            self._set_status("token 格式不对，请检查是否粘全。", False)
            return

        self.save_btn.configure(state="disabled")
        self._set_status("正在向 GitHub 校验…", None)

        def work() -> None:
            ok, msg = verify(token, repo)
            if not ok:
                self.root.after(0, lambda: self._fail(msg))
                return
            try:
                path = write_local_props(token, repo)
            except Exception as e:
                self.root.after(0, lambda: self._fail(f"写入失败：{e}"))
                return
            self.root.after(0, lambda: self._success(msg, path))

        threading.Thread(target=work, daemon=True).start()

    def _fail(self, msg: str) -> None:
        self._set_status(msg, False)
        self.save_btn.configure(state="normal")

    def _success(self, msg: str, path: str) -> None:
        self.token_var.set("")
        self._set_status(f"{msg}\n已写入 {path}\n（该文件在 .gitignore 里，不会进版本库）", True)
        self.save_btn.configure(state="normal")


def main() -> int:
    root = tk.Tk()
    try:
        root.tk.call("tk", "scaling", 1.3)
    except Exception:
        pass
    App(root)
    root.mainloop()
    return 0


if __name__ == "__main__":
    sys.exit(main())
