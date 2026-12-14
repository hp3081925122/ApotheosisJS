# ApotheosisJS

Comprehensive KubeJS 6 addon for **Apotheosis** and **Apothic Attributes** on Minecraft 1.20.1 Forge.

## Documentation & Wiki

Full API reference, event list, recipe schemas, and script examples are available on the GitHub Wiki:
https://github.com/hp3081925122/ApotheosisJS/wiki

## Highlights

- **Runtime Helper Bindings**: `ApothAffix`, `ApothGem`, `ApothEnchant`, `ApothSpawner`, and `ApothAttributes`
- **Custom LootCategory & Overrides**: Register brand-new affix categories or override item/tag/predicate categories without external compat mods
- **Scripted Affixes (`apotheosisjs:scripted`)**: Define custom JS-driven affixes with 11 runtime hooks (attack, hurt, block break, arrow fire/impact, shield block, item use, damage/protection/durability)
- **Workbench & Boss Interception**: Reforging cost/qualification/preview/completion, Augmenting step/cap/cost/reroll target, Salvaging protection & output modification, and natural Boss/Miniboss spawn control
- **Enchanting, Library & Spawner Hooks**: Dynamic enchanting table stats, `EnchantmentInfo` level/power overrides, `enchantingStats` data generation, library deposit/extract hooks, custom `SpawnerStat` registration, and spawner modify/spawn interception
- **Combat & Attribute Hooks**: `ApothEvents.criticalStrike`, `ApothEvents.dodge`, and filtered `ApothEvents.attributeChanged`
- **All 7 Apotheosis Recipe Schemas**: `enchanting`, `keep_nbt_enchanting`, `fletching`, `salvaging` (with custom Forge Ingredient passthrough), `reforging`, `spawner_modifier`, and `add_sockets`

## License

MIT License — see [LICENSE.txt](LICENSE.txt).
