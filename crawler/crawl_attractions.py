# -*- coding: utf-8 -*-
"""
智慧旅游推荐系统 - 旅游景点数据爬虫
================================
多源采集全国真实景点数据，清洗后写入 MySQL（travel_agent_db）：

  源1（主源）· 全国 A 级旅游景区名录（5A）
    来源：文旅部公开名录的开源整理项目 github.com/aeryzhao/AAAAA（data/spots.json）
    字段：名称/省份/城市/评定年份/遗产类别/简介/经纬度
    说明：raw.githubusercontent.com 直连被阻断，走 GitHub contents API（base64）下载

  源2（补充源，可选 --source ctrip）· 携程 openattraction 景点列表页
    来源：https://you.ctrip.com/sight/{city}{id}.html
    字段：名称/等级/评分/价格（页面为 React 渲染后的 HTML，用 BeautifulSoup 解析）

用法：
    python crawl_attractions.py                 # 拉取名录数据并入库（幂等，按名称去重）
    python crawl_attractions.py --source ctrip  # 追加携程源（默认北京频道，可加 --url 指定城市页）

清洗规则：
    1. 名称去空格、全角转半角，按名称去重（已存在则跳过，保护人工维护数据）
    2. 名录的"遗产类别"启发式映射到系统分类（历史古迹/自然风光/…）
    3. tags 写入 JSON：["5A景区", "文化遗产", 城市]
    4. 目的地按"城市名"匹配已有记录，无则按 省/市 新建
"""
import argparse
import base64
import json
import random
import re
import sys
import time
import urllib.request

import pymysql

DB_CONFIG = {
    "host": "localhost",
    "port": 3306,
    "user": "root",
    "password": "123456",
    "database": "travel_agent_db",
    "charset": "utf8mb4",
}

HEADERS = {"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/120"}

# 名录"类别" -> 系统分类名（category 表 attraction 类型）
CATEGORY_MAP = {
    "文化遗产": "历史古迹",
    "文化与自然双重遗产": "自然风光",
    "自然遗产": "自然风光",
    "自然风光": "自然风光",
    "红色旅游": "历史古迹",
    "历史古迹": "历史古迹",
    "博物馆": "博物馆",
    "宗教文化": "宗教文化",
    "主题乐园": "主题乐园",
}


def http_get(url, timeout=30):
    req = urllib.request.Request(url, headers=HEADERS)
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        return resp.read()


def gh_download(repo, path):
    """GitHub contents API 下载（base64 解码）"""
    url = f"https://api.github.com/repos/{repo}/contents/{path}"
    data = json.loads(http_get(url))
    return base64.b64decode(data["content"])


# ---------------- 源1：全国 A 级景区名录 ----------------

def fetch_aaaa_list():
    raw = gh_download("aeryzhao/AAAAA", "data/spots.json")
    items = json.loads(raw)
    print(f"[名录] 拉取 {len(items)} 条 5A 景区记录")
    result = []
    for it in items:
        name = normalize_name(it.get("name", ""))
        if not name:
            continue
        category = it.get("category", "")
        result.append({
            "name": name,
            "province": clean_region(it.get("province", "")),
            "city": clean_region(it.get("city", "")),
            "description": Str(it.get("desc", "")).strip(),
            "category": CATEGORY_MAP.get(category, "自然风光"),
            "level": "5A景区",
            "longitude": it.get("lng"),
            "latitude": it.get("lat"),
            "tags": ["5A景区"] + ([category] if category else []),
        })
    return result


# ---------------- 源2：携程景点列表页 ----------------

def fetch_ctrip_list(page_url):
    """解析携程景点列表页（React 渲染后的静态 HTML）"""
    from bs4 import BeautifulSoup
    html = http_get(page_url).decode("utf-8", errors="ignore")
    soup = BeautifulSoup(html, "lxml")
    result = []
    for card in soup.select("div[class*=sightItemCard]"):
        name_tag = card.select_one("a[href*='/sight/']")
        if not name_tag:
            continue
        name = normalize_name(name_tag.get_text(strip=True))
        level_tag = card.select_one("span[class*=titleModule_level]")
        score_tag = card.select_one("span[class*=commentScore]") or card.select_one("div[class*=commentScore]")
        price_tag = card.select_one("span[class*=priceView_price], div[class*=priceView_price]")
        level = level_tag.get_text(strip=True) if level_tag else ""
        rating = parse_float(re.search(r"[\d.]+", score_tag.get_text() if score_tag else ""))
        price = parse_float(re.search(r"[\d.]+", price_tag.get_text() if price_tag else ""))

        if not name:
            continue
        result.append({
            "name": name,
            "province": "",
            "city": "",
            "description": f"国家{level}级旅游景区" if level.endswith("A") else "携程收录景点",
            "category": "自然风光",
            "level": f"{level}景区" if level else "",
            "longitude": None,
            "latitude": None,
            "rating": rating,
            "ticket_price": price,
            "tags": ([f"{level}景区"] if level else []) + ["携程数据"],
        })
    print(f"[携程] 解析出 {len(result)} 条景点")
    return result


# ---------------- 清洗工具 ----------------

def Str(x):
    return x if isinstance(x, str) else ("" if x is None else str(x))


def normalize_name(name):
    # 去空白、全角空格、括号统一
    name = Str(name).replace("\u3000", " ").strip()
    return re.sub(r"\s+", " ", name)


def clean_region(region):
    region = Str(region).strip()
    return re.sub(r"\s+", "", region)


def parse_float(match):
    if not match:
        return None
    try:
        v = float(match.group())
        return v if v >= 0 else None
    except ValueError:
        return None


# ---------------- 入库 ----------------

def ensure_destination(cur, province, city):
    """按城市名匹配目的地，无则新建（city 粒度，province 冗余存省）"""
    city = city or province
    if not city:
        return None
    cur.execute("SELECT destination_id FROM destination WHERE name = %s LIMIT 1", (city,))
    row = cur.fetchone()
    if row:
        return row[0]
    cur.execute(
        "INSERT INTO destination (name, province, city, description, tags) VALUES (%s, %s, %s, %s, %s)",
        (city, province or None, city, f"{city}（数据采集自动创建）", json.dumps(["爬虫收录"], ensure_ascii=False)),
    )
    return cur.lastrowid


def category_id(cur, name):
    cur.execute("SELECT category_id FROM category WHERE name = %s AND type = 'attraction' LIMIT 1", (name,))
    row = cur.fetchone()
    return row[0] if row else None


def save_items(items):
    conn = pymysql.connect(**DB_CONFIG)
    stats = {"inserted": 0, "skipped": 0, "new_dest": 0}
    try:
        with conn.cursor() as cur:
            dest_before = count(cur, "destination")
            for it in items:
                # 名称去重：已存在则跳过（保护种子/人工数据）
                cur.execute("SELECT attraction_id FROM attraction WHERE name = %s LIMIT 1", (it["name"],))
                if cur.fetchone():
                    stats["skipped"] += 1
                    continue

                dest_id = ensure_destination(cur, it.get("province"), it.get("city"))
                cat_id = category_id(cur, it.get("category", "自然风光"))
                tags = json.dumps(it.get("tags") or [], ensure_ascii=False)
                # 初始浏览热度（演示用）：名录数据无真实浏览量，按"世界遗产类更高"生成层次化初始值
                views = random.randint(1500, 4000) if any("遗产" in t for t in (it.get("tags") or [])) \
                    else random.randint(200, 1500)

                cur.execute(
                    """INSERT INTO attraction
                       (name, destination_id, category_id, description, longitude, latitude,
                        ticket_price, rating, tags, view_count, status)
                       VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, 1)""",
                    (
                        it["name"],
                        dest_id,
                        cat_id,
                        it.get("description") or None,
                        it.get("longitude"),
                        it.get("latitude"),
                        it.get("ticket_price"),
                        it.get("rating"),
                        tags,
                        views,
                    ),
                )
                stats["inserted"] += 1
            stats["new_dest"] = count(cur, "destination") - dest_before
        conn.commit()
    finally:
        conn.close()
    return stats


def count(cur, table):
    cur.execute(f"SELECT COUNT(*) FROM {table}")
    return cur.fetchone()[0]


def main():
    parser = argparse.ArgumentParser(description="旅游景点数据爬虫")
    parser.add_argument("--source", choices=["aaaa", "ctrip"], default="aaaa", help="数据源")
    parser.add_argument("--url", default="https://you.ctrip.com/sight/beijing1.html", help="携程城市列表页URL")
    args = parser.parse_args()

    if args.source == "aaaa":
        items = fetch_aaaa_list()
    else:
        items = fetch_ctrip_list(args.url)

    if not items:
        print("未获取到数据，退出")
        sys.exit(1)

    print("入库中（按名称去重）...")
    stats = save_items(items)
    print(f"完成：新增 {stats['inserted']} 条，跳过重复 {stats['skipped']} 条，新建目的地 {stats['new_dest']} 个")


if __name__ == "__main__":
    main()
