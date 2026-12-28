<div align="center">

<img src="docs/brand/nivala-logo-256.png" width="128" alt="Nivala logo: a plate with a bite taken out">

# Nivala · نوالہ

### The calorie tracker that knows Pakistani food

Roti, salan, biryani, chai and street food, plus the biscuits, nimco and ghee on our shop shelves.<br>
Every number shows where it came from.

[![Android](https://img.shields.io/badge/Android-8.0%2B-34C77B?style=for-the-badge&logo=android&logoColor=white)](https://github.com/itsxrp/nivala/releases/latest)
[![Version](https://img.shields.io/badge/version-1.2.0-FF4D6D?style=for-the-badge)](CHANGELOG.md)
[![Kotlin](https://img.shields.io/badge/Kotlin-Compose-9B87F5?style=for-the-badge&logo=kotlin&logoColor=white)](#)
[![Offline](https://img.shields.io/badge/offline-first-F5A524?style=for-the-badge)](#-private-by-design)

[**Download the APK**](https://github.com/itsxrp/nivala/releases/latest) · [What's new](CHANGELOG.md) · [Credits](#-credits)

<br>

<img src="docs/screenshots/today.png" width="19%" alt="Today: calorie gauge, macros and water">
<img src="docs/screenshots/add-food.png" width="19%" alt="Add food: search, meal and category filters, scan a pack">
<img src="docs/screenshots/log-entry.png" width="19%" alt="A logged food with Delete and Edit">
<img src="docs/screenshots/edit-entry.png" width="19%" alt="Editing a logged food">
<img src="docs/screenshots/settings.png" width="19%" alt="Settings">

</div>

---

## ✨ Features

### 🏠 Today
| | |
|---|---|
| **Calorie gauge** | Eaten, goal, left, daily burn, the *planned* deficit and the *actual* deficit so far, shown apart. Protein, carbs, fat and fibre bars underneath; *View more* adds sugar, saturated fat, sodium and calories by meal. |
| **Week strip** | Jump between days; a calendar for older ones; your logging streak. |
| **Four meals** | Breakfast, lunch, evening snack and dinner, each with a sensible share of the budget and *same as yesterday*. |
| **Edit anything you logged** | Change the meal or the amount (every number rescales), or correct the calories and macros by hand. |
| **Water** | +Glass and +Bottle, reminders every 1–3 hours that stop once you hit your goal. |
| **Nutrition quality** | Fibre, added sugar, saturated fat and sodium against WHO limits, protein per kg, and two scores: one for the calorie goal, one for food quality. |
| **This week** | The week's actual energy balance over logged days next to what the plan expected. Your daily budget stays fixed: a big day is never carried into the next. |
| **Saved meals** | Save a usual meal (say chai, 2 roti and an omelette) and log it again in one tap from *My meals*. |
| **Smart meal pick** | The + button picks breakfast, lunch, snack or dinner by Pakistani mealtimes. |

### 🍛 Foods that match how we cook
- **1,400+ foods**, searchable in English or Roman Urdu (*anda, chawal, murgh*), words in any order.
- **Roti by atta:** chakki / desi atta, fine atta from flour mills, or maida.
- **Chai by sugar:** no sugar, 1, 2 or 3 teaspoons, doodh patti or half-half.
- **Isphagol water:** psyllium husk by the 5 ml spoon.
- **Minerals and vitamins:** calcium, iron, potassium, magnesium, vitamin D, B12 and cholesterol for USDA foods and home recipes; added sugar for every recipe.
- **Ghee and oil by brand:** Dalda, Habib, Kashmir, Sufi, Meezan, Eva, Tullo, Seasons, Soya Supreme and more: banaspati, cooking oil, canola, sunflower and desi ghee, in teaspoons and tablespoons.
- **Oil level** on every home dish (less, normal, extra). Oil changes a dish more than anything else.
- **Nutrition flags:** high protein, high sugar, high fat, high salt, low calorie.
- **Portion guide:** what a roti, katori, plate, cup, spoon and hand portion mean in grams and calories, with drawings.

### 📸 Add a food in seconds
- **Barcode scan**; unknown codes are looked up on Open Food Facts.
- **Scan a pack:** photograph the front, the nutrition table and the ingredients. The phone reads the text itself and fills in the name, brand, nutrition per 100 g, serving size and ingredients for you to check.
- **Edit any food or recipe**, bundled ones included: ingredients, grams, cooked weight, servings. Restore the original any time.
- **Share your foods** so they can join the food list for everyone. No diary, weight or name is ever included.

### 📈 Progress and plan
- **Weight trend** smoothed over several days, so water swings don't look like fat.
- **Real daily burn** estimated from what you ate and how your weight moved.
- **What you ate:** this week, last week, 7 or 30 days, or any dates. Daily averages, a bar per day, macros, fibre, sugar, saturated fat and sodium against limits, and the foods behind each.
- **Goal date:** the month you reach your goal weight at your current trend.
- **A budget that shows its working:** resting burn × activity − deficit, with safe floors and a 1%-a-week cap.

### 📱 Everywhere on your phone
- **Home-screen widgets:** calories left today, and water with a one-tap glass button.
- **Smooth at your screen's full refresh rate** (120 Hz where available).
- **Updates inside the app:** a popup when a new version is out, with what's new, a download progress bar and install. Your diary is kept.
- **Feedback from the app:** report a bug or request a feature from Settings; it opens your email app with a ready template.

---

## 🎯 Where the calories come from

| Badge | Source | |
|---|---|---|
| **LAB** | Laboratory analysis of ingredients and single foods | 200 foods |
| **ESTIMATE ±15%** | Pakistani home recipes, calculated from lab-tested raw ingredients ÷ cooked weight | 82 dishes |
| **PACK LABEL** | Nutrition tables of products sold in Pakistan | 1,139 products |
| **YOUR ENTRY** | Foods you add or edit, and quick adds | |
| **COMMUNITY** | Foods other users sent in, checked by the build | |

**No number is typed in by hand.** The food list is rebuilt from its sources by a script that rejects any food whose calories don't match protein × 4 + carbs × 4 + fat × 9, any dry snack under 300 kcal per 100 g (usually a per-piece figure entered as per 100 g), impossible values and duplicate pack sizes. Unit tests check every food again.

Two things worth knowing:
- **All ghee and oil is about 100% fat**, so Dalda, Habib, Kashmir and desi ghee all come to roughly 880–900 kcal per 100 g (≈ 38 kcal a teaspoon, ≈ 113 kcal a tablespoon). Brands differ in saturated and trans fat, not in calories.
- **Atta changes fibre more than calories.** A medium roti is about 136 kcal from chakki atta, 139 from fine atta and 146 from maida, but fibre drops from 7.8 g to 2 g per 100 g.

Something not in the list, like a fibre supplement? Use **Scan a pack** on its label. Supplements vary a lot between brands, so the label is the only accurate source.

---

## 🔒 Private by design

- No account, no ads, no analytics.
- Your diary, weight and water stay on the phone. Export them as CSV any time.
- The app goes online only to look up a barcode and to check GitHub for a new version, with a generic app name and nothing about you or your phone.

---

## ⬇️ Install

1. Download `nivala-<version>.apk` from the [latest release](https://github.com/itsxrp/nivala/releases/latest).
2. Open it on your phone and allow installs from that source once.
3. Later versions install from inside the app: **Plan › Settings › Check for updates**.

Android 8.0 or newer.

---

## 🙏 Credits

Nivala stands on the work of others. They are listed here once, instead of throughout the app (the same list is in **Settings › Credits**).

**Data**
- [USDA FoodData Central](https://fdc.nal.usda.gov): lab-analysed nutrition for ingredients, single foods, and every home recipe (public domain).
- [Open Food Facts](https://world.openfoodfacts.org) contributors: pack labels of Pakistani products and barcode lookups ([ODbL 1.0](https://opendatacommons.org/licenses/odbl/1-0/); product data stays under the ODbL).
- [nutrihygiene.com](https://nutrihygiene.com/blog/pakistani-food-calories-list), [nutrafy.pk](https://nutrafy.pk/food-calories) and [ghiza.pk](https://ghiza.pk): Pakistani calorie lists used only to cross-check our numbers ([report 1](docs/research/crosscheck-nutrihygiene.md), [report 2](docs/research/crosscheck-nutrafy-ghiza.md)).
- [Matvaretabellen](https://www.matvaretabellen.no/en/psyllium-husk/), the Norwegian Food Composition Table (values from the Swedish Food Agency): isphagol (psyllium husk).

**Science**
- Mifflin-St Jeor (1990) and Katch-McArdle resting-burn formulas.
- US Institute of Medicine: fibre goal of 14 g per 1,000 kcal.
- UK Food Standards Agency: front-of-pack thresholds for the sugar, fat and salt flags.
- WHO and the Dietary Guidelines for Americans 2020–2025: added sugar and saturated fat under 10% of energy, sodium under 2,000 mg.

**Apps we learned from**
- [Fud AI](https://github.com/apoorvdarshan/fud-ai) (MIT): inspiration for the look and feel and for this README. No code or artwork copied.
- [OpenNutriTracker](https://github.com/simonoppowa/OpenNutriTracker), [openNutrition](https://github.com/DuarteSantos8/openNutrition) and Calorify: studied for features and flows ([notes](docs/research)).

**Tools**
- Google ML Kit (barcode scanning, on-device text recognition), Android Jetpack (Compose, Room, DataStore, WorkManager, Glance), Kotlin, Ktor and Koin.
- Fonts: Plus Jakarta Sans and Noto Nastaliq Urdu, SIL Open Font License.

---

<div align="center">

**Nivala gives estimates, not medical advice.**<br>
If you are pregnant, diabetic or have a medical condition, check your plan with a doctor.

</div>
