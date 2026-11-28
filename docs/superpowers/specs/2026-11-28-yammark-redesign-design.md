# Design: a redesign of Commander Yammark's stage

Date: 2026-11-28. Repo: `JohnLavender474/MegamanX6-Reimplementation`. State: draft, for the owner's
review.

The status of the level redesign work, what is left, and the decisions made after this spec are in
`docs/superpowers/status/level-redesign.md`.

## Intent

The owner wants new level designs for the stages of this game: new layouts, new gimmicks, new tiles
and new enemy uses. The work is split into small PRs. This spec is the first item: a design for a
new Commander Yammark stage. It has no code and no map edits. The owner, or a later agent, builds
it in Tiled and in code from this spec.

Large language models do not make good spatial layouts tile by tile. Thus this spec gives the
layout at the level of sections: the order, the beat of each section, the camera intent, the
enemies, the checkpoints and the rules for each gimmick. The person who builds a section in Tiled
decides the exact tiles. Coordinates in this spec are section bounds and anchor points from the
current map, not tile placements.

**Every number for a new gimmick or a new rule is a proposal** (marked "(P)"). The owner can change
it. The numbers that come from X6 (X's moves, the enemy sheets) do not change.

## The stage as it is now

Facts from `assets/tiled/tmx/commander-yammark-section-1.tmx`, `stage/Stages.java`,
`game/enemy/yammark/` and `docs/re/findings/stages/yammark.md`:

- The map is 416 × 144 cells of 16 px (6656 × 2304 px). The content ends at about x 5632. The art
  tileset is `commander-yammark-section-1-tiles.tsx` (4305 tiles, 64 columns); the collision
  tileset starts at gid 4306.
- The flow is a zig-zag down through a tree, then east through a marsh:

| part | area (px) | direction | what is there now |
|---|---|---|---|
| canopy | x 0–1520, y 208–720 (camera x 0–1200) | right | the start (160, 256), 3 Caterpirades, Reploids 0 and 1 |
| capsule room | x 1520–1888, y 640–880 (camera y 640) | right, side room | the light capsule (record 106, `id` 3), Reploid 2, a Killer Moth, a Nightmare Insect |
| trunk | x 0–1200, y 672–1424 | left, down | 4 Worm Spiders, a Caterpirade, a Nightmare Insect, a virus, Reploids 3, 4 and 5 |
| root hall | x 0–1100, y 1424–1600 | right | checkpoint 1 (marker at 608, 1568), the texture swap zone (`id` 132) |
| upper route | x 1100–3040, y 1200–1440 (camera y 1200) | right | 7 Worm Spiders, 3 Nightmare Insects, Reploids 6, 15 and 7, snatcher 58 |
| lower route | x 944–3040, y 1648–2144 | right | a spike floor, 8 Killer Moths, 6 Caterpirades, snatchers 56 and 57, Reploids 8, 13 and 14 |
| marsh | x 3024–4848, y 1648–2160 | right | checkpoint 3 (marker at 3168, 1920), 7 Nightmare Insects (2 Hard only), the teleporter crystal, Reploids 9, 10, 11 and 12 |
| boss approach | x 4800–5440, y 1904–2144 | right | gate 1 (4848), checkpoint 2 (4864), gate 2 (5104), the boss room (5104–5440) |

- Checkpoints (`Stages.YAMMARK`): index 0 is the start, 1 the root hall, 2 the gate hallway, 3 the
  marsh. The order is not the stage order (X6 data; CLAUDE.md, rule 7).
- The map uses collision values 56, 57, 59 (gates), 62 and 63 (spikes), 46 (ropes, 18 cells),
  slopes 1–8 and 16. It has no ladders and no bars.
- The Nightmare Effect is 0. The rain (Effect 6), the talk zones, the items (main type 47) and the
  palette cycles are not made (`docs/gaps.md`). The teleporter crystal is drawn only.

## Goals

1. A new layout for the stage from the start to gate 1, with a clear beat in each section and one
   route choice.
2. Three main gimmicks and one small gimmick that use X's Falcon Armor moves (dash, wall kick,
   Falcon dash, sabre, buster), with exact rules.
3. A build that goes in small PRs. Each PR has acceptance criteria and tests.
4. The original stage stays playable until the owner replaces it.

## Constraints

- X's physics values do not change (`game/player/PlayerConst.java`, from the docs). X wears the
  Falcon Armor. Difficulty is Normal (records of kind 0 and 1 spawn).
- The theme stays: jungle, a giant tree, insects, a marsh. The music and the sound banks of the
  stage stay (`Stages.YAMMARK`: tracks 11 and 22, banks `m095-e03` and `m075-e02`).
- These stay as they are, unless a section below proposes a change and flags it:
  - the 16 Rescue Reploids, with their global numbers 0–15 (each number is the index of its status
    nibble, so a Reploid keeps its number when it moves);
  - the three snatcher viruses next to their Reploids;
  - the four checkpoints, with their indexes and marker `id`s;
  - gate 1, the gate hallway, gate 2, the boss room and the Commander Yammark fight (records 35, 36
    and 107, and the map from x 4800 to the end) with no change;
  - the light capsule (record 106, `id` 3).
- The project rules apply (CLAUDE.md): one entity class per object type; a named engine routine is
  written once (`World.solidObject`, `World.carry`); each guess has a `TODO` and a line in
  `docs/gaps.md`; automated runs for every window that an agent opens.
- New gimmicks are design choices of the owner, not X6 behaviour. When they are approved and the
  owner asks, they get rows in `docs/custom-changes.md` (`docs/CLAUDE.md`).

## Non-goals

- A change to the boss fight, to X's moves, or to the other six stages.
- The rain, the darkness, the talk zones, the items and the palette cycles.
- Tile-by-tile layouts in this spec.
- A Yammark theme in the user-levels catalog (`assets/levels/catalog.json` has only `intro`). See
  "Open questions".

## X's reach (derived values for the layout)

The layout rules below use these values. They come from `PlayerConst` (jump 5.8125 px/update,
gravity 0.2578125 px/update², walk 2.0, dash 6.5 to 4.125 over 30 updates, Falcon dash 18 updates
at 4.125 or more). The "safe" column has a margin, so that a normal player can make the jump.

| move | computed | safe value for the layout (P) |
|---|---|---|
| jump height | about 65 px | a ledge up to 56 px high |
| air time (take-off height to the same height) | about 45 updates | – |
| walk jump distance | about 90 px | a gap up to 80 px |
| dash jump distance | 185 px or more | a gap up to 176 px |
| dash jump, then Falcon dash | about 260 px | a gap up to 240 px |
| wall kick | 5.625 px/update up | a shaft at least 48 px wide between walls |

## Section flow

The macro flow of the real stage stays: canopy (right), trunk (left and down), root hall (right),
a route fork (upper or lower), marsh (right), boss approach. The sections keep their current areas
on the map, so the checkpoints, the camera zones that join the sections, and the boss area keep
their positions. The inside of each section is new.

Each section has one main idea. A gimmick is shown first where a mistake costs little, then used
where a mistake costs a life.

| section | area | main idea | gimmicks | checkpoint at the start |
|---|---|---|---|---|
| S1 Canopy Walk | canopy, capsule room | learn the leaves | Sinking Leaf; one safe Bloom Updraft to the capsule room | 0 |
| S2 Hollow Trunk | trunk | a controlled descent | Bloom Updraft; Hanging Cocoon (optional) | – |
| S3 Root Hall | root hall | a short rest, then a mix | Sinking Leaf; one Nightmare Insect | 1 |
| S4a Silk Canopy | upper route | speed and timing on silk | Silk Reel | – |
| S4b Thorn Bog | lower route | patience over spikes | Sinking Leaf (drop type); Hanging Cocoon | – |
| S5 Bloom Marsh | marsh | the final test of all gimmicks | Bloom Updraft pairs, drop leaves, a reversible Silk Reel | 3 |
| S6 Boss approach | boss approach | no change | – | 2 |

The target time for a first clear is 5 to 7 minutes (P). The current stage has 51 enemy records
(11 Worm Spiders, 8 Killer Moths, 16 Nightmare Insects, 10 Caterpirades, 6 viruses); the redesign
has 31 (P), because the gimmicks carry more of the challenge.

### S1 Canopy Walk (checkpoint 0)

- **Area and direction.** The canopy, x 0 to about 1520, y 208–720; X moves right. The start
  (160, 256) and checkpoint 0 do not change.
- **Beat.** A safe run on wide branches. Then the first Sinking Leaf (normal type) over a short dip
  with a floor under it: X learns that a leaf goes down when he stands on it. Then a row of 3
  leaves over a gap where a fall goes down to a lower branch, not to a pit. One Caterpirade on a
  long branch: X can ride it or kill it. The section ends at the drop into the trunk (near x 1088,
  y 832–911, where camera zones `id` 2 and 3 are now).
- **Optional branch.** Before the drop, one Bloom Updraft on a floor with no pit lifts X to the
  capsule room (x 1520–1888, y 640–880). This is the first updraft of the stage, and a mistake
  costs nothing. The light capsule stays in this room. Reploid 2 stays here.
- **Camera intent.** The current band: x 0–1200, y 208–720. The capsule room keeps its locked
  y 640 (zones `id` 0 and 1 at 1552, 736).
- **Enemies.** 2 Caterpirades (one on the main path, one in the capsule room), 1 Killer Moth
  (`id` 0, HOVER) above the leaf row, so that X must shoot or sabre it while he stands on a leaf
  that sinks.
- **Reploids.** 0 and 1 on the main path, 2 in the capsule room.

### S2 Hollow Trunk

- **Area and direction.** The trunk, x 0–1200, y 672–1424. X moves down and left, as now. The
  section ends at the bottom left, where zones `id` 5 and 6 (224, 1504) join it to the root hall.
- **Beat.** The inside of a hollow trunk. The descent is in three drops. Each drop has a Bloom
  Updraft at its bottom that X can use to slow down, and to go up again to a side ledge. The first
  drop has a floor under the updraft. The second drop has a spike floor at the bottom, and the
  updraft is the only safe way down. The third drop has two updrafts out of phase: X goes from
  one to the other. Worm Spider nests are in the trunk walls; X can kill them or pass them while
  they hide.
- **Optional.** A Hanging Cocoon over a gap next to the wall. When X cuts it, it falls and makes a
  step to a high ledge with Reploid 4.
- **Camera intent.** The current vertical band (x 0–1200, y 672–1424) with a follow in y. The
  builder may add a pair of zones in each drop to lock x, so that the camera does not show the
  next drop too early.
- **Enemies.** 3 Worm Spiders (2 wall or ceiling nests, 1 floor nest), 1 Caterpirade on the floor
  of the first drop, 1 normal Nightmare Virus (`id` 1).
- **Reploids.** 3, 4 (cocoon ledge) and 5.

### S3 Root Hall (checkpoint 1)

- **Area and direction.** The root hall, x 0–1100, y 1424–1600; X moves right. Checkpoint 1 (marker
  608, 1568; respawn 512, 1504) and the texture swap zone (`id` 132, 592, 1568) stay.
- **Beat.** A short rest after the trunk: flat floor and a health capsule position for a later
  item PR (no item now). Then two Sinking Leaves over a short pit of spikes, at a depth where a
  normal leaf stays safe (see the leaf rules). At the end, one Nightmare Insect in a room that is
  large enough to dodge its hatchlings. It guards the fork.
- **Camera intent.** The current lock: x 432–1040, y 1424.
- **Enemies.** 1 Nightmare Insect, 1 Caterpirade.
- **Reploids.** 6.

### The fork

At about x 1100 (zones `id` 7 to 10 now), X selects a route: up into the Silk Canopy or down into
the Thorn Bog. The two routes join again at about x 2880–3040 (zones `id` 12 to 16 now).

- The upper route is faster and asks for timing. A fall from the upper route drops X into the
  Thorn Bog, not into a pit (P): a mistake changes the route, it does not cost a life. This needs a
  camera zone pair across each drop, as zones `id` 18 and 19 are now.
- The lower route is slower and asks for patience. It has more Reploids (3, against 2).

### S4a Silk Canopy (upper route)

- **Area and direction.** x 1100–3040, y 1200–1440; X moves right. The camera stays locked at
  y 1200 (one screen high, as now).
- **Beat.** Silk Reels pull X across long gaps between branches. First reel: a short strand over
  a floor. Then longer strands with Worm Spider ceiling nests above them: X must shoot the nest
  when it opens, or pass while it hides. Then two strands in a row, where X jumps from the end of
  one to the start of the next. The last part is a strand that pulls the wrong way (away from the
  exit); X must dash against it.
- **Camera intent.** x 896–2752 then up to 2880–3040, y 1200 (the current zones `id` 7, 12–15).
- **Enemies.** 4 Worm Spiders (3 ceiling nests over strands, 1 floor nest), 1 Nightmare Insect at
  the end.
- **Reploids.** 15 and 7. Snatcher 58 stays next to Reploid 7.

### S4b Thorn Bog (lower route)

- **Area and direction.** x 944–3040, y 1648–2144; X moves right. The current spike floor (about
  x 1300–2900) stays as the floor of the bog.
- **Beat.** Islands of safe floor between fields of spikes. X crosses the fields on drop-type
  Sinking Leaves: each one holds for a short time, then falls. Killer Moths of the ENTER type fly
  in from the screen edges while X is on the leaves, so that X must fight on a timer. Caterpirades
  crawl on the larger islands; X can ride one as in X6. A Hanging Cocoon over a spike field can be
  cut to make a safe step; it is not on the main path.
- **Camera intent.** The current zones: x min 1216 / 1280, y max 1648 / 1904 (zones `id` 17–23).
- **Enemies.** 4 Killer Moths (2 HOVER, 2 ENTER), 3 Caterpirades, the snatchers 56 and 57.
- **Reploids.** 8, 13 and 14. Reploids 8 and 14 (now at y 2080) go on a low ledge that the cocoon
  makes easier to reach.

### S5 Bloom Marsh (checkpoint 3)

- **Area and direction.** The marsh, x 3024–4848, y 1648–2160; X moves right. Checkpoint 3
  (marker 3168, 1920; respawn 3136, 1920) stays.
- **Beat.** The final test. Pools (pits) with Bloom Updraft pairs that open in turn, so that X
  must wait on one and move to the next. Drop-type leaves between updrafts. One reversible Silk
  Reel: it pulls away from the exit, and a hit on its reel turns it. The last part before gate 1
  is a flat run with Reploid 10, as now, so that the player arrives at the boss with a clear head.
- **Camera intent.** The current band x 3024–4528, y 1648–1904; the end to gate 1 as now.
- **Enemies.** 3 Nightmare Insects (Normal), 1 Killer Moth (ENTER), 2 Worm Spiders.
- **Reploids.** 9, 11, 12 and 10.
- **Changed (flagged).** The teleporter crystal (record 34) is removed from this layout, because the
  area change is not made and its destination is not known (`docs/gaps.md`). See "Open questions".

### S6 Boss approach (checkpoint 2)

No change: gate 1 (record 35), the hallway with checkpoint 2, gate 2 (record 36), the boss room and
Commander Yammark (record 107). The builder copies the map from x 4800 to the end with no edit.

## New gimmicks

Four gimmicks. Their order is their priority: G1 and G2 are the core of the redesign; G3 asks for
the largest change to X; G4 is small. Each is one entity class with a TMX record name. Times are
updates at 60 updates per second; speeds are px per update; "up" is toward a lower y.

### G1 Sinking Leaf (`SinkingLeaf`)

A large leaf on a vine. It is a platform that goes down while X stands on it.

- **Record.** Kind 4 (stage object), name `SinkingLeaf`, point = the centre of the top of the leaf
  at its home position. `id` 0 = normal leaf, `id` 1 = drop leaf.
- **Box.** A solid box 48 × 12 px (P), from x −24 to +24 and y 0 to +12 from the point. It is a
  `Solid` with `carries() = true`, so `World.solidObject` and `World.carry` act on it (CLAUDE.md,
  rule 3). No hurt box and no contact damage: weapons pass through it.
- **Normal leaf (`id` 0) states.**

| state | what | next |
|---|---|---|
| REST | at home | X stands on it: SINK |
| SINK | goes down 0.5 px/update (P) | the depth is 48 px (P): HOLD. X leaves: WAIT |
| HOLD | stays at depth 48 | X leaves: WAIT |
| WAIT | stays; counts 30 updates (P) | X lands again: SINK. 30 updates: RISE |
| RISE | goes up 0.25 px/update (P) | at home: REST. X lands: SINK |

- **Drop leaf (`id` 1) states.**

| state | what | next |
|---|---|---|
| REST | at home | X stands on it: HOLD |
| HOLD | stays; counts 40 updates (P) | 40 updates: SHAKE (X does not need to stay on it) |
| SHAKE | the sprite shakes ±1 px in x (drawn only; the box does not move); 20 updates (P) | FALL |
| FALL | the solid box is off. The sprite falls with gravity 0.125 (P) to 4.0 px/update (P) | 64 px below the view: GONE |
| GONE | not drawn, no box; counts 180 updates (P) | 180 updates, and X's body is not in the home box: REST, with a 30-update fade in (P) |

- **X on a leaf.** X is on the ground, so he can walk, dash, dash jump, use the floor sabre and
  shoot. A jump does not add the leaf's speed (P). A leaf side is not a wall for the wall slide
  (P; if the engine lets X slide on a solid, the build PR blocks it for leaves).
- **Failure cases.**
  - A normal leaf alone never kills X. Layout rule: at depth 48, the top of the leaf is at least
    48 px above a spike or a pit edge (P), so that X can always jump off.
  - A drop leaf over spikes or a pit gives X 60 updates (40 + 20) from the first touch.
  - A normal leaf that rises under a low ceiling can squeeze X. `World.solidObject` does the
    squeeze. Layout rule: 48 px or more of free space above the home position (X's body is 38 px
    high).
  - Enemies: Caterpirades and hatchlings test the terrain only, so they do not stand on leaves.
    Layout rule: no Caterpirade path ends at a leaf.
- **Reset.** On a death all leaves go back to REST (the records reset). A leaf that despawns loses
  its state and comes back in REST.

### G2 Bloom Updraft (`BloomUpdraft`)

A large flower that opens and closes. When it is open, a column of pollen wind lifts X.

- **Record.** Kind 4, name `BloomUpdraft`, point = the centre of the flower's base on the floor.
  `a` = the column height in cells of 16 px (4 to 14). `id` = the phase offset in units of 10
  updates (0 to 35).
- **Column.** 32 px wide (P), centred on the point, from the top of the flower (16 px above the
  point) up for `a` × 16 px.
- **Cycle.** 360 updates (P), from a stage timer that starts at 0 at each start or restart of a
  checkpoint (P), so that two flowers keep the same relation when they spawn at different times.
  The position in the cycle is (timer + 10 × `id`) mod 360.

| state | updates (P) | lift | sprite |
|---|---|---|---|
| OPEN | 0–179 | on | open, pollen rises |
| CLOSING | 180–209 | off | the petals close (the warning) |
| CLOSED | 210–329 | off | a closed bud |
| OPENING | 330–359 | off | the petals open |

- **The lift.** A new player routine, `Player.addLift(float accel, float maxUp)` (P). It is the only
  way that an object adds a force to X, so later gimmicks use it too. Each update, after X's own
  gravity:
  - it acts only when X is in an air step (jump, fall, the end of a wall kick, the air sabre), and
    the centre of X's body is in the column;
  - it adds 0.5 px/update (P) to X's upward speed, but not past an upward speed of 3.0 px/update
    (P). It never makes a faster jump slower;
  - in the top 32 px (P) of the column, the 0.5 goes down in a straight line to 0 at the top. So X
    floats near the top of the column: the lift equals gravity at about the middle of that band.
- **Where the lift does not act.** On the ground (X must jump into the column); in the Falcon dash
  (step 35 is a flat flight; the lift acts again after it); on a wall slide, a ladder, a rope or a
  bar; in the hurt step; in an event or a gate pass.
- **Weapons.** The bud has a hurt box 24 × 16 px (P) on the flower. A hit from any weapon in CLOSING
  or CLOSED starts OPENING at once (and moves the cycle position to 330). The flower takes no damage
  and does no contact damage. Hits in OPEN or OPENING do nothing.
- **Failure cases.**
  - The column is over a pit and the flower closes: X falls. The 30-update CLOSING sprite is the
    warning, so its art must be clear.
  - A column next to a wall lets X wall slide out of the lift. Layout rule: a column has 16 px or
    more of free space on both sides (P).
  - The column top is under a ceiling: X floats against the ceiling, which is safe. A column top
    under spikes is not allowed (P).
  - Enemies and shots are not lifted.

### G3 Silk Reel (`SilkReel`)

A spider-silk strand that a reel pulls. X hangs from the strand and the strand carries him.

- **How it is built.** The strand is a row of flat bar cells (collision value 45) in the collision
  layer. X uses the existing bar hang (step 28: up held in the air, not rising; `docs/players/air.md`,
  "Hang: rope and bar"; `Player.updateBar`). The `SilkReel` object adds only the pull. So no new
  player step is made (CLAUDE.md, rule 3).
- **Record.** Kind 4, name `SilkReel`, point = the centre of the reel at one end of the strand. `a`
  = the strand length in cells. `id` bit 0 = the pull direction (0 = toward the reel, 1 = away from
  the reel); `id` bit 1 = a hit turns the pull.
- **Strand art.** The bar cells have no art in the art layers. The reel object draws the strand as
  a row of 16 × 4 px silk sprites along the strand, and scrolls them at the pull speed.
- **The pull.** Each update when X is in the bar step on this strand's row and span, X moves 2.5
  px/update (P) in the pull direction, through the same tests as the bar move (the next cell must
  be a bar cell; a wall stops X). X's own input adds to it:

| input | X's speed along the strand (P) |
|---|---|
| none | 2.5 with the pull |
| left or right with the pull | 4.5 (2.5 + 2.0) |
| left or right against the pull | 0.5 with the pull (2.5 − 2.0) |
| bar dash with the pull | 6.625 (2.5 + 4.125), for up to 30 updates |
| bar dash against the pull | 1.625 against the pull (4.125 − 2.5) |

- **Leave the strand.** At the end of the strand (no bar cell), X falls, as in the bar step now.
  A jump from a strand gives X a side speed of 2.5 px/update (P) in the pull direction while he
  holds that direction (momentum); with no direction held, the side speed is 0 (as now). Jump with
  down held: X drops (as now).
- **Reel.** The reel has a hurt box 24 × 24 px (P). It takes no damage and does no contact damage.
  With `id` bit 1 set, a hit from any weapon turns the pull for 240 updates (P), then the pull
  goes back. Hits while it is turned do nothing. The reel spins the other way when it is turned.
- **X's attacks on the strand.** The buster works as in the bar hang now. The sabre is not used in
  the bar hang now; the redesign keeps that (P).
- **Failure cases.**
  - The strand ends over a pit. Layout rule: at the end of each strand, a floor or the start of the
    next strand is in walk-jump reach (80 px across, 56 px up) (P).
  - A hit on X: X leaves the bar (the hurt step), so a Worm Spider shot can drop X. Layout rule:
    under a strand with an enemy above it, there is a floor or the lower route.
  - A strand that pulls into a wall: X stops at the wall and stays on the strand. Layout rule: the
    last bar cell ends 24 px (P) before any wall or the reel.
  - The bar grab needs up held and does not grab while X rises. The first strand of S4a is over a
    floor, so that the player learns this.

### G4 Hanging Cocoon (`HangingCocoon`)

A large cocoon that hangs from a silk thread. When X cuts the thread, the cocoon falls and becomes
a block.

- **Record.** Kind 0 (main object), name `HangingCocoon`, point = the anchor of the thread on the
  ceiling. `a` = the thread length in cells (1 to 8).
- **Boxes.** The thread: a hurt box 8 px wide, from the anchor down for `a` × 16 px. The cocoon: a
  body box 32 × 32 px (P) under the end of the thread.
- **States.**

| state | what | next |
|---|---|---|
| HANG | sways ±2 px in x (drawn only) | a hit on the thread from any weapon: FALL |
| FALL | gravity 0.25 px/update² (P) to 6.5 px/update; a terrain box 32 × 32; contact damage 4 (P) to X (a normal hit) | it touches a floor, a wall top or spikes: LANDED |
| LANDED | a static `Solid` 32 × 32 (`carries() = false`) | stays until the record resets |

- **Weapons on the cocoon body.** The body uses the deflect entry (the shot stops and makes the
  deflect sound) for all weapons (P). Only a hit on the thread cuts it. The sabre reaches the
  thread easily; a buster shot must pass at the thread's height.
- **Failure cases.**
  - The cocoon lands on X: the FALL contact hit happens first, then `World.solidObject` pushes X
    out along the shorter overlap, or squeezes him (the normal squeeze rules).
  - The cocoon falls into a pit and is lost. Layout rule: no cocoon is needed for the main path
    (P). Cocoons only make optional routes easier. When the record despawns, it comes back in HANG,
    so a player can try again.
  - The cocoon falls through enemies with no effect (P).

### Shared rules for the gimmicks

- Each gimmick class follows the shared object rules: the spawn band, the despawn, the reset on a
  death (`game/Spawner`, `docs/re/findings/engine.md`, "Spawning and despawning").
- Each gimmick works on any stage. It goes in `CommonEntityFactory` (P), so later redesigns can use
  it. Its art can change by stage (an animation set name per stage, P).
- No gimmick changes a value in `PlayerConst`.

## New and changed enemy behaviours

| enemy | change | source |
|---|---|---|
| Killer Moth | Make the ENTER variant (record `id` ≠ 0): it waits until its spawn point is on screen, waits a random time from {0, 8, 16, 32, 48, 64, 80, 96}, appears at one of 16 points just outside the view, flies to its home at 1.25 px/update, snaps when it is less than 3 px from home, then HOVER. Today it is a `TODO` | `docs/re/findings/enemies/killer-moth.md`, "ENTER" [certain] |
| Worm Spider | No change. New placement: ceiling nests (`id` 1) above silk strands | – |
| Caterpirade | No change. New placement: on safe islands in the bog; never on a path that ends at a leaf | – |
| Nightmare Insect | No change. Fewer: 5 in place of 14 at Normal, because it revives with buster and sabre and blocks the path. Each one is in a room that is large enough to dodge its hatchlings | – |
| Nightmare Virus | No change. The 3 snatchers stay next to Reploids 13, 14 and 7 | – |
| Hanging Cocoon on a Worm Spider nest (optional, P) | A Worm Spider nest that is inside a landed cocoon's solid box stays closed (it does not EMERGE) | new |

No new enemy type is proposed. The gimmicks give the new challenge; the X6 enemies stay.

## New tiles and art

All art is new and original. It goes in the format of the exports: a folder
`assets/sprites/enemies/<name>/` with `animations.json` (frames with sprite, ticks, flag;
`loop_to`; cell and origin) and one `anim-N.png` strip per animation, so that the existing
`AnimSet` code loads it. Sprites face left, as in the exports. Colours: a 16-colour palette per
sprite, in the greens, browns and pale yellows of the current stage.

| sprite set | animations (P) | size |
|---|---|---|
| `sinking-leaf` | rest (1 frame), dip on landing (2 frames), drop leaf rest (dry brown), shake (2 frames), fall (2 frames, turning) | 48 × 16 |
| `bloom-updraft` | closed bud, opening (4 frames), open (3-frame loop), closing (4 frames); pollen particle (4-frame loop, drawn up the column) | flower 32 × 32; particle 8 × 8 |
| `silk-reel` | reel spin (4-frame loop), the same turned (the loop in reverse), a hit flash; strand segment 16 × 4 (2 frames for the scroll) | reel 24 × 24 |
| `hanging-cocoon` | hang (2-frame sway), thread segment 8 × 16, cut (1 frame), fall, landed (1 frame, with a crack) | 32 × 32 |

Tiles. The map's art comes from one PNG (`DataPaths.tilesPng`, `<map>-tiles.png`), and the
collision tileset starts right after the art tiles. A new art tile at the end of the PNG thus
moves every collision gid. The plan:

- The redesign map gets its own copy of the tile sheet (`commander-yammark-redesign-tiles.png`
  and `.tsx`). The original sheet does not change.
- Map PR 1 adds 16 empty rows of 64 tiles to the copy (from 4305 to 5376 tiles, P), and moves the
  collision `firstgid` from 4306 to 5377, with a script, once. After that, art PRs paint into the
  empty slots and no gid moves again.
- New tiles for an artist (all 16 × 16, to match the stage's bark, leaf and root tiles):
  - bark walls and floors for the inside of the trunk (S2): a lighter, hollow-wood set with a
    floor edge, a wall edge, inside and outside corners, and a 2-tile knot hole for Worm Spider
    nests;
  - branch platforms for the canopy (S1), as thin as 16 px, with ends that taper;
  - bog tiles (S4b): mud floor tops and thorn tufts that draw over the existing spike cells (the
    collision stays 62 and 63);
  - silk anchor tiles: the points where a strand meets a branch (2 tiles, left and right);
  - pools for the marsh (S5): a water surface top (static; the engine has no tile animations) and
    a dark fill.
- The background layers (`art 2 background`, `art 1 decoration`) keep the current tiles.

## Build breakdown

Each PR is small and has its own tests. The order is the build order. "Sim" is `game/Sim` (a
headless world on an ASCII grid), "StageRun" is `stage/StageRun` (a headless world on a real stage
map), "smoke" is `stage/StageSmokeTest`. Every PR: `make test` passes; screenshots from automated
runs are checked by eye (CLAUDE.md, rule 5); each guess gets a `TODO` and a `docs/gaps.md` line.

| # | PR | acceptance criteria | tests |
|---|---|---|---|
| 1 | Redesign map scaffold | `commander-yammark-redesign.tmx` is a copy of the current map with its own tile sheet copy, the 16 empty tile rows and the moved collision `firstgid`. A new `StageDef` `yammark-redesign` uses it, with the same checkpoints, music and banks. It is not in the stage select; `make run STAGE=yammark-redesign` starts it. It plays the same as `yammark` | `StagesTest`: `byKey("yammark-redesign")`; a test that the collision grids of both maps are equal; smoke: add the key |
| 2 | `Player.addLift` and `BloomUpdraft` (G2) | The lift and the cycle follow G2. A hit opens a closed flower. The stage timer resets on a restart | Sim: the upward speed rises to 3.0 and not past it; a faster jump is not slowed; the float band near the top; no lift on the ground, in the Falcon dash, on a wall slide, in the hurt step; the cycle state at updates 0, 180, 210, 330; two flowers with `id` 0 and 18 are open in turn; a buster hit in CLOSED starts OPENING; a restart resets the phase |
| 3 | `SinkingLeaf` (G1) | Both types follow G1. X rides it with `World.carry` | Sim: the sink speed and the 48 px depth; WAIT then RISE; a landing during RISE sinks again; the drop leaf's 40 + 20 updates, its fall, its 180-update return and no return while X is in the home box; a rising leaf squeezes X under a low ceiling (the object moves into X, rule 4); a dash jump off a sinking leaf |
| 4 | `SilkReel` (G3) | The pull and the table of speeds in G3. The jump momentum. The turn on a hit | Sim (a row of value 45 cells): each row of the speed table; the fall at the strand end; the stop at a wall; the jump with and without a held direction; a hit turns the pull for 240 updates and a second hit does nothing; a hit on X while hanging drops him |
| 5 | `HangingCocoon` (G4) | The states in G4. The landed block is a solid | Sim: a sabre cut and a buster cut on the thread; a shot on the body is deflected; the fall contact damage; the landed block carries nothing and stops X; the block lands on X (rule 4); a despawn resets it to HANG |
| 6 | Killer Moth ENTER | The ENTER sheet rules. The `TODO` and the `docs/gaps.md` line go | Sim: no move while the spawn point is off screen; the start point is one of the 16; the speed 1.25; the snap under 3 px; then HOVER. Seeded `World.rng` |
| 7 | Tiles and sprites | The four sprite sets and the new tiles in the redesign tile sheet. No layout yet | `AnimSetTest`-style load test for each new set; screenshots of a test room |
| 8 | Layout S1 Canopy Walk | S1 as in this spec. The optional updraft to the capsule room | StageRun from checkpoint 0: X reaches the trunk drop; X reaches the capsule (a placed start where a scripted run cannot jump, rule 8); the light capsule and Reploids 0–2 spawn; smoke |
| 9 | Layout S2 Hollow Trunk | S2 as in this spec | StageRun: from the top of the trunk, X reaches the root hall zone (224, 1504) with the updrafts; the spike drop kills X with no updraft; Reploids 3–5 spawn; the camera does not show the next drop early (camera position checks); smoke |
| 10 | Layout S3 Root Hall | S3 as in this spec | StageRun from checkpoint 1: X reaches the fork; the leaves over the spikes hold X; smoke |
| 11 | Layout S4a Silk Canopy | S4a as in this spec, with the drops to the bog | StageRun: on the strands, X reaches the join; a fall from a strand lands in S4b and the camera follows (a fast fall past a limit change, rule 4); smoke |
| 12 | Layout S4b Thorn Bog | S4b as in this spec | StageRun: across the bog on drop leaves (placed starts per island); the ENTER moths spawn; the cocoon step; Reploids 8, 13, 14 and the snatchers; smoke |
| 13 | Layout S5 Bloom Marsh | S5 as in this spec; the teleporter crystal removed (if the owner agrees) | StageRun from checkpoint 3: X reaches gate 1; the reversible reel; Reploids 9–12; smoke |
| 14 | Swap in | On the owner's word: `yammark` uses the redesign map (or the stage select gets both); the reference docs get their rows (`docs/custom-changes.md`, `docs/gaps.md`) | `StagesTest`; smoke for `yammark`; a full scripted run with placed starts from checkpoint 0 to the boss gate |

PRs 2 to 6 have no order between them. PR 7 can start at any time. A layout PR needs PR 1, the PRs
of the gimmicks that it uses, and PR 7 for the art (a layout PR can use placeholder art and leave
a `TODO`).

For each layout PR, the person who builds it in Tiled works from the section text above. An agent
may make the records, the camera zones and the tests, and take screenshots, but the owner checks
the shape of the rooms by eye before the merge.

## Open questions for the owner

1. **Replace or add?** Does the redesign replace `yammark` at the end (PR 14), or do both stay in
   the stage select?
2. **Who builds the layouts in Tiled?** The owner, or an agent with the owner's review of the
   screenshots?
3. **The fork drop.** Is a fall from the Silk Canopy into the Thorn Bog (a route change, not a
   death) the right rule?
4. **The teleporter crystal.** Remove it (it does nothing now), or keep it as scenery?
5. **Leaf sides.** Should the leaves be full blocks (as the rocket platforms are, a custom change)
   or one-way from below? The engine has no one-way solid object now; a one-way leaf needs a new
   rule in `World.solidObject`.
6. **Silk slopes.** The bar code keeps X on one row (`barRow`), so the slanted bars 37–44 act as
   flat bars. Are flat strands enough, or should a later PR make sloped strands?
7. **The sabre on a strand.** X6 has no sabre in the bar hang. Keep that, or allow the air sabre on
   strands?
8. **Nightmare Insect count.** Is 5 (from 14) right? It is the stage's signature enemy.
9. **Items.** Should the root hall get a health capsule when an item PR adds main type 47?
10. **User levels.** Should the gimmicks and a Yammark (jungle) theme go into the user-levels
    catalog later, so that users can build with them?
11. **Sounds.** The gimmicks need sounds (a leaf landing, a flower opening, a reel, a cut). Use
    sounds from the existing banks (for example the Caterpirade or the boss gate sounds), or new
    sounds?
