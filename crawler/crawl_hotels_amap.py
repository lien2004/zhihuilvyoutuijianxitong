# -*- coding: utf-8 -*-
"""
智慧旅游推荐系统 - 全国酒店数据爬虫（高德版）
================================================
数据源：高德搜索 POI API（/v3/place/around）
  以每个城市评分最高的 top2 景点坐标为中心，半径 10km 搜索"酒店"，
  保证酒店确实位于景点附近。

清洗与筛选：
  - 类型必须为住宿服务，名称必须像住宿场所（酒店/宾馆/民宿/客栈/旅舍等）
  - 必须有照片、评分 >= 4.0
  - 每城市按评分取前 8 家（去重）
  - 星级按高德类型 + 品牌名映射（五星级/四星级/三星级/民宿）
  - 高德无房价字段，按 星级档位 x 品牌溢价 x 城市消费系数 生成参考价
  - 描述中写入与最近景点的直线距离（如"距西湖约 1.2 公里"）

图片：下载压缩为 backend/uploads/hotels/{id}.jpg（最长边 900px）
断点续跑：进度记录在 tmp/hotel_progress.json
用法：
    python crawl_hotels_amap.py            # 全量抓取入库
    python crawl_hotels_amap.py --download-only   # 仅补下缺失图片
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

# ==================== 配置 ====================
AMAP_KEY = "731171caa2288571dd630167845faef1"
DB_CONFIG = {
    "host": "localhost", "port": 3306, "user": "root",
    "password": "123456", "database": "travel_agent_db", "charset": "utf8mb4",
}
TMP_DIR = os.path.join(os.path.dirname(__file__), "tmp")
SAVE_DIR = os.path.join(os.path.dirname(__file__), "..", "backend", "uploads", "hotels")
PROGRESS_FILE = os.path.join(TMP_DIR, "hotel_progress.json")
HEADERS = {"User-Agent": "Mozilla/5.0 (Windows NT 10.0; Win64; x64)"}

PER_CITY_LIMIT = 8        # 每城市收录酒店上限
TOP_SPOT_CENTERS = 2      # 每城市取前 N 个景点作为搜索中心
MIN_RATING = 4.0

# 一线城市消费系数（酒店定价）
TIER1 = {"北京", "上海", "广州", "深圳"}
TIER15 = {"杭州", "成都", "南京", "苏州", "武汉", "西安", "重庆", "天津",
          "长沙", "郑州", "青岛", "厦门", "三亚", "丽江", "海口", "昆明", "无锡", "宁波"}

# 奢华/高端品牌（星级与价格上浮）
LUXURY = re.compile(r"香格里拉|希尔顿|万豪|洲际|丽思卡尔顿|凯宾斯基|四季|半岛|悦榕庄|安缦|瑞吉|"
                    r"康莱德|君悦|柏悦|JW|索菲特|文华东方|瑰丽|丽晶|悦榕|凯悦|华尔道夫")
UPSCALE = re.compile(r"皇冠假日|喜来登|威斯汀|诺富特|铂尔曼|温德姆|万怡|假日|凯莱|建国|开元|"
                     r"香茗|置信|和颐|亚朵|桔子水晶|英迪格")
BUDGET = re.compile(r"汉庭|如家|7天|尚客优|城市便捷|锦江之星|丽枫|维也纳|全季|怡莱|99|轻住|"
                    r"易佰|尚品|OYO")
HOMESTAY = re.compile(r"民宿|客栈|旅舍|旅馆|青年|别院|山居|庭院|公馆|院落|公寓")

# 名称必须像住宿场所
NAME_PATTERN = re.compile(r"酒店|宾馆|饭店|民宿|客栈|旅舍|旅馆|度假|公寓|别院|山居|驿站|山庄")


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


def poi_around(lng, lat, page=1):
    params = {
        "key": AMAP_KEY, "location": f"{lng},{lat}", "keywords": "酒店",
        "radius": 10000, "offset": 25, "page": page,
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


# ==================== 星级与价格 ====================

STAR_MAP = {"五星级": 6, "四星级": 7, "三星级": 8, "民宿": 9}   # category_id
STAR_NAME = {6: "五星级", 7: "四星级", 8: "三星级", 9: "民宿"}
# 各档基础价区间
PRICE_RANGE = {6: (780, 1680), 7: (400, 720), 8: (200, 430), 9: (130, 360)}


def map_star(type_str, name):
    """高德类型 + 品牌名 -> 星级分类"""
    t = type_str or ""
    n = name or ""
    if "五星级" in t or LUXURY.search(n):
        return 6
    if "四星级" in t or UPSCALE.search(n):
        return 7
    if HOMESTAY.search(n) or "旅馆招待所" in t or "青年旅舍" in t:
        return 9
    return 8


def gen_price(star, name, city):
    """星级档位 x 品牌溢价 x 城市消费系数 -> 参考房价"""
    lo, hi = PRICE_RANGE[star]
    price = random.uniform(lo, hi)
    if LUXURY.search(name):
        price *= 1.35
    elif UPSCALE.search(name):
        price *= 1.15
    elif BUDGET.search(name):
        price *= 0.7
    if city in TIER1:
        price *= 1.5
    elif city in TIER15:
        price *= 1.25
    # 收敛到合理区间并取整到 10 元
    price = max(88, min(3888, price))
    return int(round(price / 10.0) * 10)


# ==================== POI 清洗 ====================

def parse_pois(rsp):
    """一页酒店 POI -> 待入库记录"""
    items = []
    for p in rsp.get("pois", []):
        name = re.sub(r"\s+", "", (p.get("name") or ""))
        if not name or len(name) < 3 or "-" in name:
            continue
        type_str = p.get("type") or ""
        if "住宿服务" not in type_str:
            continue
        if not NAME_PATTERN.search(name):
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
            "phone": tel if tel and re.match(r"^[0-9\-\+]{7,}$", tel) else None,
            "photos": photos[:3],
            "star": map_star(type_str, name),
        })
    return items


# ==================== 入库 ====================

def insert_hotels(cur, items, city):
    """按名称全局去重后入库，返回 [(hotel_id, photos), ...]"""
    inserted = []
    for it in items:
        cur.execute("SELECT hotel_id FROM hotel WHERE name = %s LIMIT 1", (it["name"],))
        if cur.fetchone():
            continue
        price = gen_price(it["star"], it["name"], city)
        star_name = STAR_NAME[it["star"]]
        tags = [city, star_name]
        if it["near_spot"]:
            dist = it["near_dist"]
            desc = (f"{star_name}酒店，紧邻{it['near_spot']}（直线约 {dist:.1f} 公里），"
                    f"高德住客评分 {it['rating']} 分。"
                    f"参考价 ¥{price}/晚起，地理位置优越，出行游玩便利。")
            tags.append(f"近{it['near_spot']}")
        else:
            desc = (f"{star_name}酒店，位于{city}，高德住客评分 {it['rating']} 分。"
                    f"参考价 ¥{price}/晚起，出行游玩便利。")
        cur.execute(
            """INSERT INTO hotel
               (name, destination_id, category_id, address, longitude, latitude,
                description, price, rating, phone, tags, status)
               VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s, %s, %s, 1)""",
            (it["name"], it["dest_id"], it["star"], it["address"],
             it["longitude"], it["latitude"], desc, price, it["rating"],
             it["phone"], json.dumps(tags, ensure_ascii=False)),
        )
        inserted.append((cur.lastrowid, it["photos"]))
    return inserted


# ==================== 图片下载 ====================

def download_image(args):
    """下载并压缩一张酒店图片；返回 (hotel_id, ok)"""
    import PIL.Image

    hid, photo_urls = args
    target = os.path.join(SAVE_DIR, f"{hid}.jpg")
    if os.path.exists(target):
        return hid, True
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
            img.save(target, "JPEG", quality=80)
            return hid, True
        except Exception:
            continue
    return hid, False


def download_images(inserted, workers=8):
    os.makedirs(SAVE_DIR, exist_ok=True)
    ok, failed = 0, []
    with futures.ThreadPoolExecutor(max_workers=workers) as pool:
        for hid, success in pool.map(download_image, inserted):
            if success:
                ok += 1
            else:
                failed.append(hid)
    return ok, failed


def update_image_urls(conn, inserted, failed_ids):
    ids = [hid for hid, _ in inserted if hid not in failed_ids]
    with conn.cursor() as cur:
        for hid in ids:
            cur.execute("UPDATE hotel SET image_url = %s WHERE hotel_id = %s",
                        (f"/uploads/hotels/{hid}.jpg", hid))
    conn.commit()


# ==================== 主流程 ====================

def load_city_spots(cur):
    """读取有景点的城市及其 top 景点坐标（搜索中心）。
    城市名归一化（"杭州市"与"杭州"合并为同一城市），dest_id 取景点数最多的目的地）"""
    cur.execute(
        """SELECT d.destination_id, d.province, d.city, a.name, a.longitude, a.latitude
           FROM attraction a JOIN destination d ON a.destination_id = d.destination_id
           WHERE a.status = 1 AND a.longitude IS NOT NULL AND a.latitude IS NOT NULL
           ORDER BY a.rating DESC, a.view_count DESC"""
    )
    cities = {}
    for dest_id, province, city, name, lng, lat in cur.fetchall():
        raw = city or province
        key = raw[:-1] if raw.endswith("市") and len(raw) > 2 else raw
        if key not in cities:
            cities[key] = {"province": province, "city": key,
                           "centers": [], "spots": [], "dest_cnt": {}}
        c = cities[key]
        c["dest_cnt"][dest_id] = c["dest_cnt"].get(dest_id, 0) + 1
        if len(c["centers"]) < TOP_SPOT_CENTERS:
            c["centers"].append((float(lng), float(lat)))
        c["spots"].append((name, float(lng), float(lat)))
    # 目的地取景点数最多的那个（合并"杭州"/"杭州市"重复目的地）
    for c in cities.values():
        c["dest_id"] = max(c["dest_cnt"], key=c["dest_cnt"].get)
    return cities


def nearest_spot(item, spots):
    """计算酒店距该城最近景点的名称和距离"""
    best_name, best_d = None, 1e9
    for name, lng, lat in spots[:30]:
        d = haversine(item["longitude"], item["latitude"], lng, lat)
        if d < best_d:
            best_name, best_d = name, d
    return best_name, best_d


def crawl_city(cur, info):
    """一个城市：top 景点为中心搜酒店 -> 过滤 -> top -> 入库"""
    merged, seen = [], set()
    for lng, lat in info["centers"]:
        try:
            rsp = poi_around(lng, lat)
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
    top = merged[:PER_CITY_LIMIT]
    for it in top:
        it["dest_id"] = info["dest_id"]
        spot, dist = nearest_spot(it, info["spots"])
        it["near_spot"] = spot
        it["near_dist"] = dist
    return insert_hotels(cur, top, info["city"])


def main():
    parser = argparse.ArgumentParser(description="全国酒店数据爬虫（高德版）")
    parser.add_argument("--download-only", action="store_true", help="仅补下库中缺失的图片")
    parser.add_argument("--city", default=None, help="只抓指定城市（模糊匹配），调试用")
    args = parser.parse_args()

    conn = pymysql.connect(**DB_CONFIG)
    os.makedirs(TMP_DIR, exist_ok=True)

    if args.download_only:
        with conn.cursor() as cur:
            cur.execute("""SELECT hotel_id, tags FROM hotel WHERE image_url IS NULL AND status = 1""")
            # 无 URL 可补，POI 照片未持久化，提示说明
            cur.execute("SELECT COUNT(*) FROM hotel WHERE image_url IS NULL")
            print(f"待补图片：{cur.fetchone()[0]} 家（POI 照片 URL 未持久化，无法程序化补图）")
        conn.close()
        return

    done = set()
    if os.path.exists(PROGRESS_FILE):
        done = set(json.load(open(PROGRESS_FILE, encoding="utf-8")))

    with conn.cursor() as cur:
        cities = load_city_spots(cur)
    if args.city:
        cities = {k: v for k, v in cities.items() if args.city in k}
    print(f"有景点的城市：{len(cities)}，已完成：{len(done)}")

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
        cur.execute("SELECT COUNT(*) FROM hotel")
        total = cur.fetchone()[0]
        cur.execute("SELECT COUNT(DISTINCT d.province) FROM hotel h JOIN destination d ON h.destination_id=d.destination_id")
        provs = cur.fetchone()[0]
        cur.execute("SELECT COUNT(*) FROM hotel WHERE image_url IS NOT NULL AND image_url != ''")
        imgs = cur.fetchone()[0]
    conn.close()
    print(f"\n全部完成：本次新增酒店 {total_new} 家，下载图片 {total_img} 张")
    print(f"库中酒店总数：{total}，有图 {imgs}，覆盖省份 {provs}")


if __name__ == "__main__":
    main()
