# Ashweave Survival Framework — SDK

**ASF** is an early-stage Minecraft survival scenario creation project. Its goal is to let creators build and share their own stories, maps and gameplay extensions. The core mod is a separate work in progress; this repository contains an independent experimental authoring tool, not the core mod.

## What works today

- Validate version-1 JSON inventory footprint manifests.
- Resolve a declared item state and rotation to a grid footprint.
- Check placement against a rectangular occupancy grid.
- Run automated tests without third-party packages.

The manifest is a proposed authoring format. ASF Core does **not** currently load it. Do not install this SDK as a Minecraft mod. A future adapter must map game item identities and states to the schema; no compatibility with any specific mod or pack is guaranteed yet.

## Quick start

Requires Node.js 18 or newer. No package installation is required.

```sh
npm test
npm run validate -- examples/manifest.json
```

See [manifest specification](docs/manifest.md), [roadmap](ROADMAP.md) and [Korean overview](README.ko.md).

## Project status

Pre-release development. The project has not yet begun broad community promotion. The core is developed separately; public SDK changes should be released as real, tested improvements. No usage or adoption claims are made. The repository previously hosted the core project under its prior name (MinecraftEFTCS); earlier core history is not SDK history or relicensed. The SDK began in December 2026.

## License

The original SDK source and example data on this branch are distributed under the MIT License. This does not grant any rights to the ASF core mod, external mods, or their assets.