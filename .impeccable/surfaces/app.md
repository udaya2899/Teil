---
version: 1
slug: "app"
primary_target: "app"
related_targets: []
---

# Teil app (Android): surface brief

Scope: the whole Teil Android app (Compose screens and Glance widgets). Visitor mode: **Operate**. First surface: Now (Home), then Round sheet, Log sheet, Capacity sheet, Ledger, Household, Rounds, and the Next up / Quick log widgets.

Audience and job: two ND adults deciding "what now?" or logging what they just did, in passing, often low on energy. Success: one glance tells you the one thing worth doing and that nothing is piling up. Must never feel like a scoreboard, a wall, or a nag.

Constraints: PRODUCT.md principles; Material 3 structure (nav bar, FAB, sheets, snackbars); low clutter, short copy; widgets keep Material You surfaces.

## Direction contract

THESIS: Aicher's 1972 Munich identity removed red and black so a crowd would feel welcome; Teil makes the same refusal for a household. It turns down the category default, a checklist of identical rows with checkboxes, and in its place each round reads first as a pictogram.

OWN-WORLD: White ground, a sky-blue band (#6CB4E4) as the app bar, ink navy (#1F3A5A) text, meadow green (#4FAE5A) tiles for physical chores and sky tiles for cognitive ones, silver (#C7CBCE) as the separating band. Member colours are orange and lilac. Flat colour, no shadows and no gradients. Pictograms are drawn on a 48-unit grid using only 45°/90° strokes and circles. Rubik is the one family, in three weights.

STORY: The member sees that the household is nearly level, sees the one round suggested for them, and claims it, passes, or logs something else in a single tap.

FIRST VIEWPORT: The sky band holds "Teil", the capacity chip, and the tilt drawn as two adjoining member bands with names. Below it, Next up shows a 120dp pictogram tile, the round name at headline size, and one line with time and readiness. Claim (filled) and Pass (outlined) sit at thumb height. A silver band follows, then at most two pictogram rows. A Log FAB and the nav bar (Now, Rounds, Ledger, Household) finish the screen.

FORM: Munich '72 pictogram identity, IMPECCABLE'S PICK (my #1 grounded candidate). The roll's lead, Spirit Level, was declined by the user. seed:6b5a000bb980d3e4. Signature interaction: completing a round sweeps the tile's colour band across the row before the row leaves (Calm profile and Remove animations get a crossfade instead). Motion grammar: flat bands slide on the shared axis with standard decelerate easing; nothing bounces.

FINISH: unreviewed and undocumented is unfinished; this build ends with the finish review, the verdict, DESIGN.md, and every shipping raster carrying its provenance

## Unresolved

- Which pictogram stands in for user-made chores that have no matching pictogram (fallback glyph per kind for now).
- Whether the lilac member colour stays once a third member exists.
