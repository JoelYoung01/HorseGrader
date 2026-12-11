# Publishing

Horse Grader is distributed from GitHub Releases and can also be published to
[Modrinth](https://modrinth.com/) and [CurseForge](https://www.curseforge.com/minecraft/mc-mods)
from the same release workflow.

> **Note on "Forge":** this is a Fabric mod. CurseForge here means the CurseForge
> mod hosting site, not the Forge mod loader. Publishing a Forge/NeoForge build
> would require maintaining a separate port of the mod.

## What is automated

On every push to `main`, `.github/workflows/build.yml`:

1. Builds and tests the mod.
2. Creates a GitHub Release tagged `v{mod_version}_mc{minecraft_version}` (for
   example `v0.3.1_mc26.4`) when that tag does not already exist.
3. Copies the GitHub release body into `build/changelog.md`.
4. Runs `./gradlew modrinth` and `./gradlew publishCurseForge` if the matching
   repository secrets are configured.

The Modrinth upload uses the version number
`{mod_version}+mc{minecraft_version}` (for example `0.3.1+mc26.4`) and is
skipped automatically if Modrinth already has that version, which makes re-runs
safe.

## One-time setup

### 1. Create the Modrinth project

Project creation is manual; Modrinth does not provide an API for it.

1. Go to <https://modrinth.com/dashboard> and create a project.
2. Fill in the summary, description, icon, license (`CC0-1.0`), and links.
3. Add the `Fabric` loader and the Minecraft version(s) you support.
4. Copy the project ID (or its slug) from the project settings page.

Create a personal access token at <https://modrinth.com/settings/account> with
the **`CREATE_VERSION`** scope. If you also want to sync the README as the
project body later, add `PROJECT_WRITE`.

### 2. Create the CurseForge project

1. Go to <https://www.curseforge.com/minecraft> and create a project under
   **Minecraft > Mods**.
2. Set the game to Minecraft and the mod loader to Fabric.
3. Fill in the summary, description, icon, and license.
4. Copy the numeric project ID from the project overview page.

Create an **Author/Upload API token** at
<https://legacy.curseforge.com/account/api-tokens>. This is the UUID-shaped
token used by the legacy upload API, not a CurseForge for Studios key.

The upload is performed by `scripts/publish-curseforge.sh` rather than a Gradle
plugin. It sends `gameVersionNames` (`26.4`, `Fabric`, `Client`, `Server`,
`Java 25`) directly, which is what the current upload API accepts.

### 3. Fill in the public project IDs

Edit `gradle.properties`:

```properties
modrinth_project_id=your-project-id-or-slug
curseforge_project_id=123456
```

These are public identifiers, not secrets, so they are safe to commit.

### 4. Add the GitHub Actions secrets

In the GitHub repository, go to **Settings > Secrets and variables > Actions**
and add:

| Secret | Value |
|--------|-------|
| `MODRINTH_TOKEN` | The Modrinth personal access token |
| `CURSEFORGE_TOKEN` | The CurseForge Author/Upload API token |

Pull requests and forks never receive these secrets. The publish steps are
skipped when a token is missing, and a warning is shown in the workflow summary.

## Releasing

1. Bump `mod_version` in `gradle.properties` (or `minecraft_version` when
   updating to a new Minecraft release).
2. Open a PR to `main`. The PR validation workflow requires the release version
   to change.
3. Merge the PR. The `build` workflow creates the GitHub Release and publishes
   the same JAR to Modrinth and CurseForge.

## Republishing a failed release

If a platform upload fails after the GitHub Release was created, run the
**publish** workflow manually from **Actions > publish > Run workflow** and
provide the release tag, for example `v0.3.1_mc26.4`. Choose `both`,
`modrinth`, or `curseforge` as the target. Modrinth uploads for an existing
version are skipped automatically.

## Publishing locally

Local credentials belong in `.secrets/`, which is git-ignored. For example:

```bash
# .secrets/modrinth.env
export MODRINTH_TOKEN='mrp_...'

# .secrets/curseforge.env
export CURSEFORGE_TOKEN='...'
```

Load them and run a validation pass that does not upload:

```bash
set -a
source .secrets/modrinth.env
source .secrets/curseforge.env
set +a

./gradlew modrinth -Pmodrinth_debug=true
./gradlew publishCurseForge -Pcurseforge_debug=true
```

Remove the debug flags to perform real uploads:

```bash
./gradlew modrinth publishCurseForge
```

Use the individual tasks if you only want to publish to one platform. The JAR
uploaded is the Modrinth/CurseForge-distributable mod JAR produced by Loom, not
the sources or dev JAR.

CurseForge allows duplicate files, so re-running `publishCurseForge` for the
same version creates another file entry. Delete the extra file from the project
page if that happens.
