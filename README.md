# Horse Grader

A Fabric mod that grades horses from their hidden stats (health, jump, and speed) right in the horse inventory screen.

Open a horse’s inventory and you’ll see letter grades, color-coded meters, and readable values (hearts, jump height, m/s) instead of digging through attributes.

## Features

### Stats in the horse GUI

Health, jump, and speed each get a meter and a value. Bars are colored by that stat’s tier, and fill is aligned to the grade bands so comparing stats is intuitive.

![S-tier horse with full purple meters](docs/S_Tier_Example.png)

*An S-tier horse: maxed health, jump, and speed.*

![C-tier horse with mixed A/B/C meters](docs/C_Tier_Example.png)

*Overall grade uses the worst of the three stats (here: C), while each meter keeps its own tier color.*

### Overall header grade

The title bar shows the horse’s overall tier (S through F) so you can rank mounts at a glance without reading every meter.

### Rich tooltips

Hover a meter for grade, score out of 100, raw attribute values, the wild spawn range, and short hints (e.g. player walk speed for comparison). Overall grading is called out explicitly: it uses the **worst** of Health / Jump / Speed.

![Speed tooltip with grade, score, and range details](docs/Tooltip_Example.png)

### Configurable display

With [Mod Menu](https://modrinth.com/mod/modmenu) (and Cloth Config), you can:

- Toggle the stats panel on or off
- Toggle the header overall grade
- Change what each meter shows: **literal** (hearts / blocks / m/s), **score** (0–100), **grade** (S–F), or **internal** (raw attributes)

## Grading

| Tier | Meaning |
|------|---------|
| **S** | Perfect — the absolute peak; essentially never found wild |
| **A** | Near-cap: jump > 5.00 blocks, speed > 14.00 m/s |
| **B** | Top third of ordinary wild horses |
| **C** | Middle third |
| **F** | Bottom third |

Wild horses spawn within these ranges ([Minecraft Wiki: Horse § Statistics](https://minecraft.wiki/w/Horse#Statistics)):

| Stat | Wild range | Average | Cap (wild or bred) |
|------|------------|---------|--------------------|
| Health | 15–30 HP (7.5–15 hearts) | 22.5 HP (11.25 hearts) | 30 HP (15 hearts) |
| Jump strength | 0.40–1.00 (≈1.15–5.92 blocks) | 0.70 (≈3.12 blocks) | 1.00 (≈5.92 blocks) |
| Movement speed | 0.1125–0.3375 (≈4.86–14.57 m/s) | 0.225 (≈9.71 m/s) | 0.3375 (≈14.57 m/s) |

The spawn rolls are **not uniform**. In Java Edition, health is generated as
`15 + nextInt(8) + nextInt(9)`, so it peaks around 22–23 HP; jump and speed
each use the sum of three random rolls, so they cluster around their averages
too. Extreme values are uncommon. Breeding can push a line toward the same
caps, but it cannot exceed them, and the last few points are slow to gain
([Minecraft Wiki: Tutorial:Horses § Breeding](https://minecraft.wiki/w/Tutorial:Horses#Breeding)).

The tiers are population-based, not equal slices of the min–max range: S is the
tiny “perfect” top slice, A is the near-cap band (jump > 5.00 blocks, speed
> 14.00 m/s), and B/C/F split the remaining wild horses into roughly equal
thirds. See [docs/GRADING.md](docs/GRADING.md) for the cutoffs, wild shares, and
derivation.

The overall grade uses the **worst** of the three stats, so overall S-tier
horses are much rarer than a per-stat S: a horse must be at the top of all three
stats at once.

## Requirements

- Minecraft **26.4**
- [Fabric Loader](https://fabricmc.net/) 0.20.1 or newer
- [Fabric API](https://modrinth.com/mod/fabric-api)
- Optional: [Mod Menu](https://modrinth.com/mod/modmenu) + Cloth Config for in-game settings

Grab a jar from [GitHub Releases](https://github.com/JoelYoung01/HorseGrader/releases) and drop it in your `mods` folder.

---

## Development

```bash
./gradlew build       # Build the mod (output in build/libs/)
./gradlew runClient   # Launch a development client
./gradlew runServer   # Launch a development server
./gradlew genSources  # Generate Minecraft sources for IDE use
./gradlew clean       # Clean build outputs
```

### Releasing

Do work on a branch, open a PR to `main`, and bump `mod_version` in `gradle.properties` (release identity is `v{mod_version}_mc{minecraft_version}`, e.g. `v0.3.1_mc26.4`). Merging to `main` builds the jar and publishes a GitHub Release with that tag and jar name. PRs that don’t change the release version fail validation.

The same release also publishes to [Modrinth](https://modrinth.com) and [CurseForge](https://www.curseforge.com/minecraft/mc-mods) when the `MODRINTH_TOKEN` and `CURSEFORGE_TOKEN` repository secrets are configured. See [docs/PUBLISHING.md](docs/PUBLISHING.md) for the one-time setup and manual republish flow.
