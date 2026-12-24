# Releasing

All Minecraft targets are configured in `settings.gradle.kts`; their toolchains and optional APIs are pinned in `versions/<minecraft>/gradle.properties`. `production` holds development and prereleases. The author merges stable updates into `master`. The base mod version lives in the root `gradle.properties`; a release builds with the full version from its tag.

## Select targets and channel

| Example tag | Channel | Minecraft targets |
| --- | --- | --- |
| `v0.1.7-beta.1` | Beta | All configured targets |
| `v0.1.7-beta.1+1.21.1-26.3` | Beta | 1.21.1 and 26.3 |
| `v0.1.7+26.1.2` | Stable | 26.1.2 |
| `v0.1.7` | Stable | All configured targets |

Examples describe the syntax, not a request to republish an existing version. Use a new channel/version as appropriate. Alpha and beta numbers are positive integers. Repeated or unknown Minecraft targets, mismatched base versions and inconsistent GitHub prerelease flags are rejected. Stable releases must belong to `master`; alphas and betas must belong to `production`.

## Steelframe Lib

Steelframe Lib is a required dependency on both sides. Its version is `steelframe_version` in the root `gradle.properties`; every build resolves `steelframe-<minecraft>-<version>.jar` from the library's GitHub release, without credentials, and never bundles it. Each `neoforge.mods.toml` declares it as required from that version up, the packaged-server check installs the same jar beside the mod, and both store uploads list Steelframe Lib as a required relation. To build against an unreleased library jar, pass `-Psteelframe_local=<folder>` with the file named `steelframe-<minecraft>-<version>.jar`. Publish the Steelframe Lib release before a BiggerReactors-Rework release that needs it.

## Guide version

The root `gradle.properties` also holds `guide_version`, shared by every Minecraft target, in `MAJOR.MINOR.PATCH` form with no prerelease suffix. It changes only when the in-game guide's information is added, changed or updated, not with every mod version. Each guide change raises it by one step, counting in decimal with each part from 0 to 9: 0.1.8 becomes 0.1.9, 0.1.9 becomes 0.2.0 and 0.9.9 becomes 1.0.0. If nothing in the guide changed, the guide version stays the same. Each jar exposes it as `guideVersion` under `[modproperties.biggerreactorsrework]` in `META-INF/neoforge.mods.toml`, and the guide cover shows it.

## Publish a release

The author creates the tag and publishes its GitHub Release. **A tag alone does not upload files.** Mark alpha/beta releases as Pre-release. Use the release body for public release notes. The workflow checks out that exact tag and resolves all selected targets dynamically.

Every selected artifact must pass its build, unit tests and clean GameTests before any store upload begins. The workflow checks the distribution JAR's Minecraft range and full release version, then installs the pinned NeoForge server in a temporary directory. It starts the server with that JAR, checks that the mod loaded and waits for a clean shutdown before uploading the artifact to the publication jobs. Store versions use `v<version>+<minecraft>` so files remain distinct. Existing versions are skipped per store. A failed lookup stops the upload. After a partial upload, rerun the workflow to check existing versions and retry the missing ones.

The `management` environment keeps the existing `ID_DO_CURSEFORGE` and `ID_DO_MODRINTH` variables and `CURSEFORGE_TOKEN` and `MODRINTH_TOKEN` secrets. CI and pull requests have no publishing secrets.

For each selected Minecraft target, the existing-version check queries CFWidget first and falls back to Curse Tools if CFWidget is unavailable, pending, or returns invalid data. Both public lookups use the configured CurseForge project ID without credentials. The file must list the selected Minecraft version and NeoForge, and match either the release name `v<version>+<minecraft>` (with an optional leading `v`) or the exact JAR name. Curse Tools must return every page consistently before the checker can confirm that a file is missing. If neither provider can complete the check, the step fails before writing publication decisions and both uploads are blocked for that target. Verify publication on both stores after an actual release.

## Local validation

Run Gradle with Java 25; the 1.21.1 target uses its Java 21 toolchain. On Windows:

```powershell
.\gradlew.bat :1.21.1:build :26.1.2:build :26.3:build
.\gradlew.bat :1.21.1:runGameTestServer :26.1.2:runGameTestServer :26.3:runGameTestServer
python -B scripts/test-release.py
python -B scripts/test-published.py
```

The release tests use mocked Git/store responses and do not publish. Bash, Python and unzip are needed for release validation; GitHub Ubuntu runners provide them. Use an explicit `:<minecraft>:` task path for clients so a generic task does not launch multiple games. Keep Stonecutter's active/VCS version at 26.1.2 when finishing edits.

To test a distribution JAR on a dedicated server locally, run the following command from the repository root with Node.js, curl and the target's Java version available.

```powershell
node scripts/smoke-test-server.mjs 26.1.2 versions/26.1.2/build/libs/biggerreactorsrework-26.1.2-0.1.8.jar
```

### Reactor access port controls

Run the client click regression for each target after changing the access port screen or its switches:

```powershell
.\gradlew.bat --no-parallel :1.21.1:runClientVerification :26.1.2:runClientVerification :26.3:runClientVerification -PreactorPortClickTest=true
```

Each client creates an isolated flat world and opens the assembled reactor's access port menu. It sends mouse events for direction, fuel recovery, auto input and auto extract. Look for `REACTOR_PORT_CLICK_PASS` in each client's log. The dedicated GameTests additionally check a full chest, the direct transfer of cyanite to an adjacent Industrial Processor, and the recycling recipe's duration and resource costs.
