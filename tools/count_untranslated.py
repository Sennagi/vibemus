# -*- coding: utf-8 -*-
"""统计仍未被 tr() 包裹的中文文案行（正确处理跨多行的 tr(...) 调用）。"""
import os
import re
import sys

CJK = re.compile(r'"[^"]*[\u4e00-\u9fa5][^"]*"')


def scan(path):
    hits = []
    depth = 0  # 当前处于 tr( 内的括号深度；0 = 不在 tr 内
    for lineno, line in enumerate(open(path, encoding='utf-8', errors='ignore'), 1):
        stripped = line.strip()
        if depth == 0 and (stripped.startswith('//') or stripped.startswith('*') or stripped.startswith('/*')):
            continue

        in_tr = depth > 0 or 'tr(' in line
        if depth == 0 and 'tr(' in line:
            # 从 tr( 处开始计括号
            idx = line.index('tr(') + 2
            depth = line[idx:].count('(') - line[idx:].count(')')
            if depth < 0:
                depth = 0
        elif depth > 0:
            depth += line.count('(') - line.count(')')
            if depth < 0:
                depth = 0

        if not in_tr and CJK.search(line):
            hits.append((lineno, line.rstrip()))
    return hits


if __name__ == '__main__':
    root = sys.argv[1] if len(sys.argv) > 1 else 'app/src/main/java/com/sennagiapp/mgaide'
    # 仍在等翻的范围：毛怪小镇、雷达。厦门系列与探店链路已翻，不再跳过。
    skip = ('MaoGuai', 'Town', 'Radar')
    rows = []
    for dirpath, _, files in os.walk(root):
        for fn in files:
            if not fn.endswith('.kt'):
                continue
            if any(fn.startswith(s) for s in skip):
                continue
            p = os.path.join(dirpath, fn)
            hits = scan(p)
            if hits:
                rows.append((len(hits), p))
    rows.sort(reverse=True)
    print('文件', len(rows), '行', sum(r[0] for r in rows))
    for n, p in rows:
        print(n, p.replace(root + os.sep, '').replace(root + '/', ''))
