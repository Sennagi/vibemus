# -*- coding: utf-8 -*-
"""
把 mgtown.cn 手册站抓成本地 JSON（town_guide.json），供 App 离线/直链加载。

用法：
    pip install beautifulsoup4
    python tools/town_guide/build_json.py

站点改动手册后重跑一次即可；页面清单以 /sitemap.xml 为准（爬取顺带覆盖首页导航）。
输出格式与 App 的 TownGuideBlock 一一对应，schema=1。
"""

import collections
import datetime
import json
import os
import sys
import time
import urllib.parse
import urllib.request

from bs4 import BeautifulSoup

BASE = 'https://mgtown.cn'
UA = 'Mozilla/5.0 (MGAide guide builder)'
MAX_PAGES = 80
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'town_guide.json')

BLOCK_TAGS = {'p', 'div', 'li', 'ul', 'ol', 'tr', 'td', 'th', 'table', 'pre',
              'blockquote', 'h1', 'h2', 'h3', 'h4', 'h5', 'h6', 'section',
              'details', 'summary', 'figure', 'figcaption'}


def fetch(url, retries=3):
    last = None
    for i in range(retries):
        try:
            req = urllib.request.Request(url, headers={'User-Agent': UA})
            with urllib.request.urlopen(req, timeout=30) as r:
                return r.read().decode('utf-8', 'replace'), r.geturl()
        except Exception as e:
            last = e
            time.sleep(1.5 * (i + 1))
    raise last


def clean(text):
    return text.replace('\u200b', '').replace('\xa0', ' ').strip()


def text_of(el, skip=()):
    """仿 Jsoup .text()：块级元素换行、行内元素直接拼接，避免中文被插入空格"""
    parts = []

    def rec(node):
        if node.__class__.__name__ == 'NavigableString':
            parts.append(str(node))
            return
        name = getattr(node, 'name', None)
        if not name:
            return
        name = name.lower()
        if name in skip:
            return
        if name == 'br':
            parts.append('\n')
            return
        block = name in BLOCK_TAGS
        if block:
            parts.append('\n')
        for c in node.children:
            rec(c)
        if block:
            parts.append('\n')

    rec(el)
    lines = [' '.join(l.split()) for l in ''.join(parts).split('\n')]
    return '\n'.join([l for l in lines if l]).strip()


def oneline(el, skip=()):
    return ' '.join(text_of(el, skip).split())


def norm_path(url):
    p = urllib.parse.urlparse(url).path or '/'
    if not p.endswith('/') and '.' not in p.rsplit('/', 1)[-1]:
        p += '/'
    return p


def abs_url(current, href):
    if not href:
        return None
    href = href.strip()
    if not href or href.startswith('#') or href.startswith('javascript:'):
        return None
    return urllib.parse.urljoin(current, href)


def is_internal(url):
    p = urllib.parse.urlparse(url)
    return p.scheme in ('http', 'https') and p.netloc == 'mgtown.cn' and (
        p.path == '/' or p.path.startswith('/guide'))


CANON = {}


def canon_url(url):
    """站内页面地址统一成 JSON pages 的 key（带尾斜杠），外部链接原样返回"""
    if not url:
        return url
    p = urllib.parse.urlparse(url)
    if p.netloc != 'mgtown.cn':
        return url
    frag = ('#' + p.fragment) if p.fragment else ''
    key = norm_path(url)
    if key in CANON:
        return CANON[key] + frag
    return url


def canonicalize(obj):
    if isinstance(obj, dict):
        for k, v in obj.items():
            if k in ('url', 'nav_url', 'external_url') and isinstance(v, str):
                obj[k] = canon_url(v)
            else:
                canonicalize(v)
    elif isinstance(obj, list):
        for x in obj:
            canonicalize(x)


def link_obj(current, a):
    href = abs_url(current, a.get('href'))
    if not href or not href.startswith('http'):
        return None
    return {'label': oneline(a) or href, 'url': href, 'internal': is_internal(href)}


def clean_heading(el):
    el = BeautifulSoup(str(el), 'html.parser').find(el.name)
    for a in el.select('a.header-anchor'):
        a.decompose()
    return oneline(el)


def parse_list(ul, current):
    items = []
    for li in ul.find_all('li', recursive=False):
        text = oneline(li, skip=('ul', 'ol'))
        if not text:
            continue
        links = li.select('a[href]')
        item = {'text': text}
        if len(links) == 1:
            l = link_obj(current, links[0])
            if l:
                if l['internal']:
                    item['nav_url'] = l['url']
                else:
                    item['external_url'] = l['url']
        items.append(item)
    return {'type': 'list', 'items': items}


def parse_table(table):
    header, rows = [], []
    for tr in table.select('tr'):
        ths = tr.select('th')
        if ths:
            header = [oneline(x) for x in ths]
        else:
            tds = tr.select('td')
            if tds:
                rows.append([oneline(x) for x in tds])
    return {'type': 'table', 'header': header, 'rows': rows}


def parse_callout(kind, el, current):
    title_el = el.select_one('.custom-block-title')
    default = {'tip': '提示', 'warning': '注意', 'danger': '警告', 'info': '相关信息'}.get(kind, '说明')
    title = oneline(title_el) if title_el else ''
    clone = BeautifulSoup(str(el), 'html.parser')
    for t in clone.select('.custom-block-title'):
        t.decompose()
    return {'type': 'callout', 'kind': kind, 'title': title or default, 'text': oneline(clone)}


def parse_doc_blocks(root, current):
    out = []

    def walk(el):
        for child in el.find_all(recursive=False):
            tag = child.name.lower()
            if tag == 'h1':
                continue
            elif tag in ('h2', 'h3', 'h4', 'h5'):
                out.append({'type': 'heading', 'level': int(tag[1]), 'text': clean_heading(child)})
            elif tag == 'p':
                clone = BeautifulSoup(str(child), 'html.parser')
                for a in clone.select('a.header-anchor'):
                    a.decompose()
                links = [l for l in (link_obj(current, a) for a in clone.select('a[href]')) if l]
                out.append({'type': 'paragraph', 'text': oneline(clone), 'links': links})
            elif tag in ('ul', 'ol'):
                out.append(parse_list(child, current))
            elif tag == 'table':
                out.append(parse_table(child))
            elif tag == 'pre':
                out.append({'type': 'code', 'text': child.get_text().rstrip()})
            elif tag == 'blockquote':
                out.append({'type': 'quote', 'text': oneline(child)})
            elif tag == 'img':
                src = abs_url(current, child.get('src'))
                if src:
                    out.append({'type': 'image', 'url': src})
            elif tag == 'div':
                classes = ' '.join(child.get('class', []))
                kind = next((k for k in ('tip', 'warning', 'danger', 'info', 'details')
                             if f'{k} custom-block' in classes), None)
                if kind:
                    out.append(parse_callout(kind, child, current))
                elif 'pager' in classes or 'LastUpdated' in classes or 'vp-doc-meta' in classes:
                    continue
                else:
                    walk(child)
            elif child.find_all(recursive=False):
                walk(child)

    walk(root)
    return out


def parse_home(soup, current):
    out = []
    home = soup.select_one('div.VPHome')
    if not home:
        return out
    hero = home.select_one('.VPHero')
    if hero:
        name = hero.select_one('h1 .name')
        text = hero.select_one('h1 .text')
        tagline = hero.select_one('p.tagline')
        title = ' '.join(t for t in (text_of(x) for x in (name, text) if x) if t)
        actions = [l for l in (link_obj(current, a) for a in hero.select('.actions a[href]')) if l]
        if title or actions:
            out.append({'type': 'hero', 'title': title,
                        'tagline': text_of(tagline) if tagline else '',
                        'actions': actions})
    for f in home.select('.VPFeatures .VPFeature'):
        t = f.select_one('.title')
        d = f.select_one('.details')
        if t and text_of(t):
            out.append({'type': 'feature', 'title': text_of(t),
                        'details': text_of(d) if d else ''})
    nav = soup.select_one('nav.VPNavBarMenu')
    if nav:
        cur = current.rstrip('/')
        direct, groups = [], []
        for li in nav.select('ul.list > li'):
            group_btn = li.select_one('.VPNavMenuGroup > button')
            if group_btn:
                gt = group_btn.select_one('.text')
                gtitle = text_of(gt) if gt else ''
                links = [l for l in (link_obj(current, a) for a in li.select('.VPMenu a[href]')) if l]
                links = [l for l in links if l['url'].split('#')[0].rstrip('/') != cur]
                if gtitle and links:
                    groups.append({'type': 'nav_group', 'title': gtitle, 'links': links})
            else:
                a = li.find('a', href=True)
                if a:
                    l = link_obj(current, a)
                    if l and l['url'].split('#')[0].rstrip('/') != cur:
                        direct.append(l)
        if direct:
            out.append({'type': 'nav_group', 'title': '快速入口', 'links': direct})
        out.extend(groups)
    return out


def sitemap_urls():
    try:
        xml, _ = fetch(BASE + '/sitemap.xml')
        return [u.strip() for u in xml.split('<loc>')[1:]]
    except Exception as e:
        print('sitemap unavailable:', e)
        return []


def main():
    pages = {}
    queue = collections.deque([(BASE + '/', 0)])
    seen = set()

    def push(url, depth):
        if not is_internal(url) or '#' in url:
            return
        url = url.split('?')[0]
        key = norm_path(url)
        if key not in seen and depth <= 3:
            queue.append((url, depth + 1))

    for u in sitemap_urls():
        push(u, 0)
    while queue and len(pages) < MAX_PAGES:
        url, depth = queue.popleft()
        key = norm_path(url)
        if key in seen:
            continue
        seen.add(key)
        try:
            html, final_url = fetch(url)
        except Exception as e:
            print('FAIL', url, e)
            continue
        soup = BeautifulSoup(html, 'html.parser')
        title = text_of(soup.title).split('|')[0] if soup.title else '小镇手册'
        is_home = soup.select_one('div.VPHome') is not None
        if is_home:
            blocks = parse_home(soup, final_url)
        else:
            root = soup.select_one('div.vp-doc')
            blocks = parse_doc_blocks(root, final_url) if root else []
        pages[key] = {'url': BASE + key, 'title': title or '小镇手册',
                      'kind': 'home' if is_home else 'doc', 'blocks': blocks}
        print('OK', key, len(blocks), 'blocks')
        for a in soup.select('a[href]'):
            href = abs_url(final_url, a.get('href'))
            if href:
                push(href, depth)

    for k in pages:
        CANON[k] = BASE + k
    for v in pages.values():
        v['title'] = clean(v['title'])
        canonicalize(v)

    doc = {
        'schema': 1,
        'site': BASE,
        'entry': '/',
        'generated_at': datetime.datetime.now().astimezone().isoformat(timespec='seconds'),
        'pages': pages,
    }
    with open(OUT, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(doc, f, ensure_ascii=False, indent=1)
    print('WROTE', OUT, len(pages), 'pages', os.path.getsize(OUT), 'bytes')


if __name__ == '__main__':
    main()
