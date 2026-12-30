# Changelog

This file lists every release, newest first. Version numbers follow [Semantic Versioning](https://semver.org). For the full history, see the [commit log](https://github.com/itsxrp/nivala/commits/main).

## [Unreleased]

### Added
- **Meal reminders:** "Logged your lunch?" at each meal's time (10:30 am, 2:30 pm, 6 pm, 9:30 pm; change them in 30-minute steps), only when nothing is logged for that meal yet. On by default.
- **Reminders on time** (Settings): allow *Alarms & reminders* for reminders at the exact minute, and a shortcut to the battery settings for phones that stop apps in the background.
- **Watch out** on Today: warns when the same fried, sweet or salty food comes up twice in a day or 4+ times in a week, when you have 3+ such foods in a day or 10+ in a week, when the day goes over the sugar, saturated fat or salt limit (naming the food that gave the most), or when it does so on 3 of the last 7 days. A food counts when it is deep-fried or fast food, or high by the UK FSA label rules. Turn it off in Settings → *Eating warnings*.
- **82 more foods (1,506 in all).**
  - **Fish and prawns:** fried fish (Lahori, besan batter), grilled / BBQ fish, masala fish (tawa fry), fried prawns, prawn karahi.
  - **Chicken:** broast, shadi-style roast, handi, jalfrezi, butter chicken, malai boti, chicken boti, shawarma, zinger burger, paratha roll, club sandwich, corn soup, chow mein, Manchurian, fried rice.
  - **Mutton and more:** mutton karahi, mutton biryani, yakhni pulao, daal gosht, kofta curry, kaleji.
  - **Sabzi and daal:** karela, arvi, turai, tinda, aloo shimla mirch, aloo baingan, shaljam, kadhi pakora, daal palak, lobia, daal makhni.
  - **Street food:** papri chaat, gol gappay, aloo tikki, keema samosa, spring roll, kachori.
  - **Mithai:** jalebi, gulab jamun, ras malai, barfi, besan laddu, firni, kulfi, falooda, shahi tukray.
  - **Drinks and breakfast:** nimbu pani, kahwa, green tea, black coffee, coffee with milk, Kashmiri chai, cornflakes, oats with milk, taftan.
- **Fast food (66 more foods, 1,572 in all), in a new *Fast food* category.**
  - **Home and street style:** anda shami burger, bun kabab, anda (egg) burger, beef burger, beef cheese burger, chicken patty burger, chicken hot dog, chicken tikka pizza, chicken samosa. Zinger, broast, shawarma, paratha roll and club sandwich move into Fast food.
  - **Generic:** French fries (small, medium, large), nuggets, onion rings, tenders, fried chicken pieces, cheese pizza slice.
  - **Chains:** 45 menu items from McDonald's, KFC, Pizza Hut, Domino's, Burger King, Subway and Popeyes, from USDA lab analyses of the US menu. Pakistani outlets publish no nutrition data and may use other recipes and sizes; each food's page says so.
- Fried dishes count only the oil the food keeps, not the oil left in the pan.
- Search finds common spellings: mcdonalds, pizzahut, hotdog, burgar, machhli, jhinga, shwarma, golgappe, ladoo, qehwa, tori, arbi, karhi and more.

### Fixed
- **Water reminders never came.** The reminder was a periodic background job that was set again, with a fresh full delay, every time the app started, and ColorOS held it back too. Reminders are now alarms on fixed clock slots (from your start hour, every 1 to 3 hours), set again after a reboot, an app update or a clock change, and shown as a pop-up.

## [1.2.0] - 2026-12-28

### Added
- **Nutrition quality** on Today: fibre, added sugar, saturated fat and sodium against WHO limits (added sugar and saturated fat under 10% of your budget, sodium under 2,000 mg), and protein per kg of body weight. A note shows when some logged foods do not list a nutrient, so the total is a minimum.
- **Two scores:** a calorie-goal score and a nutrition-quality score (fibre, water, added sugar, saturated fat, sodium; 20 points each).
- **Planned vs actual deficit:** Today shows the planned deficit (estimated burn minus your fixed budget) and the actual deficit so far (burn minus what you ate) as separate numbers.
- **This week's energy balance:** actual deficit over the days you logged, what the plan expected for those days, the fat it stands for, and the weekly budget for reference. The daily budget never changes because of it.
- **Isphagol water:** psyllium husk by the 5 ml spoon (about 3 g, 2.3 g fibre), from the Norwegian Food Composition Table.
- **More nutrients per food:** added sugar, calcium, iron, potassium, magnesium, vitamin D, vitamin B12 and cholesterol for USDA foods and home recipes, shown on each food's page.
- **Goal date:** Progress now shows the month you reach your goal weight at your current trend.
- **What you ate** (Progress): this week, last week, the last 7 or 30 days, or any days you choose. Totals and daily averages against your budget, the estimated energy balance, a bar per day, the protein/carbs/fat split, fibre, sugar, added sugar, saturated fat and sodium against their limits, *What stood out*, and the foods each one came from (with how often you logged them and their share).
- **Omelette:** plain (eggs and 1 tsp oil) and with a little onion, as 1-, 2- or 3-egg servings. Search also finds *omelet, omelete, omlet, amlet*.
- **Smarter meal pick:** the + button picks the meal by the time, using Pakistani mealtimes: breakfast until noon (and until 1 pm if you haven't logged breakfast yet), lunch until 4 pm, evening snack until 7:30 pm, then dinner.
- **Saved meals:** tap the bookmark on a meal in Today to save it (for example chai, 2 roti and an omelette) under a name. It appears under *My meals* in Add food: tap it to see what's in it, then log it all at once to any meal. You can delete saved meals there too.
- **Portion guide:** what a roti (small, medium, large), a katori, a plate of rice, a cup and a glass, a spoon and a tablespoon, and hand portions mean in grams and calories. Open it from Add food or from *What's a portion?* on any food.
- **Feedback:** *Report a bug*, *Request a feature* and *Email us* in Settings open your email app with a ready template (app and Android version included). Nothing is sent until you press send.
- **Notifications permission** is asked once after set-up, so water reminders can show.

### Fixed
- **Pack scanning in the release app:** every photo failed with "Couldn't read that photo" because the code shrinker removed parts of the text recognizer. Scanning works again.
- **Labels like Fibo:** servings in teaspoons or tablespoons, sachet net weight, "Eq: 3g Dietary Fiber" (declared fibre, not the dextrin weight), fibre ingredients such as wheat dextrin and psyllium, "NIL" read as 0, and comma decimals.
- **Actual deficit so far** now counts only what you have burned up to now, not the whole day's burn.
- **Update check:** a failed check (offline, or before the repository was public) no longer blocks the next one for a day. The app checks when it opens or comes back to the front, at most every 6 hours, and *Later* hides a version for 3 days instead of for good.
- The quality note showed "10%%" instead of "10%".

### Changed
- Added sugar in recipes counts sugar, gur, honey and jam in full, and the sugar in bread, ketchup, ice cream and chocolate as mostly added. USDA has no added-sugar column, so this follows the FDA definition.
- Calories always come from the stated energy of a food, never re-added from macros, so fibre and sugars are not counted twice.

## [1.1.0] - 2026-12-27

### Added
- **Home-screen widgets:** *Calories* (eaten, left, macros) and *Water* (litres today with +Glass and +Bottle buttons). They refresh as you log.
- **Settings page** (gear on Plan): preferences, your data, updates, **About** and **Credits**. All outside sources are now listed once, in Credits, instead of throughout the app.
- **Ghee and oil by brand:** banaspati, cooking oil, canola, sunflower and desi ghee from Dalda, Habib, Kashmir, Sufi, Meezan, Eva, Tullo, Seasons, Soya Supreme, Nurpur, Adams and more, with USDA-measured teaspoon (4.3 g) and tablespoon (12.8 g) weights.
- **Roti by atta:** chakki / desi atta, fine atta from flour mills, and maida, as roti and paratha.
- **"1 spoon (5 ml)"** serving on ghee, oil and sugar, next to the standard teaspoon (5 ml) and tablespoon (15 ml).
- **Cross-check against nutrafy.pk and ghiza.pk:** most items agree within 5%; see [docs/research/crosscheck-nutrafy-ghiza.md](docs/research/crosscheck-nutrafy-ghiza.md).
- **Chai by sugar:** doodh patti and half-half chai with no sugar, 1, 2 or 3 teaspoons (4.2 g each, USDA).

### Changed
- **Full refresh rate:** the app asks for the display's fastest mode (120 Hz on supported phones; it ran at 90 Hz before).
- **Portrait only:** the app no longer turns sideways when the phone rotates.
- **README** redesigned with badges, a screenshot row, feature tables and one Credits section.

## [1.0.0] - 2026-12-27

The first full release.

### Added
- **Edit any logged food:** tap an entry on Today, then Edit. Change the meal or the amount (calories and macros rescale), or correct the numbers by hand.
- **Scan a pack to add a food:** photograph the front, the nutrition table and the ingredients. Text is read on the phone with ML Kit and turned into nutrition per 100 g, serving size, brand and ingredients for you to check.
- **Edit any food or recipe,** bundled ones included: nutrition, servings, pack ingredients, recipe ingredients and cooked weight. Edited foods are marked, survive food-list updates and can be restored.
- **Share your foods** as a JSON file so they can join the food list. `tools/foodbuild` imports sent-in files: new foods are energy-checked, edits to existing foods go to a review list.
- **Updates inside the app:** a daily check of GitHub releases, a "what's new" sheet, an animated download with progress, a check that the file is a newer Nivala, then Android's installer. Plan › Check for updates runs it by hand.

### Changed
- **New look,** inspired by Fud AI: dark canvas, borderless cards, coral accent, a tick gauge for calories, slanted segment bars for macros and water, a week strip, emoji food tiles with the time logged, camera and + buttons, and a floating tab bar.
- **Plan settings** are grouped rows with coloured icons.
- **Progress** shows trend, goal, change and weekly pace at the top.
- **One font:** Plus Jakarta Sans. Bricolage Grotesque was removed.
- **Database version 2** (migrates automatically): foods store pack ingredients and whether you edited them.

### Fixed
- **Back gesture:** pages no longer show through each other, and the page no longer shrinks into a card. Going back is a 160 ms slide that follows your finger, and the tab bar appears only once the page has gone.
- **Content under the status bar** is covered by a scrim when you scroll.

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

[1.2.0]: https://github.com/itsxrp/nivala/compare/v1.1.0...v1.2.0
[1.1.0]: https://github.com/itsxrp/nivala/compare/v1.0.0...v1.1.0
[1.0.0]: https://github.com/itsxrp/nivala/compare/v0.3.0...v1.0.0
[0.3.0]: https://github.com/itsxrp/nivala/compare/v0.2.0...v0.3.0
[0.2.0]: https://github.com/itsxrp/nivala/compare/51685d4...9aa7229
[0.1.0]: https://github.com/itsxrp/nivala/commit/51685d4
