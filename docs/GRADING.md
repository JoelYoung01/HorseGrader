# Grading and wild horse distributions

Horse Grader's letter tiers are not equal slices of the vanilla min–max range.
They are based on the **expected population of wild horse spawns**, so the
ordinary tiers are useful for comparing random wild horses while the top tiers
stay reserved for genuinely exceptional animals.

## Tier philosophy

- **S — Perfect.** The absolute peak. This is intentionally a tiny slice that
  wild horses will essentially never reach. It exists as a long-term breeding
  target and a selling point for breeders.
- **A — Top 5%.** For jump and speed, A reaches down to the 95th percentile of
  wild spawns, so it is rare but realistically attainable. For health, A is the
  existing 28–29 HP band.
- **B / C / F — Equal thirds of the rest.** Once S and A are removed, the
  remaining wild population is split into three equal-sized bands:
  - **B** = top third of ordinary wild horses
  - **C** = middle third
  - **F** = bottom third

This is why B/C/F are roughly 1/3 each: they are population tertiles, not equal
slices of the attribute range.

## Why the wild rolls are not uniform

The Java Edition spawn formulas cluster values toward the middle of each range:

- **Health:** `15 + nextInt(8) + nextInt(9)` — a discrete trapezoidal
  distribution peaking around 22–23 HP.
- **Jump strength:** `0.4 + 0.2 * (u1 + u2 + u3)` where each `u` is a uniform
  random value. The sum of three uniforms is bell-shaped around 0.7.
- **Movement speed:** `0.1125 + 0.075 * (u1 + u2 + u3)` — the same bell shape,
  centered on 0.225.

So extreme values are rare even before the tier cutoffs are applied. Equal
range bands would put most wild horses into the bottom tier, which is what the
old thresholds did for jump and speed.

References:

- [Minecraft Wiki: Horse § Statistics](https://minecraft.wiki/w/Horse#Statistics)
- [Minecraft Wiki: Tutorial:Horses § Breeding](https://minecraft.wiki/w/Tutorial:Horses#Breeding)

## Health

Health is discrete, so the cutoffs are HP values. With S = 30 and A = 28–29:

| Tier | Rule | Wild share |
|---|---|---|
| S | 30 HP | 1.39% |
| A | 28–29 HP | 6.94% |
| B | 24–27 HP | 30.56% |
| C | 21–23 HP | 31.94% |
| F | 15–20 HP | 29.17% |

B/C/F are equal thirds of the 91.67% of wild horses that are not S/A.

If you want health to follow the same "A is the top ~5%" rule more closely,
use A = 29 only:

| Tier | Rule | Wild share |
|---|---|---|
| S | 30 HP | 1.39% |
| A | 29 HP | 2.78% |
| B | 24–28 HP | 34.72% |
| C | 21–23 HP | 31.94% |
| F | 15–20 HP | 29.17% |

That gives A + S ≈ 4.17%, close to the top-5% target. The current code uses the
first table.

## Jump

S stays at the top 0.99 normalized slice. A starts at the 95th percentile of
wild spawns, and B/C/F are equal thirds of the remaining 95%.

| Tier | Normalized | Jump strength | Jump height | Wild share |
|---|---|---|---|---|
| S | > 0.99 | > 0.994 | > 5.84 blocks | ~0.0004% |
| A | 0.7769–0.99 | 0.8661–0.994 | 4.56–5.84 blocks | ~5.0% |
| B | 0.5601–0.7769 | 0.7361–0.8661 | 3.39–4.56 blocks | ~31.67% |
| C | 0.4162–0.5601 | 0.6497–0.7361 | 2.73–3.39 blocks | ~31.67% |
| F | ≤ 0.4162 | ≤ 0.6497 | < 2.73 blocks | ~31.67% |

## Speed

Jump and speed share the same normalized boundaries because their spawn
distributions have the same three-roll shape.

| Tier | Normalized | Speed | In-game | Wild share |
|---|---|---|---|---|
| S | > 0.99 | > 0.33525 | > 14.47 m/s | ~0.0004% |
| A | 0.7769–0.99 | 0.2873–0.33525 | 12.40–14.47 m/s | ~5.0% |
| B | 0.5601–0.7769 | 0.2385–0.2873 | 10.30–12.40 m/s | ~31.67% |
| C | 0.4162–0.5601 | 0.2061–0.2385 | 8.90–10.30 m/s | ~31.67% |
| F | ≤ 0.4162 | ≤ 0.2061 | < 8.90 m/s | ~31.67% |

## How the cutoffs are derived

For jump and speed:

1. Start with the wild spawn distribution (the sum of three uniform rolls).
2. Put the **A floor** at the 95th percentile of that distribution
   (normalized `0.7769`).
3. Keep **S** at the existing top slice (normalized `0.99`).
4. Split the bottom 95% into equal thirds. The B/C and C/F boundaries are the
   1/3 and 2/3 quantiles of that remaining population, which land at
   normalized `0.5601` and `0.4162`.

For health, the distribution is discrete, so the closest HP cutoffs to equal
thirds are used instead.

## Overall grade

The header grade is still the **worst** of the three stats. That is intentional:
a horse is only as good as its weakest stat. As a result, overall S remains
extremely rare even though each stat has a top slice, and overall F remains the
most common grade. The per-stat tables above are for comparing individual
stats, not for making the overall grade evenly distributed.

## Score mode

The 0–100 score remains a linear percentage of the vanilla attribute range.
The letter tiers are population-based, so a horse can have a high score and
still be capped by a weaker stat's tier; that is expected.
