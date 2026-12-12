# Grading and wild horse distributions

Horse Grader's letter tiers are not equal slices of the vanilla min–max range.
They are based on the **expected population of wild horse spawns**, so the
ordinary tiers are useful for comparing random wild horses while the top tiers
stay reserved for genuinely exceptional animals.

## Tier philosophy

- **S — Perfect.** The absolute peak. This is intentionally a tiny slice that
  wild horses will essentially never reach. It exists as a long-term breeding
  target and a selling point for breeders.
- **A — Near-cap.** A is defined by explicit high-end cutoffs: jump
  **> 5.00 blocks** and speed **> 14.00 m/s**. The population share varies by
  stat because those are absolute in-game targets, not fixed percentiles. For
  health, A is the existing 28–29 HP band.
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

Health is discrete, so the cutoffs are HP values. S = 30 HP and A = 28–29 HP:

| Tier | Rule | Wild share |
|---|---|---|
| S | 30 HP | 1.39% |
| A | 28–29 HP | 6.94% |
| B | 24–27 HP | 30.56% |
| C | 21–23 HP | 31.94% |
| F | 15–20 HP | 29.17% |

B/C/F are equal thirds of the 91.67% of wild horses that are not S/A.

## Jump

S is perfect jump **> 5.80 blocks**. A starts at **5.00 blocks**, and B/C/F are
equal thirds of the wild population below A.

| Tier | Normalized | Jump strength | Jump height | Wild share |
|---|---|---|---|---|
| S | > 0.9831 | > 0.9899 | > 5.80 blocks | ~0.0022% |
| A | 0.8521–0.9831 | 0.9112–0.9899 | 5.00–5.80 blocks | ~1.45% |
| B | 0.5712–0.8521 | 0.7427–0.9112 | 3.45–5.00 blocks | ~32.85% |
| C | 0.4219–0.5712 | 0.6531–0.7427 | 2.72–3.45 blocks | ~32.85% |
| F | ≤ 0.4219 | ≤ 0.6531 | < 2.72 blocks | ~32.85% |

## Speed

S stays at the existing top 0.99 normalized slice (14.47 m/s). A starts at
**14.00 m/s**, and B/C/F are equal thirds of the wild population below A.

| Tier | Normalized | Speed | In-game | Wild share |
|---|---|---|---|---|
| S | > 0.99 | > 0.33525 | > 14.47 m/s | ~0.0005% |
| A | 0.9413–0.99 | 0.3243–0.33525 | 14.00–14.47 m/s | ~0.091% |
| B | 0.5755–0.9413 | 0.2420–0.3243 | 10.45–14.00 m/s | ~33.30% |
| C | 0.4240–0.5755 | 0.2079–0.2420 | 8.98–10.45 m/s | ~33.30% |
| F | ≤ 0.4240 | ≤ 0.2079 | < 8.98 m/s | ~33.30% |

## How the cutoffs are derived

For jump and speed:

1. Start with the wild spawn distribution (the sum of three uniform rolls).
2. Set the **A floor** from the absolute in-game target: 5.00 blocks for jump
   and 14.00 m/s for speed. Convert that to a normalized range fraction.
3. Set the **S floor** from the perfect target: 5.80 blocks for jump; speed
   keeps the existing top 0.99 normalized slice (14.47 m/s).
4. Split the wild population below A into equal thirds. The B/C and C/F
   boundaries are the 1/3 and 2/3 quantiles of that remaining population.

Because A jump and A speed are different absolute targets, jump and speed no
longer share the same normalized B/C/F boundaries.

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
