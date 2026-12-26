## <span style="color:#2DC26B;">` V: 4.0.2`</span>
### <span style="color:#3598DB;"> **Add**:</span>
- Admin command `/miningclear` (`/limparmina`), creative only: clears a 128x128 area in front of the player down to Y=-63, one layer per tick, and reports non-base blocks sorted by count.
- Blackstone veins (Y -63 to -55) and gilded blackstone veins (Y -60 to -40) in the End Stone layer; blackstone is more common and gilded blackstone generates at half the rate.

### <span style="color:#F1C40F;"> **Fix**:</span>
- Minimal errors

---

## <span style="color:#2DC26B;">` V: 4.0.1`</span>
### <span style="color:#3598DB;"> **Add**:</span>
- **+39 ores mapped from the modpack scene** with original size/rates, remapped to our layers: Create (zinc), Modern Industrialization (10 metals × stone/deepslate), Railcraft, Irons Spellbooks (mithril), Ice and Fire, Oritech, Silent Gear, Theurgy, RFTools shards.
- `WORLDGEN.md`: guide for pack makers to add/remove ores without code.
### <span style="color:#F1C40F;"> **Fix**:</span>
- `/mining` teleport rewritten for 1.21 API; returns to the exact spot left in the Overworld.
- Mod loading crash from `EVENT_BUS.register` without listeners; `BlockPos` double constructor removal; POI, dimension keys, tags and events migrated to NeoForge registries.
### <span style="color:#E67E23;"> **Change**:</span>
- Ported from Forge 1.18.2 to **NeoForge 1.21.1** (Java 21).
- Worldgen rewritten from Java code to **datapack JSON** (`configured_feature` + `placed_feature` + `neoforge:add_features` biome modifiers) — the only way 1.21.1 supports it.
- Every modded ore now carries a `mod_loaded` condition: missing companion mods are **skipped silently instead of crashing**. Mods without a 1.21.1 release (Thermal, Vault Hunters, Mythic Botany…) activate automatically if they ever update.
- Heights fixed to absolute Y matching the dimension layers (stone 32–64, deepslate -1–32, netherrack -32–-1, end stone -64–-32). Previously ores generated one full world-depth off and layers came out empty.
- 1.21.1 datapack formats: biome (`has_precipitation`), dimension types (`monster_spawn_light_level` + `monster_spawn_block_light_limit`).
### <span style="color:#BA372A;"> **Removed**:</span>
- Ore IDs that no longer exist on 1.21.1: AE2 certus quartz (AE2 19.x dropped quartz ores), Powah dry ice, MA soulstone, Forbidden Arcanus xpetrified, old Occultism silver IDs.
- The 10 per-mod `.toml` configs and vein/toggle options (JSON is static — numbers are frozen defaults now). Only `x/y/z` arrival point remains configurable.
- Legacy Java worldgen (~40 classes), `BiomeLoadingEvent` handler, old `mods.toml`/ForgeGradle build files.

---

## <span style="color:#2DC26B;">` V: 4.0.0`</span>
### <span style="color:#F1C40F;"> **Fix**:</span>
- Mossy Cobblestone portal now can be open with a flint-and-steel to access mining dimension.

---

### <span style="color:#843FA1;"> **Version started season 9**</span>


