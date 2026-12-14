# RC10.2 — HUD, movement and shop polish

- Two-row dedicated HUD font layout, separate lower text and round combo.
- Session-only movement and jump modifiers plus event guards for previews and live jobs.
- Standard player head NPC icons and polished Foreman menu with item models and prices.
- Five new layout contract tests. Asset pack v1.2 required.

# RC10.1 — Playtest feedback

- Slower pointer, balanced processing times, fixed tree appearance, no axe wear.
- Freeze player position during live production while retaining camera rotation.
- Explicit custom HUD mode; remove generic resource-pack status gate.
- Restrict Foreman sales to Wood Bark and Wooden Box; one-time backed-up config migration.
- Five new regression tests.

# 2.0.0-RC10 — Qualification candidate

- Block live production and sales in Creative/Spectator; cancel live jobs on disallowed mode changes.
- Request player-data persistence before Vault deposits and after explicit rejected-sale restoration; fail closed on exceptions.
- Add five mode policy tests and a staging release checklist. No stable tag until runtime qualification passes.

# 2.0.0-RC9 — Security & Performance Hardening

- Persistent pending/archived sale journal with exact sold-stack evidence, fail-closed restart quarantine, and console reconciliation.
- Vanilla processor and protected-block event guards; ordinary storage retained.
- Per-session failure isolation, immediate movement cancellation, processing render throttling, cooldown pruning and bounded tree scan.
- Fourteen new tests for journal, policy and pure-engine 30/50/100-session simulations.

# 2.0.0-RC8 — Admin GUI & QoL

- Native /lumber admin menu with paginated node/station/NPC lists, confirmation, auto IDs, prices, recipes, timing, item samples, settings and diagnostics.
- Per-click permissions, menu ownership and deferred execution; close on reload/shutdown.
- Atomic config and node persistence where supported, node rollback on write failure; legacy commands preserved.
- Eleven new config/validation tests.

# 2.0.0-RC7 — Economy & NPC Foreman

- Per-NPC opt-in product prices, individual/sell-all menu, legacy direct Timber compatibility.
- Exact storage quote and revalidation; single-use click and in-flight guard.
- Vault provider lookup at sale time, original stack restoration on explicit rejection, diagnostic audit and ambiguous-payment quarantine.
- 13 new pricing/quote/config tests; no active default production prices.

# 2.0.0-RC6 — Custom HUD & Immersive Visuals

- Optional ItemsAdder CustomStack API bridge for all four production items; exact IDs and legacy PDC support.
- Add isolated custom bitmap font renderer with 31 dynamic cells, pointer, combo icons, feedback and processing fill.
- Native ActionBar default/fallback, configurable custom mode; retain existing sounds, particles and vanilla stations.
- Asset pack delivered separately; add eight static layout/identity tests. Live resource pack and ItemsAdder qualification outstanding.

# 2.0.0-RC5 — Crafting Station

- Register Fletching Tables using the existing station command; automatic stage detection and typed listings.
- Refactor CuttingJob into shared StationJob for cutting and crafting recipes.
- Craft 32 tagged Wood Planks into 2 tagged Wooden Boxes after twelve seconds of processing by default.
- Reuse copy-on-write inventory planning and one-shot completion; independent player sessions.
- Preserve all legacy item identities and station data; add twelve tests covering recipe chains and station persistence.

# 2.0.0-RC4 — Cutting Station

- Registered persistent Stonecutter workstations and staff setup commands.
- Shared production job interface for chopping/cutting; independent per-player sessions.
- Configurable tagged log-to-planks/bark recipe and eight-second default processing.
- Copy-on-write inventory plan, revalidated at completion; both outputs must fit before any input changes.
- Ten new tests, including inventory planning and station ID validation.

# 2.0.0-RC3 — Immersive Chopping

- Registered trees now launch the timing engine, then a one-shot processing phase.
- Add separate Pile of Logs item identity, configurable reward, duration and durability cost.
- Validate tool, slot, node, movement, damage, cooldown and inventory before delivery.
- Persist cooldown before reward, with atomic replacement where supported; no crash-atomic inventory transaction yet.
- Add native progress HUD, particles, sounds and arm animation; retain per-player tree visuals.
- Preserve legacy Timber sales and reward-free staff previews; add seven processing gate tests.

# 2.0.0-RC2 — Timing Mini-game Engine

- Pure tick-based timing engine with configurable rules, randomized rounds, GOOD/PERFECT/MISS, consecutive hits, timeout and click debounce.
- Staff-only native HUD preview for all three stages; no material or economy rewards.
- Cancel on movement, damage, teleport, death, logout, reload and shutdown.
- Single centralized ticker; existing logging gameplay and data remain unchanged outside previews.
- Add 13 timing engine tests; retain eight RC1 tests.

# 2.0.0-RC1 — Core Architecture & Migration

- Add additive schema migration with backups and explicit YAML validation.
- Centralize legacy session state and cooldown visual restoration ticker.
- Clean sessions on quit, reload and shutdown; preserve unresolved legacy anchor nodes.
- Preserve plugin identity, PDC keys, commands, recipes (none added), NPC prices and legacy gameplay.
- Add JUnit tests and development-branch CI.
- Timing mini-game, SQLite transaction recovery and item conversion are deferred to later RCs.

# Changelog

## 0.2.1

Configurable chopping proximity patch.

- Added a server-side chop range check for registered lumber nodes.
- Chopping only progresses when the player is within the configured distance of any registered trunk block in that tree.
- Range validation applies to both left-click and right-click chopping.
- Being too far does not consume durability, increment hit progress, start cooldown, or award Timber.
- Added `chop-range.enabled` and `chop-range.max-distance` configuration options.
- Default maximum chopping distance is 3.5 blocks.
- Setting `max-distance` to `0` or disabling the range section turns the proximity restriction off.
- Out-of-range feedback remains ActionBar-only.

## 0.2.0

Dedicated Timber seller NPC system.

- Added Citizens NPC integration dedicated to selling `Vephilim Timber`.
- Seller NPC IDs are configured directly in `config.yml`.
- Each NPC can have its own configurable `price-per-timber`.
- Right-clicking a configured seller NPC sells all tagged Vephilim Timber from the player's storage inventory.
- Vanilla logs and renamed lookalikes are rejected because selling validates the Timber PersistentDataContainer tag.
- Payments are deposited through Vault's active Economy provider.
- Sale feedback remains ActionBar-only to keep player chat clean.
- Added interaction throttling to prevent repeated double transactions.
- Failed Vault deposits automatically return the removed Timber to the player, dropping overflow safely if inventory is full.
- Citizens and Vault are now required runtime dependencies for the seller system.

## 0.1.5

Dual-click chopping input patch.

- Registered lumber logs can now be chopped with either left click or right click.
- Left-click and right-click hits share the same per-player 3-hit progress state.
- Existing hit delay, durability cost, ActionBar feedback, cooldown, and reward rules apply identically to both inputs.
- Right-click interactions on registered tree blocks are cancelled so Diamond Axes cannot strip the real server log or trigger vanilla block interaction side effects.
- Off-hand interaction events remain ignored to prevent duplicate right-click hits.

## 0.1.4

Solid harvested-tree visual patch.

- Replaced invisible AIR-based harvested visuals with a solid dead-tree state.
- Registered logs now appear as the stripped variant of the same wood type while the node is cooling down.
- Original log axis is preserved so trunks and branches keep their orientation.
- Registered leaves now use a configurable solid harvested material, defaulting to `BROWN_STAINED_GLASS`.
- Unexpected captured blocks are kept visually identical to the live world instead of being hidden.
- Removed the misleading ghost-block situation where a player could see empty space but still collide with the real server block.
- Harvested visuals remain per-player and restore to the exact original tree when cooldown ends.

## 0.1.3

Tree visual restore reliability patch.

- Fixed harvested trees sometimes remaining visually chopped after their cooldown had already expired.
- Restore tasks now re-check the exact remaining cooldown and automatically reschedule if they fire slightly early.
- Once cooldown reaches zero, the player's client is force-restored to the live original tree blocks.
- Added an interaction safety net that restores any stale client-side stump state before a ready node can be harvested again.
- Whole-tree restoration includes the original trunk, branches, and leaves captured by the node.

## 0.1.2

Whole-tree node patch.

- One registered node now represents the full tree instead of only the selected anchor log.
- Connected logs and nearby leaves are captured and stored as node members.
- Existing legacy anchor-only nodes are automatically migrated on load.
- Any registered trunk/canopy block is protected from vanilla breaking.
- Chopping progress can be triggered from any registered log in the same tree.
- Leaves are protected as part of the node but do not count as chopping hits.
- Per-player harvested visuals now hide the entire captured tree, including leaves, while keeping one stump.
- Admin node creation/info feedback now shows the captured whole-tree block count.

## 0.1.1

ActionBar-only player UI patch.

- Routed all player-facing Lumberjack gameplay feedback to ActionBar.
- Routed player-issued admin command responses to ActionBar.
- Console output remains standard text because console has no ActionBar.

## 0.1.0

Initial core release.

- Added admin-defined lumber nodes.
- Added Diamond Axe-only harvesting.
- Added configurable 3-hit harvesting flow.
- Added per-player hit progress and anti-spam delay.
- Added per-player node cooldowns with persistent cooldown storage.
- Added per-player harvested-tree visuals using client-side block changes.
- Added Vephilim Timber with PersistentDataContainer identity tags.
- Added configurable durability cost per successful hit.
- Added admin commands for node management and Timber item distribution.
- Added CdrVephilimEconomy soft dependency for future integration.
