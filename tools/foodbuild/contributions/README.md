# Foods shared by Nivala users

In the app, **Plan › Share your foods with Nivala** saves a `nivala-foods-YYYY-MM-DD.json` file with the foods that person added (usually by photographing a pack) or corrected. The file holds no diary, weight or name.

To add them to the bundled catalogue:

1. Put the file in this folder.
2. Run `python build.py --usda … --off … --out ../../core/database/src/main/assets/foods.json` (or `bash fetch.sh`).

What happens:

- **New foods** go through the same checks as every pack label: calories must match protein × 4 + carbs × 4 + fat × 9 within 20%, and nothing can be denser than pure fat. Foods that pass are added with the badge PACK LABEL and the note "Shared by a Nivala user". A barcode already in the catalogue is skipped.
- **Corrections** to existing foods are never applied automatically. They are listed in `REVIEW.md` so a person can check them against the pack or the source first.

Contributed data is published with the rest of the catalogue. Only share foods you typed or photographed yourself.
