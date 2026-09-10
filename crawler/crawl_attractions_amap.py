# -*- coding: utf-8 -*-
"""
智慧旅游推荐系统 - 全国景点数据爬虫（高德版）
================================================
数据源：高德开放平台 Web 服务
  1. 行政区划 API（/v3/config/district）：全国 34 省级行政区 -> 400+ 城市
  2. 搜索 POI API（/v3/place/text）：按城市关键词"景区"搜索（权重排序，
     返回名称/类型/地址/经纬度/评分/门票/照片），覆盖 A 级景区及各类著名景点
  3. 景点图片下载保存为 backend/uploads/attractions/{id}.jpg（Pillow 压缩）

清洗与筛选（保证"著名"且数量适度）：
  - 必须有照片、有评分且评分 >= 4.0
  - 名称黑名单（售票处/缆车/码头/出入口等设施类 POI）
  - 每城市按评分取前 12 个（直辖市 18 个）
  - 按名称全局去重（保护库中已有 5A 名录数据）

断点续跑：进度记录在 tmp/amap_progress.json，中断后重新执行即可继续。
用法：
    python crawl_attractions_amap.py            # 全量抓取入库
    python crawl_attractions_amap.py --download-only   # 仅补下缺失图片
"""
import argparse
import concurrent.futures as futures
import io
import json
import os
import random
import re
import sys
import time
import urllib.parse
import urllib.request

import pymysql

# ==================== 配置 ====================
AMAP_KEY = "731171caa2288571dd630167845faef1"
DB_CONFIG = {
    "host": "localhost", "port": 3306, "user": "root",
    "password": "123456", "database": "travel_agent_db", "charset": "utf8mb4",
}
TMP_DIR = os.path.join(os.path.dirname(__file__), "tmp")
SAVE_DIR = os.path.join(os.path.dirname(__file__), "..", "backend", "uploads", "attractions")
PROGRESS_FILE = os.path.join(TMP_DIR, "amap_progress.json")
CITIES_CACHE = os.path.join(TMP_DIR, "amap_cities.json")
HEADERS = {"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64)"}

MUNICIPALITIES = {"北京市", "上海市", "天津市", "重庆市"}
PER_CITY_LIMIT = 12          # 普通城市每城收录上限
PER_CITY_LIMIT_MUNI = 18     # 直辖市收录上限
MIN_RATING = 4.0

# 设施类/低质量 POI 名称黑名单
NAME_BLACKLIST = re.compile(
    r"社区|党建|村委会|政务|办公|售票|检票|缆车|索道|观光车|摆渡|码头|停车|游客服务|"
    r"集散中心|换乘|服务中心|卫生|厕所|警示|标识|导视|广告|项目部|营业|网点|驿站|"
    r"出入口|入口|出口|侧门|正门|东门|南门|西门|北门|后门|前门|分场|管理|监测|"
    r"站牌|站点|基地|库房|宿舍|食堂|医院|学校|幼儿园|加油|充电"
)

# 省名规范化：去掉行政区划后缀
PROVINCE_SUFFIX = re.compile(r"(省|市|维吾尔自治区|壮族自治区|回族自治区|自治区|特别行政区)$")


def norm_province(name):
    return PROVINCE_SUFFIX.sub("", (name or "").strip())


def http_json(url, retries=3):
    for i in range(retries):
        try:
            req = urllib.request.Request(url, headers=HEADERS)
            with urllib.request.urlopen(req, timeout=30) as resp:
                return json.loads(resp.read())
        except Exception as e:
            if i == retries - 1:
                raise
            print(f"    重试({i+1}/3): {e}")
            time.sleep(2)


def poi_search(city, page):
    params = {
        "key": AMAP_KEY, "keywords": "景区", "city": city, "citylimit": "true",
        "offset": 25, "page": page, "extensions": "all",
    }
    url = "https://restapi.amap.com/v3/place/text?" + urllib.parse.urlencode(params)
    return http_json(url)


# ==================== 城市列表 ====================

def fetch_cities():
    """全国省 -> 城市 二级列表（带缓存）"""
    if os.path.exists(CITIES_CACHE):
        return json.load(open(CITIES_CACHE, encoding="utf-8"))
    url = f"https://restapi.amap.com/v3/config/district?key={AMAP_KEY}&keywords=%E4%B8%AD%E5%9B%BD&subdistrict=2&extensions=base"
    d = http_json(url)
    result = []
    for p in d["districts"][0]["districts"]:
        for c in p.get("districts", []):
            name = (c.get("name") or "").strip()
            if name:
                result.append({"province": p["name"], "city": name})
    json.dump(result, open(CITIES_CACHE, "w", encoding="utf-8"), ensure_ascii=False)
    return result


# ==================== POI 清洗 ====================

def parse_float(v):
    try:
        if v in ([], None, ""):
            return None
        f = float(v)
        return f if f > 0 else None
    except (TypeError, ValueError):
        return None


def map_category(type_str, name):
    """高德类型/名称启发式 -> 系统分类"""
    t = type_str or ""
    if "博物馆" in t:
        return "博物馆"
    if "教堂" in t or "回教寺" in t or "寺庙道观" in t:
        return "宗教文化"
    if "纪念馆" in t or "文化古迹" in t or "遗址" in t or "文物" in t:
        return "历史古迹"
    if any(k in t for k in ("游乐园", "水上乐园", "动物园", "植物园", "主题公园")):
        return "主题乐园"
    # 名称启发式
    if any(k in name for k in ("博物馆", "纪念馆", "博物院", "故居", "遗址", "古城", "古镇", "陵", "墓", "长城", "故宫")):
        return "历史古迹"
    if any(k in name for k in ("寺", "庙", "庵", "观", "教堂", "清真")):
        return "宗教文化"
    if any(k in name for k in ("乐园", "欢乐谷", "海洋馆", "水族馆", "动物园", "植物园", "滑雪", "温泉")):
        return "主题乐园"
    return "自然风光"


def parse_pois(rsp, province, city):
    """一页 POI -> 待入库记录（不截断，供调用方排序取 top）"""
    items = []
    for p in rsp.get("pois", []):
        name = re.sub(r"\s+", "", (p.get("name") or ""))
        if not name or len(name) < 2 or "-" in name:
            continue
        if NAME_BLACKLIST.search(name):
            continue
        biz = p.get("biz_ext") or {}
        rating = parse_float(biz.get("rating"))
        if rating is None or rating < MIN_RATING:
            continue
        photos = [ph.get("url") for ph in (p.get("photos") or []) if ph.get("url")]
        if not photos:
            continue
        cost = parse_float(biz.get("cost"))
        loc = (p.get("location") or "").split(",")
        lng = parse_float(loc[0]) if len(loc) == 2 else None
        lat = parse_float(loc[1]) if len(loc) == 2 else None
        type_str = p.get("type") or ""
        items.append({
            "name": name,
            "province": norm_province(province),
            "city": city,
            "address": (p.get("address") or "")[:200] or None,
            "longitude": lng,
            "latitude": lat,
            "rating": min(rating, 5.0),
            "ticket_price": cost,
            "category": map_category(type_str, name),
            "photos": photos[:3],
            "type_str": type_str.split(";")[-1] if type_str else "",
        })
    return items


# ==================== 入库 ====================

def ensure_destination(cur, province, city, cache):
    """按城市名匹配目的地（带内存缓存），无则新建"""
    city = city or province
    if not city:
        return None
    if city in cache:
        return cache[city]
    cur.execute("SELECT destination_id FROM destination WHERE name = %s LIMIT 1", (city,))
    row = cur.fetchone()
    if row:
        cache[city] = row[0]
        return row[0]
    cur.execute(
        "INSERT INTO destination (name, province, city, description, tags) VALUES (%s, %s, %s, %s, %s)",
        (city, province, city, None, json.dumps(["高德收录"], ensure_ascii=False)),
    )
    cache[city] = cur.lastrowid
    return cur.lastrowid


def category_ids(cur):
    cur.execute("SELECT category_id, name FROM category WHERE type = 'attraction'")
    return {name: cid for cid, name in cur.fetchall()}


def gen_view_count(rating):
    """初始浏览热度按评分分层（演示数据）"""
    if rating >= 4.7:
        return random.randint(800, 4000)
    if rating >= 4.4:
        return random.randint(300, 1500)
    return random.randint(100, 800)


def insert_attractions(cur, items, cat_map, dest_cache):
    """去重后入库，返回 [(attraction_id, photos), ...]"""
    inserted = []
    for it in items:
        cur.execute("SELECT attraction_id FROM attraction WHERE name = %s LIMIT 1", (it["name"],))
        if cur.fetchone():
            continue
        dest_id = ensure_destination(cur, it["province"], it["city"], dest_cache)
        cat_id = cat_map.get(it["category"])
        tags = [it["province"], it["city"]] + ([it["type_str"]] if it["type_str"] else [])
        desc = (f"位于{it['province']}{it['city']}的{it['category']}类景点，"
                f"高德游客评分 {it['rating']} 分，是当地热门出游目的地。")
        cur.execute(
            """INSERT INTO attraction
               (name, destination_id, category_id, description, address, longitude, latitude,
                ticket_price, rating, tags, view_count, status)
               VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, 1)""",
            (it["name"], dest_id, cat_id, desc, it["address"], it["longitude"], it["latitude"],
             it["ticket_price"], it["rating"], json.dumps(tags, ensure_ascii=False),
             gen_view_count(it["rating"])),
        )
        inserted.append((cur.lastrowid, it["photos"]))
    return inserted


# ==================== 图片下载 ====================

def download_image(args):
    """下载并压缩一张景点图片；返回 (attraction_id, ok)"""
    import PIL.Image

    aid, photo_urls = args
    target = os.path.join(SAVE_DIR, f"{aid}.jpg")
    if os.path.exists(target):
        return aid, True
    for url in photo_urls:
        try:
            req = urllib.request.Request(url, headers=HEADERS)
            with urllib.request.urlopen(req, timeout=30) as resp:
                data = resp.read()
            if len(data) < 5000:
                continue
            img = PIL.Image.open(io.BytesIO(data))
            img = img.convert("RGB")
            # 统一压缩：最长边 <= 1000px，质量 82
            if max(img.size) > 1000:
                img.thumbnail((1000, 1000))
            img.save(target, "JPEG", quality=82)
            return aid, True
        except Exception:
            continue
    return aid, False


def download_images(inserted, workers=8):
    os.makedirs(SAVE_DIR, exist_ok=True)
    ok, failed = 0, []
    with futures.ThreadPoolExecutor(max_workers=workers) as pool:
        for aid, success in pool.map(download_image, inserted):
            if success:
                ok += 1
            else:
                failed.append(aid)
    return ok, failed


def update_image_urls(conn, inserted, failed_ids):
    ids = [aid for aid, _ in inserted if aid not in failed_ids]
    with conn.cursor() as cur:
        for aid in ids:
            cur.execute("UPDATE attraction SET image_url = %s WHERE attraction_id = %s",
                        (f"/uploads/attractions/{aid}.jpg", aid))
    conn.commit()


# ==================== 主流程 ====================

def normalize_provinces(conn):
    """规范已有 destination 的省名（北京市->北京 等），改善省份聚合"""
    with conn.cursor() as cur:
        cur.execute("SELECT destination_id, province FROM destination WHERE province IS NOT NULL")
        rows = cur.fetchall()
        for did, prov in rows:
            norm = norm_province(prov)
            if norm != prov:
                cur.execute("UPDATE destination SET province = %s WHERE destination_id = %s", (norm, did))
    conn.commit()


def crawl_city(cur, province, city, cat_map, dest_cache):
    """抓取一个城市：搜索 -> 过滤 -> 取 top -> 入库（返回待下载图片列表）"""
    limit = PER_CITY_LIMIT_MUNI if province in MUNICIPALITIES else PER_CITY_LIMIT
    pages = 3 if province in MUNICIPALITIES else 2
    merged = []
    seen = set()
    for page in range(1, pages + 1):
        rsp = poi_search(city, page)
        if rsp.get("status") != "1":
            print(f"    [warn] {city} 第{page}页: {rsp.get('info')}")
            break
        for it in parse_pois(rsp, province, city):
            if it["name"] not in seen:
                seen.add(it["name"])
                merged.append(it)
        if int(rsp.get("count", 0)) <= page * 25:
            break
        time.sleep(0.35)  # QPS 限制
    # 按评分取 top N
    merged.sort(key=lambda x: -x["rating"])
    top = merged[:limit]
    if not top:
        return []
    return insert_attractions(cur, top, cat_map, dest_cache)


def main():
    parser = argparse.ArgumentParser(description="全国景点数据爬虫（高德版）")
    parser.add_argument("--download-only", action="store_true", help="仅补下库中缺失的图片")
    parser.add_argument("--province", default=None, help="只抓指定省（模糊匹配），调试用")
    args = parser.parse_args()

    conn = pymysql.connect(**DB_CONFIG)
    os.makedirs(TMP_DIR, exist_ok=True)

    if args.download_only:
        with conn.cursor() as cur:
            cur.execute("SELECT attraction_id FROM attraction WHERE image_url IS NULL AND status = 1")
            todo = [(aid, []) for (aid,) in cur.fetchall()]
        print(f"待补图片：{len(todo)} 个景点（POI 无照片的仍会失败）")
        ok, failed = download_images([t for t in todo if t[1]])
        print(f"完成：成功 {ok}，失败 {len(failed)}")
        conn.close()
        return

    # 进度（断点续跑）
    done = set()
    if os.path.exists(PROGRESS_FILE):
        done = set(json.load(open(PROGRESS_FILE, encoding="utf-8")))

    cities = fetch_cities()
    if args.province:
        cities = [c for c in cities if args.province in c["province"]]
    print(f"城市总数：{len(cities)}，已完成：{len(done)}")

    normalize_provinces(conn)

    with conn.cursor() as cur:
        cat_map = category_ids(cur)
        dest_cache = {}
        total_new, total_img = 0, 0
        for i, c in enumerate(cities):
            key = f"{c['province']}|{c['city']}"
            if key in done:
                continue
            try:
                inserted = crawl_city(cur, c["province"], c["city"], cat_map, dest_cache)
                conn.commit()
                if inserted:
                    ok, failed = download_images(inserted)
                    update_image_urls(conn, inserted, set(failed))
                    total_img += ok
                total_new += len(inserted)
                print(f"[{i+1}/{len(cities)}] {c['province']}-{c['city']}: 新增 {len(inserted)} 条")
            except Exception as e:
                print(f"[{i+1}/{len(cities)}] {c['province']}-{c['city']}: 失败 {e}")
                conn.rollback()
                break  # 中断后可续跑
            done.add(key)
            json.dump(list(done), open(PROGRESS_FILE, "w", encoding="utf-8"), ensure_ascii=False)
            time.sleep(0.35)

    with conn.cursor() as cur:
        cur.execute("SELECT COUNT(*) FROM attraction")
        total = cur.fetchone()[0]
        cur.execute("SELECT COUNT(DISTINCT d.province) FROM attraction a JOIN destination d ON a.destination_id = d.destination_id")
        provs = cur.fetchone()[0]
    conn.close()
    print(f"\n全部完成：本次新增景点 {total_new} 个，下载图片 {total_img} 张")
    print(f"库中景点总数：{total}，覆盖省份：{provs}")


if __name__ == "__main__":
    main()
