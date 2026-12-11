# Rzfan's Heroes

Fan-made superhero mod for Minecraft **1.21.1 (NeoForge)**. First hero: **Gundala**.

> The hero suit is ordinary armor anyone can wear. Gundala's powers only awaken
> while you carry **Daya** — and Daya only comes from being struck by lightning.

## Build

Builds run **only** in GitHub Actions (`.github/workflows/build.yml`). Local Gradle
builds are not used for this project. The CI artifact `rzfan-heroes-deploy` is the
jar that gets installed into the test instance.

## Docs

See [`PRD.md`](PRD.md) for the full product spec and every locked design decision.

## Assets

Armor atlases, 3D item models and emblems are generated from
`design/gundala/source-skin.png` by `design/gundala/tools/build_assets.py`.

## Legal

Gundala is a character created by Bumilangit. This project is a non-commercial
fan work; no affiliation or endorsement is implied.
