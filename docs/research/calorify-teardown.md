# Calorify teardown (v1.1.0, Android, package `pk.calorify.app`)

Explored on a real device on 2026-12-27, signed-in account with Calorify Pro active.
Nothing was logged, saved or changed during the walkthrough.

Tagline in the footer: **"223 chains + Ghar ka Khana · 12,553 items · Made in Pakistan"**.

---

## 1. Visual design language

| Aspect | What Calorify does |
|---|---|
| Theme | Warm dark mode by default (near-black brown `#141110`-ish background, cards a step lighter). Light/Dark toggle in Profile. |
| Accent | Burnt orange / terracotta (`~#E07E4E`) for primary actions, selected tab, "Edit", "More ›". Muted brown pills for secondary buttons. |
| Semantic colours | Green bars = under budget, red/coral bar = over budget, teal = water, purple = Pro / payment promo. |
| Shape | Very rounded: cards ~48px radius, pill buttons, circular icon buttons, floating rounded bottom bar. |
| Typography | Large bold display titles (e.g. "Log a meal", "Trends"), clean sans (Inter-like), uppercase tracked section labels ("YOUR GOAL", "SETTINGS"). |
| Mascot | **"Cal"**, a chubby orange-and-white cat. Appears on empty states, voice log, widget, and as streak badges that "dress Cal up from kitten to king". |
| Tone of copy | Friendly, Roman-Urdu/English mix ("Ghar ka Khana", "Nashta", "Gali ka Sher", "Dadi ke haath ka halwa", "Chai o'clock"). Honest about estimates ("the ≈ is honest"). |
| Navigation | Floating pill bottom bar, 6 icon-only tabs: **Today · Explore · History · Map · My Meals · Profile**. |
| Motion | Animated mascot on Today (continuous animation). Today's action row collapses into a sticky text header on scroll. |

---

## 2. Screens & features

### 2.1 Today (home)
- Date + greeting ("Good afternoon, Muhammad") + **streak chip** (🔥 12 days).
- **Calorie ring**: "1,510 left today", "0 of 1,510 eaten".
- **Macro bars**: Protein / Carbs / Fat / Fibre (eaten / target g).
- "Add a friend to keep each other going" row → Add friend screen.
- **4 logging actions**: Log a meal · Talk to log · Scan receipt · Quick add.
- **"Fits your ring" suggestion card**: a partner-restaurant item that fits remaining kcal, dismissible, "More ›" → "What fits right now" list.
- **Water card**: progress bar, +250 / +500 quick buttons, "…" sheet.
- **Tip card** (dismissible), e.g. "Clothes are data too".
- Logged-meals list / empty state with mascot.
- **FAB (scale icon) → Morning weigh-in** sheet ("Last: 86 kg. Before nashta keeps the trend honest", kg input, Save / Skip).

### 2.2 Log a meal
- Search bar ("Search KFC, McDonald's, home food…"). Results are grouped with filter chips: All · Ghar ka Khana (n) · Restaurants (n) · Dishes (40+).
- **My Meals** shortcut ("1 saved combo · one-tap log").
- 4 category tiles: **Ghar ka Khana** (708 home foods, free) · **Street Food** (46 chaat/thela/halwai, free) · **Snacks & Drinks** (173 packaged) · **Grocery Staples** (187).
- **Healthiest rated** carousel: restaurants ranked by user "healthy options" rating (leaf icon, score · count).
- **Restaurants grid**: big brand cards with logo, verified badge, star rating + review count; alphabetical after the featured ones.

### 2.3 Restaurant menu
- Header: brand name, rating "5.0 (5)" → reviews.
- Search inside the menu, horizontally scrolling category chips (Beef, Chicken, Fish, Sides, Desserts, Beverages…).
- **Sort sheet**: Menu order · Calories low→high · Calories high→low.
- Rows: item name, size/portion subtitle, kcal on the right.

### 2.4 Item detail (the order builder)
- Brand, item name, **data-source badge**: `OFFICIAL` (as published), `DERIVED` (±10–20%), `≈ ESTIMATED` (±15–25%).
- **How many?** stepper.
- For home food: **exact grams** field ("1 serving ≈ 200 g") and **size/serving chips** (e.g. 1 cup no sugar / 1 tsp / 2 tsp).
- **"Make it yours"** modifiers with ± steppers and per-unit kcal: extra cheese +56, extra patty +145, mayo +100, skip bun −155, ketchup +10…
- **Customise ingredients** (home food): each ingredient with None / ½ / Normal / 2× or a tsp stepper; "Add ingredient". Changes move kcal and P/C/F using that ingredient's composition.
- **"Goes well with"** (the usual saath): one-tap side items, each logged as its own entry.
- **"Where this number comes from"**: ingredient-level kcal breakdown + source note.
- "Report something wrong".
- Sticky footer: total kcal, P · C · F · Fibre, **Log this**.

### 2.5 Ghar ka Khana categories
All · Chai & Drinks · Meetha · Fruit & Dry Fruit · Chawal · Snacks · Dal · Sabzi · Kachi Sabzi (raw) · Homemade Fast Food · Continental at Home · Healthy / Diet Home · Nashta · BBQ & Grill at Home · Pantry: Oil & Ghee · Pantry: Sugar & Spreads · Pantry: Atta, Chawal & Dry.
Items are expressed in desi units: cup, katori, roti, plate, glass (250 ml), with sugar levels baked in as variants.

### 2.6 Street Food
Chaat · Thela Snacks · Samosa, Pakora & Fried… (Samosa chaat, papri chaat, dahi bhallay, gol gappay per piece, etc.).

### 2.7 Snacks & Drinks (packaged)
Biscuits & Cookies (19) · Cakes & Bakery (15) · Candy (15) · Chips & Crisps (16) · Chocolates (16) · Crackers (6) · Energy & Sports Drinks (8) · Ice Cream (15) · Juices (9) · Nimco & Savory (17) · Popcorn (6) · Soft Drinks (19) · Traditional Pakistani Snacks (12).
**Gap:** only ~173 products. That's thin for Pakistani biscuits/snacks and a clear opportunity for Nivala.

### 2.8 Grocery Staples
Canned & Ready Meals (12) · Desserts & Baking (21) · Frozen Foods (55) · Health & Protein (24) · Masalas & Recipe Mixes (33) · Milk & Flavoured Milk (10) · Yogurt, Cheese & Butter (32).

### 2.9 Talk / type to log (AI)
- Mic button + free-text box ("2 roti aur thora chicken salan…").
- **Clarifying questions in Roman Urdu** before estimating: "Roti mein ghee ya tel laga tha?" (Ghee / Tel / Bilkul dry), "Chai mein kitni sugar?" (1–2 / 3+ / bina sugar). "Skip, best guess" option.
- Result: one card per food with portion and macros, "≈350 kcal · 2 foods", **Log it**.
- Link: "Ordered online? Scan the screenshot".

### 2.10 Scan receipt
Pick up to 3 screenshots of a Foodpanda / Cheetay / restaurant-app order. They get matched to real menu items and logged. Privacy note: screenshot read once, never saved, PII ignored.

### 2.11 Quick add
Name + kcal (required) + optional P/C/F/Fibre. Copy: "Nobody knows dadi ke halwe ke macros, and that's fine."

### 2.12 Water
Sheet: presets Cup 150 / Glass 250 / Bottle 500 / Large 1,500 ml, ±50 ml stepper, today's log. Settings: daily target (suggested 35 ml × kg, clamped 1.5–4 L), reminders every 2 / 2.5 / 3 h (10am–8pm, skipped if on pace), hide water from Today.

### 2.13 Explore (social feed)
- Composer "What's on your plate?" → New post (visible to friends).
- Posts with likes and comments (official @calorify posts are pinned).
- **"Popular on Calorify today · Live"**: most-logged items with people counts, "483 people logged a meal today".
- Heart icon → **Activity**: friend requests, sent requests, likes & comments.

### 2.14 History
- Day pager (‹ Today ›), daily total vs target, macros, item count, water.
- Back-fill actions for past days: Add a meal · Quick add · Voice log · Log weight · Log water.
- "Save items as a My Meal".
- Entries with delete (×). Tapping one opens entry detail: rename, macros, **fix the portion** (×½, ×1, ×2…), delete. Note: "Logged values are a snapshot; later menu corrections never change your history."

### 2.15 Partner map
- Onboarding: "What's good near you". Location stays on device.
- Google Map with partner-branch markers (brand-coloured rings).
- Marker sheet: branch name + address, Directions in Google Maps, open in another maps app, **See the menu**.
- **Passing-by alerts** toggle (geofenced "what fits your calories" nudges).

### 2.16 My Meals
Saved combos (e.g. "Morning: Roti + Mixed Chai, 160 kcal · 2 items") with one-tap **Log**, Edit, Delete. New meal flow: name (chips: My nashta, Office lunch, Chai break, Gym meal, Dinner at home) → add items.

### 2.17 Profile
- Avatar (photo), @username, name, Edit profile (username availability check).
- Paymo promo (PKR 1 first month, then PKR 249/month) and **Calorify Pro** status.
- **Your goal** card → goal editor:
  - *Recommended*: sex, age, height (ft/in), weight, goal kg, timeframe in months, weekly activity (No / Light / Moderate / High) → shows TDEE ("burns ~2439 kcal") and weekly loss rate.
  - *Custom*: daily kcal, macros in grams or % of calories, optional fibre (default 14 g / 1,000 kcal).
- Your progress: **Recommendations**, **Trends**, **Badges**.
- Community: "Share my meals with friends" (visible until midnight).
- Settings: **Reminders**, Water on Today toggle, **Home screen widget**, Appearance (Light/Dark).
- About: How we calculate · What's coming · Give feedback.
- Account: Sign out, Delete account & data, Privacy, Terms.

### 2.18 Trends
This week / 30 days toggle. Tiles: Day streak · Days logged · On budget (3/4). Calories bar chart vs dashed target line (green under, red over). Weight line (starts at the second weigh-in). Water bars + "hit target on 0 of 7 days".

### 2.19 Badges & achievements
- Streak badges: Kitten (3) · Street Cat (7) · Gali ka Sher (14) · Mohalla Boss (30) · Shahi Billi (60) · Sher (100). Shareable. Progress bar "14 days to Gali ka Sher", "best 12".
- Achievements: Perfect day, Seven perfect days, Perfect week (streak freeze exists), Early bird, Explorer (10 restaurants), Pani champion, Ghar ka chef (25 home meals), Better together (first friend).
- "A badge is earned forever."

### 2.20 Reminders
Remind me to log (3×/day) · **Learn my meal times** (auto from logging history) · Chai o'clock surprise nudge · Streaks & progress · New food added · Product news · Test notification · OEM battery-killer guide (Infinix, Tecno, Xiaomi, Oppo, Vivo).

### 2.21 Home screen widget
Small (ring + streak) and medium (ring + P/C/F bars + streak), with Cal the cat.

### 2.22 Methodology ("How we calculate")
- Mifflin-St Jeor BMR × activity; 7,700 kcal per kg fat.
- Water: 35 ml/kg.
- Sources: McDonald's Pakistan guide, USDA FoodData Central, **Pakistan Food Composition Table 2001 (FAO/INFOODS)**, **Indian Food Composition Tables 2017 (NIN)**, FAO/INFOODS cooking yield & retention factors.

### 2.23 Roadmap ("What's coming")
More restaurants · Healthier swaps · Adaptive plan from your own trend (real metabolism) · Ramadan mode (sehri/iftar targets).

---

## 3. Weaknesses / opportunities for Nivala
1. **Packaged products are thin** (~173 snacks, 187 grocery). No barcode scanner seen.
2. **No photo-of-food AI logging** (they explicitly push you to voice).
3. **Offline issues**: a user comment says logging breaks offline / locked restaurants.
4. **Can't log to "yesterday" after midnight easily** (user comment). They do have History back-fill, but it's hard to find.
5. No meal slots (breakfast / lunch / dinner / snacks) on Today. A user asked for this in comments.
6. Adaptive TDEE and Ramadan mode are still "coming".
7. No exercise / steps / Health Connect integration seen.
8. Paywall plus a payment promo on the profile screen.
