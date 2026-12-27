# Nivala design system: MASTER

Source of truth for every screen. A page file in `pages/` overrides this one for that page only.

The baseline came from the `ui-ux-pro-max` skill (`--design-system`, product "health nutrition tracker", variance 6 / motion 5 / density 5). It suggested "Organic Biophilic" (nature green + sun accent, rounded 16–24 dp, calm). We keep its rules (contrast ≥ 4.5:1, 48 dp targets, no emoji icons, semantic tokens, reduced motion). We replace its generic palette and fonts with a Pakistani identity, chosen to look nothing like Calorify (warm dark brown, orange, cat mascot).

## Identity: "Doodh, Neem, Zafran"
Light-first and calm, like a dastarkhwan in the morning. Dark mode is a deep neem-green night, not brown.

| Token | Light | Dark | Use |
|---|---|---|---|
| `background` | `#FBF8F3` doodh | `#0D1311` | app background |
| `surface` | `#FFFFFF` | `#151D1A` | cards |
| `surfaceVariant` | `#F2EDE4` | `#1D2723` | chips, inputs, tracks |
| `onBackground` | `#1A1C1B` | `#EEF2EF` | primary text (≥ 12:1) |
| `onSurfaceVariant` | `#5A5F5B` | `#A9B3AE` | secondary text (≥ 4.6:1) |
| `primary` | `#0F6E5A` neem | `#5CC9A7` | main actions, selected nav |
| `onPrimary` | `#FFFFFF` | `#00382C` | |
| `secondary` (zafran) | `#B86E00` | `#F4B04A` | highlights, streak |
| `error` (anaar) | `#C62F45` | `#FF8A95` | over budget, destructive |
| `outline` | `#DDD6CA` | `#2C3833` | borders, dividers |

Meal colours, used in the ring segments and meal headers. Each always has a text label next to it, never colour alone.

| Meal | Urdu | Colour |
|---|---|---|
| Nashta (breakfast) | ناشتہ | `#F2A93B` zafran |
| Dopahar (lunch) | دوپہر | `#2E9C7E` neem |
| Shaam (evening chai / snack) | شام | `#C77DDB` gulabi |
| Raat (dinner) | رات | `#4C6EF5` neel |

Macro colours: Protein `#D9485F` anaar · Carbs `#E9A23B` gandum · Fat `#7C6CF2` malai · Fibre `#3FB37F` pudina.

Accent colours (v0.3): Water `#2F8FE0` paani · Streak `#E5703A` angeethi. Used for icons, bars and 9–22% washes only;
text on them stays `onSurface`, because the accents fall below 4.5:1 on the light background.

**Tinted cards (v0.3).** Meal, water and progress cards take a 9% wash and a 35% border of their accent, with a 40 dp
icon disc at 22%. Colour identifies the card; the title and numbers carry the meaning.

**Nutrient flags (v0.3).** One flag per food row from the UK FSA per-100 g "high" thresholds (sugar > 22.5 g,
fat > 17.5 g, sodium > 600 mg; half for drinks) or high protein (≥ 10 g and ≥ 25% of kcal). Shown as dot + words.

## Typography
- Display and numbers: **Bricolage Grotesque** (Google Fonts, downloadable). Expressive, a little quirky; tabular figures for calories.
- Body and UI: **Plus Jakarta Sans**.
- Urdu food names: **Noto Nastaliq Urdu**, shown next to English names only when the user turns on "Show Urdu names" (off by default since v0.3).
- If Play Services fonts are unavailable, fall back to the system sans. Body 16 sp, line-height 1.45.

## Shape, space, depth
- 4/8 dp rhythm. Screen gutter 20 dp. Card padding 20 dp.
- Corners: cards 28 dp, buttons and chips fully rounded, sheets 32 dp top.
- Flat surfaces with 1 dp `outline` borders in light mode; tonal elevation only in dark mode. No heavy shadows.

## Signature elements
1. **Thaal ring.** The calorie ring is drawn as up to four arcs, one per meal, in meal colours, so the ring shows *where* today's calories came from. The centre shows calories left. Above goal, the overflow arc turns anaar.
2. **Jaali header.** A low-alpha (6%) geometric lattice drawn on Canvas behind the Today header. Decorative only, hidden from accessibility.
3. **Accuracy badges** on every food: `LAB` (USDA lab data), `LABEL` (pack label), `ESTIMATED ±15%` (home recipe), `YOUR ENTRY`.
4. **Fat level** control on home recipes: Kam / Normal / Zyada (0.5× / 1× / 1.5× oil and ghee).

## Motion
- Standard tier: 200–300 ms, emphasized easing for entering, 150 ms exits.
- Screens (v0.3): push slides in from the end edge, 300 ms emphasized-decelerate, the old screen drifts a quarter width and fades;
  back slides out to the end edge in 210 ms (about 70% of enter) with emphasized-accelerate. Predictive back scrubs the same pop motion.
  Tab switches only cross-fade (220 ms in, 120 ms out), because tabs are siblings.
- Ring arcs animate their sweep with `animateFloatAsState` and draw in Canvas (no recomposition per frame).
- Respect the system animator scale / reduced motion. Nothing loops forever, so screens can go idle.

## Navigation
Bottom bar with 4 destinations: **Today (Aaj when Urdu is on) · Foods · Progress · Plan**. The Plan tab holds the plan, the working behind it and the settings. Back always returns to where you were.

## Accessibility checklist (from ui-ux-pro-max pro-rules)
- [ ] Touch targets ≥ 48 dp; pressed feedback (ripple) on every tappable
- [ ] Text contrast ≥ 4.5:1 in both themes, checked separately
- [ ] Icons from one family (Material Symbols Rounded); decorative icons have `contentDescription = null`
- [ ] Ring and charts have text equivalents ("1,240 of 1,850 kcal eaten")
- [ ] Respect font scale up to 200% without clipping
- [ ] Edge-to-edge with safe-area insets on headers, bottom bar and sticky footers
