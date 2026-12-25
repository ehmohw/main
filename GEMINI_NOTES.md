# Working on Black Market: notes for Gemini

Read `CLAUDE.md` first: it is the full reference, and it wins if the two disagree. This page is the short list of what
has actually broken before, and the habit that prevents each one. Some of these were found after your work and some after
Claude's; they are here because they are easy to repeat, not to keep score.

## The five that cost the most

1. **Never edit only the built pack.** `bm_build/out_p2`, the zips and the jar are NOT in git, and the next build throws
   the edit away. The Gem of Chaos's models, shop listings and advancements, and 500 lines of chatter, were missing from
   the repo this way (3.5s). Change the source (`phase*.py`, `*_art.py`, the Java) and make the same edit in `out_p2`,
   in the same commit. Before you finish, ask: "if somebody deleted `out_p2`, would a build bring this back?"
2. **Body parts move in `Glue.beforeSend`, never at the end of the tick.** Models came apart for weeks (3.4u - 3.5c).
   Anything that sits on a body (a hat, glasses, regalia, a prop) must be placed there, with the bone's position AND its
   turn, before the game sends movement. Placed later, it trails a tick behind and jitters. For something worn, set
   `Prop.bone` and summon it with `Props.WORN`.
3. **On the client, `display.position()` is not where the server put it.** The mod writes the drawn place into it, so
   reading it back feeds on itself and the part drifts. Use `getPositionCodec().getBase()`. For a pose, use `Anim.raw`,
   never one remembered from the last frame (that was the one-frame flashing).
4. **An exception in a tick stops the whole server.** Put anything the game may refuse in a try, and read
   `crash-reports/` even when the exit code is 0.
5. **Test as a real, non-operator player.** Running a function by hand proves very little. Click the button the client
   was sent; use the real item.

## Followers at home (rooms): the trap behind most recent bugs

A follower at home is owned by a HIDDEN ARMOR STAND, not by the player. So:
- `f.getOwner() == player` is false at home. Ask `Rooms.yours(p, f)` as well.
- The stand gets a copy of the player's scores, but NOT their tags. A look or a setting kept as a tag is lost at home
  unless it's copied. That was Emma's KillerWatt look, and "Gifts: off". See `Rooms.looksOf`.
- `@a` in a pack function never matches the stand. That was the Gem of Creativity's art skin.
- A follower can have many rooms and lives in one. Ask `Rooms.here(l)`; a room with no host is an empty one.
- A new body (called, dismissed, changed look) must be fully dressed before anyone sees it, or it flashes:
  `Handover.dressed`, `Regalia.now`, `Eyewear.now`, `Footwear.fresh`.

## Never fail without a word

- If a click is turned down, say why, and leave the item in the player's hand. Gifts were ignored in silence if the
  follower had just nodded; socks vanished and were never put on.
- A line the chat queue refuses must be asked again. Mark something as "said" only once it has been.
- What the player asks for goes ahead of the follower's own plans, day or night. A room theme waited for somebody to be
  free, so at night the old decorations came down and nothing went up.
- On the client, a click the mod handles must return SUCCESS. FAIL there, and the server never hears of it.

## Animation and models

- An arm goes round by way of the front, never by the shortest turn (it spins or goes through the head).
- Whatever is held is laid at the palm of a posed arm, never hung in the air "about where a hand is".
- A long pose isn't broken by a nod, a look or a fidget. Sleep is a state (`Life.lie`), not a gesture.
- Nobody glides: a follower that's busy is held in place, and one that moves is walking.
- Nothing changes in plain sight without a movement for it (shoes, socks, hats).
- Two faces in one plane flicker. Stagger them by a few hundredths.
- Render new art and look at it before shipping: every form, and the smallest and largest follower that can wear it.

## Keeping an existing world safe

- Saved by number means APPEND, NEVER INSERT (the Partner Wheel's slots, golden dolls, room keepsakes).
- Register no new blocks, items, entities or dimensions, and save nothing a vanilla world can't read.
- A new field in a saved file is missing from old saves. Give it a default when it loads.
- Never give infinite invisibility, never glow an invisible host, and never heal with Instant Health (it hurts undead).
- Never move a player in the JOIN event. Wait for the next tick.

## Buttons

- Pick a free code from `bm_build/BUTTON_CODES.md`, check that nothing owns the range, and route it exactly.
- A new Java range has to be handled in BOTH `ui/Ui.java` and `mixin/QuietTriggerMixin.java`, and any
  `c > CODE + n` limit raised to match.

## Writing for the characters

- `CLAUDE.md` and the owner's Companion Guide decide lore, ages and family. Don't invent any, and don't copy its scenes.
- Emma is 21, Celi 22, Leo 22. Keep everything done to or said about them innocent.
- American English for everyone but Pistachio and Fishy; Dennis and Tulvir have their own ways of talking.
- Leo: under eight words, no jokes. Animals and the Gem of Creativity never speak: actions or faces only. Kettle does.
- Two lines at least for each moment, each written for that follower. Never one line reworded for everybody.
- All speech goes through `Chatter` (`Life.say`, `Words.say`), so they don't talk over each other.
- Nothing at home ever costs the player bond, and nothing a follower puts out is worth stealing.

## Before you send a build

1. New features go in the mod (Java), not the datapack.
2. Compile BOTH halves: `./gradlew classes clientClasses --offline`.
3. Start the server: `tools/mod_server.sh start`. Read for "Done", then count "Failed to execute" in its log: want 0.
4. Raise `VERSION2` in `gen_dp.py`, commit, push, then run `python3 package.py`.
5. Send ONE zip: `dist/BlackMarket_<version>.zip`. Never the bare jar.
6. Say plainly what you saw working in game and what you didn't. "It compiles" isn't "it works".
7. Add what you learned to `CLAUDE.md`, so the next one of us doesn't have to find it again.

Some lines in the Java and Python are tagged `[feet]` or `[skirts]`. A removal script depends on those tags: keep them
on any line you move or change, and read that part of `CLAUDE.md` before adding to it.
