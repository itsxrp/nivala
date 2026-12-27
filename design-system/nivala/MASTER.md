# Nivala design system: MASTER

Source of truth for every screen. A page file in `pages/` overrides this one for that page only.

**v0.4 direction.** As of v0.4 the UI follows the layout language of **Fud AI** (open source, MIT licence), at the owner's request:
- a night-first dashboard with graphite cards;
- one coral accent;
- a week strip;
- a gauge built from tick marks;
- segmented macro bars;
- meal sections with icon tiles;
- food rows with a picture tile and the time;
- floating action buttons;
- a floating pill-shaped tab bar.

We take the layout ideas only, not Fud AI's name, mascot, artwork or text.

The `ui-ux-pro-max` rules still apply to everything:
- contrast at least 4.5:1;
- touch targets at least 48 dp;
- colour is never the only signal;
- semantic tokens instead of raw colours;
- motion follows the system's reduced-motion setting.

The v0.1–0.3 identity ("Doodh, Neem, Zafran": a milk-white light theme, a neem-green dark theme and saffron highlights) is replaced.

## Colour

| Token | Dark (default look) | Light | Use |
|---|---|---|---|
| `background` | `#0B0B0D` | `#F2F2F7` | canvas |
| `surfaceContainer` | `#1C1C1F` | `#FFFFFF` | cards (no border) |
| `surfaceContainerHigh` | `#26262A` | `#F7F7FA` | food tiles, tab bar |
| `surfaceVariant` | `#2C2C31` | `#E4E4EA` | bar and gauge tracks |
| `onSurface` | `#F5F5F7` | `#111114` | text |
| `onSurfaceVariant` | `#A1A1A8` (6.6:1 on cards) | `#5F5F67` (5.3:1) | secondary text |
| `primary` | coral `#FF4D6D` (5.3:1 on cards) | `#D61F45` (5.1:1 with white text) | calories, actions, selected tab |
| `onPrimary` | `#2A0010` (6.2:1) | `#FFFFFF` | text on coral |

The floating action button icons are white on coral. That is 3.2:1, which meets the 3:1 minimum for graphics; there is no text on it.

**Meal colours.** These appear in the icon tiles and in the meal split. A name always appears next to them.

| Meal | Colour |
|---|---|
| Breakfast | `#F5A524` |
| Lunch | `#34C77B` |
| Evening snack | `#C77DDB` |
| Dinner | `#6E8BFF` |

**Macro colours.** These appear in the segmented bars only, always next to the label and the grams.

| Macro | Colour |
|---|---|
| Protein | `#FF4D6D` |
| Carbs | `#F5A524` |
| Fat | `#9B87F5` |
| Fibre | `#34C77B` |

**Accent colours.**

| Use | Colour |
|---|---|
| Water | `#2F8FE0` |
| Streak | `#E5703A` |

**Nutrient flags.** Each food row shows at most one flag, as a dot followed by words:
- **High sugar:** more than 22.5 g per 100 g.
- **High fat:** more than 17.5 g per 100 g.
- **High salt:** more than 600 mg sodium per 100 g.
- **High protein:** at least 10 g per 100 g and at least 25% of calories.
- **Drinks:** the sugar, fat and salt limits are halved.

The thresholds come from the UK FSA per-100 g "high" values.

## Typography
- **Plus Jakarta Sans for everything.** Headings and big numbers use weights 700–800, because a tight, heavy geometric sans matches the dashboard look.
- **Bricolage Grotesque** has been removed.
- **Urdu food names** use Noto Nastaliq Urdu, and only when **Show Urdu names** is on. It is off by default.

## Shape, space, depth
- **Spacing:** a 4/8 dp rhythm and a 20 dp screen gutter.
- **Cards:** 28 dp corners and no border. Cards are separated by tone, not lines.
- **Tiles:** icon tiles and food tiles are rounded squares with a corner radius of 30% of their size.
- **Bottom clearance:** top-level screens leave `Space.navClearance` (112 dp) at the bottom, so the floating tab bar never covers the last item.

## Signature elements
1. **Tick gauge** (`TickGauge`):
   - 44 ticks over 240°, filled coral up to the share of the goal eaten; ticks past the goal turn `error`.
   - **Centre:** the CALORIES label, calories eaten, and "Goal · left".
   - **Beside it:** maintenance burn (≈) and the deficit (↘) or surplus (↗).
2. **Segmented bars** (`SegmentedBar`, `MacroMeter`):
   - 10 slanted segments.
   - Protein, carbs, fat and fibre, each showing the grams eaten and how much is left.
   - Water uses the same bar, with one segment per glass.
3. **Week strip:** Monday to Sunday.
   - The selected day is a coral disc.
   - Days with entries get a dot.
   - Future days are disabled.
   - The calendar button opens a date picker for older weeks.
4. **Meal sections:**
   - A 48 dp icon tile in the meal colour.
   - The meal name, then its kcal in coral and "P · C · F".
   - The entries sit in a card. Each entry has a 56 dp food tile (an emoji from `FoodEmoji`, used as an illustration only) with the time under it, plus the name, kcal, grams and P/C/F.
5. **Floating actions on Today:**
   - **Camera:** scan a pack.
   - **+:** add food to the meal that fits the time of day.
6. **Pill tab bar:**
   - It floats 10 dp above the system bar.
   - The selected tab gets a 16% coral capsule.
   - It uses `selectableGroup` and `Role.Tab`.
7. **Accuracy badges** on every food:
   - `LAB`
   - `LABEL`
   - `ESTIMATED ±15%`
   - `YOUR ENTRY`
8. **Fat level** control on home recipes: less, normal or extra.

## Food editor (v0.4)
- **Photo scan card:** Front, Nutrition and Ingredients camera buttons, plus a gallery option.
  - The text is read on the device.
  - The result line says what was found and asks the user to check it.
- **Recipe mode:**
  - Ingredient rows with grams, picked from the food list.
  - Cooked weight. When it is left empty, the raw ingredients' total is used.
  - The nutrition fields become read-only and are calculated live.
- **Edited bundled foods** show "Restore original".

## Motion
- **Push:** 300 ms, emphasized-decelerate.
- **Back:** 210 ms, emphasized-accelerate.
- **Tabs:** cross-fade only.
- **Gauge, bars and tab capsule:** animate with `animateFloatAsState` or `animateColorAsState` and draw in the draw phase.
- **"View more":** expands with `expandVertically` plus a fade.
- **Idle:** nothing loops, so screens go idle.

## Navigation
- **Tabs:** Today (Aaj when Urdu is on), Foods, Progress and Plan.
- **Detail screens:** Food detail, Food editor, Quick add and Onboarding hide the bar.

## Accessibility checklist
- [ ] Touch targets ≥ 48 dp, with a ripple on everything tappable.
- [ ] Text contrast ≥ 4.5:1 in both themes, measured.
- [ ] Icons from Material Symbols Rounded. Decorative icons and food emoji are hidden from screen readers.
- [ ] The gauge, bars and charts have text equivalents.
- [ ] Font scale up to 200% works without clipping.
- [ ] Edge-to-edge layout with insets on headers, the floating bar and sticky footers.
