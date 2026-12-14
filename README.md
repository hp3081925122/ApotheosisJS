# ApotheosisJS (26.1.2 NeoForge)

Comprehensive KubeJS 8 addon for the **Apothic** mod family (**Apotheosis**, **Apothic Enchanting**, **Apothic Spawners**, and **Apothic Attributes**) on Minecraft 26.1.2 NeoForge.

## Modular Soft-Dependency Support

Every Apothic module is **optional** at runtime (only `kubejs` and `placebo` are required). Install any combination of `apotheosis`, `apothic_enchanting`, `apothic_spawners`, and `apothic_attributes` — conditional Mixin loading (`ApothMixinPlugin`) and isolated bridges ensure zero crashes when any module is absent.

## Documentation & Wiki

Full API reference, event list, recipe schemas, and script examples are available on the GitHub Wiki:
https://github.com/hp3081925122/ApotheosisJS/wiki

## Highlights

- **5 Runtime Helper Bindings**: `ApothAffix` (affixes, rarities, World Tiers, Malice/Supremacy, Potion Charms, Invaders/Elites), `ApothGem` (Purity system & socketing), `ApothEnchant` (enchanting table stats, `EnchantmentInfo`, Enchantment Library), `ApothSpawner` (all 16 built-in stats + custom stats + unstable spawner), and `ApothAttributes` (`ALCombatRules` + `AbilityCooldowns` with CDR)
- **Custom Registries & Overrides**: Register custom `LootCategory` and `SpawnerStat` entries natively via NeoForge `RegisterEvent`, or hot-reload `lootCategoryOverride`
- **Scripted Affixes (`apotheosisjs:scripted`)**: Full `AffixDefinition` / `AffixInstance` JS-driven affixes with `TieredWeights`, `exclusive_set`, 11 runtime hooks, and CDR-aware cooldown tracking
- **World Tier, Workbench, Boss, Enchanting, Spawner & Combat Events**: 25+ events under `ApothEvents`, including `worldTierChange`, `worldTierUnlock`, and `itemAttributeModifiers` (Curios slot support)
- **All 7 KubeJS 8 Recipe Schemas**: `apotheosis:salvaging`, `apotheosis:reforging`, `apotheosis:add_sockets`, `apotheosis:basic_gem_cutting`, `apothic_enchanting:infusion`, `apothic_enchanting:keep_nbt_infusion`, and `apothic_spawners:spawner_modifier`

## License

MIT License — see [LICENSE.txt](LICENSE.txt).
