# Foundry controls

Foundry Lever and Foundry Button configure and operate eligible attached Faucets.
Normal right-click retains vanilla Lever/Button power behavior. Shift-right-click
opens FOUNDRY CONTROL with either hand, including while carrying items or blocks.
A shared `RightClickBlock` hook intercepts sneaking before Minecraft can skip
block use or dispatch the held item. It consumes client hand fallback and opens
one server menu with the control position in NeoForge's native opening payload.
Association, molten contents and assignment are not prerequisites for opening;
configuration edits still use the server-side checks below.
Only dedicated Foundry Levers and Buttons initiate automatic pouring. Ordinary/Steel Levers, vanilla Buttons and other redstone components do not trigger Faucets. Manual Faucet use remains available.

Both items appear after the four casting blocks in the Foundry Creative tab.
Craft each shapelessly from its vanilla Lever/Stone Button plus the existing
Foundry deepslate ingredient. Models reuse the supplied Steel Lever artwork and
Steel Block button texture; no handmade artwork is replaced.

Cards are Unassigned, All, then discovered metals in Faucet Lock's density order.
The support/rim/Faucet attachment paths are shared with existing Lever automation.
A control near two distinct eligible networks is unassociated rather than picking
one arbitrarily. Unloaded neighboring chunks are never forced to load.

A Lever claims one metal or All per connected layout. All is a separate choice,
so an All Lever and individual-metal Levers may coexist. Buttons reserve nothing.
Topology is refreshed once per second and immediately before assignment edits.
Unassigned control snapshots also bridge merge groups. On merges/conflicting saves,
lowest Y, then X, then Z wins. The loser becomes
Unassigned. Durable dimension SavedData stores only claim metadata (positions,
layout and choice), never molten inventory. Claims survive chunk unload; removing
or reassigning a Lever releases them. Open menus synchronize live availability.

Reserve is an ingot equivalent: one displayed unit is six internal molten units.
Default is zero; the editable range is 0–999, transmitted losslessly through
split data slots. Settings are saved and enforced by server-side automation. Menu edits use vanilla container-button packets,
server-side distance/target/spectator/discovery/claim checks and stable catalog IDs.

## Automation

An ON Lever continuously requests casts. Specific-metal controls match only
explicit Faucet metal locks. All includes unlocked Faucets using the existing
Controller-default metal choice. A powered All Lever supersedes specific Levers,
even when its admission settings currently reject a cast. OFF/removal stops its
requests; manual pours remain valid.

A Button's native rising press starts at most one job per idle eligible Faucet.
Jobs are admitted immediately and simultaneously where resources allow; occupied
(including partially filled), missing, full or incompatible targets are skipped.
No future jobs are queued and a held pulse never replays a press. A later press
may start another job after the previous casting/drain is finished.

Full Foundry is a START condition, latched for the current casting so its first
transfer does not cancel the job. Require-complete reserves the remaining casting
amount at admission. With this setting OFF, Buttons may start partial casts, but
stop on depletion with no deferred retry. Changing a Button assignment cancels its existing job rather than retargeting it;
other settings remain live. Minimum reserve is checked before every
native six-unit transfer. Concurrent custom jobs respect the highest applicable shared Lever reserve plus their initiating control's own reserve, and yield to admitted complete-cast commitments.

Levers may resume partially filled compatible targets. Auto-off switches a
specific Lever off when its selected metal reaches zero, not when merely reaching
its reserve. For All, auto-off means the entire molten inventory is empty. The
existing native Lever toggle performs power/neighbor updates and sounds.

The existing Faucet owns all transfer, animation, rollback, residual sound and
network synchronization; server-only job metadata is omitted from visual update
packets. A persisted custom job binds one Controller UUID, metal,
source identity and receiver identity, and counts down its remaining casting amount.
Receiver identity is metadata only; no Basin/Table mechanics or inventory are
changed. Unload/source invalidation cancels safely without loading chunks; normal
save/reload resumes the same job and receiver. Controller removal cancels jobs
while existing detached storage preserves metal; reconnecting an ON Lever can
start new requests. A cancelled Button job is never queued on reconnection.

Loaded control positions and bounded Faucet candidates are cached per network
revision; power/settings remain live. Existing scheduler reservations are reused,
and its cache is invalidated when custom starts/stops change commitments.

## Validation

`FoundryControlAutomationChecks` uses real Faucet ticks, insertion/extraction,
casting callbacks and native NBT. It covers continuous and one-shot casting,
All priority, locks, full gates, concurrent reserves, partial starts, depletion,
manual pouring and ordinary-redstone exclusion, target replacement, warmup/mid-cast reload,
Controller detachment, Tank expansion, source unload and client stream state.

`FoundryControlInteractionChecks` runs 192 real `ServerPlayerGameMode.useItemOn`
cases through the registered NeoForge game bus, including mixed occupied hands,
empty hands, Survival/Creative, sneak/normal and Tank/Controller/ordinary supports.
It reproduces the old bypass with only the new hook temporarily unregistered,
then verifies native server menu creation, opening-payload codec round-trip,
registered client menu factory, unchanged held stacks and redstone state. The
headless fixture restores the game bus lifecycle after the checks.

Run the registry-loaded suite with `gradlew --no-configuration-cache -I
verification/equipment.init.gradle runData`, normal `runData`, then `build`.
Minecraft checks remain: floor/wall/ceiling placement, normal redstone pulses,
Shift-right-click, card scrolling/grey states, quantity typing and +/−, two-player
simultaneous menus, chunk unload/reload and topology changes. No in-game visual or
multiplayer verification is implied by the headless tests.

## Control screen artwork

Faucet Lock and Foundry Control inherit the same `FoundryMetalCardsScreen`: unchanged 110px width, 86×19 cards, 21px row stride, original header, inset frames, selection rail, adaptive height and scrolling. Foundry Control adds a 46px footer (164px total with four cards). The shared header dynamically reads FOUNDRY LEVER or FOUNDRY BUTTON. No cards or input fonts are scaled.

The left framed island contains the 17×17 2×2 toggles: Full, Complete Casting, Lever Auto-off and Wait for All Targets. Auto-off is disabled on Buttons. Temporary F / C / O / W labels have centralized optional `textures/gui/foundry_control_<full|complete|auto_off|together>_<on|off>.png` icon paths. Missing optional artwork uses labels. No textures are generated or changed.

The right island has two tightly stacked, unlabeled Controller-style numeric editors: Pour Limit above Minimum Reserve. Their exact hover text (on both field and minus/plus buttons) is `Set pour amount untl deactivation` and `minimum ore amount to reserve`. Both use native 11×15 minus/plus buttons, the shared Controller edit box, and a field widened by exactly one font digit. The three obsolete quantity placeholder buttons are removed. Input accepts 0–999, with one displayed unit equal to six molten units. Clicking outside either field defocuses it before card/scroll dispatch; clicking it restores editing. Plus/minus does not refocus. No numeric labels are drawn; numeric text and controls remain native size. Both framed islands are 44px high.

## Shared pour allowance

New controls and older saves without allowance metadata default to **unlimited** (`-1` internal sentinel), displayed as **∞**. Clear the Pour Limit field and leave it/press Enter to select unlimited again. Entering **0** is explicitly exhausted, never unlimited. An integer edit or plus/minus action replaces the remaining shared allowance. From unlimited, plus deterministically selects 1 and minus keeps unlimited. From finite 0, minus selects unlimited; 3 → 2 → 1 → unlimited is the manual decrement sequence. Minimum Reserve still clamps at zero. It is not reset by a Lever toggle, Button press, reassignment, load or reconnection.

The authoritative balance is stored in exact molten units, independently of the fixed Minimum Reserve. The menu synchronizes exact remaining units while open; fractional values are displayed as `whole+remainder/6`, never rounded away internally. Limit-edit acknowledgement has its own revision so a transfer in the same tick as an edit cannot freeze the countdown or cause the client to resend the allowance.

Jobs reserve allowance at admission, before warming up. Faucet candidates are ordered by Y, then X, then Z. A complete-casting job must reserve its entire remaining target capacity (Table 6, Basin 54 molten units). Partial mode may reserve the remaining allowance up to that casting's size. Thus five Tables and a two-unit limit admit only two jobs. Native transfer size/rate stays six units per batch; a saved fractional remainder below six is retained, not consumed or rounded up.

Claims are durable job-ID/Faucet-position metadata inside the control, not a second molten inventory. Successful transfers spend both the shared balance and their claim. Stopping/interruption releases only the unused claim and never refunds transferred metal. Unloaded claims remain reserved; loaded invalid/cancelled/replaced jobs are reconciled without chunk loads. Jobs, control identity, balance and claims survive save/reload together.

At zero, ongoing control-owned pours stop through the existing residual stream/drain path. A Lever uses native `pull` to physically switch OFF and update neighbors, regardless of the optional metal-depletion toggle. It stays ON when its positive allowance cannot fit another complete casting, so a smaller eligible target can still be used. A Button still admits only its initial one-shot batch, with no future retries.

Minimum Reserve remains a non-counting, per-metal threshold. Shared Lever protection applies even while its owner is OFF; All evaluates each Faucet's actual metal. Buttons respect that shared floor and their own individual reserve. Both reserve and allowance constraints are checked together. Manual and ordinary/Steel Lever pours are unchanged and never charged to custom controls.

## Coordinated start

Wait for All Targets is an admission gate per control. Every matching connected Faucet must be idle, not draining, and have a valid ready target. Button targets must be empty; Levers retain their existing compatible-partial-target behavior. Missing, occupied/full/cooling or invalid targets prevent the whole group from starting. The complete cohort must fit the shared allowance, metal/height availability, Full admission gate and reserves. No partial group is started if any member fails. A ready Lever cohort starts in the same server tick; an unsuccessful Button press is discarded rather than queued. Existing in-progress jobs are not restarted when enabling this option.

Native six-unit transfers, storage rollback, stream geometry/animation, sound and cooling are unchanged. Headless regressions exercise five-Faucet budgets, mixed casts, partial/depleted/interrupted jobs, reserve protection, physical Lever OFF, exact-unit persistence, source unload/reload, multiple controls, coordinated batches, and menu countdown data. Minecraft verification remains required for both quantity editors, tooltips/icons, GUI scale, redstone neighbors, simultaneous multiplayer menus and full chunk/world reloads.

## Infinity input crash correction

The local client reports `crash-2026-10-28_22.22.12-client.txt` and `crash-2026-10-28_22.27.05-client.txt` show `NumberFormatException` for `∞` in the numeric responder, called by native `EditBox.onValueChange` from `moveCursorTo` / `onClick`. Cursor notifications are not necessarily text edits. Centering the widget by changing its X also extended its hit region into the plus button, allowing that click to reach the field first. The separate socket timeout in `latest.log` is the earlier Mojang session-profile download on `Download-1`, not the GUI crash or a Foundry server packet failure.

`FoundryControlQuantityInput` validates bounded ASCII numeric input without parsing display strings. It suppresses unchanged cursor callbacks and programmatic display synchronization. Thus infinity/fraction displays cannot be parsed or sent as settings, and cursor movement cannot reset a finite countdown. `FoundryQuantityEditBox` has opt-in text centering within unchanged hit bounds; the Controller's default positioning/rendering stays unchanged. Actual automation, packet IDs, server validation and allowance persistence are unchanged.

Headless native EditBox tests reproduce the old failure, check cursor callbacks, fixed field/plus hit bounds, silent infinity/fraction updates, 0/1/999 edits and safe bounded +/- behavior. Minecraft verification is still required for complete rendered input dispatch, both header variants, exact tooltips, GUI scales, live multiplayer editing/countdowns and the reported crash scenario with the installed mod set.

Unlimited mode is always reachable with the Pour Limit minus button: `3 → 2 → 1 → ∞`, with `∞ −` staying unlimited and `∞ +` selecting 1. The UI sends the existing dedicated UNLIMITED menu operation rather than a negative numeric setting, so infinity is never parsed. A finite allowance that reaches zero still physically switches its Lever OFF; selecting unlimited restores eligibility but does not turn the Lever ON for the player. Button presses remain one-shot in unlimited mode. Automation, balance persistence, reserve rules and networking IDs are unchanged.

## Foundry-wide Minimum Reserve

Every assigned connected Foundry Lever contributes its configured reserve whether ON or OFF. A specific-metal Lever protects only that metal; All protects every metal. For each metal, the highest applicable Lever reserve wins (not the sum), converted at six molten units per displayed unit. Unassigned Levers protect nothing. A Button never establishes a shared reserve, even while pouring; its own configured reserve is an additional restriction only on its own jobs.

Admission and every actual six-unit custom-control transfer use `max(shared Lever floor, initiating control's reserve)`, alongside existing complete-cast commitments and shared Pour Limits. Transfer checks use live authoritative inventory, so simultaneous Faucets cannot collectively cross the shared floor. Manual Faucet pouring remains unaffected; ordinary/Steel Lever automation has been removed.

The existing dimension assignment ledger now persists reserve values and local Tank-origin anchors obtained from the same accepted support/Faucet paths as control association. This is metadata only, not a molten inventory or duplicate control registry. Known unloaded Levers retain protection without loading their chunks. Existing ledger entries gain the new reserve/anchor metadata when their Lever next loads; previously unseen unloaded block-entity settings are not read by scanning chunk files.

Network-local resolved rules are cached against physical structure and ledger revisions. Stable lookups use ResourceLocation-keyed maps, without scanning chunks or all controls on each transfer. Reserve edits, reassignment, removal and reconciled exclusive claims invalidate admission plans and the rule cache. Loaded controls refresh association on changed structures; local origins scope persisted reserves across merges/splits instead of treating an old full-network snapshot as ownership of every remaining section. If a formerly unified support path spans multiple now-separated sections while its owner is unloaded, protection is retained conservatively on recorded local origins until the control can resolve its live association again.

Removing or reassigning a Lever releases its prior protection immediately. Controller detachment retains metadata; reconnection rebuilds rules against the surviving physical Tanks. Existing exclusive-choice conflict resolution still applies on merge: a Lever made Unassigned no longer contributes its old reserve.

Regressions cover the exact OFF Gold reserve 20 / ON All reserve 0 case (120 protected molten units), highest All/specific rules, concurrent Button casts, live floor increases during a partial pour, Button-private reserves not leaking to other controls, immediate removal/reassignment, unloaded and reloaded metadata, merge/split anchors, Controller reconnection, manual bypass, and 1000 stable cached lookups. The complete suite also retains finite/unlimited allowance and coordinated-start coverage. Minecraft verification remains required for real chunk boundaries, world reload, two-player edits and structure changes with OFF Levers; headless fixture checks are not live multiplayer or visual validation.

## Context-sensitive configuration availability

The screen and server menu use the same `FoundryControlMenu.canEdit` policy:

| Selection | Full / Complete / Wait Together | Pour Limit and +/- | Minimum Reserve and +/- | Turn Off When Depleted |
| --- | --- | --- | --- | --- |
| Unassigned | Disabled | Disabled | Disabled | Disabled |
| All | Enabled | Enabled | Disabled | Disabled |
| Specific metal | Enabled | Enabled | Enabled | Enabled only for a Lever with unlimited Pour Limit |

Buttons never enable Turn Off When Depleted. Every finite limit, including exhausted zero, disables that editor. Disabled settings remain visible and dimmed; saved values are preserved, not reset or silently toggled. These are editing restrictions only: existing automation, shared reserve protection (including any saved All-Lever reserve) and countdown behavior remain unchanged.

Availability refreshes on render, ticks and input from synchronized selection plus pending local limit edits. Disabled fields lose focus without committing drafts, become non-editable and reject text/click/step actions. Programmatic server display updates remain silent. Re-enabling restores the saved state. The Controller's shared artwork/layout and its default editor rendering are unchanged; disabled dimming is opted into by the control screen.

The server checks the authoritative choice, block type and exact unlimited sentinel before applying any settings packet. Even a stale menu or modified client cannot edit a disabled setting; card selection remains available under its existing assignment validation. Regressions exercise 126 server actions across all contexts, native disabled widget click/typing/keyboard behavior, save/load preservation, client data refresh, and conflicting edits from two open menus. Live multiplayer and GUI-scale/grey-state appearance still require Minecraft testing.

Manual Pour Limit decrement skips zero when stepping from 1. Automatic transfers still exhaust to internal zero, and direct text entry of 0 remains valid. Exhausted 0 minus also selects unlimited. Minimum Reserve stepping remains unchanged.
