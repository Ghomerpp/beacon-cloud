# -*- coding: utf-8 -*-
"""
1688 商品采集脚本（Python 标准库实现，无需第三方依赖）

原理：带 Cookie 调用 1688 搜索页使用的 mtop JSON 接口
  mtop.relationrecommend.wirelessrecommend.recommend / getOfferList（appId=32517）
签名：md5(token&t&appKey&data)，token 取 Cookie 中 _m_h5_tk 下划线前的部分

用法：
  python fetch_1688.py probe                               # 探测 Cookie 是否可用
  python fetch_1688.py search --keyword 保温杯 [--page 1]  # 采集单个关键词搜索结果
  python fetch_1688.py batch [--pages 1]                   # 按默认关键词批量采集
  python fetch_1688.py download-images                     # 下载已采集商品的图片到本地

Cookie 文件：D:\\git\\dianshang\\1688_cookie.txt（整串 cookie 值，本机读取，勿提交到 git）
输出：
  data/raw_1688/     接口原始响应 JSON
  data/json_1688/    整理后的商品 JSON（后端导入用）
  data/images/offers/ 商品图片（文件名 <offerId>_<序号>.jpg）
"""
import argparse
import gzip
import hashlib
import html as html_lib
import json
import os
import re
import sys
import time
import urllib.parse
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
COOKIE_FILE = os.path.join(ROOT, "1688_cookie.txt")
RAW_DIR = os.path.join(ROOT, "data", "raw_1688")
JSON_DIR = os.path.join(ROOT, "data", "json_1688")
IMG_DIR = os.path.join(ROOT, "data", "images", "offers")

DEFAULT_KEYWORDS = [
    "保温杯", "玻璃杯", "马克杯", "塑料杯", "儿童水杯",
    "咖啡杯", "运动水壶", "收纳盒", "手机壳", "数据线",
    "蓝牙耳机", "宠物碗", "厨房小工具", "桌面摆件", "洗漱包",
]

UA = ("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
      "(KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36")
API = "mtop.relationrecommend.wirelessrecommend.recommend"
APP_KEY = "12574478"
APP_ID = 32517
SEARCH_PAGE = "https://s.1688.com/selloffer/offer_search.htm"


def load_cookie():
    if not os.path.exists(COOKIE_FILE):
        sys.exit("缺少 Cookie 文件：" + COOKIE_FILE)
    text = open(COOKIE_FILE, encoding="utf-8-sig").read().strip()
    if text.lower().startswith("cookie:"):
        text = text[len("cookie:"):].strip()
    if not text:
        sys.exit("Cookie 文件为空")
    return text


def http_get(url, cookie, referer="https://www.1688.com/", accept="*/*"):
    req = urllib.request.Request(url, headers={
        "User-Agent": UA,
        "Cookie": cookie,
        "Referer": referer,
        "Accept": accept,
        "Accept-Language": "zh-CN,zh;q=0.9",
        "Accept-Encoding": "gzip",
    })
    with urllib.request.urlopen(req, timeout=30) as resp:
        data = resp.read()
        if resp.headers.get("Content-Encoding") == "gzip":
            data = gzip.decompress(data)
        return data


def get_token(cookie):
    m = re.search(r"_m_h5_tk=([0-9a-f]+)_\d+", cookie)
    if not m:
        sys.exit("Cookie 中缺少 _m_h5_tk，请按步骤重新复制完整 Cookie")
    return m.group(1)


_CTX_CACHE = None
CACHE_FILE = os.path.join(RAW_DIR, "page_context_cache.json")


def get_page_context(cookie):
    """从搜索页 HTML 取 pageId 和 spm（接口必填参数）。取不到时用上次成功缓存，避免被风控拦截后中断。"""
    global _CTX_CACHE
    if _CTX_CACHE is not None:
        return _CTX_CACHE
    url = SEARCH_PAGE + "?" + urllib.parse.urlencode({"keywords": "保温杯", "charset": "utf8"})
    for attempt in range(2):
        try:
            html = http_get(url, cookie, accept="text/html,application/xhtml+xml").decode("utf-8", errors="replace")
            os.makedirs(RAW_DIR, exist_ok=True)
            with open(os.path.join(RAW_DIR, "search_page_context.html"), "w", encoding="utf-8") as f:
                f.write(html)
            m_page = re.search(r'"pageId":"([A-Za-z0-9]+)"', html)
            if m_page:
                spm_meta = re.search(r'name="data-spm" content=([a-z0-9]+)', html)
                spm_body = re.search(r'data-spm=([0-9]+)', html)
                spm = (spm_meta.group(1) if spm_meta else "") + "." + (spm_body.group(1) if spm_body else "")
                ctx = (m_page.group(1), spm)
                _CTX_CACHE = ctx
                with open(CACHE_FILE, "w", encoding="utf-8") as f:
                    json.dump({"pageId": ctx[0], "spm": ctx[1]}, f)
                return ctx
        except Exception as e:
            print("[ctx] 取搜索页上下文失败(第%d次): %r" % (attempt + 1, e))
        time.sleep(3)

    if os.path.exists(CACHE_FILE):
        ctx = json.load(open(CACHE_FILE, encoding="utf-8"))
        print("[ctx] 搜索页被风控拦截，改用缓存 pageId/spm 继续")
        _CTX_CACHE = (ctx["pageId"], ctx["spm"])
        return _CTX_CACHE
    sys.exit("搜索页未找到 pageId，且无缓存可用。原始页面已存 data/raw_1688/search_page_context.html")


def mtop_get_offer_list(cookie, token, page_id, spm, keyword, page, page_size=20):
    t = str(int(time.time() * 1000))
    inner = {
        "pageId": page_id,
        "searchScene": "pcOfferSearch",
        "verticalProductFlag": "pcmarket",
        "charset": "GBK",
        "spm": spm,
        "keywords": keyword.replace("%", "%25"),
        "beginPage": page,
        "pageSize": page_size,
        "method": "getOfferList",
    }
    outer = {"appId": APP_ID, "params": json.dumps(inner, separators=(",", ":"), ensure_ascii=False)}
    data = json.dumps(outer, separators=(",", ":"), ensure_ascii=False)
    sign = hashlib.md5(f"{token}&{t}&{APP_KEY}&{data}".encode("utf-8")).hexdigest()
    qs = urllib.parse.urlencode({
        "jsv": "2.6.1", "appKey": APP_KEY, "t": t, "sign": sign,
        "api": API, "v": "2.0", "type": "json", "dataType": "json", "data": data,
    })
    url = f"https://h5api.m.1688.com/h5/{API}/2.0/?{qs}"
    body = http_get(url, cookie, referer=SEARCH_PAGE, accept="application/json, text/plain, */*")
    resp = json.loads(body.decode("utf-8", errors="replace"))
    ret = (resp.get("ret") or [""])[0]
    if not ret.startswith("SUCCESS"):
        sys.exit("接口调用失败：%s（Cookie 可能过期，请重新复制）" % ret)
    return resp


def normalize(item, rank):
    d = item.get("data") or {}
    title = re.sub(r"<[^>]+>", "", d.get("title") or "").strip()
    title = html_lib.unescape(title)
    price = (d.get("priceInfo") or {}).get("price")
    pics = [u.strip() for u in (d.get("offerPicUrl") or "").split(",") if u.strip()]
    if not pics and d.get("odPicUrl"):
        pics = [d["odPicUrl"]]
    shop = d.get("shop") or {}
    shop_name = shop.get("text") or d.get("loginId") or ""
    location = (d.get("province") or "") + (d.get("city") or "")
    after_price = d.get("afterPrice") or {}
    return {
        "offerId": str(d.get("offerId") or (item.get("trackInfo") or {}).get("jumpArgs", {}).get("offerId") or ""),
        "title": title,
        "priceMin": price,
        "priceMax": price,
        "moq": None,
        "unit": "",
        "mainImageUrl": pics[0] if pics else "",
        "imageUrls": pics,
        "sourceUrl": "https://detail.1688.com/offer/%s.html" % (d.get("offerId") or ""),
        "shopName": shop_name,
        "supplierLoginId": d.get("loginId") or "",
        "companyName": shop.get("text") or "",
        "shopLinkUrl": (d.get("shopAddition") or {}).get("shopLinkUrl") or "",
        "memberId": d.get("memberId") or "",
        "location": location,
        "bizType": d.get("bizType") or "",
        "salesInfo": after_price.get("text") or "",
        "repurchaseRate": d.get("offerRepurchaseRate") or "",
        "tpYear": shop.get("tpYear"),
        "rank": rank,
    }


def probe():
    cookie = load_cookie()
    page_id, spm = get_page_context(cookie)
    print("[probe] Cookie 可用, pageId=%s spm=%s" % (page_id, spm))
    resp = mtop_get_offer_list(cookie, get_token(cookie), page_id, spm, "保温杯", 1, 20)
    offer = ((resp.get("data") or {}).get("data") or {}).get("OFFER") or {}
    items = offer.get("items") or []
    print("[probe] ret=%s found=%s 本页商品数=%d" % (resp.get("ret"), offer.get("found"), len(items)))


def fetch_search(keyword, page, page_size=20):
    os.makedirs(RAW_DIR, exist_ok=True)
    os.makedirs(JSON_DIR, exist_ok=True)
    cookie = load_cookie()
    page_id, spm = get_page_context(cookie)
    resp = mtop_get_offer_list(cookie, get_token(cookie), page_id, spm, keyword, page, page_size)

    raw_path = os.path.join(RAW_DIR, "mtop_%s_p%d.json" % (keyword, page))
    with open(raw_path, "w", encoding="utf-8") as f:
        json.dump(resp, f, ensure_ascii=False)

    offer = ((resp.get("data") or {}).get("data") or {}).get("OFFER") or {}
    items = offer.get("items") or []
    normalized = []
    seen = set()
    for idx, it in enumerate(items):
        n = normalize(it, (page - 1) * page_size + idx + 1)
        if n["offerId"] and n["offerId"] not in seen:
            seen.add(n["offerId"])
            normalized.append(n)

    out = {
        "keyword": keyword,
        "page": page,
        "found": offer.get("found"),
        "hasMore": offer.get("hasMore"),
        "collectedAt": time.strftime("%Y-%m-%d %H:%M:%S"),
        "count": len(normalized),
        "items": normalized,
    }
    json_path = os.path.join(JSON_DIR, "search_%s_p%d.json" % (keyword, page))
    with open(json_path, "w", encoding="utf-8") as f:
        json.dump(out, f, ensure_ascii=False, indent=2)
    print("[search] keyword=%s page=%d 本页=%d 去重后=%d found=%s 已存=%s"
          % (keyword, page, len(items), len(normalized), offer.get("found"), json_path))
    return len(normalized)


def download_images(limit_per_offer=1):
    os.makedirs(IMG_DIR, exist_ok=True)
    cookie = load_cookie()
    tasks = []
    if os.path.isdir(JSON_DIR):
        for fn in sorted(os.listdir(JSON_DIR)):
            if not fn.endswith(".json"):
                continue
            data = json.load(open(os.path.join(JSON_DIR, fn), encoding="utf-8"))
            for it in data.get("items", []):
                oid = it.get("offerId")
                urls = it.get("imageUrls") or []
                if oid and urls:
                    tasks.append((oid, urls[:limit_per_offer]))
    seen = set()
    ok = skip = fail = 0
    for oid, urls in tasks:
        if oid in seen:
            continue
        seen.add(oid)
        for i, url in enumerate(urls):
            path = os.path.join(IMG_DIR, "%s_%d.jpg" % (oid, i))
            if os.path.exists(path) and os.path.getsize(path) > 1024:
                skip += 1
                continue
            try:
                raw = http_get(url, cookie, referer="https://www.1688.com/",
                               accept="image/avif,image/webp,image/apng,image/*,*/*;q=0.8")
                with open(path, "wb") as f:
                    f.write(raw)
                ok += 1
                time.sleep(0.15)
            except Exception as e:
                fail += 1
                print("[img] 失败", oid, i, repr(e))
    print("[img] 下载 ok=%d skip=%d fail=%d 目录=%s" % (ok, skip, fail, IMG_DIR))


def main():
    parser = argparse.ArgumentParser(description="1688 商品采集（mtop 接口）")
    sub = parser.add_subparsers(dest="cmd", required=True)

    p_search = sub.add_parser("search")
    p_search.add_argument("--keyword", required=True)
    p_search.add_argument("--page", type=int, default=1)

    p_batch = sub.add_parser("batch")
    p_batch.add_argument("--pages", type=int, default=1)

    sub.add_parser("probe")
    sub.add_parser("download-images")

    args = parser.parse_args()
    if args.cmd == "probe":
        probe()
    elif args.cmd == "search":
        fetch_search(args.keyword, args.page)
    elif args.cmd == "batch":
        for kw in DEFAULT_KEYWORDS:
            for page in range(1, args.pages + 1):
                json_path = os.path.join(JSON_DIR, "search_%s_p%d.json" % (kw, page))
                if os.path.exists(json_path) and os.path.getsize(json_path) > 100:
                    print("[batch] 跳过已采集: %s p%d" % (kw, page))
                    continue
                ok = False
                for attempt in range(3):
                    try:
                        fetch_search(kw, page)
                        ok = True
                        break
                    except SystemExit:
                        raise
                    except Exception as e:
                        print("[batch] keyword=%s page=%d 第%d次失败: %r" % (kw, page, attempt + 1, e))
                        time.sleep(4 * (attempt + 1))
                if not ok:
                    print("[batch] 放弃 keyword=%s page=%d" % (kw, page))
                time.sleep(2.0)
    elif args.cmd == "download-images":
        download_images()


if __name__ == "__main__":
    main()
