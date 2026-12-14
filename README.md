## RC10.2 — HUD layout, freeze and Foreman polish

Install AssetPack v1.2 (replace/merge the existing vephilim_lumberjack_hud folder, /iazip, publish and rejoin). Custom renderer uses hud_v2, with elevated bar and lower centered timer, stage, round combo and compact feedback. Old font retained in pack; native fallback still manual. Real production and staff previews use transient zero movement/jump modifiers and movement/jump event cancellation; camera-only rotation allowed. Freeze releases at completion, failure, cancellation, quit, reload and shutdown; no permanent attribute changes. NPC selectors always use a standard player head. Foreman uses product model icons, unit price/total, decorative framing and close control. Runtime testing still required.

## RC10.1 — Playtest feedback

One-time migration backs up config and sets custom HUD, 50–70 tick pointer traverse, chopping/cutting/crafting processing 5/6/7 seconds, unchanged tree appearance and zero axe durability cost. Existing NPC prices and recipe quantities remain intact. Actual production freezes coordinates using movement events, not persistent speed attributes; camera movement remains free, teleport/damage/death/disconnect still end sessions. Staff previews remain reward-free and do not freeze. Only Wood Bark and Wooden Box reach the live Foreman sale quote even when obsolete prices remain configured. The existing ItemsAdder asset pack is unchanged. Custom HUD selection bypasses the generic Bukkit pack status; if the font is absent, choose native explicitly and check ItemsAdder's merged pack. Runtime verification is required.

## 2.0.0-RC10 — Production qualification candidate

This branch is a staging candidate, NOT a stable production release. RC9 baseline 96/96 automated tests passed in Actions run 49341179997. RC10 restricts live production and NPC sales to Survival/Adventure, retaining reward-free staff previews. NPC sales request player data persistence before Vault deposit and after explicit rejection; exceptions leave the pending journal intact. Paper saveData is not a distributed transaction or guaranteed fsync, and cannot eliminate crash ambiguity. Staff should reconcile pending records against provider and player data. See QUALIFICATION.md for mandatory live gates. Do not tag stable until all gates have evidence.

## 2.0.0-RC9 — Security & Performance Hardening

A durable per-player pending sale record is written to sale-journal/pending before removing items or calling Vault. It contains transaction UUID, provider, price, counts and serialized sold stacks/slots. Successful or explicitly rejected transactions are archived; ambiguous provider responses, interrupted transactions and archive failures leave the player blocked from further NPC sales across restarts. No automatic payout or refund is attempted for an ambiguous record. Staff must inspect the pending YAML, actual player inventory and provider history; only after independently reconciling use console /lumber recovery resolve <player-uuid> <tx-uuid> VERIFIED. /lumber recovery list lists pending records. This is evidence-based manual recovery, not atomic cross-plugin transactions; a filesystem or provider crash can still require reconciliation. Back up and retain journal files, archive periodically when offline.

Tagged production items and legacy Timber are protected from vanilla placement, crafting, processor insertion, hopper delivery to processors, auto-crafting, furnace fuel/smelting, and merchant input; ordinary storage remains available. Registered nodes/stations are protected against listed piston/explosion/burn/decay/entity changes. Third-party conversion APIs, commands and other plugins need staging qualification. Processing HUD skips unchanged frames; per-player tick failures abort without automatic retry; movement is checked immediately and cooldowns pruned periodically. Tree scan limits capped at radius 24, leaf radius 4, 512 blocks. Pure Java 30/50/100-session simulations verify independent terminal state and one-shot processing, not real TPS or network performance. Synchronous YAML persistence remains; profile actual Paper with Citizens, ItemsAdder and Vault before stable release.

## 2.0.0-RC8 — Admin GUI

Use /lumber in game with cdrvephilimlumberjack.admin. Aim at a log, Stonecutter or Fletching Table before opening the menu to capture its location; register with an automatically generated ID. Node and station lists are paginated and removal requires confirmation. Select a Citizens NPC by ID and name, enable Foreman menu and edit per-product prices (left/right +/-0.10, shift +/-10). Editing an unregistered NPC leaves it disabled until explicitly enabled. Legacy numeric prices are retained. Recipe and timing editors support left/right +/-1 and shift +/-10; middle click removes stage-specific override (if supported by client). Settings toggle ItemsAdder, visual, NPC sales, range, HUD mode, and allow previews, reload and diagnostics. New recipes/timing apply to new sessions; existing jobs keep their captured parameters. Config edits are saved immediately with atomic replacement where supported, preserving values outside the edited fields (YAML formatting/comments may change). Node changes roll back in memory on save failure. Old commands remain. The GUI requires no resource pack. Staff item samples are real items and audit logged. Runtime GUI testing and crash-safe economy recovery remain outstanding.

## 2.0.0-RC7 — Economy & NPC Foreman

Configure Citizens NPC IDs in npc-sell.npcs. Existing numeric or price-per-timber rows retain direct legacy Timber sale. Add a prices section to an NPC row to opt into a Foreman inventory menu with per-product and sell-all options. Supported keys are vephilim_timber, pile_of_logs, wood_planks, wood_bark, wooden_box. Only positive numeric prices are active; no new price is enabled by default. Values are per item, paid through the active Vault provider. Totals are rounded down to the provider precision (up to 8 decimals); zero and totals over 1 trillion are rejected. Menu quotes are revalidated before sale. The menu cannot move items, and a pending click is single-use. Production sessions block sales. Legacy PDC and exact ItemsAdder IDs are recognized. On explicit Vault rejection original storage is restored; a thrown exception or null response is ambiguous and blocks further sales for that player until restart/manual reconciliation. PREPARED, PAID, REJECTED and UNKNOWN log entries include transaction UUID, player UUID, NPC, quantities and amount. These are diagnostics, not a crash-safe transaction journal. Vault and inventory cannot be committed atomically; provider contract failures/crashes require manual recovery. Test with the actual Vareon provider on staging before deployment. RC8 adds staff GUI setup.

## 2.0.0-RC6 — Custom HUD & ItemsAdder

Install the separate VephilimLumberjack-RC6-AssetPack-v1.1.zip contents folders into ItemsAdder and rebuild/publish with /iazip. The four production outputs use optional ItemsAdder CustomStack integration with stable existing plugin PDC; tagged RC3–RC5 materials remain valid. The exact four namespaced ItemsAdder IDs are also recognized from administrator-given items. Old items are not rewritten in player inventories. Legacy Timber seller remains unchanged. Missing ItemsAdder or registry entries use tagged vanilla fallback. The optional adapter calls the documented CustomStack methods without linking at startup.

To enable the custom HUD, add hud.mode: custom to config.yml after pack install and run /lumber reload. Native mode is the safe default; the custom renderer is also gated by Player.hasResourcePack(), which reports the last pack status, not the identity of the loaded font. Glyph contract: vephilim_lumberjack:hud; E100–E107 timing, E110–E11A processing, E120–E128 combos/feedback/icons, E1FF spacing. It uses tiled atlas glyphs derived from the supplied assets, not a replacement of the Minecraft default font. It respects the actual configurable GOOD/PERFECT radius and clips processing by 248 source pixels. It remains ActionBar-based; other plugins writing ActionBar can still conflict. No live Minecraft/ItemsAdder testing has been performed. Asset pack is delivered separately; not bundled in the JAR or stored in this repository.

# CdrVephilimLumberjack

MMORPG-style lumber gathering for Vephilim Roleplay.

## 2.0.0-RC5 — Crafting Station

Place a Fletching Table, aim at it, and run /lumber station create carpenter_01. The same command automatically recognizes Stonecutters and Fletching Tables; old IDs and positions stay unchanged. /lumber station list includes station type. Right-click with 32 tagged Wood Planks in storage, complete three timing checks, and remain still for twelve seconds to receive two tagged Wooden Boxes. The shared StationJob and InventoryPlan validate the full recipe before starting and again before completion. Input is not consumed until the full output fits. Wooden Box uses a CHEST base material with the wooden_box PDC identity; normal block placement and crafting-grid use are blocked. It is not accepted by the legacy Timber seller. Existing config inherits crafting defaults; copy the new crafting section to customize. All production stages are implemented; native HUD, prices for new products, crash recovery and complete vanilla conversion protection remain planned for subsequent RCs. Runtime qualification is still required.

## 2.0.0-RC4 — Cutting Station

Place a Stonecutter, aim at it and run /lumber station create sawmill_01 as an admin. Use /lumber station list or /lumber station remove sawmill_01. Registered stations persist in stations.yml, block vanilla interaction and player block breaking, and allow independent jobs for multiple players. Unregistered stonecutters retain vanilla behavior. Right-click to begin with 16 tagged Pile of Logs anywhere in storage; three successful timing checks and eight seconds of processing produce 48 Wood Planks and 3 Wood Bark. Input is not reserved or consumed until completion; the inventory is re-planned at completion and replaced only if the full recipe fits. Cancellation, missing input or full inventory does not consume materials. Native HUD and legacy commands remain. Outputs are tagged and not sold by the legacy Timber seller. Existing YAML inherits the new cutting defaults; copy the section from bundled config to customize. This is not crash-atomic across disk and inventory; vanilla conversion hardening, full transaction recovery and runtime qualification remain later work.

## 2.0.0-RC3 — Immersive Chopping

Use the configured axe to click any registered trunk. Complete three timing checks, then stay still during the ten-second processing phase. Sound, client-side wood particles and arm swings accompany processing. On completion receive 16 tagged Pile of Logs, lose three durability points (unless unbreakable), and start the existing per-player cooldown. The actual tree is not removed. If inventory is full, movement/damage occurs, tool or node changes, or the cooldown save fails, production cancels before reward. Existing Timber remains accepted by the legacy seller; Pile of Logs deliberately has a separate tag and is not sold yet. Cutting and updated economy follow in later RCs. No resource pack is required. New chopping defaults apply to old YAML; copy the chopping section from the bundled config to override. Legacy hit/reward settings no longer control live chopping. Vanilla block placement and crafting-grid use of Pile of Logs are blocked; other vanilla conversion paths and crash-atomic inventory recovery require later hardening. Staff preview commands remain reward-free. Test on staging before deployment.

## 2.0.0-RC2 — Timing Mini-game Engine

Staff preview: /lumber test chopping, /lumber test cutting, /lumber test crafting. Click left in air or at a block while the white pointer is in the blue target; aqua is perfect. Stay within 0.3 blocks of the starting position. Default 3 consecutive successful checks within 300 server ticks (15 seconds at 20 TPS); a miss fails by default. /lumber test cancel exits. The preview grants no item, money, XP or cooldown and preserves ordinary legacy chopping outside the preview. Timing uses a single main-thread ticker, configurable per-stage rules, and no resource pack. New optional timing config defaults work even if the existing schema-1 YAML has no timing section; copy the new section from the bundled config to customize. Native ActionBar is a temporary preview and may conflict with another HUD plugin. Runtime input and HUD behavior must be verified on Paper before promoting RC2.

## 2.0.0-RC1 — Core Architecture & Migration

RC1 retains legacy three-hit gameplay, old commands, prices, plugin identity and item PDC keys. Timing gameplay starts in RC2. A centralized main-thread ticker expires idle sessions and restores harvested views within roughly one second of cooldown expiry.

Upgrade with the server stopped; back up the full plugin data folder and previous JAR. Existing config without a schema marker is backed up together with nodes.yml and cooldowns.yml under migration-backups before adding schema-version: 1. Existing settings and custom keys are retained. Invalid YAML or unsupported schema blocks startup/reload. Unavailable anchor-only legacy nodes remain pending until their world and original log are available and the plugin is reloaded. Tagged Vephilim Timber remains valid; no item conversion is performed in RC1.

Run mvn clean verify for automated tests. Before deployment test startup, existing nodes, cooldown restoration, selling legacy Timber, reload and rollback on a staging Paper server. To roll back, stop the server and restore the previous JAR and full pre-upgrade data backup.

## Legacy Core Concept

- Diamond Axe only.
- Admin-defined logging nodes.
- One node represents one whole tree, not one block.
- Connected trunk/branch logs and nearby leaves are captured automatically when the node is created.
- Any registered log in the tree can be chopped with either left click or right click using the same 3-hit progress.
- Registered leaves are protected as part of the tree and cannot be broken through vanilla mechanics.
- One custom resource: `Vephilim Timber`.
- Per-player node cooldowns, not global cooldowns.
- During cooldown, the harvested tree remains visibly solid for that player instead of becoming invisible AIR.
- Logs are shown as stripped variants of the same wood type while keeping their original axis.
- Leaves use a configurable solid harvested material, defaulting to `BROWN_STAINED_GLASS`.
- When cooldown ends, the exact original trunk, branches, and leaves are restored for that player.
- Vanilla trees outside registered nodes are unaffected.
- Timber uses PersistentDataContainer tags so it is distinct from vanilla logs.
- Player-facing feedback is ActionBar only. Lumberjack gameplay does not write status text into chat.
- Player-issued admin command responses also use ActionBar; console output remains normal text.
- Legacy v0.1.x anchor-only nodes are automatically upgraded to whole-tree membership on load.

## Timber Seller NPC

CdrVephilimLumberjack includes a dedicated Citizens NPC seller for Vephilim Timber.

Right-clicking a configured seller NPC sells all tagged Vephilim Timber in the player's storage inventory and deposits the payment through Vault. Vanilla logs and renamed lookalikes are not accepted.

Example configuration:

```yaml
npc-sell:
  enabled: true
  interaction-cooldown-ms: 750
  npcs:
    '12':
      price-per-timber: 250.0
    '27':
      price-per-timber: 300.0
```

Each Citizens NPC ID may use a different price. `/lumber reload` applies configuration changes without rebuilding the plugin.

## Commands

- `/lumber node create <id>` - look at any trunk log; the plugin captures the whole tree under one ID.
- `/lumber node remove <id>` - remove a node.
- `/lumber node list` - list registered nodes.
- `/lumber node info <id>` - inspect a node and captured block count.
- `/lumber timber give <player> [amount]` - give the tagged Timber item.
- `/lumber reload` - reload configuration and node data.
- `/lumber status` - show compact runtime status.

## Requirements

- Paper 1.21.11
- Java 21
- Citizens
- Vault
- An active Vault-compatible Economy provider

## Build

```bash
mvn clean package
```

Output: `target/CdrVephilimLumberjack-2.0.0-RC5.jar`

## License

MENKIESTES SOFTWARE LICENSE v1.0. MENKIESTES is created by CADERA.
