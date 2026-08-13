# bundle-weight-fix

A small Paper plugin: lets configured non-stackable items (potions, music
discs, and anything else with a vanilla max-stack-size of 1) count as a
normal single slot in a [bundle](https://minecraft.wiki/w/Bundle) instead of
filling the whole thing.

## Why

Vanilla bundle capacity is weight-based: each item type costs
`64 / max-stack-size`. Stackable items (max stack 64) cost 1 each, so a full
stack of 64 fits. Items with max stack 1 -- potions, music discs, etc. --
cost 64, so a single one fills the entire bundle. There's no vanilla or
Paper API lever to override this per item type (checked directly against
`paper-api`'s `BundleContents`/`BundleMeta`/`DataComponentTypes` -- no
`BUNDLE_WEIGHT` component is exposed), so this plugin intercepts the
add-to-bundle click for configured item types and inserts them directly via
`BundleMeta`, bypassing vanilla's weight check with a configurable one
instead. Every other item type is left completely untouched, using vanilla's
default handling.

## Config (`config.yml`)

```yaml
exempt-weight: 4.0   # e.g. 4 means 16 exempt items fit in one bundle
exempt-items:
  - POTION
  - SPLASH_POTION
  - LINGERING_POTION
  - MUSIC_DISC_13
  # ... see config.yml for the full default list
```

## Building

```
./gradlew build
```
Produces `build/libs/bundle-weight-fix-<version>.jar`. Tagging a `vX.Y.Z`
release triggers `.github/workflows/release.yml`, which builds and attaches
the jar to a GitHub Release.

## Known limitations

- Only handles the standard single-click add-to-bundle interaction
  (`InventoryClickEvent`). Shift-click and drag-based bundle interactions
  aren't covered.
- No Geyser/Bedrock compatibility has been verified; test in-game with a
  Bedrock client before relying on this on a mixed-platform server.
