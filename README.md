# Horse Grader

A Fabric mod that grades horses based on their stats.

## Commands

```bash
./gradlew build       # Build the mod (output in build/libs/)
./gradlew runClient   # Launch a development client
./gradlew runServer   # Launch a development server
./gradlew genSources  # Generate Minecraft sources for IDE use
./gradlew clean       # Clean build outputs
```

## Releasing

Do work on a branch, open a PR to `main`, and bump `mod_version` in `gradle.properties`. Merging to `main` builds the jar and publishes a GitHub Release for that version.

