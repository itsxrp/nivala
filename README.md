# Nivala (نوالہ, "a bite")

**A calorie and weight-loss tracker for Android, built around Pakistani food.** It covers roti, salan, biryani, chai and street food, plus the biscuits, nimco and drinks on Pakistani shop shelves. Every number shows where it came from.

- **Offline-first.** Your diary stays on the phone. The app goes online only to look up a barcode on Open Food Facts when you scan one.
- **No account, no ads, no tracking.**
- **Current version: 1.0.0.** See the [changelog](CHANGELOG.md).

<p align="center">
  <img src="docs/screenshots/today.png" width="19%" alt="Today: calorie gauge, macros and water">
  <img src="docs/screenshots/add-food.png" width="19%" alt="Add food: search, meal and category filters, scan a pack">
  <img src="docs/screenshots/log-entry.png" width="19%" alt="A logged food with Delete and Edit">
  <img src="docs/screenshots/edit-entry.png" width="19%" alt="Editing a logged food: meal, amount, calories and macros">
  <img src="docs/screenshots/settings.png" width="19%" alt="Plan settings: reminders, sharing foods, export and updates">
</p>

---

## Features

### Today
- **Calorie gauge** with your goal, calories left, daily burn and deficit. Below it are protein, carbs, fat and fibre bars. "View more" adds sugar, saturated fat, sodium and calories by meal.
- **Week strip** to jump between days, a calendar for older ones, and your logging streak.
- **Camera and + buttons:** scan a pack or add a food to the meal that fits the time of day.
- **Edit any logged food:** tap it, then Edit. Change the meal or the amount (all numbers rescale), or correct the calories and macros by hand.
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

### Add and edit foods
- **Scan a pack:** take photos of the front, the nutrition table and the ingredients. The app reads the text on the phone (ML Kit, no upload) and fills in the name, brand, nutrition per 100 g, serving size and ingredients. You check the numbers, then save.
- **Edit any food,** including the bundled ones: name, nutrition, servings, pack ingredients and, for home dishes, the recipe (ingredients, grams and cooked weight). Edited foods are marked, keep your changes when the food list updates, and can be restored to the original.
- **Share your foods** (Plan › Your data): saves the foods you added or corrected as a JSON file. No diary, weight or name is included. Files sent in are checked by [`tools/foodbuild`](tools/foodbuild/contributions/README.md): new foods that pass the energy check join the food list; changes to existing foods are reviewed by hand.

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
- **Updates inside the app:** once a day Nivala checks the [GitHub releases](https://github.com/itsxrp/nivala/releases) for a newer version. It shows what's new, downloads the APK with a progress bar, checks that the file is a newer Nivala, and hands it to Android's installer. You can also check at any time in Plan › Check for updates.

## Where the calories come from

| Badge | Source | Count |
|---|---|---|
| LAB | USDA FoodData Central SR Legacy: laboratory analysis, public domain | 154 ingredients and single foods |
| ESTIMATE ±15% | Pakistani home recipes, calculated from raw USDA ingredients: total nutrition of the ingredients ÷ cooked weight | 72 dishes |
| PACK LABEL | Open Food Facts (ODbL) and USDA Branded Foods (see below) | 1,139 products |
| YOUR ENTRY | Foods you add or edit yourself, and quick adds | — |
| COMMUNITY | Foods other users sent in, checked by the build | — |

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

- **Download** `nivala-1.0.0.apk` from the [latest release](https://github.com/itsxrp/nivala/releases/latest) and open it on your phone. Android asks once to allow installs from this source.
- **Later versions** install from inside the app (see *Updates inside the app*). Your diary is kept.
- **Or build it yourself** with the steps below. The APK is written to `app/build/outputs/apk/`.
- **Android 8.0 or newer** is required.

Release builds are currently signed with the project's debug key. An update installs over the previous version only when both were signed with the same key.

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
| `:core:data` | Room and DataStore sources, Open Food Facts client, loader for the bundled food list, ML Kit label reader, GitHub release updater |
| `:core:database` | Room database, entities, DAOs, `foods.json` |
| `:core:reminders` | Water reminders: WorkManager worker, notification, "+1 glass" action |
| `:core:presentation` | UiText, formatting, event helpers |
| `:core:design-system` | Theme, colours, font, tick gauge, segmented bars, cards, badges, settings rows |
| `:feature:{today,food,progress,goal}:presentation` | Screens, built with MVI (State, Action, Event, ViewModel, Root + Screen) |
| `build-logic` | Gradle convention plugins |

**Stack:** Kotlin 2.4, Jetpack Compose (Material 3), Room, DataStore, WorkManager, Koin, Ktor and Navigation (type-safe routes).

**Design system:** described in [design-system/nivala/MASTER.md](design-system/nivala/MASTER.md).

## Roadmap

- Photo and voice logging with AI, using your own Gemini key
- Restaurant chains, once their official nutrition data is available
- Home-screen widget, meal reminders, backup and restore

## Research

- [Calorify teardown](docs/research/calorify-teardown.md)
- [Reference open-source apps](docs/research/reference-apps.md): fud-ai, openNutrition, OpenNutriTracker
- [Cross-check against nutrihygiene.com](docs/research/crosscheck-nutrihygiene.md)

## Credits

- **USDA FoodData Central:** public domain.
- **Open Food Facts contributors:** ODbL 1.0. Product data from Open Food Facts stays under the ODbL.
- **Fonts:** Plus Jakarta Sans and Noto Nastaliq Urdu, under the SIL Open Font License. See `core/design-system/licenses`.
- **Look and feel** inspired by [Fud AI](https://github.com/apoorvdarshan/fud-ai) (MIT). No code or artwork was copied.
- **Text recognition:** Google ML Kit, running on the device.

Nivala gives estimates, not medical advice. If you are pregnant, diabetic or have a medical condition, check your plan with a doctor.
