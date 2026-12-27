#!/usr/bin/env bash
# Download the raw sources for build.py into ./raw (git-ignored), then build the app asset.
#   USDA FoodData Central SR Legacy 2018-04 (public domain)
#   Open Food Facts products tagged "sold in Pakistan" (ODbL)
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p raw/usda raw/off
UA="NivalaApp/0.1 (Android)"

if [ ! -f raw/usda/food.csv ]; then
  curl -sL -o raw/sr.zip "https://fdc.nal.usda.gov/fdc-datasets/FoodData_Central_sr_legacy_food_csv_2018-04.zip"
  python - <<'EOF'
import zipfile
z = zipfile.ZipFile("raw/sr.zip")
for n in ["food.csv", "food_nutrient.csv", "food_portion.csv"]:
    open(f"raw/usda/{n}", "wb").write(z.read(f"FoodData_Central_sr_legacy_food_csv_2018-04/{n}"))
EOF
fi

rm -f raw/off/off_*.json
# Two passes: products tagged "sold in Pakistan", and products with a Pakistani GS1 barcode (896...)
# that carry nutrition values. build.py de-duplicates by barcode.
fetch() {  # fetch <prefix> <query>
  local page=1
  while :; do
    curl -s -m 120 -A "$UA" -G "https://search.openfoodfacts.org/search" \
      --data-urlencode "q=$2" --data-urlencode "page_size=100" \
      --data-urlencode "page=$page" > "raw/off/off_$1_$page.json"
    hits=$(python -c "import json,sys;print(len(json.load(open(sys.argv[1],encoding='utf-8')).get('hits',[])))" "raw/off/off_$1_$page.json")
    [ "$hits" = "0" ] && rm "raw/off/off_$1_$page.json" && break
    page=$((page + 1)); sleep 1
  done
}
fetch pk 'countries:"en:pakistan"'
fetch gs1 'code:896* AND nutriments.energy-kcal_100g:*'
# Pakistani-only brands sold abroad under other barcodes. Brands whose names are shared with foreign
# companies (LU, Young's, Kurkure, Adams, Dawn) are left to the two passes above.
BRANDS='Shan Mehran Ahmed Shezan Mitchell'"'"'s Tapal K&N'"'"'s Kolson Bisconni Candyland Hilal Olper'"'"'s Nurpur Prema Pakola Rafhan'
q=""
for b in $BRANDS; do q="$q${q:+ OR }brands:\"xx:$b\""; done
fetch brand "($q) AND nutriments.energy-kcal_100g:*"
# Manufacturers' own barcode prefixes: National Foods (0620514), Shan Foods (788821).
fetch maker '(code:0620514* OR code:788821*) AND nutriments.energy-kcal_100g:*'

python build.py --usda raw/usda --off raw/off --out ../../core/database/src/main/assets/foods.json
