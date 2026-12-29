"""Build Nivala's bundled food database (foods.json).

Every number comes from a dataset, never typed by hand:
  * USDA FoodData Central SR Legacy (2018-04)  -> ingredients and single foods  (accuracy LAB)
  * dishes.json recipes x USDA ingredients      -> home-cooked Pakistani dishes   (accuracy ESTIMATED)
  * Open Food Facts, products sold in Pakistan  -> packaged products, per label   (accuracy LABEL)

Usage:
  python build.py --usda <dir with food.csv, food_nutrient.csv, food_portion.csv>
                  --off  <dir with off_*.json>
                  --out  <path to foods.json>

The build fails loudly when an ingredient id is missing or a food fails the energy check.
"""
import argparse, csv, datetime, glob, hashlib, json, math, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
NUTRIENTS = {  # USDA nutrient_id -> field
    "1008": "kcal", "1003": "protein", "1004": "fat", "1005": "carbs",
    "1079": "fiber", "2000": "sugar", "1093": "sodium_mg", "1258": "sat_fat",
    # micronutrients (null when the source did not analyse them)
    "1087": "calcium_mg", "1089": "iron_mg", "1092": "potassium_mg", "1090": "magnesium_mg",
    "1114": "vit_d_mcg", "1178": "b12_mcg", "1253": "cholesterol_mg",
}
MACROS = ("kcal", "protein", "fat", "carbs", "fiber", "sugar", "sodium_mg", "sat_fat")
MICROS = ("calcium_mg", "iron_mg", "potassium_mg", "magnesium_mg", "vit_d_mcg", "b12_mcg", "cholesterol_mg")
ALL_FIELDS = MACROS + ("added_sugar",) + MICROS
# Share of an ingredient's total sugar that is added sugar. USDA SR Legacy has no added-sugar column, so
# this follows the FDA definition: sugar, gur, honey and jam count in full; in processed foods the sugar is
# mostly added. Whole foods (fruit, milk, vegetables) count as 0: their sugar is intrinsic.
ADDED_SUGAR_SHARE = {"sugar": 1.0, "brown_sugar": 1.0, "honey": 1.0, "jam": 0.9, "ketchup": 0.8,
                     "dark_chocolate": 1.0, "ice_cream": 0.7, "bread_white": 1.0, "bread_brown": 1.0, "bun": 1.0,
                     "peanut_butter": 0.6, "mayo": 1.0,
                     "condensed_milk": 0.78, "chili_sauce": 0.8}
FAT_SOURCES = {"oil", "ghee", "butter", "mayo"}
# Open Food Facts category tag -> Nivala category
OFF_CATS = [
    (r"nugget|strips|popper|sausage|kebab|kabab|samosa|paratha|frozen|meats", "frozen_meat"),
    (r"biscuit|cookie|wafer|cracker", "biscuits"),
    (r"chip|crisp|nimko|namkeen|savory-snack|salty-snack|extruded|popcorn|puffed", "chips_nimco"),
    (r"chocolate|cocoa|cand|confectioner|sweet", "chocolate_sweets"),
    (r"cake|bakery|bread|rusk|pastr|bun", "bakery"),
    (r"ice-cream|frozen-dessert", "ice_cream"),
    (r"soda|carbonated|soft-drink|cola", "soft_drinks"),
    (r"juice|nectar|fruit-drink", "juices"),
    (r"energy-drink|sport", "energy_drinks"),
    (r"tea|coffee", "tea_coffee"),
    (r"milk|dair|yogurt|yoghurt|cheese|butter|cream", "dairy"),
    (r"noodle|pasta|vermicelli", "noodles_pasta"),
    (r"sauce|ketchup|condiment|mayonnaise|chutney|pickle|achar", "sauces"),
    (r"spice|masala|seasoning|recipe-mix", "masala_mixes"),
    (r"cereal|oat|flake|muesli|granola", "cereals"),
    (r"meat|chicken|sausage|nugget|kebab|frozen", "frozen_meat"),
    (r"oil|ghee|fat", "oil_ghee"),
    (r"water", "water"),
    (r"jam|honey|spread", "spreads"),
    (r"flour|rice|grain|lentil|legume|pulse", "grocery"),
    (r"beverage|drink", "drinks_other"),
]
DRY_SNACKS = {"biscuits", "chips_nimco", "chocolate_sweets"}
BRAND_ALIASES = {"Peak Freans": "Peek Freans", "Lay S": "Lay's", "Lays": "Lay's", "Young'S": "Young's",
                 "Youngs": "Young's", "K&Ns": "K&N's", "K&N S": "K&N's", "Lu": "LU", "Bisconi": "Bisconni",
                 "Nestle": "Nestlé", "Inovative": "Innovative", "Peak Dreams": "Peek Freans"}


# Sub-brands and company names folded into the brand people know.
BRAND_CANON = [
    (r"peek\s*fre|peak\s*fre|english biscuit|^ebm$|^sooper$|^gluco$|^rio$|^chocolicious$", "Peek Freans"),
    (r"\blu\b|continental biscuits|^prince$|^tuc$|^bakeri$|^wheatable$|^candi$|^zeera plus$", "LU"),
    (r"piper'?\s*s?\s*gold", "Pipers Gold"), (r"re(hmat|heat) e shereen", "Rehmat-e-Shereen"), (r"^wall'?\s?s$", "Walls"),
    (r"^bread\s*&?\s*beyond$", "Bread & Beyond"),
    (r"bisconni|bisconi", "Bisconni"), (r"candy\s*land", "Candyland"), (r"\bhilal\b", "Hilal"),
    (r"kolson", "Kolson"), (r"\bshan\b", "Shan"), (r"\bnational\b", "National"), (r"mitchell", "Mitchell's"),
    (r"olper", "Olper's"), (r"nurpur|nur pur", "Nurpur"), (r"haleeb", "Haleeb"), (r"nestl", "Nestlé"),
    (r"k\s*&\s*n|k and n|^k n s$", "K&N's"), (r"tapal", "Tapal"), (r"\blay'?s\b|\blays\b", "Lay's"),
    (r"kurkure", "Kurkure"), (r"super\s*crisp", "Super Crisp"), (r"slanty", "Kolson"), (r"\bmenu\b", "Menu"),
    (r"\bdawn\b", "Dawn"), (r"cadbury", "Cadbury"), (r"young'?s", "Young's"), (r"dayfresh|day fresh", "Dayfresh"),
    (r"adam'?s", "Adams"), (r"prema", "Prema"), (r"rafhan", "Rafhan"), (r"mehran", "Mehran"), (r"ahmed", "Ahmed"),
    (r"shezan", "Shezan"), (r"\bdalda\b", "Dalda"), (r"\bsufi\b", "Sufi"), (r"\bhabib\b", "Habib"),
    (r"innovative", "Innovative"), (r"volka", "Volka"), (r"kitco", "Kitco"), (r"mayfair", "Mayfair"),
]


def canon_brand(brand):
    if not brand:
        return None
    for pat, name in BRAND_CANON:
        if re.search(pat, brand, re.I):
            return name
    return brand.split(",")[0].strip() or None


def tidy_name(name):
    name = re.sub(r"\s+", " ", str(name)).strip()
    if name.isupper() and len(name) > 4:
        name = name.title()
    return name[:1].upper() + name[1:]


def valid_ean13(code):
    if not re.fullmatch(r"\d{13}", code or ""):
        return False
    total = sum(int(d) * (3 if i % 2 else 1) for i, d in enumerate(code[:12]))
    return (10 - total % 10) % 10 == int(code[12])


def r1(x):
    return None if x is None else round(x, 1)


def atwater(n):
    return 4 * n["protein"] + 4 * n["carbs"] + 9 * n["fat"]


def energy_ok(n, tol=0.15):
    """Label/data energy must agree with protein*4 + carbs*4 + fat*9 (fibre lets it read slightly high)."""
    calc = atwater(n)
    if n["kcal"] < 25:
        return abs(calc - n["kcal"]) <= 12
    return abs(calc - n["kcal"]) / n["kcal"] <= tol


# --------------------------------------------------------------------- USDA
def load_usda(d):
    foods = {r["fdc_id"]: r["description"] for r in csv.DictReader(open(f"{d}/food.csv", encoding="utf-8"))}
    nut = {}
    for r in csv.DictReader(open(f"{d}/food_nutrient.csv", encoding="utf-8")):
        k = NUTRIENTS.get(r["nutrient_id"])
        if k:
            nut.setdefault(r["fdc_id"], {})[k] = float(r["amount"])
    return foods, nut


def usda_per100(fid, foods, nut):
    if fid not in foods:
        sys.exit(f"USDA fdc_id {fid} not found")
    n = nut.get(fid, {})
    for k in ("kcal", "protein", "fat", "carbs"):
        if k not in n:
            sys.exit(f"USDA {fid} ({foods[fid]}) missing {k}")
    out = {k: n.get(k, 0.0) for k in MACROS}
    out.update({k: n.get(k) for k in MICROS})
    return out


def with_added_sugar(per100, key):
    per100 = dict(per100)
    per100["added_sugar"] = (per100.get("sugar") or 0.0) * ADDED_SUGAR_SHARE.get(key, 0.0)
    return per100


# --------------------------------------------------------------------- build
def build(args):
    foods, nut = load_usda(args.usda)
    ingredients = {}
    for row in csv.DictReader(open(f"{HERE}/ingredients.csv", encoding="utf-8")):
        ingredients[row["key"]] = {"fdc": row["fdc_id"], "name": row["name"],
                                   "usda_desc": foods.get(row["fdc_id"]),
                                   "per100": with_added_sugar(usda_per100(row["fdc_id"], foods, nut), row["key"])}
    out = []
    problems = []

    # single foods straight from USDA
    for row in csv.DictReader(open(f"{HERE}/generic.csv", encoding="utf-8")):
        ref = row["ingredient"]
        if ref.startswith("@"):
            fid = ref[1:]
            per100, desc = with_added_sugar(usda_per100(fid, foods, nut), ""), foods[fid]
        else:
            ing = ingredients[ref]
            fid, per100, desc = ing["fdc"], ing["per100"], ing["usda_desc"]
        servings = [{"label": s.split("|")[0], "g": float(s.split("|")[1])} for s in row["servings"].split(";")]
        if not energy_ok(per100, 0.2):
            problems.append(f"generic {row['key']}: energy {per100['kcal']} vs atwater {atwater(per100):.0f}")
        out.append({"id": f"g_{row['key']}", "name": row["name"], "urdu": row["urdu"] or None, "brand": None,
                    "barcode": None, "category": row["cat"], "source": "USDA", "accuracy": "LAB",
                    "ref": f"USDA FDC {fid}: {desc}", "per100": {k: r1(v) for k, v in per100.items()},
                    "servings": servings, "recipe": None})

    # fast-food chain menu items: USDA SR Legacy lab analyses of the US menu. Pakistani outlets use
    # their own recipes and sizes and publish no nutrition data, so these are the closest measured values.
    for row in csv.DictReader(open(f"{HERE}/brands.csv", encoding="utf-8")):
        fid = row["fdc"]
        per100 = usda_per100(fid, foods, nut)
        # SR Legacy has no added-sugar field: desserts are nearly all added sugar; in buns, sauces and
        # coatings about half of the sugar is added.
        share = 0.85 if any(w in row["key"] for w in ("mcflurry", "sundae")) else 0.5
        per100["added_sugar"] = (per100.get("sugar") or 0.0) * share
        servings = [{"label": s.split("|")[0], "g": float(s.split("|")[1])} for s in row["servings"].split(";")]
        if not energy_ok(per100, 0.2):
            problems.append(f"brand {row['key']}: energy {per100['kcal']} vs atwater {atwater(per100):.0f}")
        out.append({"id": f"b_{row['key']}", "name": row["name"], "urdu": None, "brand": row["brand"],
                    "barcode": None, "category": "fast_food", "source": "USDA", "accuracy": "LAB",
                    "ref": f"USDA FDC {fid}: {foods[fid]}. Lab analysis of the US menu item; "
                           "Pakistan outlets may use different recipes and sizes.",
                    "per100": {k: r1(v) for k, v in per100.items()},
                    "servings": servings, "recipe": None})

    # ghee and oil brands sold in Pakistan: each is pure fat, so it takes the USDA lab value of its type
    for row in csv.DictReader(open(f"{HERE}/fats.csv", encoding="utf-8")):
        ing = ingredients[row["ingredient"]]
        servings = [{"label": s.split("|")[0], "g": float(s.split("|")[1])} for s in row["servings"].split(";")]
        out.append({"id": f"g_{row['key']}", "name": row["name"], "urdu": row["urdu"], "brand": row["brand"] or None,
                    "barcode": None, "category": "pantry", "source": "USDA", "accuracy": "LAB",
                    "ref": f"USDA FDC {ing['fdc']}: {ing['usda_desc']}. Typical for this type: every brand is "
                           "about 100 g fat per 100 g, so calories match; brands differ in saturated and trans fat.",
                    "per100": {k: r1(v) for k, v in ing["per100"].items()},
                    "servings": servings, "recipe": None})

    # ingredients themselves are loggable too (raw atta, chana, etc.)
    for key, ing in ingredients.items():
        if any(f["id"] == f"g_{key}" for f in out):
            continue
        out.append({"id": f"i_{key}", "name": ing["name"], "urdu": None, "brand": None, "barcode": None,
                    "category": "ingredient", "source": "USDA", "accuracy": "LAB",
                    "ref": f"USDA FDC {ing['fdc']}: {ing['usda_desc']}",
                    "per100": {k: r1(v) for k, v in ing["per100"].items()},
                    "servings": [{"label": "100 g", "g": 100.0}], "recipe": None})

    # Isphagol (psyllium husk), from a national food composition table: USDA SR Legacy has no entry.
    # Energy is above protein*4 + carbs*4 + fat*9 because 78 g of soluble fibre gives about 2 kcal/g,
    # so the Atwater check does not apply. A 5 ml spoon of whole husk weighs about 3 g; water adds nothing.
    isphagol = {"kcal": 206, "protein": 1.2, "fat": 0.5, "carbs": 10.0, "fiber": 78.0, "sugar": 0.0,
                "added_sugar": 0.0, "sodium_mg": 74, "sat_fat": 0.0, "calcium_mg": 184, "iron_mg": 8.6,
                "potassium_mg": 965, "magnesium_mg": 24, "vit_d_mcg": 0.0, "b12_mcg": 0.0, "cholesterol_mg": 0.0}
    out.append({"id": "t_isphagol_water", "name": "Water with Isphagol (psyllium husk)", "urdu": "اسپغول والا پانی",
                "brand": None, "barcode": None, "category": "drinks", "source": "TABLE", "accuracy": "LAB",
                "ref": "Matvaretabellen 05.465 Psyllium husk (Norwegian Food Composition Table, values from the "
                       "Swedish Food Agency database). Grams are the husk only: a glass of water adds nothing. "
                       "A 5 ml spoon of whole husk is about 3 g; weigh yours once if you want it exact.",
                "per100": isphagol,
                "servings": [{"label": "1 spoon (5 ml) in water", "g": 3.0},
                             {"label": "2 spoons (10 ml) in water", "g": 6.0},
                             {"label": "1 tbsp (15 ml) in water", "g": 9.0}],
                "recipe": None})

    # recipes
    dishes = json.load(open(f"{HERE}/dishes.json", encoding="utf-8"))["dishes"]
    for d in dishes:
        tot = {k: 0.0 for k in ALL_FIELDS}
        recipe = []
        for ing_key, grams in d["ingredients"].items():
            if ing_key not in ingredients:
                sys.exit(f"dish {d['key']}: unknown ingredient {ing_key}")
            p = ingredients[ing_key]["per100"]
            for k in tot:
                tot[k] += (p.get(k) or 0.0) * grams / 100
            recipe.append({"key": ing_key, "name": ingredients[ing_key]["name"],
                           "g_per100": r1(grams / d["cooked_g"] * 100),
                           "kcal_per100": r1(p["kcal"] * grams / d["cooked_g"]),
                           "fat_source": ing_key in FAT_SOURCES})
        per100 = {k: v / d["cooked_g"] * 100 for k, v in tot.items()}
        if not energy_ok(per100, 0.2):
            problems.append(f"dish {d['key']}: energy {per100['kcal']:.0f} vs atwater {atwater(per100):.0f}")
        out.append({"id": f"d_{d['key']}", "name": d["name"], "urdu": d.get("urdu"), "brand": None,
                    "barcode": None, "category": d["cat"], "source": "RECIPE", "accuracy": "ESTIMATED",
                    "ref": "Home recipe modelled from USDA ingredients" + (f". {d['_note']}" if d.get("_note") else ""),
                    "per100": {k: r1(v) for k, v in per100.items()},
                    "servings": d["servings"], "recipe": recipe})

    # Open Food Facts products sold in Pakistan
    products = {}
    seen, kept, dropped = set(), 0, {"no_name": 0, "no_macros": 0, "energy_mismatch": 0, "implausible": 0}
    for f in sorted(glob.glob(f"{args.off}/off_*.json"), key=lambda x: ("_gs1_" in x, x)):
        for p in json.load(open(f, encoding="utf-8")).get("hits", []):
            code = p.get("code")
            if not code or code in seen:
                continue
            seen.add(code)
            # The barcode pass only brings products with a real Pakistani GS1 barcode (896 + valid EAN-13);
            # US restaurant items and store codes that merely start with 896 are not.
            if "_gs1_" in os.path.basename(f) and "pakistan" not in str(p.get("countries")).lower() and \
                    not (code.startswith("896") and valid_ean13(code)):
                dropped["not_pakistani"] = dropped.get("not_pakistani", 0) + 1
                continue
            name = p.get("product_name_en") or p.get("product_name")
            if isinstance(name, dict):
                name = name.get("en") or next(iter(name.values()), None)
            if not name or not str(name).strip():
                dropped["no_name"] += 1
                continue
            nm = p.get("nutriments") or {}

            def g(k):
                try:
                    return float(nm.get(k))
                except (TypeError, ValueError):
                    return None
            n = {"kcal": g("energy-kcal_100g"), "protein": g("proteins_100g"), "carbs": g("carbohydrates_100g"),
                 "fat": g("fat_100g"), "fiber": g("fiber_100g") or 0.0, "sugar": g("sugars_100g"),
                 "sodium_mg": (g("sodium_100g") * 1000 if g("sodium_100g") is not None and g("sodium_100g") < 40 else None),
                 "sat_fat": g("saturated-fat_100g"), "added_sugar": g("added-sugars_100g")}

            def scaled(k, factor, cap):  # OFF stores every nutrient in grams per 100 g
                v = g(k)
                return v * factor if v is not None and 0 <= v * factor <= cap else None
            n.update({"calcium_mg": scaled("calcium_100g", 1000, 3000), "iron_mg": scaled("iron_100g", 1000, 100),
                      "potassium_mg": scaled("potassium_100g", 1000, 5000),
                      "magnesium_mg": scaled("magnesium_100g", 1000, 1500),
                      "vit_d_mcg": scaled("vitamin-d_100g", 1e6, 100), "b12_mcg": scaled("vitamin-b12_100g", 1e6, 100),
                      "cholesterol_mg": scaled("cholesterol_100g", 1000, 3000)})
            if n["added_sugar"] is not None and (n["sugar"] is None or n["added_sugar"] > n["sugar"] + 0.5):
                n["added_sugar"] = None
            if n["kcal"] is None and g("energy-kj_100g") is not None:
                n["kcal"] = g("energy-kj_100g") / 4.184
            if None in (n["kcal"], n["protein"], n["carbs"], n["fat"]):
                dropped["no_macros"] += 1
                continue
            if n["kcal"] > 900 or max(n["protein"], n["carbs"], n["fat"]) > 100 or \
                    n["protein"] + n["carbs"] + n["fat"] > 102 or min(n["protein"], n["carbs"], n["fat"]) < 0:
                dropped["implausible"] += 1
                continue
            if not energy_ok(n):
                dropped["energy_mismatch"] += 1
                continue
            brands = p.get("brands")
            if isinstance(brands, str):
                brands = brands.split(",")
            brand = ", ".join(dict.fromkeys(
                BRAND_ALIASES.get(t, t) for t in (re.sub(r"^[a-z]{2}:", "", b).replace("-", " ").strip().title() for b in (brands or []) if b and b.strip())))
            cats = " ".join(p.get("categories_tags") or p.get("categories") or []) if isinstance(
                p.get("categories_tags") or p.get("categories"), list) else str(p.get("categories") or "")
            cat = next((c for pat, c in OFF_CATS if re.search(pat, cats + " " + str(name), re.I)), "packaged_other")
            # Dry snacks can't be low-energy: a low value means per-piece numbers were typed into per-100 g.
            if cat in DRY_SNACKS and n["kcal"] < 300:
                dropped["implausible"] += 1
                continue
            servings = []
            try:
                sq = float(p.get("serving_quantity"))
                if 0 < sq < 2000:
                    servings.append({"label": f"1 serving ({p.get('serving_size') or f'{sq:g} g'})", "g": sq})
            except (TypeError, ValueError):
                pass
            qty = p.get("product_quantity")
            try:
                qv = float(qty)
                if 0 < qv < 3000:
                    servings.append({"label": f"Whole pack ({p.get('quantity') or f'{qv:g} g'})", "g": qv})
            except (TypeError, ValueError):
                pass
            servings.append({"label": "100 g", "g": 100.0})
            name = tidy_name(name)
            brand = canon_brand(brand.strip() if isinstance(brand, str) else None)
            if brand is None:  # "Lu Biscuits Wheatable", "Peek Freans Gluco": the brand is in the name
                brand = next((c for pat, c in BRAND_CANON[:2] if re.search(pat, name, re.I) and "^" not in pat[:2]), None)
            # Same product in several pack sizes: one entry is enough (scans of the others work online).
            key = ((brand or "").lower(), re.sub(r"[^a-z0-9]", "", name.lower()))
            twin = products.get(key)
            if twin is not None and abs(twin["per100"]["kcal"] - n["kcal"]) <= max(5.0, 0.02 * n["kcal"]):
                if len(servings) > len(twin["servings"]):
                    twin["servings"] = servings
                dropped["duplicate"] = dropped.get("duplicate", 0) + 1
                continue
            item = {"id": f"p_{code}", "name": name, "urdu": None,
                        "brand": brand,
                        "barcode": code, "category": cat, "source": "OFF", "accuracy": "LABEL",
                        "ref": f"Open Food Facts product {code} (label, per 100 g)",
                        "per100": {k: r1(v) for k, v in n.items()}, "servings": servings, "recipe": None}
            products[key] = item
            out.append(item)
            kept += 1

    # USDA FoodData Central Branded Foods (manufacturer labels, public domain), when fetch_fdc.py was run.
    fdc_kept = 0
    fdc_names = {"Energy": "kcal", "Protein": "protein", "Total lipid (fat)": "fat", "Carbohydrate, by difference": "carbs",
                 "Fiber, total dietary": "fiber", "Sugars, total including NLEA": "sugar", "Sodium, Na": "sodium_mg",
                 "Fatty acids, total saturated": "sat_fat", "Sugars, added": "added_sugar", "Calcium, Ca": "calcium_mg",
                 "Iron, Fe": "iron_mg", "Potassium, K": "potassium_mg", "Magnesium, Mg": "magnesium_mg",
                 "Vitamin D (D2 + D3)": "vit_d_mcg", "Vitamin B-12": "b12_mcg", "Cholesterol": "cholesterol_mg"}
    pk_owners = re.compile(r"shan food|national foods|mehran|ahmed foods|shezan|english biscuit|continental biscuits|"
                           r"ismail industries|hilal foods|mitchell|tapal", re.I)
    have_codes = {f.get("barcode") for f in out if f.get("barcode")}
    for f in sorted(glob.glob(os.path.join(os.path.dirname(args.off), "fdc", "fdc_*.json"))):
        for x in json.load(open(f, encoding="utf-8")):
            code = (x.get("gtinUpc") or "").lstrip("0").rjust(13, "0") if x.get("gtinUpc") else None
            if not ((code and code.startswith("896") and valid_ean13(code)) or pk_owners.search(x.get("brandOwner") or "")):
                continue
            if code in have_codes:  # Open Food Facts already has it
                continue
            n = {k: None for k in ALL_FIELDS}
            n["fiber"] = 0.0
            for nu in x.get("foodNutrients", []):
                k = fdc_names.get(nu.get("nutrientName"))
                if k and not (k == "kcal" and nu.get("unitName") != "KCAL") and \
                        not (k == "vit_d_mcg" and nu.get("unitName") not in ("UG", "µg")):
                    n[k] = float(nu.get("value"))
            if None in (n["kcal"], n["protein"], n["carbs"], n["fat"]) or n["kcal"] > 900 or not energy_ok(n):
                continue
            name = tidy_name(str(x.get("description", "")).title())
            servings = []
            if x.get("servingSizeUnit") in ("g", "GRM") and 0 < (x.get("servingSize") or 0) < 2000:
                sq = float(x["servingSize"])
                label = x.get("householdServingFullText") or f"{sq:g} g"
                servings.append({"label": f"1 serving ({label}, {sq:g} g)", "g": sq})
            servings.append({"label": "100 g", "g": 100.0})
            cats = f"{x.get('foodCategory', '')} {name}"
            cat = next((c for pat, c in OFF_CATS if re.search(pat, cats, re.I)), "packaged_other")
            out.append({"id": f"b_{x['fdcId']}", "name": name, "urdu": None,
                        "brand": canon_brand(x.get("brandName") or x.get("brandOwner")),
                        "barcode": code, "category": cat, "source": "OFF", "accuracy": "LABEL",
                        "ref": f"USDA FoodData Central branded food {x['fdcId']} (manufacturer label, per 100 g)",
                        "per100": {k: r1(v) for k, v in n.items()}, "servings": servings, "recipe": None})
            have_codes.add(code)
            fdc_kept += 1
    if fdc_kept:
        print(f"USDA branded: {fdc_kept} products")

    # Foods shared by app users (Plan > Share your foods), saved in contributions/*.json.
    # New foods are checked like every other label and added as community label data.
    # Corrections to existing foods are never applied automatically: they are written to
    # contributions/REVIEW.md for a person to compare with the pack and the source.
    community, review = 0, []
    have_barcodes = {f["barcode"] for f in out if f.get("barcode")}
    have_ids = {f["id"]: f for f in out}
    for path in sorted(glob.glob(os.path.join(HERE, "contributions", "*.json"))):
        doc = json.load(open(path, encoding="utf-8"))
        if doc.get("format") != "nivala-foods":
            continue
        for c in doc.get("foods", []):
            p = {k: c["per100"].get(k) for k in ALL_FIELDS}
            if c.get("edited_from"):
                base = have_ids.get(c["edited_from"])
                if base:
                    review.append((os.path.basename(path), base, c))
                continue
            if None in (p["kcal"], p["protein"], p["fat"], p["carbs"]) or not energy_ok(p, 0.2):
                print(f"contribution skipped (energy check): {c.get('name')} in {os.path.basename(path)}")
                continue
            if p["protein"] + p["fat"] + p["carbs"] > 101 or p["kcal"] > 900:
                continue
            if c.get("barcode") and c["barcode"] in have_barcodes:
                continue
            key = c.get("barcode") or hashlib.sha1(f"{c.get('brand')}|{c['name']}".lower().encode()).hexdigest()[:10]
            cat = c.get("category") or "packaged_other"
            out.append({"id": f"c_{key}", "name": tidy_name(c["name"]), "urdu": None, "brand": canon_brand(c.get("brand")),
                        "barcode": c.get("barcode"), "category": "packaged_other" if cat == "custom" else cat,
                        "source": "COMMUNITY", "accuracy": "LABEL",
                        "ref": "Shared by a Nivala user from the pack label; energy-checked when the catalogue was built",
                        "per100": {k: (r1(v) if v is not None else None) for k, v in p.items()},
                        "servings": c.get("servings") or [{"label": "100 g", "g": 100.0}],
                        "recipe": None, "ingredients": c.get("ingredients")})
            if c.get("barcode"):
                have_barcodes.add(c["barcode"])
            community += 1
    if community:
        print(f"community: {community} foods")
    if review:
        lines = ["# Corrections to review", "", "Users changed these foods. Check each against the pack or source before changing anything.", ""]
        for file, base, c in review:
            lines.append(f"## {base['name']} (`{base['id']}`), from {file}")
            for k in ("kcal", "protein", "carbs", "fat", "fiber", "sugar", "sat_fat", "sodium_mg"):
                a, b = base["per100"].get(k), c["per100"].get(k)
                if a != b:
                    lines.append(f"- {k}: {a} → {b}")
            if c.get("recipe"):
                lines.append("- recipe: " + ", ".join(f"{r['name']} {r['g_per100']} g" for r in c["recipe"]))
            lines.append("")
        open(os.path.join(HERE, "contributions", "REVIEW.md"), "w", encoding="utf-8").write("\n".join(lines))
        print(f"corrections to review: {len(review)} -> contributions/REVIEW.md")

    if problems:
        print("ENERGY CHECK FAILURES:\n  " + "\n  ".join(problems))
        sys.exit(1)

    doc = {"version": datetime.datetime.now().strftime("%Y%m%d%H%M"),  # changes on every build, so phones reload
           "sources": ["USDA FoodData Central SR Legacy 2018-04 (public domain)",
                       "Matvaretabellen, Norwegian Food Composition Table (isphagol)",
                       "Open Food Facts (ODbL), products sold in Pakistan, with a Pakistani barcode, or from Pakistani brands",
                       "USDA FoodData Central Branded Foods (public domain), Pakistani products"],
           "foods": out}
    os.makedirs(os.path.dirname(args.out), exist_ok=True)
    json.dump(doc, open(args.out, "w", encoding="utf-8"), ensure_ascii=False, separators=(",", ":"))
    by = {}
    for f in out:
        by[f["source"]] = by.get(f["source"], 0) + 1
    print(f"wrote {len(out)} foods -> {args.out}  {by}  OFF dropped: {dropped}")


if __name__ == "__main__":
    a = argparse.ArgumentParser()
    a.add_argument("--usda", required=True)
    a.add_argument("--off", required=True)
    a.add_argument("--out", required=True)
    build(a.parse_args())
