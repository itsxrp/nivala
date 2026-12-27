# Changelog

This file lists every release, newest first. Version numbers follow [Semantic Versioning](https://semver.org). For the full history, see the [commit log](https://github.com/itsxrp/nivala/commits/main).

## [0.3.0] - 2026-12-27

### Added
- **Water:**
  - Today has a coloured water card with − and +250 ml / +500 ml buttons, a litres readout and the reminder status.
  - Progress has a 14-day water chart with your goal line, your average and the number of days you met the goal.
- **Water reminders** (new `:core:reminders` module):
  - Turn them on in Plan › Settings.
  - Choose how often: every 1, 1½, 2 or 3 hours.
  - Choose the hours: from and until.
  - The notification has a "+1 glass" button.
  - Reminders stop once you reach the day's goal.
  - On Android 13 and newer, the app asks for notification permission when you turn reminders on.
- **Setting: Show Urdu names.** Urdu script is now hidden by default. Turn this on to see Urdu names for foods and meals.
- **Today, at a glance:** tiles for the protein you still need, glasses of water and your logging streak. Each meal card suggests how many calories to aim for.
- **Nutrition flags in search:** high protein, high sugar, high fat, high salt or low calorie, based on UK FSA thresholds (half the limits for drinks). Each flag is shown as a coloured dot with a text label.
- **106 more Pakistani packaged foods** (1,365 in total), found by:
  - searching for Pakistani-only brands;
  - searching National Foods and Shan barcode prefixes;
  - an optional import from USDA Branded Foods (`fetch_fdc.py`).
- **Cross-check against nutrihygiene.com:** 33 of 45 items agree within ±15%. See [docs/research/crosscheck-nutrihygiene.md](docs/research/crosscheck-nutrihygiene.md).
- **Changelog.** The README was rewritten for readers.

### Changed
- **Screen transitions:**
  - Opening a screen slides it in over 300 ms.
  - Going back is quicker (210 ms) and slides the other way.
  - Switching tabs cross-fades instead of sliding.
  - The background no longer flashes white.
- **Today:** meal cards and the water card are tinted in their own colours, and each meal has an icon.
- **Food list:** brand names are standardised (for example "K&N's", "Olper's"), and the same product in different pack sizes is listed once.
- **"Aaj" tab renamed to "Today".** "Aaj" is shown only when Urdu names are on.
- **Food list update:** each build of the food list has its own version, so phones reload it after an update.

### Fixed
- **"Goal met" readability:** the text was too light to read easily on the water card. It now uses the normal text colour.

## [0.2.0] - 2026-12-27

### Added
- **Plan tab:**
  - shows the working behind your budget;
  - can use the burn measured from your own log (kept within ±25% of the formula);
  - sets the water goal;
  - exports your data as CSV.
- **Add a food from its pack label**, offered when a scanned barcode isn't found.
- **"Same as yesterday"** for each meal.
- **Pakistani food list grown to 1,259 foods**, including products with a valid Pakistani GS1 barcode (896…).
- **Search** matches words in any order.

### Changed
- **The daily budget follows your trend weight** instead of a single weigh-in.

### Fixed
- **Bugs found while testing on a phone.**

## [0.1.0] - 2026-12-27

### Added
- **First release:**
  - Today screen with a calorie ring split by meal, macro bars, meals and water;
  - food search, barcode scan and Open Food Facts lookup;
  - food details with servings, grams and oil/ghee level;
  - Progress with weight trend and calorie chart;
  - onboarding.
- **Food data pipeline** (`tools/foodbuild`): USDA SR Legacy, Pakistani recipes calculated from USDA ingredients, and Open Food Facts Pakistan.
- **Design system and research notes** (Calorify teardown, reference apps).

[0.3.0]: https://github.com/itsxrp/nivala/compare/9aa7229...main
[0.2.0]: https://github.com/itsxrp/nivala/compare/51685d4...9aa7229
[0.1.0]: https://github.com/itsxrp/nivala/commit/51685d4
