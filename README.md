# Nivala (نوالہ)

A modern Android calorie and weight-loss tracker built around Pakistani food: ghar ka khana, street food, and the packaged biscuits, snacks and drinks sold in Pakistani shops, with calories you can trust.

Status: v0.2. Offline-first; nothing leaves the phone except a barcode when you scan one.

## Features

- **Plan**: Mifflin-St Jeor (or Katch-McArdle with body fat), activity level, goal and pace. Safe minimum of 1,200 / 1,500 kcal, a cap of 1% body weight a week, and protein set from goal weight. The budget uses your smoothed weight trend, so it moves down as you lose. The Plan tab shows the working (BMR × activity − deficit), lets you switch to the burn measured from your own log (held within ±25% of the formula), sets the water goal and exports the diary as CSV.
- **Aaj (Today)**: a calorie ring split by meal, macro bars, four meals, water, weigh-in, undo on delete, and one tap to repeat a meal from the day before.
- **Foods**: 1,259 foods, searchable in English, Urdu and Roman Urdu ("anda", "chawal", "murgh"), words in any order, with category filters and recent foods. Includes barcode scan (Google code scanner, no camera permission), Open Food Facts lookup, quick add, and **create a food from its pack label** (offered when a scanned barcode is unknown, and found by the next scan).
- **Food detail**: servings, quantity, exact grams, and an **oil/ghee level** for home dishes. Shows full nutrition per 100 g, the recipe breakdown, and the source of every number.
- **Progress**: smoothed weight trend, 14-day calorie chart, and an **adaptive TDEE** worked out from your own intake and weight trend.

## Where the calories come from

| Badge | Source | Foods |
|---|---|---|
| LAB | USDA FoodData Central SR Legacy (lab analysis) | 154 ingredients and single foods |
| ESTIMATE ±15% | Pakistani home recipes, computed from raw USDA ingredient weights ÷ cooked weight | 72 dishes |
| PACK LABEL | Open Food Facts (ODbL): products tagged as sold in Pakistan, plus products with a valid Pakistani GS1 barcode (896…) | 1,033 products |

No number is typed by hand. [tools/foodbuild](tools/foodbuild) rebuilds `foods.json` from the sources. The build fails if a value is missing or if energy does not match protein×4 + carbs×4 + fat×9. Unit tests check every bundled food again.

## Build

JDK 17, Android SDK platform 37.2. `./gradlew assembleDebug`, or `./gradlew assembleRelease` (signed with the debug key for testing).

Modules: `:app`, `:core:{domain,data,database,presentation,design-system}`, `:feature:{goal,today,food,progress}:presentation`, and `build-logic` convention plugins. Design system: [design-system/nivala/MASTER.md](design-system/nivala/MASTER.md).

## Research

- [Calorify teardown](docs/research/calorify-teardown.md)
- [Reference open-source apps](docs/research/reference-apps.md): fud-ai, openNutrition, OpenNutriTracker

Fonts: Bricolage Grotesque, Plus Jakarta Sans, Noto Nastaliq Urdu (SIL OFL, see core/design-system/licenses).
