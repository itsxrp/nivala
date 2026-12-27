# Reference open-source apps

Researched 2026-12-27 from each repo's README and source tree (default branch).

| | **fud-ai** | **openNutrition** | **OpenNutriTracker** |
|---|---|---|---|
| Repo | apoorvdarshan/fud-ai | DuarteSantos8/openNutrition | simonoppowa/OpenNutriTracker |
| Stars | 624 | 370 | 3,304 |
| License | **MIT** (code reusable) | **AGPL-3.0** (copying code makes yours AGPL) | **GPL-3.0** (copying code makes yours GPL) |
| Android stack | **Native Kotlin + Jetpack Compose**, Material 3, Glance widgets, CameraX, ML Kit barcode, Health Connect, WorkManager, Vico charts, OkHttp, kotlinx.serialization, DataStore | Next.js / TypeScript PWA wrapped for Android (Capacitor-style), PGlite on device, optional PostgreSQL server | **Flutter / Dart**, Hive (AES-encrypted), clean architecture `features/*` + `core/*` |
| Food data | None built in. **AI-first** (describe / photo / label), Open Food Facts barcodes, optional bundled USDA | 13,600 foods built in (USDA + Swiss DB), Open Food Facts barcodes | Open Food Facts + Supabase backend with USDA, German BLS |
| Big idea | "Say it, snap it, scan it, type it": AI estimates, **you review before saving** | "Numbers people who train trust": **adaptive expenditure**, weekly check-in, explain every formula | "Free, open, cited": simple diary, every formula cited, privacy |

## What to take from each

### fud-ai (closest in stack, MIT: patterns *and* code can be reused)
- **AI logging pipeline**: text / voice / multi-photo (up to 10) / nutrition-label photo → structured JSON → **review & edit screen** → save. Retry with 1s/2s/4s backoff on 429/503.
- **Bring-your-own-key, multiple providers with fallbacks** (Gemini default, Claude, OpenAI…), keys in EncryptedSharedPreferences / Keystore. An on-device model (Gemma via LiteRT) for offline use.
- **Coach chat with tool calling** over the user's own diary ("am I getting enough fibre?").
- **Weight trend + forecast**, "probably water" note on sudden jumps.
- **Adaptive goals**: weekly calorie correction from the observed weight trend.
- Plan ahead 14 days, **repeating foods** (daily chai auto-logged), custom units ("one blue mug").
- **Custom meal times** → automatic Breakfast/Lunch/Dinner/Snack grouping.
- Water, **fasting timer**, workouts (877 exercises), Health Connect read/write, Bluetooth scales, Glance widgets, Google Drive backup.
- Formulas: Katch-McArdle when body-fat is known, else Mifflin-St Jeor; protein by g/kg (0.8–2.2, +0.2 when cutting); fat 0.6 g/kg; carbs = remainder.
- Package layout to mirror: `data/` (repositories), `services/ai|voice|health|scale`, `ui/<feature>`, `widget/`.
- Weakness: storage is JSON in SharedPreferences/DataStore, not a real DB. No regional food catalogue, so desi food relies entirely on AI guesses.

### openNutrition (ideas only, AGPL)
- **Weekly check-in with adaptive expenditure**: real TDEE from intake vs trend weight (7,700 kcal/kg), moves targets halfway each week, explains each number.
- Pace as **% of body weight per week**; protein/fat in g/kg; "soft landing" near goal.
- **Day can start later** (e.g. 03:00), so a 1:30 am snack counts for the previous evening. This solves the Calorify complaint about logging dinner after midnight.
- "Describe your meal" that works **without AI** via the same search engine (offline parser).
- Search quality rules (common food first, dedupe, frequently-logged rises), "eat again", "repeat yesterday", multi-select log. **Tap budgets enforced by e2e tests** (search-and-log ≤ 6 taps, scan ≤ 4, repeat ≤ 2).
- "What fits now": 3 foods you actually eat that fit what's left.
- Per-meal calorie split, weekday-specific targets (refeed Saturday), plan ahead + **shopping list**.
- Honest data: unknown stays unknown, partial totals show "≥ x", entries keep a snapshot.
- Import from MyFitnessPal / Cronometer / Lose It! CSV with undo. Allergens from OFF.

### OpenNutriTracker (ideas only, GPL)
- Clean, calm diary: Breakfast / Lunch / Dinner / Snack on a calendar, **per-meal kcal targets** (Standard, OMAD, Five-small…), drag between meals.
- **Cited formulas screen** (IOM 2005 TDEE, WHO BMI, WHO TRS 916 macros, 2024 Compendium for activity burn).
- Micronutrient panel (fibre, sodium, sat fat, sugar, calcium, iron, potassium, vit D, B12, magnesium) with DRI bars.
- AI rule worth copying: **the model only names foods and counts; calories always come from the database.** No invented numbers.
- Encrypted local DB with key in Keystore; JSON/CSV export + import; QR share of a meal.
- Fasting timer behind a content warning; no streak guilt; reminders off by default.
- Recipes with photo, brand, barcode; ingredient picker with barcode scanning.

## Licensing note
Nivala is private for now. Reading these projects for ideas is fine. **Copying code from openNutrition (AGPL) or OpenNutriTracker (GPL) would oblige Nivala to use the same license if it's ever published.** fud-ai is MIT: code can be reused with attribution.
