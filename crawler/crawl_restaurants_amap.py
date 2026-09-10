# -*- coding: utf-8 -*-
"""
智慧旅游推荐系统 - 全国餐饮美食数据爬虫（高德版）
================================================
数据源：高德搜索 POI API（/v3/place/around）
  以每个城市评分最高的 top2 景点 + top2 酒店坐标为中心，搜索附近美食：
  - 景点中心半径 5km（游玩后就餐）
  - 酒店中心半径 2km（入住后就餐）
  保证收录的美食确实位于景点/酒店附近。

清洗与筛选：
  - 类型必须为餐饮服务（中餐厅/火锅/小吃快餐/外国餐厅/甜品饮品等）
  - 必须有照片、评分 >= 4.0
  - 连锁快餐黑名单（肯德基/麦当劳/华莱士等），只收"代表性特色美食"
  - 每城市按评分取前 10 家（去重），直辖市 15 家
  - 菜系映射：中餐厅->中餐(10) 西餐厅->西餐(11) 日韩->日料(12) 火锅/小吃/地方风味->地方特色(13)
  - 人均价优先取高德 biz_ext.cost，无则按菜系档位生成
  - 描述中写入与最近景点的直线距离（如"距西湖约 1.2 公里"）

图片：下载压缩为 backend/uploads/restaurants/{id}.jpg（最长边 900px）
断点续跑：进度记录在 tmp/restaurant_progress.json
用法：
    python crawl_restaurants_amap.py            # 全量抓取入库
    python crawl_restaurants_amap.py --city 海口   # 只抓指定城市（调试）
"""
import argparse
import concurrent.futures as futures
import io
import json
import math
import os
import random
import re
import time
import urllib.parse
import urllib.request

import pymysql

# ==================== 配置 ====
AMAP_KEY = "731171caa2288571dd630167845faef1"
DB_CONFIG = {
    "host": "localhost", "port": 3306, "user": "root",
    "password": "123456", "database": "travel_agent_db", "charset": "utf8mb4",
}
TMP_DIR = os.path.join(os.path.dirname(__file__), "tmp")
SAVE_DIR = os.path.join(os.path.dirname(__file__), "..", "backend", "uploads", "restaurants")
PROGRESS_FILE = os.path.join(TMP_DIR, "restaurant_progress.json")
HEADERS = {"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64)"}

PER_CITY_LIMIT = 10        # 每城市收录美食上限
PER_CITY_LIMIT_MUNI = 15  # 直辖市收录上限
MIN_RATING = 4.0
TOP_SPOT_CENTERS = 2      # 景点搜索中心数
TOP_HOTEL_CENTERS = 2      # 酒店搜索中心数
SPOT_RADIUS = 5000         # 景点附近搜索半径（米）
HOTEL_RADIUS = 2000        # 酒店附近搜索半径（米）
MUNICIPALITIES = {"北京市", "上海市", "天津市", "重庆市", "北京", "上海", "天津", "重庆"}

# 全国连锁快餐/非特色品牌黑名单（收录"代表性特色美食"而非流水线快餐）
CHAIN_BLACKLIST = re.compile(
    r"肯德基|麦当劳|必胜客|汉堡王|德克士|华莱士|赛百味|棒约翰|达美乐|"
    r"星巴克|瑞幸|幸运咖|库迪|蜜雪冰城|喜茶|奈雪|茶百道|沪上阿姨|书亦|"
    r"沙县小吃|兰州拉面|黄焖鸡米饭|正新鸡排|绝味|周黑鸭|煌上煌|"
    r"海底捞|呷哺呷哺|西贝|外婆家|绿茶餐厅|太二|探鱼|遇见小面|"
    r"真功夫|老乡鸡|乡村基|永和大王|庆丰包子|巴比馒头|紫燕百味鸡"
)

# 菜系分类（category 表 type='restaurant'）
CAT_CN, CAT_WEST, CAT_JP, CAT_LOCAL = 10, 11, 12, 13
PRICE_RANGE = {CAT_CN: (45, 95), CAT_WEST: (90, 180), CAT_JP: (95, 200), CAT_LOCAL: (20, 65)}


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


def poi_around(lng, lat, radius, page=1):
    params = {
        "key": AMAP_KEY, "location": f"{lng},{lat}", "keywords": "美食",
        "radius": radius, "offset": 25, "page": page,
        "extensions": "all", "radius_limit": "true", "sortrule": "weight",
    }
    url = "https://restapi.amap.com/v3/place/around?" + urllib.parse.urlencode(params)
    return http_json(url)


def parse_float(v):
    try:
        if v in ([], None, ""):
            return None
        f = float(v)
        return f if f > 0 else None
    except (TypeError, ValueError):
        return None


def haversine(lng1, lat1, lng2, lat2):
    """两点球面距离（公里）"""
    r = 6371.0
    p1, p2 = math.radians(lat1), math.radians(lat2)
    dp = math.radians(lat2 - lat1)
    dl = math.radians(lng2 - lng1)
    a = math.sin(dp / 2) ** 2 + math.cos(p1) * math.cos(p2) * math.sin(dl / 2) ** 2
    return r * 2 * math.atan2(math.sqrt(a), math.sqrt(1 - a))


# ==================== 菜系与价格 ====================

def map_cuisine(type_str, name):
    """高德类型/名称 -> 菜系分类 ID"""
    t = type_str or ""
    n = name or ""
    if "西餐厅" in t or any(k in n for k in ("西餐", "牛排", "披萨", "意面", "汉堡", "法餐", "俄餐")):
        return CAT_WEST
    if "日本菜" in t or "韩国菜" in t or any(k in n for k in ("日式", "日本料理", "寿司", "刺身", "居酒屋", "韩式", "韩餐", "烤肉")):
        return CAT_JP
    if any(k in t for k in ("火锅", "小吃", "快餐", "地方菜", "糕饼", "甜品", "咖啡")) or \
       any(k in n for k in ("火锅", "小吃", "烧烤", "串串", "烤鱼", "米粉", "米线", "面馆", "面庄", "汤锅", "农家菜", "大排档")):
        return CAT_LOCAL
    return CAT_CN


def cuisine_name(cat_id):
    return {CAT_CN: "中餐", CAT_WEST: "西餐", CAT_JP: "日料", CAT_LOCAL: "地方特色"}.get(cat_id, "中餐")


def gen_price(cat_id, name):
    """无高德人均价时按菜系档位生成参考价"""
    lo, hi = PRICE_RANGE.get(cat_id, (30, 80))
    base = random.randint(lo, hi)
    # 高分老店/大店略贵
    if re.search(r"楼|居|府|苑|阁|庄|号$", name):
        base = int(base * 1.15)
    return round(base, 0)


# ==================== POI 清洗 ====================

def parse_pois(rsp):
    """一页美食 POI -> 待入库记录"""
    items = []
    for p in rsp.get("pois", []):
        name = re.sub(r"\s+", "", (p.get("name") or ""))
        if not name or len(name) < 2 or "-" in name:
            continue
        type_str = p.get("type") or ""
        if "餐饮服务" not in type_str:
            continue
        if CHAIN_BLACKLIST.search(name):
            continue
        biz = p.get("biz_ext") or {}
        rating = parse_float(biz.get("rating"))
        if rating is None or rating < MIN_RATING:
            continue
        photos = [ph.get("url") for ph in (p.get("photos") or []) if ph.get("url")]
        if not photos:
            continue
        loc = (p.get("location") or "").split(",")
        lng = parse_float(loc[0]) if len(loc) == 2 else None
        lat = parse_float(loc[1]) if len(loc) == 2 else None
        if lng is None or lat is None:
            continue
        tel = (p.get("tel") or "").split(";")[0]
        items.append({
            "name": name,
            "address": (p.get("address") or "")[:200] or None,
            "longitude": lng,
            "latitude": lat,
            "rating": min(rating, 5.0),
            "avg_price": parse_float(biz.get("cost")),
            "phone": tel if tel and re.match(r"^[0-9\-\+]{7,}$", tel) else None,
            "photos": photos[:3],
            "cuisine": map_cuisine(type_str, name),
            "type_str": type_str.split(";")[-1] if type_str else "",
        })
    return items


# ==================== 入库 ====================

def insert_restaurants(cur, items, city):
    """按名称全局去重后入库，返回 [(restaurant_id, photos), ...]"""
    inserted = []
    for it in items:
        cur.execute("SELECT restaurant_id FROM restaurant WHERE name = %s LIMIT 1", (it["name"],))
        if cur.fetchone():
            continue
        price = it["avg_price"] if it["avg_price"] else gen_price(it["cuisine"], it["name"])
        price = min(max(price, 15), 500)
        cname = cuisine_name(it["cuisine"])
        tags = [city, cname]
        if it["near_spot"]:
            dist = it["near_dist"]
            desc = (f"{city}人气{cname}美食，紧邻{it['near_spot']}（直线约 {dist:.1f} 公里），"
                    f"高德食客评分 {it['rating']} 分，人均约 ¥{price:.0f}，是游览附近的觅食好去处。")
            tags.append(f"近{it['near_spot']}")
        else:
            desc = (f"{city}人气{cname}美食，高德食客评分 {it['rating']} 分，"
                    f"人均约 ¥{price:.0f}，当地口碑餐厅。")
        if it["type_str"]:
            tags.append(it["type_str"])
        cur.execute(
            """INSERT INTO restaurant
               (name, destination_id, category_id, address, longitude, latitude,
                description, avg_price, rating, phone, tags, status)
               VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, 1)""",
            (it["name"], it["dest_id"], it["cuisine"], it["address"],
             it["longitude"], it["latitude"], desc, price, it["rating"],
             it["phone"], json.dumps(tags, ensure_ascii=False)),
        )
        inserted.append((cur.lastrowid, it["photos"]))
    return inserted


# ==================== 图片下载 ====================

def download_image(args):
    """下载并压缩一张美食图片；返回 (restaurant_id, ok)"""
    import PIL.Image

    rid, photo_urls = args
    target = os.path.join(SAVE_DIR, f"{rid}.jpg")
    if os.path.exists(target):
        return rid, True
    for url in photo_urls:
        try:
            req = urllib.request.Request(url, headers=HEADERS)
            with urllib.request.urlopen(req, timeout=30) as resp:
                data = resp.read()
            if len(data) < 5000:
                continue
            img = PIL.Image.open(io.BytesIO(data))
            img = img.convert("RGB")
            if max(img.size) > 900:
                img.thumbnail((900, 900))
            img.save(target, "JPEG", quality=82)
            return rid, True
        except Exception:
            continue
    return rid, False


def download_images(inserted, workers=8):
    os.makedirs(SAVE_DIR, exist_ok=True)
    ok, failed = 0, []
    with futures.ThreadPoolExecutor(max_workers=workers) as pool:
        for rid, success in pool.map(download_image, inserted):
            if success:
                ok += 1
            else:
                failed.append(rid)
    return ok, failed


def update_image_urls(conn, inserted, failed_ids):
    ids = [rid for rid, _ in inserted if rid not in failed_ids]
    with conn.cursor() as cur:
        for rid in ids:
            cur.execute("UPDATE restaurant SET image_url = %s WHERE restaurant_id = %s",
                        (f"/uploads/restaurants/{rid}.jpg", rid))
    conn.commit()


# ==================== 主流程 ====================

def load_city_centers(cur):
    """读取有景点/酒店的城市及其搜索中心（top 景点 + top 酒店坐标）。
    城市名归一化（"杭州市"与"杭州"合并），dest_id 取景点数最多的目的地"""
    cities = {}
    # 景点（按评分）作为中心 + 最近景点参照
    cur.execute(
        """SELECT d.destination_id, d.province, d.city, a.name, a.longitude, a.latitude
           FROM attraction a JOIN destination d ON a.destination_id = d.destination_id
           WHERE a.status = 1 AND a.longitude IS NOT NULL AND a.latitude IS NOT NULL
           ORDER BY a.rating DESC, a.view_count DESC"""
    )
    for dest_id, province, city, name, lng, lat in cur.fetchall():
        raw = city or province
        key = raw[:-1] if raw.endswith("市") and len(raw) > 2 else raw
        if key not in cities:
            cities[key] = {"province": province, "city": key,
                           "centers": [], "spots": [], "dest_cnt": {}}
        c = cities[key]
        c["dest_cnt"][dest_id] = c["dest_cnt"].get(dest_id, 0) + 1
        if len(c["centers"]) < TOP_SPOT_CENTERS:
            c["centers"].append((float(lng), float(lat), SPOT_RADIUS))
        c["spots"].append((name, float(lng), float(lat)))
    # 酒店（按评分）补充搜索中心
    cur.execute(
        """SELECT d.city, d.province, h.longitude, h.latitude
           FROM hotel h JOIN destination d ON h.destination_id = d.destination_id
           WHERE h.status = 1 AND h.longitude IS NOT NULL AND h.latitude IS NOT NULL
           ORDER BY h.rating DESC"""
    )
    hotel_centers = {}
    for city, province, lng, lat in cur.fetchall():
        raw = city or province
        key = raw[:-1] if raw.endswith("市") and len(raw) > 2 else raw
        hotel_centers.setdefault(key, []).append((float(lng), float(lat)))
    for key, centers in hotel_centers.items():
        if key in cities:
            for lng, lat in centers[:TOP_HOTEL_CENTERS]:
                cities[key]["centers"].append((lng, lat, HOTEL_RADIUS))
    # 目的地取景点数最多的那个（合并"杭州"/"杭州市"重复目的地）
    for c in cities.values():
        c["dest_id"] = max(c["dest_cnt"], key=c["dest_cnt"].get)
    return cities


def nearest_spot(item, spots):
    """计算美食距该城最近景点的名称和距离"""
    best_name, best_d = None, 1e9
    for name, lng, lat in spots[:30]:
        d = haversine(item["longitude"], item["latitude"], lng, lat)
        if d < best_d:
            best_name, best_d = name, d
    return best_name, best_d


def crawl_city(cur, info):
    """一个城市：top 景点/酒店为中心搜美食 -> 过滤 -> top -> 入库"""
    limit = PER_CITY_LIMIT_MUNI if info["province"] in MUNICIPALITIES else PER_CITY_LIMIT
    merged, seen = [], set()
    for lng, lat, radius in info["centers"]:
        try:
            rsp = poi_around(lng, lat, radius)
        except Exception as e:
            print(f"    [warn] 搜索失败: {e}")
            continue
        if rsp.get("status") != "1":
            print(f"    [warn] {info['city']}: {rsp.get('info')}")
            continue
        for it in parse_pois(rsp):
            if it["name"] not in seen:
                seen.add(it["name"])
                merged.append(it)
        time.sleep(0.35)
    if not merged:
        return []
    merged.sort(key=lambda x: -x["rating"])
    top = merged[:limit]
    for it in top:
        it["dest_id"] = info["dest_id"]
        spot, dist = nearest_spot(it, info["spots"])
        it["near_spot"] = spot
        it["near_dist"] = dist
    return insert_restaurants(cur, top, info["city"])


def main():
    parser = argparse.ArgumentParser(description="全国餐饮美食数据爬虫（高德版）")
    parser.add_argument("--city", default=None, help="只抓指定城市（模糊匹配），调试用")
    args = parser.parse_args()

    conn = pymysql.connect(**DB_CONFIG)
    os.makedirs(TMP_DIR, exist_ok=True)

    done = set()
    if os.path.exists(PROGRESS_FILE):
        done = set(json.load(open(PROGRESS_FILE, encoding="utf-8")))

    with conn.cursor() as cur:
        cities = load_city_centers(cur)
    if args.city:
        cities = {k: v for k, v in cities.items() if args.city in k}
    print(f"有景点/酒店的城市：{len(cities)}，已完成：{len(done)}")

    total_new, total_img = 0, 0
    for i, (key, info) in enumerate(cities.items()):
        if key in done:
            continue
        try:
            with conn.cursor() as cur:
                inserted = crawl_city(cur, info)
                conn.commit()
            if inserted:
                ok, failed = download_images(inserted)
                update_image_urls(conn, inserted, set(failed))
                total_img += ok
            total_new += len(inserted)
            print(f"[{i+1}/{len(cities)}] {info['province']}-{key}: 新增 {len(inserted)} 家")
        except Exception as e:
            print(f"[{i+1}/{len(cities)}] {info['province']}-{key}: 失败 {e}")
            conn.rollback()
            break  # 中断后可续跑
        done.add(key)
        json.dump(list(done), open(PROGRESS_FILE, "w", encoding="utf-8"), ensure_ascii=False)
        time.sleep(0.35)

    with conn.cursor() as cur:
        cur.execute("SELECT COUNT(*) FROM restaurant")
        total = cur.fetchone()[0]
        cur.execute("SELECT COUNT(DISTINCT d.province) FROM restaurant r JOIN destination d ON r.destination_id=d.destination_id")
        provs = cur.fetchone()[0]
        cur.execute("SELECT COUNT(*) FROM restaurant WHERE image_url IS NOT NULL AND image_url != ''")
        imgs = cur.fetchone()[0]
    conn.close()
    print(f"\n全部完成：本次新增美食 {total_new} 家，下载图片 {total_img} 张")
    print(f"库中餐厅总数：{total}，有图 {imgs}，覆盖省份 {provs}")


if __name__ == "__main__":
    main()
