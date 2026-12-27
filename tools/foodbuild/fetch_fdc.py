"""Download USDA FoodData Central *Branded* records for Pakistani products into raw/fdc.

Branded Foods are the nutrition labels of products sold in the US, supplied by manufacturers
(public domain). Many Pakistani brands export there with the same recipe. Two kinds of query:
  * products with a Pakistani GS1 barcode (13 digits starting 896)
  * products of Pakistani manufacturers (brandOwner)
Set FDC_API_KEY for a free key from api.data.gov; DEMO_KEY works for one run.
"""
import json, os, time, urllib.error, urllib.parse, urllib.request

KEY = os.environ.get("FDC_API_KEY", "DEMO_KEY")
UA = "NivalaApp/0.2 (Android)"
QUERIES = [
    "gtinUpc:896*",
    'brandOwner:"Shan Food Industries"', 'brandOwner:"National Foods Limited"', 'brandOwner:"National Foods"',
    'brandOwner:"Mehran Spice & Food Industries"', 'brandOwner:"Ahmed Foods"', 'brandOwner:"Shezan International"',
    'brandOwner:"English Biscuit Manufacturers"', 'brandOwner:"Continental Biscuits"', 'brandOwner:"Ismail Industries"',
    'brandOwner:"Hilal Foods"', 'brandOwner:"Mitchell\'s Fruit Farms"', 'brandOwner:"Tapal Tea"',
]
OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "raw", "fdc")


def get(query, page):
    q = urllib.parse.urlencode({"api_key": KEY, "query": query, "dataType": "Branded", "pageSize": 200, "pageNumber": page})
    req = urllib.request.Request(f"https://api.nal.usda.gov/fdc/v1/foods/search?{q}", headers={"User-Agent": UA})
    with urllib.request.urlopen(req, timeout=120) as r:
        return json.load(r)


def main():
    os.makedirs(OUT, exist_ok=True)
    for i, query in enumerate(QUERIES):
        page = 1
        while True:
            path = f"{OUT}/fdc_{i:02d}_{page}.json"
            if os.path.exists(path):  # resume: pages already downloaded are kept
                page += 1
                continue
            try:
                d = get(query, page)
            except urllib.error.HTTPError as e:
                if e.code == 429:
                    print("Rate limit reached; run again later (or set FDC_API_KEY) to fetch the rest.")
                    return
                raise
            foods = d.get("foods", [])
            if not foods:
                break
            json.dump(foods, open(path, "w", encoding="utf-8"))
            print(f"{query!r} page {page}: {len(foods)} (total {d.get('totalHits')})")
            if page * 200 >= d.get("totalHits", 0):
                break
            page += 1
            time.sleep(1)
        time.sleep(1)


if __name__ == "__main__":
    main()
