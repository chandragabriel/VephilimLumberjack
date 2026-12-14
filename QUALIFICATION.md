# VephilimLumberjack 2.0.0 release gates

Status: HOLD — live Paper qualification required.

Baseline RC9: 2caa1bfbc54e66fd1a901472e721d904b3897a7d, CI run 49341179997, 96 tests passed, no errors or skips.
Candidate: RC10.2, release/2.0.0-qualification; verify its own CI before installation.
Asset pack: VephilimLumberjack-RC10.2-AssetPack-v1.2.zip
SHA256: 6c55d5718815e30f8041db51dddf390d3a4fcdb6af48eea79f7a6aba3325ee53
Static pack check: 80 matching checksum entries; new two-row font and original font retained, four exact item IDs. Runtime not verified.

## Required runtime evidence (all pending)
| Gate | Expected result |
| --- | --- |
| Boot on Paper 1.21.11 Java 21 | No Lumberjack startup errors; Citizens, Vault, provider and ItemsAdder detected |
| Migration | Copy legacy plugin folder to staging; backup retained; old nodes, cooldowns and Timber usable |
| Resource pack | /iazip, publish/rejoin; four /iaget IDs show correct 3D models; custom font renders with Vephilim HUD |
| Full chain | 16 logs -> 48 planks + 3 bark -> 2 boxes + 16 remaining planks; no axe wear, unchanged tree, cooldown retained |
| Failure paths | Miss, timeout, freeze movement during production, teleport, damage, disconnect, full inventory, changed tool; no extra output or premature input consumption |
| Multiplayer | Two players on same tree/station have independent sessions and visuals |
| Mode policy | Creative/spectator cannot produce or sell; staff previews grant nothing |
| Foreman | Actual Vareon provider; exact quoted quantities and payment; only priced Wood Bark and Wooden Box eligible; other items ignored; stale quote rejected |
| Sale rejection/recovery | Explicit rejection restores original metadata; ambiguous result remains pending after restart; reconcile manually; no automatic replay |
| Vanilla guards | Crafting, crafter, furnace, hopper, merchant, piston, explosion; ordinary storage still works |
| Staff GUI | Permissions, save/reload, node and station registration, price edits, confirmation, no item extraction |
| Load | Capture spark profile and TPS/MSPT at 30/50/100 real or representative clients; compare idle baseline and production load |
| Rollback | Stop server; restore consistent backup of player inventories, economy and plugin data, plus previous JAR and pack; verify startup |
| Asset license | Confirm permission to use and redistribute camping-log before public asset distribution |

Record exact plugin/server versions, screenshots/logs, observed counts, profiler link and pass/fail for every gate. Do not infer real performance from pure Java simulations. Do not test payment failures or crash scenarios on production. Stable promotion requires explicit reviewed evidence; no automatic deployment or tag creation.
