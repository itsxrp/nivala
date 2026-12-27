# Nivala (نوالہ, "a bite")

**A calorie and weight-loss tracker for Android, built around Pakistani food.** It covers roti, salan, biryani, chai and street food, plus the biscuits, nimco and drinks on Pakistani shop shelves. Every number shows where it came from.

- **Offline-first.** Your diary stays on the phone. The app goes online only to look up a barcode on Open Food Facts when you scan one.
- **No account, no ads, no tracking.**
- **Current version: 0.3.0.** See the [changelog](CHANGELOG.md).

---

## Features

### Today
- **Calorie ring** split by meal, so you can see which meal used up the budget. Below it are protein, carbs and fat bars.
- **At a glance:** how much protein you still need, glasses of water, and your logging streak.
- **Four meals:** breakfast, lunch, evening snack and dinner. Each has a suggested share of the day's budget.
- **"Same as yesterday"** copies a meal from the day before in one tap.
- **Water:** add a 250 ml glass or a 500 ml bottle, and see progress against your goal and whether reminders are on.
- **Weigh-in** from the Today screen.
- **Undo** after deleting an entry.
- **Earlier days:** open any past day to add what you forgot.

### Foods
- **1,365 foods.** Search in English or Roman Urdu ("anda", "chawal", "murgh"), with words in any order.
- **Filters** by category (biscuits, chips & nimco, salan, daal, street snacks…) and a list of recent foods.
- **Barcode scan** with the Google code scanner, so the app needs no camera permission.
  - Barcodes not in the app are looked up on Open Food Facts.
  - If Open Food Facts doesn't have the product either, you can **add it from its pack label**. The next scan then finds it.
- **Nutrition flag** on each food: high protein, high sugar, high fat, high salt or low calorie. These use the UK FSA thresholds.
- **Quick add** for anything you just want to count.

### Food detail
- **Portion:** choose servings, a quantity or exact grams.
- **Oil/ghee level** (less, normal or extra) for home dishes. Oil changes a dish's calories more than anything else.
- **Nutrition details:** full nutrition per 100 g, the recipe breakdown, and the source of every number.

### Progress
- **Weight trend**, smoothed over several days so that day-to-day water swings don't look like fat gain or loss.
- **14-day charts** of calories and water, each with your goal line.
- **Real daily burn:** after 14 logged days, the app estimates how many calories you actually burn from what you ate and how your weight changed.

### Plan & settings
- **Daily budget and macros**, with the working shown: resting burn × activity − deficit.
- **Budget follows your trend weight**, so it comes down as you lose.
- **Measured burn (optional):** you can switch the budget to the burn estimated from your own log. It is kept within ±25% of the formula.
- **Safety limits:**
  - The budget never goes below 1,200 kcal (women) or 1,500 kcal (men).
  - The plan never aims to lose more than 1% of body weight a week.
- **Water goal.**
- **Water reminders:**
  - every 1 to 3 hours, only during the hours you choose;
  - a "+1 glass" button on the notification;
  - no more reminders once you reach the day's goal.
- **Show Urdu names** (off by default).
- **Export** your diary and weigh-ins as CSV.

## Where the calories come from

| Badge | Source | Count |
|---|---|---|
| LAB | USDA FoodData Central SR Legacy: laboratory analysis, public domain | 154 ingredients and single foods |
| ESTIMATE ±15% | Pakistani home recipes, calculated from raw USDA ingredients: total nutrition of the ingredients ÷ cooked weight | 72 dishes |
| PACK LABEL | Open Food Facts (ODbL) and USDA Branded Foods (see below) | 1,139 products |
| YOUR ENTRY | Foods you add from a pack label, and quick adds | — |

Pack-label products come from three groups:
- products tagged as sold in Pakistan;
- products with a valid Pakistani barcode (starting 896);
- products from Pakistani-only brands such as Shan, National, Mehran, Shezan, Bisconni and Kolson.

**No number is typed in by hand.** [`tools/foodbuild`](tools/foodbuild) downloads the sources and rebuilds `foods.json`. The build rejects any food that fails one of these checks:
- its calories must match protein × 4 + carbs × 4 + fat × 9;
- a dry snack must have at least 300 kcal per 100 g; a lower value usually means a per-piece figure was entered as per 100 g;
- no impossible values;
- no duplicate pack sizes.

Unit tests check every bundled food again.

Popular food lists from the web are used only to **cross-check** our numbers. Nothing is copied from them. [docs/research/crosscheck-nutrihygiene.md](docs/research/crosscheck-nutrihygiene.md) compares 45 items: 33 agree within ±15%, and the report explains every difference.

## Install

- **Build it yourself** with the steps below. The APK is written to `app/build/outputs/apk/`.
- **Test builds are signed with the debug key**, so Android will ask you to allow installs from unknown sources.
- **Android 8.0 or newer** is required.

## Build

You need JDK 17 and Android SDK platform 37.2.

```bash
./gradlew assembleDebug          # debug build
./gradlew assembleRelease        # minified release build, signed with the debug key for testing
./gradlew :core:domain:test :core:data:testDebugUnitTest
```

Rebuild the food database:

```bash
cd tools/foodbuild
bash fetch.sh                    # downloads USDA and Open Food Facts data, then runs build.py
python fetch_fdc.py              # optional: USDA Branded Foods; works best with your own FDC_API_KEY
python crosscheck.py             # updates the cross-check report
```

## Project structure

| Module | Contents |
|---|---|
| `:app` | Activity, navigation, bottom bar, screen transitions, Koin start-up |
| `:core:domain` | Pure Kotlin: models, nutrition maths (Mifflin-St Jeor, Katch-McArdle, weight trend, measured burn), interfaces |
| `:core:data` | Room and DataStore sources, Open Food Facts client, loader for the bundled food list |
| `:core:database` | Room database, entities, DAOs, `foods.json` |
| `:core:reminders` | Water reminders: WorkManager worker, notification, "+1 glass" action |
| `:core:presentation` | UiText, formatting, event helpers |
| `:core:design-system` | Theme, colours, fonts, calorie ring, cards, badges |
| `:feature:{today,food,progress,goal}:presentation` | Screens, built with MVI (State, Action, Event, ViewModel, Root + Screen) |
| `build-logic` | Gradle convention plugins |

**Stack:** Kotlin 2.4, Jetpack Compose (Material 3), Room, DataStore, WorkManager, Koin, Ktor and Navigation (type-safe routes).

**Design system:** described in [design-system/nivala/MASTER.md](design-system/nivala/MASTER.md).

## Roadmap

- Photo and voice logging with AI, using your own Gemini key
- Restaurant chains, once their official nutrition data is available
- Reading the nutrition table from a photo of a pack label
- Home-screen widget, meal reminders, backup and restore

## Research

- [Calorify teardown](docs/research/calorify-teardown.md)
- [Reference open-source apps](docs/research/reference-apps.md): fud-ai, openNutrition, OpenNutriTracker
- [Cross-check against nutrihygiene.com](docs/research/crosscheck-nutrihygiene.md)

## Credits

- **USDA FoodData Central:** public domain.
- **Open Food Facts contributors:** ODbL 1.0. Product data from Open Food Facts stays under the ODbL.
- **Fonts:** Bricolage Grotesque, Plus Jakarta Sans and Noto Nastaliq Urdu, under the SIL Open Font License. See `core/design-system/licenses`.

Nivala gives estimates, not medical advice. If you are pregnant, diabetic or have a medical condition, check your plan with a doctor.
