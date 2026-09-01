# -*- coding: utf-8 -*-
"""
景点代表性图片下载器
--------------------
数据源：github.com/aeryzhao/AAAAA 的 images/ 目录（每座 5A 景区的实拍代表图），
通过 jsDelivr CDN 下载（raw.githubusercontent 直连被阻断）。

流程：
  1. 读取 data/images-mapping.json（景点名 -> 图片路径列表）
  2. 按名称匹配数据库 attraction，图片保存为 backend/uploads/attractions/{id}.jpg
  3. 已存在的文件跳过（幂等，可重复执行），下载失败自动尝试该景点下一张备选图
  4. 更新 attraction.image_url = /uploads/attractions/{id}.jpg（Spring Boot 静态映射路径）

用法：python download_images.py
"""
import concurrent.futures as futures
import json
import os
import sys
import urllib.parse
import urllib.request

import pymysql

DB_CONFIG = {
    "host": "localhost", "port": 3306, "user": "root",
    "password": "123456", "database": "travel_agent_db", "charset": "utf8mb4",
}
MAPPING_FILE = os.path.join(os.path.dirname(__file__), "tmp", "images-mapping.json")
RAW_BASE = "https://cdn.jsdelivr.net/gh/aeryzhao/AAAAA@main/"
SAVE_DIR = os.path.join(os.path.dirname(__file__), "..", "backend", "uploads", "attractions")
HEADERS = {"User-Agent": "Mozilla/5.0"}


def download(url, path):
    """下载单个文件，成功返回 True"""
    try:
        req = urllib.request.Request(url, headers=HEADERS)
        with urllib.request.urlopen(req, timeout=40) as resp, open(path, "wb") as f:
            f.write(resp.read())
        return os.path.getsize(path) > 5000  # 过滤错误页
    except Exception:
        if os.path.exists(path):
            os.remove(path)
        return False


def fetch_one(args):
    """下载某景点的第一张可用图；返回 (attraction_id, success)"""
    attraction_id, image_paths = args
    target = os.path.join(SAVE_DIR, f"{attraction_id}.jpg")
    if os.path.exists(target):
        return attraction_id, True
    for rel in image_paths:
        url = RAW_BASE + urllib.parse.quote(rel)
        if download(url, target):
            return attraction_id, True
    return attraction_id, False


def main():
    os.makedirs(SAVE_DIR, exist_ok=True)
    mapping = json.load(open(MAPPING_FILE, encoding="utf-8"))
    print(f"映射表：{len(mapping)} 个景点")

    conn = pymysql.connect(**DB_CONFIG)
    tasks, name_id = [], {}
    with conn.cursor() as cur:
        cur.execute("SELECT attraction_id, name FROM attraction")
        for aid, name in cur.fetchall():
            name_id[name] = aid
        for name, images in mapping.items():
            if name in name_id:
                tasks.append((name_id[name], images))
    print(f"数据库匹配：{len(tasks)} 个景点待处理")

    ok, failed = [], []
    with futures.ThreadPoolExecutor(max_workers=8) as pool:
        for aid, success in pool.map(fetch_one, tasks):
            (ok if success else failed).append(aid)
            if len(ok) % 40 == 0 and success:
                print(f"  进度 {len(ok)}/{len(tasks)}")

    # 更新数据库 image_url
    with conn.cursor() as cur:
        for aid in ok:
            cur.execute("UPDATE attraction SET image_url = %s WHERE attraction_id = %s",
                        (f"/uploads/attractions/{aid}.jpg", aid))
    conn.commit()

    with conn.cursor() as cur:
        cur.execute("SELECT COUNT(*) FROM attraction WHERE image_url IS NOT NULL")
        total_with_img = cur.fetchone()[0]
    conn.close()

    print(f"完成：本次下载成功 {len(ok)}，失败 {len(failed)}；库中已有图片的景点共 {total_with_img}")
    if failed:
        print("失败ID：", failed[:20])


if __name__ == "__main__":
    main()
