# BiggerReactors-Rework

BiggerReactors-Rework is an independent fork and rework of BiggerReactors for **Minecraft 1.21.1, 26.1.2 and 26.3 on NeoForge**.
It requires [Steelframe Lib](https://github.com/vindocel/Steelframe) (CurseForge and Modrinth: Steelframe Lib), which draws its screens, settings and guide; install the Steelframe Lib file for the same Minecraft version on both client and server. No other mod is required.

- Mod id and namespace: `biggerreactorsrework`
- Soft block lighting for operating terminals, reactor fuel, hot exchanger fluids and the running Industrial Processor.
- Reactor, heat-exchanger and RPM-dependent turbine sounds, with individual volume/mute controls in each multiblock's Settings window.
- Repository: https://github.com/vindocel/BiggerReactors-Rework
- Meant for new worlds. Worlds and machines from the original BiggerReactors are not migrated.
- Optional recipe viewers show Industrial Processor recipes, moderator and coolant properties, turbine coils and heat-exchanger conversions. Machine shortcuts open the installed viewer. Integrations depend on the selected Minecraft target.
- Optional CC:Tweaked integration: the reactor, turbine and heat-exchanger computer ports expose live telemetry and controls through native peripherals, including wired modems. OpenComputers support is retained separately for its compatible builds.
- Minecraft 1.21.1 uses Java 21 / NeoForge 21.1.264; 26.1.2 uses Java 25 / NeoForge 26.1.2.126; 26.3 uses Java 25 / NeoForge 26.3.0.115. Use the artifact matching your Minecraft version.
- All targets share the `production` branch with Stonecutter. Stable releases come from `master`. JEI is supported on all targets, REI on 1.21.1 and 26.1.2, EMI and OpenComputers on 1.21.1.
- Resources shared by all targets, including the translations, live in `src/main/resources`. Resources used by both 26.x targets live in `src/main/resources-26`. Version-specific resources live under `versions/<minecraft>/src/main/resources`.
- Optional KubeJS integration (official APIs on 1.21.1/26.1.2; pinned community port on 26.3) for configuration and material events. Native configuration files and the Mods menu editor work without scripting mods. The editor provides category tabs, contextual help and validated drafts, with local-world saving and read-only script values.
- Run a specific target with `.\gradlew.bat :1.21.1:runClient`, `.\gradlew.bat :26.1.2:runClient`, or `.\gradlew.bat :26.3:runClient`. Each client uses `run/<minecraft>/` for its own `mods/`, settings and saves. GameTests use `run/mc-<minecraft>/gametest/`.
- Gradle runs on Java 25 and selects Java 21 for the 1.21.1 target. Build a target with `.\gradlew.bat :<minecraft>:build`; shared changes must pass all three builds and GameTests. The Stonecutter active/VCS version remains 26.1.2.
- [Customization](docs/CUSTOMIZATION.md) describes native datapack formats. [Releasing](docs/RELEASING.md) explains batch tags and publishing.

## Origin and credits

This project is a fork. It is not affiliated with, or endorsed by, the authors of the original mods.

- **RogueLogix**, BiggerReactors: https://github.com/BiggerSeries/BiggerReactors
  (profile: https://www.curseforge.com/members/roguelogix), with contributions from gizmocodes and Ridanisaurus.
- **ErogenousBeef**, the original Big Reactors: https://github.com/erogenousbeef-zz/BigReactors

Report problems with this fork at https://github.com/vindocel/BiggerReactors-Rework/issues, not to the original projects.

## License

GNU Lesser General Public License v2.1, see [LICENSE.txt](LICENSE.txt).
