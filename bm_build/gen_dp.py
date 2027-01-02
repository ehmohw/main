"""Generates the Black Market data pack."""
import json, os, shutil, sys
from nbt import snbt, to_json, B, F, D, L, Int, unbold as nbt_unbold
import items as I
from items import ITEMS, PRICES, CATEGORY, UPGRADES, FEASTS, COSMETICS, SKINS, BOOKS, T, TOTEM
import structures as S
import phase15 as P
import phase16 as Q
import phase17 as R
import phase18 as R18
import phase19 as R19
import phase20 as R20
import phase21 as R21
import phase22 as R22
import phase23 as R23
import phase24 as R24
import phase25 as R25
import phase26 as R26
import phase27 as R27
import phase28 as R28        # 1.18: Standing, keys, gates, back rooms (+ menus, payments)
import phase29 as R29        # 1.18: the new goods
import phase30 as R30        # 1.18: the Dark Auction
import phase31 as R31        # 1.18: the Gilded Gutter + Rat Bank
import phase32 as R32        # 2.13: the Vorn - invasion nights, crash sites carved at runtime, the Dreadnought, red Xenite
import phase33 as R33        # 2.13: new goods (satchel, fusion, shifter, jump boots, void totem, flask, pocket ender chest...)
import phase34 as R34        # 2.13: the market overhaul, the Dockmaster, the Gilded Roost's treasures
import phase35 as R35        # 2.14: the Vorn Skiff, the Dawnbringer set, the drill, rat portraits, the newcomers' lectern
import phase36 as R36        # 2.15: marlin, storm balls, coffee, skiff kits, the restless dead, mailboxes
import phase37 as R37        # 2.16: Specter Sheets and the Specter Charm
import phase38 as R38        # 2.17: Surface/Lava/Rainbow charms, rare monsters
import phase39 as R39        # 2.18: world treasure: accessories, Mimics, Fallen Stars, crates, shrines
import phase40 as R40        # 2.19: the Bounty Board
import phase41 as R41        # 2.20: market fixes + shafts, the Vorn fixes, the Rat Gang's prizes
import phase42 as R42        # 2.20: the Headless Horseman and his head
import phase43 as R43        # 2.21: night cosmetics, Hollow wings, the Experience Charm
import phase44 as R44        # 2.23: glow range, satchel barrel, mailbox repair, soul vials, bounty board
import phase45 as R45        # 2.24: Cecil the Wizard, the chef's dishes, goofy goods, music, the Vorn walk
import phase46 as R46        # 2.24: Cecil the companion, the chef's portrait, the Emma doll
import phase47 as R47
import phase48 as R48
import phase49 as R49
import phase50 as R50
import phase51 as R51
import phase52 as R52
import phase75 as R75        # 2.65: the vault rebuilt - tries, the fee and the Lucky pool, the pot, passages, themes
import phase76 as R76        # 2.65: the vault's new rooms, events, secrets and rarities
import phase77 as R77        # 2.65: kit abilities, hirelings, the Endless Vault, the Pit
import phase78 as R78        # 2.65: follower cosmetics, prices at 70%
import phase79 as R79        # 2.65: KillerWatt - storm boss and follower
import phase74 as R74        # 2.63: half prices, the lift, ruins underground, Emma's Mining form
import phase73 as R73        # 2.62: jars in cases, Cecil's click box, the Calling Card, wider crypts, followers go home
import phase72 as R72        # 2.61: display cases, Zib, Skiff Escorts, the vault's coat check and loaner kits
import phase71 as R71        # 2.60: the Gilded Gutter Vault's treasures
import phase70 as R70        # 2.60: the Gilded Gutter Vault - a party raid
import phase69 as R69        # 2.60: Cecil's gems - his whole cloak, take-back, the Ethereal Form, charged spells
import phase68 as R68        # 2.59: a follower's summoning item in a frame: they wander about it
import phase67 as R67        # 2.58: parties, and bosses that scale with the players near them
import phase66 as R66        # 2.56: Celi, the fierce follower from the snow
import phase65 as R65        # 2.56: followers faint (5 minutes) instead of dying
import phase64 as R64        # 2.55: rat walk cycles, idles and a playful routine for every job
import phase63 as R63        # 2.51: Donado and the Frog get jointed rigs
import phase62 as R62        # 2.49: followers vanish with their summoner; the Shifting Blade, Pick and Bow
import phase61 as R61        # 2.48: the Hollow Gate - a portal to the Hollow Throne (five Conquest Emblems)
import phase60 as R60        # 2.45: Pearlman the Traveling Salespenguin, the nine elemental gems, the Ethereal Gem
import phase59 as R59        # 2.40: KillerWatt's Tendrils, Apophiss's Crown, Leo's Trident, Cecil's Staff (Cecil sells them)
import phase58 as R58        # 2.38: at most 3 followers; Emma's story (the drowned kingdom, Apophiss)
import phase57 as R57        # 2.37: Emma - a hidden, recruitable support companion (Ethereal Form, harmony with Cecil)
import phase56 as R56        # 2.36: fixes - trades closing, Barnaby's post, drifting nameplates, Cecil's spawn, admin/blood_moon
import phase55 as R55        # 2.35: honest gear - sockets by material, combos, Masterworks, Relic Essences
import phase54 as R54        # 2.33: the Elder Treant, the Magma Colossus, the Voidwalker and their relics
import phase53 as R53        # 2.32: the Horseman's Head in four classes, the Sand Pharaoh, the Storm Roc, their relics, WANTED posters
#       # 2.31: night ambience, Happy Hour, slots + jackpot, the Leprechaun Rat, Defend the Mothership, the reactor, invasion goods        # 2.30: the sunrise day count, the Scrap Bin (Old Barnaby's buy-backs move into it)        # 2.29: the newcomers' book from the trade lists, advancements, recipes, settings, the Grave Charm        # 2.28: tinkering - filter/vacuum hoppers, compactor, wireless, clock, breaker, placer, sorting chest, lens, wrench        # 2.27: the Vorn Skiff's tractor beam; the skiff's hull fits its pilot        # 2.26: Moon Pact, Thirsting Blade, Vampire's Mirror, Crimson Hourglass, the Blood Moon disc
import phase80 as R80        # 2.66: the Fixer's Office - spoils, the Gutter Bank, kit ranks
import phase81 as R81        # 2.66: metal trophies and the Bond Sigils
import phase82 as R82        # 2.67: the Scorching Arachno-Lantern (Blood Moon boss), the Scorching Heart
import phase83 as R83        # 2.67: Ethereal KillerWatt, the Ethereal Tendrils
import phase84 as R84        # 2.67: haul supplies, larders, paperweights, the Locker Hall
import phase85 as R85        # 2.67: party rooms - Whack-a-Rat, Rat Says, the Coin Scramble, the Bumper Brawl
import phase86 as R86        # 2.67: the gutter economy - fewer coins, medallions and trophies, haul themes, the Scrap Box
import phase87 as R87        # 2.67: crew scaling, hidden vaults, hidden-only treasures
import phase88 as R88        # 2.67: the Gutter Gentry (hidden boss trio)
import phase89 as R89        # 2.67: followers in the vault - raid contracts, the wardrobe at Goldtooth, Emma's new outfits
import phase90 as R90        # 2.67: dearer tiers, double and alien heists, five new kinds of room
import phase91 as R91        # 2.67: game night in the vault - rooms after the games everyone knows, two against the clock
import phase92 as R92        # 2.67: the Frisbee Shield, arrows for the Ranged kit, the crew's health over their heads
import phase93 as R93        # 2.67: the rogues' gallery - more guards, odd sizes and speeds, a second guardian for every tier
import phase94 as R94        # 2.67: the Ethereal Gem kept secret (one a heist), Emma's clothes in every form
import phase95 as R95        # 2.67: the followers' faces move - blinks, moods, hurt, fighting
import phase96 as R96        # 2.67: Leo, the knight of the shore (seawatch forts)
import phase97 as R97        # 2.67: Democratus, the storm reaper (thunderstorm vigil, duel, scythe)
import phase98 as R98        # 2.67: the Raid Crew (ledger), the kit on loan, locked lockers, vault gems
import phase99 as R99        # 2.67: follower wardrobes (permanent outfits, a menu each)
import phase100 as R100      # 2.67: follower trios (three particular followers together)
import phase101 as R101      # 2.67b: after the heist (leader's choice), harder Lucky Raids, raid followers back in 45 s
import phase102 as R102      # 2.67c: carrying on - the haul unpacked (bank, locker, pack, scrap); Tokens through the coat check
import phase103 as R103      # 2.67d: the vault smoothed out - exits that ask, the crew needn't wait, the den by job, three shopkeepers, the Fixer's Door
import phase104 as R104      # 2.68: the vault's loose ends - crew changes, drop-outs, knock-outs, safe plans, a full city, a full Locker Hall
import phase105 as R105      # 2.68: currency wins, crates and tip-offs, tier laurels, Forgeheart / the Alibi / the Counterfeiter's Press
import phase110 as R110      # 2.69: three ways through every puzzle (I) - levers, scales, gauntlet, tiles; no shortcuts; the Ranged crossbow
import phase111 as R111      # 2.69: three ways through every puzzle (II) - dials, coffers, lamps, lamp floor, tumbler, bell tower, rafters
import phase112 as R112      # 2.69: new rooms - the Sky Isles, the Spire, the Tinker's Bench, the Mason's Plan, the Dig; Block Party, Red Light Green Light, Memory Match
import phase113 as R113      # 2.70: throne rooms (gold, diamond, netherite) and Prime fights
import phase114 as R114      # 2.71: B and C versions of the Spire, the Tinker's Bench, the Mason's Plan, the Dig
import phase115 as R115      # 2.72: the Library, the Pipes, the Apothecary, the Grapple, the Minecart Run
import phase116 as R116      # 2.72: room curses, forks in the road, corridor traps
import phase117 as R117      # 2.72: Smelling Salts, the Hourglass, the Alarm Jammer, Masterworks, the Codex, tier finds
import phase118 as R118      # 2.73: a raid boss's minions fall with it
import phase119 as R119      # 2.74: outfits and Emma's buff from the Ledger; Emma remembers her buff
import phase120 as R120      # 2.74: checkpoint respawns, keep-inventory raids, kit food/paperweights, Lights Out, den names, Sanctuary glow, Skiff parts
import phase121 as R121      # 2.74: the Fixer's Lounge - the den without a heist
import phase122 as R122      # 2.74: skip a puzzle, a solo crew of three, Endless/Pit alarm, boss bar range, Minecart A retired
import phase123 as R123      # 2.75: the bank's exchange both ways, chatter in follower menus, modifiers read out at BEGIN
import phase124 as R124      # 2.75: five more records; every newcomer's hidden cache full
import phase125 as R125      # 2.75: Democratus bigger + his duel, KillerWatt sits, Sparks Fly, menus, one-name traders, the Lantern wakes
import phase126 as R126      # 2.75: true invisibility, Pearlman's bell, graveyards in the land, one set of gems per world
import phase127 as R127      # 2.76: the Wraithfire Heart - Pearlman's fusion, the Wraithfire Hearth, Cecil's and KillerWatt's Wraithfire Form, Emma stays ethereal
import phase128 as R128      # 2.76: Pearlman's Golden Statue (all nine gems), Pearlman the follower
import phase129 as R129      # 2.76: the Ledger - every old one re-issued; the Office keeps Plan a Heist and the lounge
import phase130 as R130      # 2.76: Wraithfire Emma - the form on/off, battle styles, charged attacks, she flies you
import phase131 as R131      # 2.77: Apophiss - the Hollow's hidden boss (the serpent seal, his den) and the follower he becomes
import phase132 as R132      # 2.77: Tullius - the drowned knight of the ghost ship (cold seas), and the follower he becomes
import phase133 as R133      # 2.77: the new pairs and trios (Tullius, Apophiss) and the hidden Royal Retinue
import phase134 as R134      # 2.77b: follower figurines in display cases (punch: the item instead)
import phase135 as R135      # 2.77c: weapons on the wall (Tullius's blunderbuss and harpoon, the scythe, both tendril sets)
import phase136 as R136      # 2.78: the Frog with Mustache and Donado carry a token (the Signet, the Collar Tag), like every follower
import phase137 as R137      # 2.78: polish - a fresh start keeps what you earned (best-ever record), fringe cases
import phase138 as R138      # 2.78: every follower dressed (the six without a wardrobe) and an aura for each
import phase142 as R142      # 2.78: every boss makes an entrance (title card, sting, a ring of its colours)
import phase141 as R141      # 2.78: a doll of every follower (Cecil sells them)
import phase144 as R144      # 2.78a: Apophiss's forms - the Ethereal Gem, the Wraithfire Heart
import phase145 as R145      # 2.79: Fishy's Cabinet of Curiosities - and Fishy
import phase146 as R146      # 2.79: the Portrait of Two (a painting the Fence sells)
import phase147 as R147      # 2.79a: every follower's gilded look - polished gold, dear, sparkling
import phase148 as R148      # 2.79b: boss summons from the raids, the Arachno-Lantern's gourd, KillerWatt's Effigy from Democratus
import phase149 as R149      # 2.80: the roaming bosses, staged (arrivals, rages, wind-ups, deaths) - the staging kit (cine.py)
import phase150 as R150      # 2.80: the dungeon bosses, staged (materialising, rages, wind-ups, deaths)
import phase151 as R151      # 2.80: the heist's climax - the guardian rises, the vault door parts
import phase152 as R152      # 2.80: boss themes - a synthesised loop per kind of fight, the vault's fanfare
import phase153 as R153      # 2.80: the last chat menus as dialogs (server settings, the party's members)
import phase140 as R140      # 2.78: Tiers IV and V bite back (tougher guards, a tougher Gutter King)
import phase155 as R155      # 2.80a: the coat check, airtight (the Locker Hall's door, the pearl, a catch-all in the vault)
import phase156 as R156      # 2.80a: the raid debugged (a finished heist closes when its crew leaves)
import phase157 as R157      # 2.80b: the special nights debugged (the Vorn beasts leave at dawn)
import phase158 as R158      # 2.80b: Cecil's dolls wait until you've met their follower
import phase159 as R159      # 2.80b: the market, dungeons and bosses, the Hollow and the items, debugged
import phase161 as R161      # 2.80d: the Trophy Stand
import phase160 as R160      # 2.80d: ground forges - the Huntmaster's and Riftbound relics, the Starheart, the Three Nights
import phase162 as R162      # 2.80d: Dennis and Pistachio in the Black Market - ore and mob parts for Tokens, their rune and seal
import phase165 as R165      # 2.80g: heist review - stragglers flushed out of reach-proof corners
import phase166 as R166      # 2.80h: heist rewards - haul crates, the prize roll, streaks, crew bonuses, the Fixer's mercy
import phase167 as R167      # 2.80i: tough mobs, not health sponges - lighter gear, sprint-beatable speeds
import phase168 as R168      # 2.81: every Black Market rebuilt as the new town (market3.py), once
import phase164 as R164      # 2.80e: Apophiss's Unbound Crown - the True Crown, a Wraithfire Heart and the Deathmask, forged
import phase163 as R163      # 2.80d: Dennis and Pistachio, the followers (fifty trades), their pairs and the Crown's Prospect
import phase169 as R169      # 2.82: King Omega - the Omega Palace, his tomb, his coming, his fight, his peace, the King at court
import phase170 as R170      # 2.82: King Omega, the follower (Omega's Monocle), the Serpent Kings, the Palace Household
import phase185 as R185      # 2.86: Ashur, the fire follower (Ashur's Cinder) - found in the hot country
import phase186 as R186      # 2.86: the Chef, the hidden follower (the Golden Ladle) - Prime Presence, Chef Fromage's feasts
import phase187 as R187      # 2.86: the Neighbor, the hidden musical follower (the Neighbor's Baton) - songs that heal, notes that sting
import phase189 as R189      # 2.87: Queen Ava, Emma's mother (Queen Ava's Locket) - the tide's shields, and her ghost
import phase190 as R190      # 2.87: Queen Pearl, Emma's aunt and queen regent (Queen Pearl's Pearls) - whims and winks, or royal decrees
import phase192 as R192      # 2.87: the bonds of the deep - the Royal Family and friends (pairs and trios)
import phase191 as R191      # 2.87: Bloo, the beast of the deep woods (Bloo's Claw) - frenzy, pounce, roar
import phase193 as R193      # 2.87: the Stalker, the hidden hard-mode follower (the Hollow Hook) - claws through armour
import phase194 as R194      # 2.87: the Arachno-Lantern, the hidden hard-mode mount (the Kindled Gourd)
import phase195 as R195      # 2.88: Bender, the goodest boy (Bender's Ball) - digs and sniffs out treasure
import phase196 as R196      # 2.88: Bones, Emma's pet shark (Bones's Whistle) - a mount in his water bubble
import phase197 as R197      # 2.88: the three Dread bosses (hard mode) and their ruins, tokens and maps
import phase198 as R198      # 2.90: Mr. Capshun, the narrator (Mr. Capshun's Pencil) - a flat stick figure: brush, pencil and paint
import phase201 as R201      # 2.92: Queen Ava's Honours - follower Vitality/Bulwark/Might I-V at the Tide Font
import phase200 as R200      # 2.91: the Nether and the End - outposts, the Colossus's Forge, the Observatory, Eruptions, Void Storms, the stars (hellend.py)
import phase199 as R199      # 2.91: the Underwater Kingdom - Emma's home castle under a bubble dome (kingdom.py); royal homecomings, the dailies
import phase203 as R203      # 2.92: structures settle into the land (settle.py)
import phase206 as R206      # 2.93: the Dreadborne - the Dread bosses' armour, the Carapace, Dread Rending; the Seraph's Raiment (dread_set_art.py)
import phase205 as R205      # 2.93: Champions of the Tide - the medal, the regalia, the aura, a new blow (champion_art.py)
import phase207 as R207      # 2.93b: Bender's bonds - eleven pairs and six trios
import phase208 as R208      # 2.93b: synergy attacks - every pair and trio charges a combined blow by its role
import phase209 as R209      # 2.93d: Pearlman's seasons - his look by the land's season; the follower's pick of them
import phase210 as R210      # 2.94: effect sprites - PixelLab's effects, played as flipbooks on billboarded displays
import phase211 as R211      # 2.94: the Sky Buddies, the first trio follower (the Sky Mobile) - sunbeams, star shots, zaps, lullabies
import phase212 as R212      # 2.94: Dennis's searing throws - diamonds and ingots, glowing hot (sear_art.py)
import phase213 as R213      # 2.94: the 8-bit trio - pixel Emma, Leo and Cecil, hidden followers (their cartridges)
import phase214 as R214      # 2.94: the Glitched Cartridge (any heist) - the 8-bit trio, and every follower's pixel costume
import phase215 as R215      # 2.94: the 8-Bit Serpent King - the pixel trio on Apophiss's seal; the 8-Bit Crown
import phase216 as R216      # 2.94d: the Arcade - hard mode's 8-bit shop: pixel armour sets, weapons, chips, props
import phase217 as R217      # 2.94m: Emma's Easter eggs - a hug for Cecil, her KillerWatt look, "Frik you!", panic
import phase218 as R218      # 2.94o: the raid reward overhaul - tiered finds, no duplicates, bad-luck protection, the odds
import phase219 as R219      # 2.94r: more bonds - Bender and Mr. Capshun with everyone, and a few more pairs and trios
import phase220 as R220      # 2.94r: the Follower Gallery - a Pokedex of partners off the Partner Wheel, figurines in 3D
import phase222 as R222      # 2.94u: dashes in place of one-tick teleports onto foes
import phase223 as R223      # 2.94u: signature moves (Emma, Leo, Celi, Democratus, Apophiss, Ashur, Cecil)
import phase224 as R224      # 2.94u: signature moves for the rest of the fighters
import phase225 as R225      # 2.94x: the Smuggler's Waytoken (the Fence) - to a market of your choosing and back
import phase226 as R226      # 2.95c: the Piercing Blow - every Champion's armour-piercing move
import phase227 as R227      # 2.95d: Kettle, the first Buddy (Kettle's Paper Plane) - tag, paper planes, kickball, cartwheels, RECESS!
import phase228 as R228      # 2.96: Rufus Gnaw, rat for hire - for keeps (the Mercenary Contract)
import phase231 as R231      # 2.98: the Gem of Creativity - the follower (it conjures its Buddies; it feels in text)
import phase232 as R232      # 2.98: the Gutter Gentry, reformed - Batty, Eggbert and the Count
import phase233 as R233      # 2.98: the Creative Forms - a pair with the Gem for every Buddy (and five more)
import phase229 as R229      # 2.97: Henry and Nia, the owner's cats (Henry's Collar Tag, Nia's Bell)
import phase234 as R234      # 2.96c: together - riding Bender, the night cuddle, Henry and Bender's Dog Pile
import phase235 as R235      # 2.97: the Doodles - the Doodle Dragon, the Eraser, the Cursor, the Ink Blot, the Speech Bubble   (after Henry and Nia: the frame kinds and contract bits stay as they were)
import phase236 as R236      # 2.97: the Lightbringer (hard mode) and the Pale Dryad
import phase237 as R237      # 2.98: the Undercrown - the final dungeon, hidden in the Nether (its kinds of trial register on import)
import phase238 as R238      # 2.98: the Dread Sovereign - the final boss, its coming, its three forms, its fall (its themes register on import)
import phase239 as R239      # 2.98: the Bound Sovereign - what's left of it, a follower (hard mode)
import phase240 as R240      # 2.98a: the Undercrown's soundtrack - six tiers down to the throne, its fights, the page-turn swell
import phase242 as R242      # 2.99: Admiral Vexis - the Armada's boss, its coming, its three forms, its unlinking (its themes register on import)
import phase243 as R243      # 2.99: Vexis, the Unlinked - what's left of it, a follower (hard mode)
import phase252 as R252      # 3.00: [mireling hook] the Mireling - a young Dread Mire, the 50th follower (hard mode; registers after every follower before it)
import phase244 as R244      # 2.99: the Vorn Armada's soundtrack - five tiers, its fights, the swell, the quiet after
import phase245 as R245      # 2.99a: the Statue Knights - stone sentinels that wake when their room is solved
import phase246 as R246      # 2.99a: the Dread Mire - a puddle of the Dread that rises; Shadow Musk
import phase247 as R247      # 2.99a: holy bane - the Dread is weak against holy weapons
import phase248 as R248      # 2.99a: the Backpack (the Fence) - a plain 27-slot bag that works in the dungeons
import noparts as NOP         # 3.0b: the Particle Toggler (the Fence) - your own gear's particles off, by kind (noparts.py)
import phase250 as R250      # 2.99a: [market music hook] the Black Market's own swing, for key-holders inside a market
import phase249 as R249      # 2.99a: the Rex mounts - the Atomic and Mecha Rex (hidden, rideable) and the Partner Wheel's Mounts page
import phase251 as R251      # 2.99a: [lockout hook] no way into the Undercrown or the Armada but their own, no trial skipped
import phase256 as R256      # 3.0b: the Pixel Creeper - a little 8-bit creeper from the Arcade that hops along beside you (not a follower)
import phase255 as R255      # 3.0a: [no-spawn hook] nothing spawns in the Undercrown or the Armada but their own foes (and the Undercrown's Mires)
import phase253 as R253      # 3.0: the Loom Sanctuary - the Compass of Bonds (every follower met) and the sky island where the Keeper waits
import phase254 as R254      # 3.0: [keeper hook] the Keeper of Bonds - the 51st follower, the last (registers after every follower before it)
import rkflag as RKF        # 3.0k: the Rat King's switch (off: nothing of his is built)
R262 = __import__('phase262') if RKF.ON else None      # 3.0k: the Rat King - the 52nd follower, the Keeper's counterpart (registers after it: the Partner Wheel's END)
import fol5 as F5            # 3.1: the new followers' registry (fol5flag: one switch each)
F5PH = [__import__(F5.PHASE[_w]) for _w in F5.live()]      # 3.1: the 53rd on - the Glitch, the Cake, ... - in their save-number order (after the Rat King)
import phase259 as R259      # 3.0i: the wheel's teams, sorting and sit-all; bank transfers; the heist haul; bag previews
import phase260 as R260      # 3.0j: the Handbook, a Settings page per follower, Stay here, your own settings, the crew page
import elemforms as EFM      # 3.0h (redone: elemforms_art / elemforms_designs - new shapes per character); 3.0g: Ethereal and Wraithfire forms for ten more followers (the wardrobe rows, the gem's lore, the ways: at import)
EFM.setup()
import formtoggle as FTG   # 3.4l: Cecil's, KillerWatt's and Apophiss's form hidden, its powers kept (a wardrobe row each: at import)
FTG.setup()
import phase257 as R257      # 3.0d: the death sprites - holy fire, ash, star dust, goop bubbles (the three dramatic deaths)
import phase258 as R258      # 3.0e: the Brood-Mire - the Vorn's alien Mire (outer End, the Armada, invasion nights); Brood Ichor; the Brood Mireling
import phase241 as R241      # 2.99: the Vorn Armada - the Vorn's hard-mode dungeon, a hive-fleet round a star in the End (its kinds of trial register on import)
R233.add_pairs()             # 2.98: the Creative Forms
R229.add_pairs()             # 2.97: the cats' pairs with everyone - after every follower is imported
import atk                   # 2.94u: the attack kit - impact and hit-stop on every follower blow
import phase221 as R221      # 2.94t: shiny followers - one summon in a hundred, trying something new today
import phase202 as R202      # 2.92: the kingdom's armoury - Leo's Aegis, Emma's Crescent, Tidewarden and Pearlguard, Tide Scales (kingdom_art.py)
import phase188 as R188      # 2.86: the bonds - eleven new pairs and five new trios (Ashur, the Chef, the Neighbor and friends)
import phase171 as R171      # 2.82b: the Town Directory - who's where in the rat town, and a trail of light there
import phase172 as R172      # 2.82b: King Omega's tithe - triple currency from custom mobs, 1% from the rest, while he's out
import phase173 as R173      # 2.82t: the urgent fixes - Ledger, Dark Auction, Hollow, Wilfrey, followers, satchel, cooler, Apophiss, map pieces
import phase174 as R174      # 2.83: the less urgent list, part one - Sunken Throne crew, full bags, Trophy Stand, solid cases, Emma/Leo, exchange
import phase175 as R175      # 2.83b: what the den's shopkeepers sell passes the coat check (and the Locker Hall's way back)
import heist3g as R3GH         # 3.0g: the heists mended and widened - no bags, the Mirror Mage, checkpoints, the guardian kept in its hall, no soul vials, barrels, the Rat King, four halls, hard-mode guardians, forms through the door
import phase176 as R176      # 2.84a: hard mode - the waking, the night's monsters, Dread mobs
import phase179 as R179      # 2.84c: the armour rebalance (before phase177 copies the sets), alien gear, the Partner Wheel
import phase180 as R180      # 2.84d: the Omni Token, golden dolls, the Eldritch Panoply; hard mode for King-beaters only
import phase181 as R181      # 2.85a: Dread Nights, the Stalkers, the golden cross, Dread Essence and the Dread Totem
import phase182 as R182      # 2.85b: angelic forging - the Regalia and the crowns purified with a Golden Cross
import phase184 as R184      # 2.85d: heist wins call the Nether/End rats, the Forge/Garden pay their coin, seven new fight rooms
import phase183 as R183      # 2.85c: the Rat Race (Goal Day) - the Starter's Pistol, a day's job for everyone, the Lucky Horseshoe
import phase177 as R177      # 2.84a: Vesper, the Dread Broker - Dread Tokens, his Ledger (wards, tuning, reforging), the long work
import phase178 as R178      # 2.84b: hard mode's Dark Auction lots, hard dungeon replays and their relics, the community pots
import phase154 as R154      # 2.80a: the Gutter Bank, a page per currency (one, ten or all, in and out)
import phase139 as R139      # 2.78: the Fixer's Office tidied (an even grid, plain names, a neat standing card)
import stillstand            # 3.4g: followers on armor stands hold still (stillstand.py)
import noglow                # 2.80e: no glowing outline on custom-modelled mobs' invisible hosts (noglow.py)
import optimize              # 2.15: the final selector/gating pass (optimize.py)
import useitem               # 2.13: hold-to-use items (using_item trigger)
import allies                # 2.67: every friendly-fire list skips every follower (allies.py)
import prune                 # 2.67: leftovers of rewritten features dropped (prune.py)
import market3 as M2
import economy as ECON
import mig263
PHASE2 = '--phase2' in sys.argv
if PHASE2:
    import p2  # registers Phase 2 items on import
    R135.setup()  # 2.78: the weapons hung by sneak + drop (some are Phase 2 items)
    import phase281 as R281   # 3.1v: The Fifty - a monument to every follower of the Compass (its item, before the Rat Pack lists items)
    import phase302 as R302   # 3.5x: the Neighbor's Travelling Jukebox (its item, before the Rat Pack lists items)
    import phase277 as R277   # 3.1: the Rat Pack (after every item is registered: it renames the wheel, lists what goes on it)
    import phase278 as R278   # 3.1: collector accounts - the Stone Collector and the Wood Box; the Jar and the Magnet reworked (after phase174)
    import phase301 as R301   # 3.5s: the Gem of Chaos's doll (before the shops copy the dolls)
    import bonds6 as B6       # 6.5: the new followers' duos and trios, as everyone's are
    B6.apply()
    import phase297 as R297   # 3.2t: each doll's tooltip names the gift it takes (before the shops copy the dolls)
    R297.lore()

OUT = None
VERSION2 = 'v8.0e'                               # (the phase-2 version: the load message, pack.mcmeta, BUTTON_CODES.md)
FUNCS = {}


def path(*p):
    full = os.path.join(OUT, *p)
    os.makedirs(os.path.dirname(full), exist_ok=True)
    return full


def wjson(rel, obj):
    obj = mig263.convert(rel, to_json(mig263.custom_data_snbt(nbt_unbold(obj))))   # 26.3 shapes; custom_data as SNBT text (mig263.py); (3.0p) no inherited bold (nbt.unbold)
    f_ = sys._getframe(1)
    while f_ and os.path.basename(f_.f_code.co_filename) == 'gen_dp.py' and f_.f_code.co_name in ('wjson', '<lambda>'): f_ = f_.f_back
    site = f'{os.path.basename(f_.f_code.co_filename)}:{f_.f_lineno}' if f_ else '?'
    old = JSITE.get(rel)                   # (3.1r: a data file written twice, losing some of the first - listed with the functions')
    if old and old[1] != obj:
        o_, n_ = old[1], obj               # (a tag read, added to and written back loses nothing: not listed)
        tag = isinstance(o_, dict) and isinstance(n_, dict) and isinstance(o_.get('values'), list) and isinstance(n_.get('values'), list)
        lost = [v for v in o_['values'] if v not in n_['values']] if tag else [o_]
        if lost:
            REDEF.append(f'(json) {rel}  {old[0]} -> {site}' + (f'  ({len(lost)} values dropped)' if tag else ''))
            assert old[0] != site, f'{rel}: written twice at {site}, the second losing some of the first - two keys the same?'
    JSITE[rel] = (site, obj)
    with open(path('data', *rel.split('/')), 'w') as f:
        json.dump(obj, f, indent=1, ensure_ascii=False)


JSITE = {}


LATE_PREPEND = {}                # (3.1l: lines put at the top of a function once every phase has run: name -> [lines])
REDEF = []                       # (3.1j: functions made twice - the second silently replaced the first: listed at the end of the build)


def fn(name, lines):
    """Register a function bm:<name>."""
    if isinstance(lines, str):
        lines = lines.strip('\n').split('\n')
    new = [l.rstrip() for l in lines]
    f_ = sys._getframe(1)
    while f_ and os.path.basename(f_.f_code.co_filename) == 'gen_dp.py' and f_.f_code.co_name in ('fn', '<lambda>'): f_ = f_.f_back
    site = f'{os.path.basename(f_.f_code.co_filename)}:{f_.f_lineno}' if f_ else '?'
    if name in FUNCS and FUNCS[name] != new:      # (3.1r: where each was made, and what the second dropped of the first)
        lost = [l for l in FUNCS[name] if l not in new]
        # (the same line making it twice and losing some of it: a loop's keys collided - two things under one name)
        assert not (lost and DEFSITE.get(name) == site), f'{name}: made twice at {site}, the second losing {len(lost)} lines of the first - two keys the same?'
        REDEF.append(f'{name}  {DEFSITE.get(name, "?")} -> {site}  ({len(lost)} lines dropped)' + ''.join(f'\n    - {l[:160]}' for l in lost[:4]))
    DEFSITE[name] = site
    FUNCS[name] = new


DEFSITE = {}
import atexit as _ax
_ax.register(lambda: REDEF and open(os.path.join(OUTROOT, 'redef.txt'), 'w').write('\n'.join(REDEF) + '\n'))


# ---------------------------------------------------------------- item helpers
def item_arg(iid):
    it = ITEMS[iid]
    parts = []
    for k, v in it['comps'].items():
        parts.append(k if k.startswith('!') else f'{k}={snbt(v)}')
    return f"{it['base']}[{','.join(parts)}]"


def give(iid, n=1, who='@s'):
    return f'give {who} {item_arg(iid)} {n}'


def stack(iid, n=1):
    if iid in ITEMS:
        return {'id': ITEMS[iid]['base'], 'count': Int(n), 'components': ITEMS[iid]['comps']}
    return {'id': iid if ':' in iid else 'minecraft:' + iid, 'count': Int(n)}


# Components a trade cost must match exactly. custom_data identifies the item; the others make the trade screen show the
# real icon, name and glint, and max_stack_size stops the game clamping the price to the base item's stack size (a
# totem's is 1, which turned every price into 1). Lore, enchantments and damage are NOT matched, so an upgraded or
# worn previous-tier item is still accepted.
COST_KEYS = ('minecraft:custom_data', 'minecraft:item_model', 'minecraft:item_name', 'minecraft:max_stack_size')   # 1.16: no glint override (Xenite trades refused real shards)


def exact_comps(iid):
    """Every component the item is sold/given with (minus removals, which a cost can't express, and item_model for
    gear so a reskinned piece still counts). Used for trade-ins and for re-syncing old copies."""
    c = ITEMS[iid]['comps']
    return {k: v for k, v in c.items() if not k.startswith('!') and not (k == 'minecraft:item_model' and ITEMS[iid]['base'] != TOTEM)}


def cost(iid, n=1):
    if iid in ITEMS:
        c = ITEMS[iid]['comps']
        if ITEMS[iid]['base'] != TOTEM and not c.get('minecraft:max_stack_size'):
            comps = exact_comps(iid)          # a trade-in: the EXACT item as it was sold (name, lore, enchantments, attributes)
        else:
            comps = {k: c[k] for k in COST_KEYS if k in c}
        return {'id': ITEMS[iid]['base'], 'count': Int(n), 'components': comps}
    return {'id': iid if ':' in iid else 'minecraft:' + iid, 'count': Int(n)}


CURRENCY = {'token', 'medallion', 'trophy', 'lucky_token', 'blood_crystal', 'diamond', 'emerald', 'netherite_ingot'}
PRICE_SCALE = {'token': 1.05, 'medallion': 1.05, 'trophy': 0.7, 'blood_crystal': 0.7, 'lucky_token': 0.7}   # 2.65: 70% of 1.7's prices (2.63 had halved them: too cheap)
PRICE_SCALE = {k: v * ECON.CUT for k, v in PRICE_SCALE.items()}     # 2.82: 40% off on top of that
ECON.PRICE_SCALE.update(PRICE_SCALE)                # (the Scrap Bin pays half of these prices, not the old list)


def scaled(c, sell):
    iid, n = c[0], (c[1] if len(c) > 1 else 1)
    if sell[0] in CURRENCY or iid not in PRICE_SCALE: return (iid, n)
    return (iid, max(1, -(-int(n * PRICE_SCALE[iid] * 2) // 2)))       # x1.5, rounded up


def offer(buy, sell, buyB=None):
    buy, buyB, sa, sb = ECON.apply(buy, sell, buyB)          # 1.10 rebalance (economy.py)
    if sa: buy = scaled(buy, sell)
    if buyB and sb: buyB = scaled(buyB, sell)
    o = {'buy': cost(*buy), 'sell': stack(*sell), 'maxUses': Int(2147483647), 'uses': Int(0),
         'rewardExp': B(0), 'xp': Int(0), 'priceMultiplier': F(0.0), 'specialPrice': Int(0), 'demand': Int(0)}
    if buyB:
        o['buyB'] = cost(*buyB)
    s = sell[0].split(':')[-1]
    if sell[0] not in ITEMS and s not in CURRENCY:                 # 2.30: a vanilla purchase is marked so the Scrap Bin knows it was bought
        o['sell']['components'] = {'minecraft:custom_data': {'bm_from': B(1)}}
    return o


def loot_entry(iid, count=None, extra_fn=()):
    it = ITEMS[iid]
    fns = [{'function': 'minecraft:set_components', 'components': it['comps']}]
    if count is not None:
        fns.append({'function': 'minecraft:set_count', 'count': count})
    return {'type': 'minecraft:item', 'name': it['base'], 'functions': fns + list(extra_fn)}


def uni(a, b):
    return {'type': 'minecraft:uniform', 'min': a, 'max': b}


KILLED = {'condition': 'minecraft:killed_by_player'}


def chance(p):
    return {'condition': 'minecraft:random_chance', 'chance': p}


def tellraw(who, parts):
    return f'tellraw {who} {snbt(parts)}'


def title(who, kind, comp):
    return f'title {who} {kind} {snbt(comp)}'


PREFIX = [T('[', 'dark_gray'), T('Black Market', 'dark_purple', bold=True), T('] ', 'dark_gray')]


# ================================================================ NPCs / TRADES
def npc_offers():
    O = {}
    O['fence'] = [
        offer(('diamond', 1), ('token', 2)),          # 2.63: a diamond is worth 2 Tokens
        offer(('netherite_ingot', 1), ('token', 3)),
        offer(('token', ECON.TOKENS_PER_MEDALLION), ('medallion', 1)),          # 2.82: 5 Tokens a Medallion (was 9)
        offer(('medallion', ECON.MEDALLIONS_PER_TROPHY), ('trophy', 1)),        # 2.82: 4 Medallions a Trophy (was 6)
        offer(('medallion', 1), ('token', ECON.TOKENS_PER_MEDALLION)),          # 2.83: and back down, at no loss
        offer(('trophy', 1), ('medallion', ECON.MEDALLIONS_PER_TROPHY)),
        offer(('token', 2), ('sealed_map_market', 1)),
        offer(('token', 1), ('sealed_map_graveyard', 1)),
        offer(('token', 8), ('bankers_card', 1)),     # 2.82: the Rat Bank in your pocket, over his counter
    ]
    arms_buy = ['kokiri_sword', 'cranky_pick', 'hammer_bro_hatchet', 'hylian_shield',      # 2.24: the Fairy Bow is Cecil's
                'zora_trident', 'super_hammer']
    arms_ids = set(arms_buy) | {'master_sword', 'biggoron_sword', 'minecart_pick', 'kong_krusher', 'koopa_cleaver',
                                'giga_greataxe', 'ultra_hammer'}      # 2.24: the Hero's Bow and Bow of Light are Cecil's now
    O['arms'] = [offer(PRICES[i], (i, 1)) for i in arms_buy]
    O['arms'] += [offer((f, 1), (to, 1), (cur, n)) for f, cur, n, to in UPGRADES if to in arms_ids]
    O['outfitter'] = [offer(PRICES[f'smuggler_{p}'], (f'smuggler_{p}', 1)) for p in I.PIECES]
    O['outfitter'] += [offer((f, 1), (to, 1), (cur, n)) for f, cur, n, to in UPGRADES if to.startswith(('kingpin_', 'hero_'))]
    for i in ['architect_gauntlet', 'rocs_feather', 'super_leaf', 'mini_mushroom', 'mega_mushroom', 'lens_of_truth',
              'pegasus_boots', 'bouncy_boots', 'crown', 'party_hat', 'top_hat', 'halo', 'flame_boots', 'heart_boots', 'soul_boots']:
        O['outfitter'].append(offer(PRICES[i], (i, 1)))
    O['chef'] = []
    for fid, buff, tier, eff, amp, meat, ename, t1 in FEASTS:
        if tier == 1:
            O['chef'].append(offer((meat, 3), (fid, 1), ('token', 4)))
        else:
            O['chef'].append(offer((meat, 6), (fid, 1), ('medallion', 2)))
    for meat in ['prime_beef', 'prime_pork', 'prime_mutton', 'prime_chicken', 'prime_rabbit']:
        O['chef'].append(offer((meat, 2), ('token', 1)))
    O['professor'] = [offer(('token', 1), (b, 1)) for b in BOOKS]
    O['professor'] += [offer(('token', 1), ('sealed_map_graveyard', 1)), offer(('token', 2), ('sealed_map_market', 1))]
    O['professor'] += [offer(('token', 3), (f'skin_{s}', 1)) for s, _, _ in SKINS] + [offer(('token', 1), ('skin_restore', 1))]
    O['lucky'] = [
        offer(('lucky_token', 1), ('scratch_card', 1)),
        offer(('lucky_token', 4), ('scratch_card', 5)),
        offer(('token', 5), ('lucky_token', 1)),
        offer(('lucky_token', 3), ('lucky_charm', 1)),
    ]
    # 2.63: (3 Tokens a diamond after scaling - dearer than the Fence pays); 2.82: Medallions / Trophies bought back under the new rates (5 / 4) - no loop
    # 2.83: and broken back down at the same rates (no loss - as the gutter coins already are)
    pawn = [offer(('medallion', 1), ('token', ECON.TOKENS_PER_MEDALLION)), offer(('trophy', 1), ('medallion', ECON.MEDALLIONS_PER_TROPHY)),
            offer(('token', 3), ('diamond', 1))]
    for iid, (cur, n) in PRICES.items():
        if CATEGORY.get(iid) in ('gear', 'builder', 'cosmetic') and iid != 'lucky_seven':
            pawn.append(offer((iid, 1), ECON.pawn(iid, (cur, n))))
    pawn.append(offer(('lucky_seven', 1), ('trophy', 3)))
    O['pawn'] = pawn
    O['captain'] = [
        offer(('gold_block', 4), ('token', 1)),
        offer(('token', ECON.TOKENS_PER_MEDALLION), ('medallion', 1)),
        offer(('lucky_token', 4), ('scratch_card', 6)),
        offer(('token', 2), ('aged_cheddar', 1)),
        offer(('medallion', 3), ('pirate_hat', 1)),
        offer(('medallion', 6), ('cheese_grater', 1), ('lucky_token', 1)),
        offer(('trophy', 1), ('rat_king_crown', 1)),
    ]
    return O


NPCS = {
    # tag: (kind, display name, color, profession, villager type, sprite)
    'fence': ('wandering', 'The Fence', 'gold', None, None, None),
    'arms': ('villager', "Vinny 'Two-Blades'", 'red', 'weaponsmith', 'swamp', None),
    'outfitter': ('villager', 'Madame Velour, Outfitter', 'light_purple', 'armorer', 'taiga', None),
    'pawn': ('villager', 'Old Barnaby', 'white', 'cleric', 'swamp', None),
    'chef': ('rat', 'Chef Fromage', 'gold', 'butcher', 'plains', 'bm:rat_chef'),
    'professor': ('rat', 'Prof. Whiskerton', 'aqua', 'librarian', 'plains', 'bm:rat_prof'),
    'lucky': ('rat', 'Lucky Whiskers', 'green', 'cartographer', 'plains', 'bm:rat_lucky'),
    'captain': ('rat', 'Capt. Cheddarbeard', 'yellow', 'fisherman', 'plains', 'bm:rat_pirate'),
}
NPCS.update(P.NEW_NPCS)
NPCS.update(R34.NEW_NPCS)
NPCS.update(R45.NEW_NPCS)


def all_offers():
    """Every trader's complete, current offer list (one source of truth for spawning AND for refreshing old traders)."""
    O = npc_offers()
    P.extend_offers(O, offer)
    if PHASE2: p2.extend_offers(O, offer)
    R.extend_offers(O, offer)
    R20.extend_offers(O, offer)
    R21.extend_offers(O, offer)
    R33.extend_offers(O, offer)
    R34.extend_offers(O, offer)
    R35.extend_offers(O, offer)
    R36.extend_offers(O, offer)
    R38.extend_offers(O, offer)
    R39.extend_offers(O, offer)
    R41.extend_offers(O, offer)
    R43.extend_offers(O, offer)
    R45.extend_offers(O, offer)
    R46.extend_offers(O, offer)
    R47.extend_offers(O, offer)
    R49.extend_offers(O, offer)
    R50.extend_offers(O, offer)
    R51.extend_offers(O, offer)
    R59.extend_offers(O, offer)
    if PHASE2: R61.extend_offers(O, offer)
    R62.extend_offers(O, offer)
    R71.extend_offers(O, offer)
    R74.extend_offers(O, offer)
    R75.extend_offers(O, offer)
    R76.extend_offers(O, offer)
    R77.extend_offers(O, offer)
    R79.extend_offers(O, offer)
    R80.extend_offers(O, offer)
    R81.extend_offers(O, offer)
    R82.extend_offers(O, offer)
    R83.extend_offers(O, offer)
    R84.extend_offers(O, offer)
    R85.extend_offers(O, offer)
    R86.extend_offers(O, offer)
    R87.extend_offers(O, offer)
    R88.extend_offers(O, offer)
    R89.extend_offers(O, offer)
    R90.extend_offers(O, offer)
    R91.extend_offers(O, offer)
    R92.extend_offers(O, offer)
    R93.extend_offers(O, offer)
    R94.extend_offers(O, offer)
    R95.extend_offers(O, offer)
    R96.extend_offers(O, offer)
    R97.extend_offers(O, offer)
    R124.extend_offers(O, offer)
    R141.extend_offers(O, offer)
    R146.extend_offers(O, offer)
    R184.extend_offers(O, offer)
    R161.extend_offers(O, offer)
    R148.extend_offers(O, offer)       # (2.82c: the Crimson War Horn at the Bloodbroker)
    R179.extend_offers(O, offer)       # (2.84c: the Partner Wheel at Cecil's)
    R199.extend_offers(O, offer)       # (2.91: the Sealed Royal Chart at the Dockmaster's)
    R225.extend_offers(O, offer)       # (2.94x: the Smuggler's Waytoken at the Fence's)
    R248.extend_offers(O, offer)       # (2.99a: the Backpack at the Fence's)
    NOP.extend_offers(O, offer)        # (3.0b: the Particle Toggler at the Fence's)
    if PHASE2: R260.extend_offers(O, offer)      # (3.0j: the Handbook at the Fence's)
    if PHASE2: R301.extend_offers(O, offer)      # (3.5s: the Gem of Chaos's doll at Cecil's)
    if PHASE2: R278.extend_offers(O, offer)      # (3.1: the Stone Collector and the Wood Box at the Fence's)
    R202.extend_offers(O, offer)       # (2.92: Leo's Trident and the Bloomheart leave Cecil for the Royal Steward)
    # 2.82: follower cosmetics are raid exclusives (the Tailor in the den) - no overworld trader sells one
    global COS_OFF_MARKET
    COS_OFF_MARKET = sorted({R41._sell_id(o) for L in O.values() for o in L if R41._sell_id(o).startswith('cos_')})
    for k in O: O[k] = [o for o in O[k] if not R41._sell_id(o).startswith('cos_')]
    return O


COS_OFF_MARKET = []


def gen_npcs():
    O = all_offers()
    disp = ['execute if entity @s[tag=bm.npc.%s] run function bm:npc/%s' % (k, k) for k in list(NPCS) + ['deco_rat', 'deco_key']]
    fn('npc/spawn', disp + ['kill @s'])
    fin = ['execute rotated as @s run tp @e[tag=bm.new,distance=..2] ~ ~ ~ ~ 0',
           'tag @e[tag=bm.new,distance=..2] remove bm.new']
    for k, (kind, name, color, prof, vtype, sprite) in NPCS.items():
        base = {'NoAI': B(1), 'Invulnerable': B(1), 'PersistenceRequired': B(1),
                'Tags': ['bm.npc', 'bm.new', f'bm.npc_{k}'],
                'CustomName': T(name, color, bold=True), 'CustomNameVisible': B(0),     # name shows only when you look at them
                'Offers': {'Recipes': O[k]}}
        cmds = []
        if kind == 'wandering':
            base['DespawnDelay'] = Int(0)
            cmds.append(f'summon minecraft:wandering_trader ~ ~ ~ {snbt(base)}')
        else:
            base['VillagerData'] = {'type': f'minecraft:{vtype}', 'profession': f'minecraft:{prof}', 'level': Int(5)}
            base['Xp'] = Int(250)
            base['VillagerDataFinalized'] = B(1)
            if kind == 'custom':                  # 2.24: an invisible hitbox; the NPC's own module builds the model
                base['Silent'] = B(1)
                base['active_effects'] = [{'id': 'minecraft:invisibility', 'amplifier': B(0), 'duration': Int(-1),
                                           'show_particles': B(0), 'show_icon': B(0), 'ambient': B(0)}]
            if kind == 'rat':
                base['Silent'] = B(1)
                base['active_effects'] = [{'id': 'minecraft:invisibility', 'amplifier': B(0), 'duration': Int(-1),
                                           'show_particles': B(0), 'show_icon': B(0), 'ambient': B(0)}]
                base['attributes'] = [{'id': 'minecraft:scale', 'base': D(0.7)}]      # 2.15: was 0.5 - trader rats read as traders now
            cmds.append(f'summon minecraft:villager ~ ~ ~ {snbt(base)}')
            if kind == 'rat':
                cmds.append(rat_sprite(sprite, ['bm.npc', 'bm.new', 'bm.rat_sprite']))
            if kind == 'custom':
                cmds.append(f'function bm:p45/cecil/rig')
        fn(f'npc/{k}', cmds + fin)
    fn('npc/deco_rat', [rat_sprite('bm:rat_pirate', ['bm.npc', 'bm.new', 'bm.rat_sprite'], 0.7)] + fin)
    key = {'Tags': ['bm.npc', 'bm.new', 'bm.key_display'], 'item': stack('market_key'), 'item_display': 'ground',
           'billboard': 'vertical',
           'brightness': {'block': Int(15), 'sky': Int(15)},
           'transformation': {'left_rotation': [F(0), F(0), F(0), F(1)], 'right_rotation': [F(0), F(0), F(0), F(1)],
                              'translation': [F(0), F(0), F(0)], 'scale': [F(1.2), F(1.2), F(1.2)]}}
    fn('npc/deco_key', [f'summon minecraft:item_display ~ ~ ~ {snbt(key)}'] + fin)
    return O


def rat_sprite(model, tags, scale=1.26):          # 2.15: traders are 1.4x the old 0.9 (crowd/walkers pass their own)
    """A 3D block-model rat (1.7) standing where the trader is, facing the trader's way (the NPC fin step copies the
    marker's yaw). Model ids: bm:rat_<v> -> bm:rat3d_<v>."""
    model = model.replace('bm:rat_', 'bm:rat3d_')
    scale = round(scale * 0.95, 3)
    d = {'Tags': tags, 'item': {'id': 'minecraft:paper', 'count': Int(1), 'components': {'minecraft:item_model': model}},
         'item_display': 'fixed', 'billboard': 'fixed', 'teleport_duration': Int(6), 'brightness': {'block': Int(12), 'sky': Int(8)},
         'transformation': {'left_rotation': [F(0), F(0), F(0), F(1)], 'right_rotation': [F(0), F(0), F(0), F(1)],
                            'translation': [F(0), F(scale / 2), F(0)], 'scale': [F(scale), F(scale), F(scale)]}}
    return f'summon minecraft:item_display ~ ~ ~ {snbt(d)}'


# ================================================================ MOBS
ARMORED = {  # type: (base hp, weapon kind)
    'zombie': (20, 'sword'), 'husk': (20, 'sword'), 'drowned': (20, 'trident'), 'skeleton': (20, 'bow'),
    'stray': (20, 'bow'), 'bogged': (16, 'bow'), 'parched': (20, 'bow'), 'wither_skeleton': (20, 'sword'),   # 1.17: + parched (26.x desert skeleton)
    'pillager': (24, 'crossbow'), 'vindicator': (24, 'axe'),
    'zombie_villager': (20, 'sword'), 'zombified_piglin': (20, 'sword'), 'piglin': (16, 'sword'), 'piglin_brute': (50, 'axe'),
}
FAR_SIGHTED = {'enderman', 'blaze', 'ghast', 'phantom'}     # (3.0e: their own follow range is already long: a tier adds none)
UNARMORED = {'spider': 16, 'cave_spider': 12, 'creeper': 20, 'enderman': 40, 'witch': 26, 'blaze': 20,
             'hoglin': 40, 'ghast': 10, 'shulker': 30, 'phantom': 20, 'breeze': 30}
ANIMALS = {'pig': 'prime_pork', 'cow': 'prime_beef', 'mooshroom': 'prime_beef', 'sheep': 'prime_mutton',
           'chicken': 'prime_chicken', 'rabbit': 'prime_rabbit'}
ANIMAL_HP = {'pig': 10, 'cow': 10, 'mooshroom': 10, 'sheep': 8, 'chicken': 4, 'rabbit': 3}

WEAPON = {
    'elite': {'sword': 'minecraft:diamond_sword[enchantments={"minecraft:sharpness":5}]',
              'bow': 'minecraft:bow[enchantments={"minecraft:power":5}]',
              'crossbow': 'minecraft:crossbow[enchantments={"minecraft:quick_charge":3,"minecraft:piercing":4}]',
              'axe': 'minecraft:diamond_axe[enchantments={"minecraft:sharpness":5}]',
              'trident': 'minecraft:trident[enchantments={"minecraft:impaling":5}]'},
    'champion': {'sword': 'minecraft:netherite_sword[enchantments={"minecraft:sharpness":6,"minecraft:fire_aspect":2}]',
                 'bow': 'minecraft:bow[enchantments={"minecraft:power":6,"minecraft:punch":2,"minecraft:flame":1}]',
                 'crossbow': 'minecraft:crossbow[enchantments={"minecraft:quick_charge":3,"minecraft:multishot":1}]',
                 'axe': 'minecraft:netherite_axe[enchantments={"minecraft:sharpness":6}]',
                 'trident': 'minecraft:trident[enchantments={"minecraft:impaling":6}]'},
}
NO_DROPS = {'drop_chances': {k: F(0.0) for k in ['head', 'chest', 'legs', 'feet', 'mainhand', 'offhand']}}


def mob_name(prefix, color, t, bold=False):
    d = {'text': prefix, 'color': color, 'extra': [{'translate': f'entity.minecraft.{t}'}]}
    if bold: d['bold'] = True
    return d


def gen_mobs():
    second = []
    for t in list(ARMORED) + list(UNARMORED):
        second.append(f'execute as @e[type=minecraft:{t},tag=!bm.seen] at @s run function bm:mobs/init/{t}')
        fn(f'mobs/init/{t}', [
            'tag @s add bm.seen',
            f'execute if score #active bm.bm matches 1 if dimension minecraft:overworld run return run function bm:mobs/blood_roll/{t}',
            'execute store result score #r bm.rng run random value 1..1000',
            f'execute if score #r bm.rng matches 1..6 run return run function bm:mobs/lucky/{t}',
            f'execute if score #r bm.rng matches 7..18 run return run function bm:mobs/champion/{t}',
            f'execute if score #r bm.rng matches 19..68 run return run function bm:mobs/elite/{t}',
        ])
        hp = ARMORED[t][0] if t in ARMORED else UNARMORED[t]
        # ---- elite
        lines = [f'data merge entity @s {snbt(dict(NO_DROPS, DeathLootTable=f"bm:entities/elite/{t}", CustomName=mob_name("Elite ", "gold", t)))}',
                 'tag @s add bm.elite', 'tag @s add bm.tiered']
        if t in ARMORED:
            for slot, piece in [('head', 'helmet'), ('chest', 'chestplate'), ('legs', 'leggings'), ('feet', 'boots')]:
                lines.append(f'item replace entity @s armor.{slot} with minecraft:diamond_{piece}[enchantments={{"minecraft:protection":4,"minecraft:unbreaking":3}}]')
            lines.append(f'item replace entity @s weapon.mainhand with {WEAPON["elite"][ARMORED[t][1]]}')
            mhp = hp * 2
        else:
            for e in ['strength', 'resistance', 'speed']:
                lines.append(f'effect give @s minecraft:{e} infinite 0 true')
            lines.append('attribute @s minecraft:scale base set 1.15')
            mhp = hp * 2
        lines += [f'attribute @s minecraft:max_health base set {mhp}', f'data modify entity @s Health set value {mhp}.0f',
                  *(['attribute @s minecraft:follow_range modifier add bm:tier 0.25 add_multiplied_base'] if t not in FAR_SIGHTED else [])]   # (3.0e: a little further than its plain kind - was 40 for all)
        fn(f'mobs/elite/{t}', lines)
        # ---- champion
        lines = [f'data merge entity @s {snbt(dict(NO_DROPS, DeathLootTable=f"bm:entities/champion/{t}", CustomName=mob_name("Champion ", "red", t, True)))}',
                 'tag @s add bm.champion', 'tag @s add bm.tiered']
        if t in ARMORED:
            for slot, piece in [('head', 'helmet'), ('chest', 'chestplate'), ('legs', 'leggings'), ('feet', 'boots')]:
                lines.append(f'item replace entity @s armor.{slot} with minecraft:netherite_{piece}[enchantments={{"minecraft:protection":5,"minecraft:unbreaking":5,"minecraft:thorns":2}}]')
            lines.append(f'item replace entity @s weapon.mainhand with {WEAPON["champion"][ARMORED[t][1]]}')
            lines.append('attribute @s minecraft:scale base set 1.3')
            mhp = hp * 4
        else:
            for e, a in [('strength', 1), ('resistance', 1), ('speed', 1), ('regeneration', 0)]:
                lines.append(f'effect give @s minecraft:{e} infinite {a} true')
            lines.append('attribute @s minecraft:scale base set 1.4')
            mhp = hp * 3
        if t == 'creeper':
            lines.append('data merge entity @s {ExplosionRadius:4b}')
        # 8.2c: /summon with NBT skips finalizeSpawn(), so arm weapon-bearing minions explicitly (skeletons/strays/bogged/parched get bows, etc.)
        _mwpn = {'skeleton': 'minecraft:bow', 'stray': 'minecraft:bow', 'bogged': 'minecraft:bow', 'parched': 'minecraft:bow',
                 'wither_skeleton': 'minecraft:stone_sword', 'pillager': 'minecraft:crossbow', 'vindicator': 'minecraft:iron_axe',
                 'piglin': 'minecraft:golden_sword', 'piglin_brute': 'minecraft:golden_axe'}.get(t)
        _mnbt = f'{{Tags:["bm.seen","bm.minion"],equipment:{{mainhand:{{id:"{_mwpn}",count:1}}}}}}' if _mwpn else '{Tags:["bm.seen","bm.minion"]}'
        lines += [f'attribute @s minecraft:max_health base set {mhp}', f'data modify entity @s Health set value {mhp}.0f',
                  'attribute @s minecraft:movement_speed modifier add bm:champion 0.15 add_multiplied_base',
                  'attribute @s minecraft:knockback_resistance base set 0.6',
                  *(['attribute @s minecraft:follow_range modifier add bm:tier 0.4 add_multiplied_base'] if t not in FAR_SIGHTED else []),   # (3.0e: was 48 for all)
                  f'execute positioned ~1 ~ ~ run summon minecraft:{t} ~ ~ ~ {_mnbt}',
                  f'execute positioned ~-1 ~ ~1 run summon minecraft:{t} ~ ~ ~ {_mnbt}',
                  'execute as @a[distance=..24] unless score @s bm.csnd matches 1 run playsound minecraft:entity.wither.ambient hostile @s ~ ~ ~ 0.4 1.6',
                  'scoreboard players set @a[distance=..24] bm.csnd 1']
        fn(f'mobs/champion/{t}', lines)
        # ---- lucky
        lhp = int(hp * 1.5)
        fn(f'mobs/lucky/{t}', [
            f'data merge entity @s {snbt({"DeathLootTable": f"bm:entities/lucky/{t}", "CustomName": mob_name("Lucky ", "yellow", t, True)})}',
            'tag @s add bm.lucky', 'tag @s add bm.tiered',
            f'attribute @s minecraft:max_health base set {lhp}', f'data modify entity @s Health set value {lhp}.0f'])
        # ---- loot tables
        vanilla = {'rolls': 1, 'entries': [{'type': 'minecraft:loot_table', 'value': f'minecraft:entities/{t}'}]}
        wjson(f'bm/loot_table/entities/elite/{t}.json', {'type': 'minecraft:entity', 'pools': [
            vanilla,
            {'rolls': 1, 'entries': [loot_entry('token')], 'conditions': [KILLED]},
            {'rolls': 1, 'entries': [loot_entry('token', uni(1, 2))], 'conditions': [KILLED, chance(0.35)]}]})
        wjson(f'bm/loot_table/entities/champion/{t}.json', {'type': 'minecraft:entity', 'pools': [
            vanilla,
            {'rolls': 1, 'entries': [loot_entry('token', uni(3, 5))], 'conditions': [KILLED]},
            {'rolls': 1, 'entries': [loot_entry('medallion')], 'conditions': [KILLED, chance(0.3)]},
            {'rolls': 1, 'entries': [loot_entry('lucky_token')], 'conditions': [KILLED, chance(0.1)]}]})
        wjson(f'bm/loot_table/entities/lucky/{t}.json', {'type': 'minecraft:entity', 'pools': [
            vanilla,
            {'rolls': 1, 'entries': [loot_entry('lucky_token')], 'conditions': [KILLED]},
            {'rolls': 1, 'entries': [loot_entry('lucky_token')], 'conditions': [KILLED, chance(0.4)]}]})
    # ---- animals
    for a, meat in ANIMALS.items():
        second.append(f'execute as @e[type=minecraft:{a},tag=!bm.seen] at @s run function bm:mobs/init/{a}')
        lines = ['tag @s add bm.seen']
        if a == 'chicken':
            lines += ['execute if data entity @s {variant:"minecraft:warm"} store result score #r bm.rng run random value 1..30',
                      'execute if data entity @s {variant:"minecraft:warm"} if score #r bm.rng matches 1 run return run function bm:mobs/goose']
        lines += ['execute store result score #r bm.rng run random value 1..100',
                  f'execute if score #r bm.rng matches 1 run function bm:mobs/prime/{a}']
        fn(f'mobs/init/{a}', lines)
        hp = ANIMAL_HP[a] * 2
        fn(f'mobs/prime/{a}', [
            f'data merge entity @s {snbt({"DeathLootTable": f"bm:entities/prime/{a}", "CustomName": mob_name("Prime ", "gold", a)})}',
            'tag @s add bm.prime', 'attribute @s minecraft:scale base set 1.15',
            f'attribute @s minecraft:max_health base set {hp}', f'data modify entity @s Health set value {hp}.0f'])
        wjson(f'bm/loot_table/entities/prime/{a}.json', {'type': 'minecraft:entity', 'pools': [
            {'rolls': 1, 'entries': [{'type': 'minecraft:loot_table', 'value': f'minecraft:entities/{a}'}]},
            {'rolls': 1, 'entries': [loot_entry(meat, uni(1, 2))]}]})
    fn('mobs/goose', [
        f'data merge entity @s {snbt({"DeathLootTable": "bm:entities/lucky_goose", "PersistenceRequired": B(1), "CustomName": T("Lucky Golden Goose", "gold", bold=True)})}',
        'tag @s add bm.goose', 'attribute @s minecraft:scale base set 1.25',
        'attribute @s minecraft:max_health base set 20', 'data modify entity @s Health set value 20.0f'])
    wjson('bm/loot_table/entities/lucky_goose.json', {'type': 'minecraft:entity', 'pools': [
        {'rolls': 1, 'entries': [{'type': 'minecraft:loot_table', 'value': 'minecraft:entities/chicken'}]},
        {'rolls': 1, 'entries': [loot_entry('lucky_token', uni(2, 4))]},
        {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:gold_nugget',
                                  'functions': [{'function': 'minecraft:set_count', 'count': uni(3, 8)}]}]}]})
    return second


# ================================================================ FEASTS / BUFFS
BUFFS = ['health', 'strength', 'resistance', 'haste', 'speed']
BUFF_EFF = {'health': 'minecraft:health_boost', 'strength': 'minecraft:strength', 'resistance': 'minecraft:resistance',
            'haste': 'minecraft:haste', 'speed': 'minecraft:speed'}


def consume_adv(iid, func):
    wjson(f'bm/advancement/consume/{iid}.json', {
        'criteria': {'ate': {'trigger': 'minecraft:consume_item', 'conditions': {
            'item': {'items': ITEMS[iid]['base'], 'predicates': {'minecraft:custom_data': snbt(ITEMS[iid]['custom'])}}}}},
        'rewards': {'function': func}})


def gen_feasts():
    for fid, buff, tier, eff, amp, meat, ename, t1 in FEASTS:
        consume_adv(fid, f'bm:feast/{fid}')
        sc = f'bm.b_{buff}'
        refund = [give(fid)]
        fn(f'feast/{fid}_dup', refund + [title('@s', 'actionbar', T(f'You already carry this blessing. (Refunded)', 'gray'))])
        body = [f'advancement revoke @s only bm:consume/{fid}']
        if tier == 2:
            fn(f'feast/{fid}_need', refund + [
                title('@s', 'actionbar', T(f'Eat the {t1} first! (Refunded)', 'red')),
                'playsound minecraft:entity.villager.no player @s ~ ~ ~ 1 1'])
            body.append(f'execute unless score @s {sc} matches 1.. run return run function bm:feast/{fid}_need')
        body += [f'execute if score @s {sc} matches {tier}.. run return run function bm:feast/{fid}_dup',
                 f'scoreboard players set @s {sc} {tier}',
                 f'effect give @s {eff} infinite {amp} true',
                 title('@s', 'actionbar', T(f'Blessing of {ename} {"I" if tier == 1 else "II"} — until death', 'gold')),
                 'playsound minecraft:entity.player.levelup player @s ~ ~ ~ 0.7 1.4',
                 'particle minecraft:happy_villager ~ ~1 ~ 0.4 0.6 0.4 0 20']
        fn(f'feast/{fid}', body)
    re = []
    for b in BUFFS:
        re.append(f'effect give @a[scores={{bm.b_{b}=1}}] {BUFF_EFF[b]} infinite 0 true')
        re.append(f'effect give @a[scores={{bm.b_{b}=2}}] {BUFF_EFF[b]} infinite 1 true')
    fn('buffs/reapply', re)
    od = [f'execute if score @s bm.b_{b} matches 1.. run tag @s add bm.hadbuff' for b in BUFFS]
    od.append(tellraw('@s[tag=bm.hadbuff]', PREFIX + [T('Your feast blessings fade with your last breath...', 'gray', italic=True)]))
    od += [f'scoreboard players set @s bm.b_{b} 0' for b in BUFFS]
    od += ['execute if score #dnight bm.bm matches 1 run scoreboard players set @s bm.dnd0 -999',
           'tag @s remove bm.hadbuff', 'scoreboard players set @s bm.deaths 0']
    fn('buffs/on_death', od)


# ================================================================ LUCKY SCRATCH CARDS
def gen_lucky():
    consume_adv('scratch_card', 'bm:lucky/scratch')
    fn('lucky/scratch', ['advancement revoke @s only bm:consume/scratch_card', 'scoreboard players set @s bm.sct 10'])
    fn('lucky/reveal', [
        'scoreboard players reset @s bm.sct',
        'execute store result score @s bm.rng run random value 1..1000',
        'execute if score @s bm.rng matches 1..80 run return run function bm:lucky/win_nothing',
        'execute if score @s bm.rng matches 81..470 run return run function bm:lucky/win_tokens',
        'execute if score @s bm.rng matches 471..680 run return run function bm:lucky/win_lucky',
        'execute if score @s bm.rng matches 681..860 run return run function bm:lucky/win_medallion',
        'execute if score @s bm.rng matches 861..955 run return run function bm:lucky/win_medallions',
        'execute if score @s bm.rng matches 956..994 run return run function bm:lucky/win_trophy',
        'function bm:lucky/win_lucky7'])
    def win(name, rewards, msg, color, sound='minecraft:block.note_block.pling', pitch=1.6):
        fn(f'lucky/{name}', rewards + [
            'title @s times 5 40 10', title('@s', 'title', T('', 'white')),
            title('@s', 'subtitle', T(msg, color)),
            f'playsound {sound} player @s ~ ~ ~ 1 {pitch}',
            'particle minecraft:wax_on ~ ~1.2 ~ 0.4 0.5 0.4 0 12'])
    win('win_nothing', ['playsound minecraft:block.note_block.bass player @s ~ ~ ~ 1 0.5'], 'Nothing... better luck next time!', 'gray', 'minecraft:entity.villager.no', 1)
    fn('lucky/win_tokens_n', ['execute store result score @s bm.rng run random value 1..3',
                              'execute if score @s bm.rng matches 1 run ' + give('token', 1),
                              'execute if score @s bm.rng matches 2 run ' + give('token', 2),
                              'execute if score @s bm.rng matches 3 run ' + give('token', 3)])
    win('win_tokens', ['function bm:lucky/win_tokens_n'], 'Winner! Black Market Tokens!', 'gold', 'minecraft:entity.experience_orb.pickup', 0.8)
    win('win_lucky', [give('lucky_token', 2)], 'Winner! 2 Lucky Tokens!', 'green', 'minecraft:block.amethyst_block.chime', 1.2)
    win('win_medallion', [give('medallion', 1)], 'Winner! A Medallion!', 'light_purple', 'minecraft:block.note_block.pling', 1.4)
    win('win_medallions', [give('medallion', 3)], 'BIG WIN! 3 Medallions!', 'light_purple', 'minecraft:block.bell.use', 1.0)
    win('win_trophy', [give('trophy', 1), tellraw('@a', PREFIX + [{'selector': '@s', 'color': 'yellow'}, T(' scratched a ', 'gray'), T('Black Market Trophy', '#ffb300', bold=True), T('!', 'gray')])],
        'JACKPOT! A Black Market Trophy!', '#ffb300', 'minecraft:entity.player.levelup', 0.8)
    # fanfare first (winner only); one second later the winner's own fireworks (bm.l7 timer in tick)
    win('win_lucky7', [give('lucky_seven', 1),
                       tellraw('@a', PREFIX + [{'selector': '@s', 'color': 'yellow'}, T(' hit the legendary ', 'gray'), T('LUCKY 7', '#ffd700', bold=True), T('!!!', 'gold')]),
                       'scoreboard players set @s bm.l7 20',
                       'particle minecraft:totem_of_undying ~ ~1 ~ 0.6 1 0.6 0.4 120'],
        '7 7 7  —  LUCKY 7!!!', '#ffd700', 'minecraft:ui.toast.challenge_complete', 1.0)
    fn('lucky/l7_fireworks', ['scoreboard players reset @s bm.l7',
                              'playsound minecraft:entity.firework_rocket.large_blast player @s ~ ~ ~ 1 1',
                              'playsound minecraft:entity.firework_rocket.twinkle player @s ~ ~ ~ 0.8 1',
                              'particle minecraft:firework ~ ~3 ~ 1.2 1.2 1.2 0.1 60'])


# ================================================================ MAPS / SKINS
def sealed_map(iid, table, dest, done):
    """(2.82) a sealed map's opening: outside the Overworld, or with nothing of its kind within reach, the seal holds - the
    map comes back with a word why (it used to be used up, leaving a blank map)"""
    fn(f'maps/open_{table}', [f'advancement revoke @s only bm:consume/{iid}',
                              f'execute unless dimension minecraft:overworld run return run function bm:maps/no_{table}',
                              'scoreboard players set #mf bm.rng 0', f'function bm:maps/try_{table}',
                              f'execute if score #mf bm.rng matches 0 run return run function bm:maps/no_{table}',
                              f'loot give @s loot bm:maps/{table}', done])
    fn(f'maps/try_{table}', [f'execute store success score #mf bm.rng run locate structure {dest}'])
    fn(f'maps/no_{table}', sealed_refused(iid))

def sealed_refused(iid):
    return [f'execute unless dimension minecraft:overworld run ' + title('@s', 'actionbar', T('The seal won\'t crack here - open it in the Overworld.', 'red')),
            f'loot give @s loot bm:items/{iid}',
            f'execute if dimension minecraft:overworld run ' + title('@s', 'actionbar', T('The seal holds - nothing of the kind within reach. Try it further afield.', 'red'))]


def gen_maps_skins():
    for iid, table, label in [('sealed_map_market', 'market', 'a Black Market'), ('sealed_map_graveyard', 'graveyard', 'a haunted graveyard'),
                              ('sealed_map_frog', 'frog_hut', "the Frog with Mustache's hut")]:
        consume_adv(iid, f'bm:maps/open_{table}')
        sealed_map(iid, table, {'market': 'bm:black_market', 'graveyard': 'bm:graveyard', 'frog_hut': 'bm:frog_hut'}[table],
                   title('@s', 'actionbar', T(f'The seal cracks... the map reveals {label}.', 'aqua')))
    for table, dest, nm, deco in [('market', 'bm:black_market', "Smuggler's Map", 'minecraft:red_x'),
                                  ('graveyard', 'bm:graveyard', "Gravedigger's Map", 'minecraft:red_x'),
                                  ('frog_hut', 'bm:frog_hut', "Croaker's Map", 'minecraft:swamp_hut')]:
        wjson(f'bm/loot_table/maps/{table}.json', {'type': 'minecraft:command', 'pools': [{'rolls': 1, 'entries': [{
            'type': 'minecraft:item', 'name': 'minecraft:filled_map', 'functions': [     # 26.3: exploration_map stamps the input item, so start from a filled map
                {'function': 'minecraft:exploration_map', 'destination': dest, 'decoration': deco, 'zoom': 2,
                 'search_radius': 100, 'skip_existing_chunks': False},
                {'function': 'minecraft:set_name', 'target': 'item_name', 'name': T(nm, 'aqua')}]}]}]})
    for sid, label, model in SKINS:
        iid = f'skin_{sid}'
        consume_adv(iid, f'bm:skins/{sid}')
        wjson(f'bm/item_modifier/skins/{sid}.json', {'function': 'minecraft:set_components', 'components': {'minecraft:item_model': model}})
        fn(f'skins/{sid}_fail', [give(iid), title('@s', 'actionbar', T('Hold a tool, weapon or armor piece in your OFF hand! (Refunded)', 'red'))])
        fn(f'skins/{sid}', [f'advancement revoke @s only bm:consume/{iid}',
                            f'execute unless items entity @s weapon.offhand *[minecraft:max_damage] run return run function bm:skins/{sid}_fail',
                            f'item modify entity @s weapon.offhand bm:skins/{sid}',
                            'playsound minecraft:block.enchantment_table.use player @s ~ ~ ~ 1 1.2',
                            'particle minecraft:enchant ~ ~1 ~ 0.4 0.6 0.4 0.5 30',
                            title('@s', 'actionbar', T(f'Reskinned: {label}!', 'aqua'))])
    consume_adv('skin_restore', 'bm:skins/restore')
    fn('skins/restore_fail', [give('skin_restore'), title('@s', 'actionbar', T('Hold the reskinned item in your OFF hand! (Refunded)', 'red'))])
    fn('skins/restore', ['advancement revoke @s only bm:consume/skin_restore',
                         'execute unless items entity @s weapon.offhand *[minecraft:max_damage] run return run function bm:skins/restore_fail',
                         'data remove storage bm:tmp item',
                         'data modify storage bm:tmp item set from entity @s equipment.offhand',
                         'execute unless data storage bm:tmp item.id run return run function bm:skins/restore_fail',
                         'function bm:skins/restore_m with storage bm:tmp item',
                         'playsound minecraft:block.enchantment_table.use player @s ~ ~ ~ 1 0.8',
                         title('@s', 'actionbar', T('Original look restored.', 'white'))])
    fn('skins/restore_m', ['$item modify entity @s weapon.offhand {function:"minecraft:set_components",components:{"minecraft:item_model":"$(id)"}}'])


# ================================================================ CHEST LOOT BONUS
CHESTS = {  # table: (token chance %, max tokens, medallion chance %, lucky chance %)
    'simple_dungeon': (20, 1, 0, 5), 'abandoned_mineshaft': (15, 1, 0, 3), 'desert_pyramid': (25, 2, 0, 5),
    'jungle_temple': (25, 2, 0, 5), 'stronghold_corridor': (30, 2, 3, 5), 'stronghold_crossing': (30, 2, 3, 5),
    'stronghold_library': (35, 2, 5, 5), 'buried_treasure': (50, 3, 5, 10), 'shipwreck_treasure': (30, 2, 0, 5),
    'ruined_portal': (15, 1, 0, 3), 'bastion_treasure': (60, 3, 15, 10), 'bastion_other': (25, 2, 3, 5),
    'nether_bridge': (25, 2, 3, 5), 'end_city_treasure': (40, 3, 10, 10), 'woodland_mansion': (40, 3, 8, 8),
    'pillager_outpost': (25, 2, 0, 5), 'ancient_city': (40, 3, 10, 8), 'igloo_chest': (20, 1, 0, 5),
}


def gen_chest_loot():
    for t, (tc, tmax, mc, lc) in CHESTS.items():
        wjson(f'bm/advancement/loot/{t}.json', {
            'criteria': {'opened': {'trigger': 'minecraft:player_generates_container_loot',
                                    'conditions': {'loot_table': f'minecraft:chests/{t}'}}},
            'rewards': {'function': f'bm:loot/{t}'}})
        lines = [f'advancement revoke @s only bm:loot/{t}',
                 'execute store result score @s bm.rng run random value 1..100',
                 f'execute if score @s bm.rng matches 1..{tc} run function bm:loot/tokens_{tmax}']
        if mc:
            lines += ['execute store result score @s bm.rng run random value 1..100',
                      f'execute if score @s bm.rng matches 1..{mc} run function bm:loot/medallion']
        lines += ['execute store result score @s bm.rng run random value 1..100',
                  f'execute if score @s bm.rng matches 1..{lc} run function bm:loot/lucky']
        fn(f'loot/{t}', lines)
    for n in (1, 2, 3):
        fn(f'loot/tokens_{n}', ['execute store result score @s bm.rng run random value 1..%d' % n] +
           [f'execute if score @s bm.rng matches {k} run ' + give('token', k) for k in range(1, n + 1)] +
           [title('@s', 'actionbar', T('You find Black Market Tokens hidden under the loot!', 'gold')),
            'playsound minecraft:entity.experience_orb.pickup player @s ~ ~ ~ 0.6 0.7'])
    fn('loot/medallion', [give('medallion'), tellraw('@s', PREFIX + [T('A Medallion was tucked inside the chest!', 'light_purple')])])
    fn('loot/lucky', [give('lucky_token'), tellraw('@s', PREFIX + [T('A Lucky Token glints at the bottom of the chest!', 'green')])])


# ================================================================ STRUCTURE LOGIC
def gen_structures_logic():
    # ---- zones (adventure mode inside markets & crypts)
    fn('zone/enter', ['gamemode adventure @s', 'tag @s add bm.adv',
                      title('@s', 'actionbar', T('Protected ground: blocks cannot be broken or placed here.', 'dark_aqua'))])
    # (2.94z) out of a market zone but into another place that keeps you in adventure (a heist, the Lounge or the Locker Hall, a
    #  ship, the Kingdom): only the market's tag goes - it had put raiders who left from a market back in survival
    fn('zone/exit', ['execute if entity @s[tag=bm.gvp] run return run tag @s remove bm.adv', 'execute if entity @s[tag=bm.gvadv] run return run tag @s remove bm.adv',
                     'execute if entity @s[tag=bm.lgadv] run return run tag @s remove bm.adv', 'execute if entity @s[tag=bm.advs] run return run tag @s remove bm.adv',
                     'execute if entity @s[tag=bm.kadv] run return run tag @s remove bm.adv',
                     'execute if entity @s[gamemode=adventure] run gamemode survival @s', 'tag @s remove bm.adv'])
    # ---- market door
    fn('market/door', [
        'execute if entity @a[tag=bm.haskey,distance=..3.5,gamemode=!spectator] run return run function bm:market/door_open',
        'execute unless entity @a[distance=..4.5] run function bm:market/door_tryclose'])
    fn('market/door_open', [
        'scoreboard players set @s bm.timer 0',
        'execute if block ~ ~ ~ minecraft:iron_block run playsound minecraft:block.iron_door.open block @a[distance=..16] ~ ~ ~ 1 0.6',
        'execute if block ~ ~ ~ minecraft:iron_block run particle minecraft:wax_off ~ ~ ~ 1 1 0.2 0 20',
        'fill ~-1 ~-1 ~-1 ~1 ~1 ~1 minecraft:light[level=9] replace minecraft:iron_block'])
    fn('market/door_tryclose', [
        'execute unless block ~ ~ ~ minecraft:light run return 0',
        'scoreboard players add @s bm.timer 1',
        'execute if score @s bm.timer matches 8.. run function bm:market/door_close'])
    fn('market/door_close', [
        'fill ~-1 ~-1 ~-1 ~1 ~1 ~1 minecraft:iron_block replace minecraft:light',
        'playsound minecraft:block.iron_door.close block @a[distance=..16] ~ ~ ~ 1 0.6',
        'scoreboard players set @s bm.timer 0'])
    fn('market/kick', [
        'tp @s @e[type=minecraft:marker,tag=bm.market_exit,sort=nearest,limit=1]',
        'title @s times 5 50 15',
        title('@s', 'subtitle', T('Members only. Earn a Black Market Key in a haunted crypt.', 'gray')),
        title('@s', 'title', T('A rat bouncer tosses you out!', 'dark_red')),
        'playsound minecraft:entity.silverfish.hurt hostile @s ~ ~ ~ 1 1.4'])
    # ---- crypt
    # entering wakes the Warden - also during the cool-down after it left (state 3); a looted crypt (4) stays quiet
    fn('crypt/trigger', ['execute as @e[type=minecraft:marker,tag=bm.crypt_ctrl,distance=..24,sort=nearest,limit=1,scores={bm.state=0}] at @s run function bm:crypt/begin',
                         'execute as @e[type=minecraft:marker,tag=bm.crypt_ctrl,distance=..24,sort=nearest,limit=1,scores={bm.state=3}] at @s run function bm:crypt/begin'])
    # Audience: players inside the crypt only (a 29x10x29 box around the controller - covers any rotation,
    # stays below the graveyard surface ~15 blocks up, so people walking the graveyard hear nothing).
    fn('crypt/aud', ['tag @a remove bm.inc', 'execute positioned ~-19 ~-2 ~-19 run tag @a[dx=38,dy=9,dz=38] add bm.inc'])
    fn('crypt/begin', [
        'scoreboard players set @s bm.state 1', 'scoreboard players set @s bm.timer 0',
        'function bm:crypt/aud',
        'effect give @a[tag=bm.inc,gamemode=!spectator,gamemode=!creative] minecraft:darkness 18 0 true',
        'effect give @a[tag=bm.inc,gamemode=!spectator,gamemode=!creative] minecraft:slowness 9 1 true',
        'title @a[tag=bm.inc] times 10 70 25',
        title('@a[tag=bm.inc]', 'subtitle', T('Keep quiet. Keep moving.', 'gray', italic=True)),
        title('@a[tag=bm.inc]', 'title', T('Something is approaching...', 'dark_red', italic=True)),
        'execute as @a[tag=bm.inc] at @s run playsound minecraft:entity.warden.nearby_close hostile @s ~ ~ ~ 1 1'])
    # timeline (ticks): 0 close; 8 shriek from the heart of the maze; 20 the Warden starts digging out of the altar
    # chamber (the game plays its own emerge rumble, ~7 s), so it is already hunting while you are still in the maze.
    beats = [(8, 'minecraft:block.sculk_shrieker.shriek', 0.8, 0.8), (14, 'minecraft:entity.warden.heartbeat', 0.7, 1)]
    fn('crypt/seq', ['scoreboard players add @s bm.timer 1', 'function bm:crypt/aud'] +
       [f'execute if score @s bm.timer matches {t} as @a[tag=bm.inc] at @s run playsound {snd} hostile @s ~ ~ ~ {v} {p}' for t, snd, v, p in beats] +
       ['execute if score @s bm.timer matches 20.. run function bm:crypt/spawn_warden'])
    warden = {'PersistenceRequired': B(1), 'Tags': ['bm.crypt_warden', 'bm.seen'],
              'Brain': {'memories': {'minecraft:is_emerging': {'value': {}, 'ttl': L(134)},
                                     'minecraft:dig_cooldown': {'value': {}, 'ttl': L(72000)}}}}   # never burrows away mid-hunt
    fn('crypt/spawn_warden', [
        f'summon minecraft:warden ~ ~ ~ {snbt(warden)}',
        'particle minecraft:sculk_soul ~ ~0.5 ~ 1 0.2 1 0.02 30',
        'scoreboard players set @s bm.state 2', 'scoreboard players set @s bm.timer 0'])
    # the Warden stays until every player has left the crypt itself (the maze, antechamber and altar chamber),
    # then sinks back into the floor 8 seconds later
    fn('crypt/watch', [
        'function bm:crypt/aud',
        'execute unless entity @e[type=minecraft:warden,tag=bm.crypt_warden,distance=..64] run return run function bm:crypt/to_cooldown',
        'execute if entity @a[tag=bm.inc,gamemode=!spectator] run return run scoreboard players set @s bm.timer 0',
        'scoreboard players add @s bm.timer 1',
        'execute if score @s bm.timer matches 8.. run function bm:crypt/warden_leave'])
    fn('crypt/warden_leave', [
        'execute at @e[type=minecraft:warden,tag=bm.crypt_warden,distance=..64] run particle minecraft:sculk_soul ~ ~1 ~ 0.6 0.6 0.6 0.02 30',
        'execute at @e[type=minecraft:warden,tag=bm.crypt_warden,distance=..64] run playsound minecraft:entity.warden.dig hostile @a[distance=..24] ~ ~ ~ 1 0.8',
        'tp @e[type=minecraft:warden,tag=bm.crypt_warden,distance=..64] ~ -500 ~',
        'function bm:crypt/to_cooldown'])
    # a looted crypt (key taken) is spent for good: state 4, no Warden, no key
    fn('crypt/to_cooldown', ['scoreboard players set @s bm.state 3', 'scoreboard players set @s bm.timer 0',
                             'execute if entity @s[tag=bm.looted] run scoreboard players set @s bm.state 4'])
    fn('crypt/cooldown', [
        'execute if entity @a[distance=..40,gamemode=!spectator] run return run scoreboard players set @s bm.timer 0',
        'scoreboard players add @s bm.timer 1',
        'execute if score @s bm.timer matches 180.. run scoreboard players set @s bm.state 0'])
    fn('crypt/take_key', [
        'execute if entity @e[type=minecraft:marker,tag=bm.crypt_ctrl,tag=bm.looted,distance=..40] run return run function bm:crypt/looted',
        'execute unless entity @e[type=minecraft:marker,tag=bm.crypt_ctrl,distance=..40,scores={bm.state=2}] run return run function bm:crypt/too_early',
        'tag @e[type=minecraft:marker,tag=bm.crypt_ctrl,distance=..40,sort=nearest,limit=1] add bm.looted',
        'execute at @e[type=minecraft:marker,tag=bm.key_altar,distance=..4,sort=nearest,limit=1] run kill @e[type=minecraft:item_display,tag=bm.key_display,distance=..4]',
        give('market_key'), give('sealed_map_market'),
        'tag @s add bm.haskey',
        'title @s times 10 70 20',
        title('@s', 'subtitle', T('A Black Market Key is yours. Now find the way out.', 'gray')),
        title('@s', 'title', T("The skeleton's grip loosens...", '#a96bff')),
        'playsound minecraft:block.end_portal_frame.fill player @s ~ ~ ~ 1 0.6',
        tellraw('@s', PREFIX + [T('Somewhere in the far corner of the maze, stone grinds open. ', 'gray'), T('Find it - quietly.', 'gold', bold=True)]),
        'execute as @e[type=minecraft:marker,tag=bm.crypt_escape,distance=..40,sort=nearest,limit=1] at @s run function bm:crypt/escape_open'])
    fn('crypt/looted', [title('@s', 'actionbar', T("The skeleton's hands are empty. Someone already took this key. Find another crypt.", 'dark_gray'))])
    fn('crypt/too_early', [
        title('@s', 'actionbar', T("The skeleton's grip will not loosen... You feel watched.", 'dark_gray')),
        'execute as @e[type=minecraft:marker,tag=bm.crypt_ctrl,distance=..40,sort=nearest,limit=1,scores={bm.state=0}] at @s run function bm:crypt/begin',
        'execute as @e[type=minecraft:marker,tag=bm.crypt_ctrl,distance=..40,sort=nearest,limit=1,scores={bm.state=3}] at @s run function bm:crypt/begin'])
    fn('crypt/escape_open', [
        'fill ~-1 ~-1 ~-1 ~1 ~1 ~1 minecraft:light[level=6] replace minecraft:cracked_deepslate_bricks',
        'tag @s add bm.open', 'scoreboard players set @s bm.timer 0',
        'playsound minecraft:block.piston.contract block @a[distance=..16] ~ ~ ~ 1 0.5',
        'particle minecraft:dust_plume ~ ~0.5 ~ 0.4 0.6 0.4 0.01 25'])
    fn('crypt/escape_tick', [
        'scoreboard players add @s bm.timer 1',
        'execute if score @s bm.timer matches 10.. unless entity @a[distance=..1.4] run function bm:crypt/escape_close'])
    fn('crypt/escape_close', [
        'fill ~-1 ~-1 ~-1 ~1 ~1 ~1 minecraft:cracked_deepslate_bricks replace minecraft:light',
        'tag @s remove bm.open', 'playsound minecraft:block.piston.extend block @a[distance=..16] ~ ~ ~ 1 0.5'])


# ================================================================ ADMIN
def gen_admin():
    cats = {}
    for iid, c in CATEGORY.items():
        cats.setdefault(c, []).append(iid)
    allc = []
    for c, ids in cats.items():
        fn(f'admin/give/{c}', [give(i, 64 if ITEMS[i]['comps'].get('minecraft:max_stack_size') == 64 else 1) if c == 'currency' else give(i) for i in ids])
        allc.append(c)
    fn('admin/help', [tellraw('@s', PREFIX + [T('Admin commands', 'gold')]),
                      tellraw('@s', [T('/function bm:admin/give/<category>', 'yellow'), T('  categories: ' + ', '.join(sorted(allc)), 'gray')]),
                      tellraw('@s', [T('/function bm:admin/place_market', 'yellow'), T('  builds a Black Market at your feet', 'gray')]),
                      tellraw('@s', [T('/function bm:admin/place_graveyard', 'yellow'), T('  builds a graveyard + crypt at your feet', 'gray')]),
                      tellraw('@s', [T('/function bm:admin/place_frog_hut', 'yellow'), T("  builds the Frog with Mustache's swamp hut at your feet", 'gray')]),
                      tellraw('@s', [T('/locate structure bm:black_market', 'yellow'), T('  /  ', 'gray'), T('bm:graveyard', 'yellow'), T('  /  ', 'gray'), T('bm:frog_hut', 'yellow')]),
                      tellraw('@s', [T('/function bm:admin/uninstall', 'yellow'), T('  stops all loops before removing the pack', 'gray')])])
    fn('admin/place_market', ['execute positioned ~0.5 ~-6 ~-49.5 run kill @e[type=minecraft:marker,tag=bm.mkt,distance=..1]',   # (2.81: placed again on the same spot - one marker, not two)
                              'place template bm:black_market ~-38 ~-18 ~-96',
                              'tag @e[type=minecraft:marker,tag=bm.mkt,distance=..120] add bm.mclean',     # hand-placed: leave nearby spawners alone
                              tellraw('@s', PREFIX + [T("Market placed: you're at the end of its entrance tunnel. Walk north to the vault door.", 'gray')])])
    fn('admin/place_graveyard', ['place template bm:graveyard ~-15 ~-18 ~-2',
                                 tellraw('@s', PREFIX + [T('Graveyard placed (gate is at your feet, facing south).', 'gray')])])
    fn('admin/uninstall', ['schedule clear bm:loop/fast', 'schedule clear bm:loop/second',
                           *[f'scoreboard objectives remove {o}' for o in OBJECTIVES],
                           tellraw('@s', PREFIX + [T('Loops stopped. Now disable the data pack.', 'gray')])])


# per-player delayed effects: (countdown objective, function run when it reaches 1)
DELAYED = [('bm.sct', 'bm:lucky/reveal'), ('bm.l7', 'bm:lucky/l7_fireworks'), ('bm.sig', 'bm:blood/sigil_infuse')]
OBJECTIVES = ['bm.rng', 'bm.state', 'bm.timer', 'bm.deaths', 'bm.sneak', 'bm.csnd'] + [o for o, f in DELAYED] + [f'bm.b_{b}' for b in BUFFS]


# ================================================================ LOOPS
def gen_loops(second_mob_lines):
    fn('load', [
        'scoreboard objectives add bm.rng dummy', 'scoreboard objectives add bm.state dummy',
        'scoreboard objectives add bm.timer dummy', 'scoreboard objectives add bm.deaths deathCount',
        'scoreboard objectives add bm.sneak minecraft.custom:minecraft.sneak_time', 'scoreboard objectives add bm.csnd dummy',
        *[f'scoreboard objectives add {o} dummy' for o, f in DELAYED],
        *[f'scoreboard objectives add bm.b_{b} dummy' for b in BUFFS],
        'schedule function bm:loop/fast 5t replace', 'schedule function bm:loop/second 20t replace',
        tellraw('@a[tag=!bm.quiet]', PREFIX + [T((VERSION2 if PHASE2 else 'v1.29') + ' loaded. Ops: ', 'gray'), T('/function bm:admin/help', 'yellow')])])
    fn('tick', ['execute as @e[type=minecraft:marker,tag=bm.crypt_ctrl,scores={bm.state=1}] at @s run function bm:crypt/seq',
                *[f'execute as @a[scores={{{o}=1}}] at @s run function {f}' for o, f in DELAYED],
                *[f'scoreboard players remove @a[scores={{{o}=2..}}] {o} 1' for o, f in DELAYED]])
    fast = [
        'tag @a remove bm.haskey',
        'execute as @a if items entity @s container.* *[minecraft:custom_data~{bm:"market_key"}] run tag @s add bm.haskey',
        'execute as @a[tag=!bm.haskey] if items entity @s weapon.offhand *[minecraft:custom_data~{bm:"market_key"}] run tag @s add bm.haskey',
        # zones
        'execute as @a[gamemode=survival,tag=!bm.adv] at @s if block ~ ~-0.2 ~ #bm:zone_floor_m if entity @e[type=minecraft:marker,tag=bm.zone_m,distance=..28] run function bm:zone/enter',
        'execute as @a[gamemode=survival,tag=!bm.adv] at @s if block ~ ~-0.2 ~ #bm:zone_floor if entity @e[type=minecraft:marker,tag=bm.zone_c,distance=..30] run function bm:zone/enter',
        'execute as @a[tag=bm.adv] at @s unless entity @e[type=minecraft:marker,tag=bm.zone_m,distance=..30] unless entity @e[type=minecraft:marker,tag=bm.zone_c,distance=..32] run function bm:zone/exit',
        'tag @a[tag=bm.adv,gamemode=!adventure] remove bm.adv',
        # market
        'execute as @e[type=minecraft:marker,tag=bm.market_door] at @s run function bm:market/door',
        'execute as @e[type=minecraft:marker,tag=bm.market_hall] at @s as @a[distance=..27,tag=!bm.haskey,gamemode=!creative,gamemode=!spectator] at @s if block ~ ~-0.2 ~ #bm:market_floor run function bm:market/kick',
        # crypt
        'execute as @e[type=minecraft:marker,tag=bm.crypt_trigger] at @s if entity @a[distance=..6,gamemode=!spectator] run function bm:crypt/trigger',
        'execute as @e[type=minecraft:marker,tag=bm.key_altar] at @s as @a[distance=..2,scores={bm.sneak=1..},tag=!bm.haskey,gamemode=!spectator] at @s run function bm:crypt/take_key',
        'scoreboard players reset @a bm.sneak',
    ]
    for cid, (slot, fx) in COSMETICS.items():
        fast.append(f'execute as @a[gamemode=!spectator] if items entity @s {slot} *[minecraft:custom_data~{{bm_fx:"{cid}"}}] at @s run particle {fx}')
    fast.append('schedule function bm:loop/fast 5t replace')
    fn('loop/fast', fast)
    # (2.58: a boss with Resistance could survive the void for ever - and blocked its own respawn: now it's removed outright)
    fn('despawn_far', ['tp @s ~ -400 ~', 'kill @s'])
    second = ['scoreboard players reset @a bm.csnd'] + list(second_mob_lines) + [
        'execute as @e[tag=bm.tiered,tag=!bm.hhm,tag=!bm.salboss,tag=!bm.monstrosity,tag=!bm.herald,tag=!bm.dgmob] at @s unless dimension bm:gutter unless entity @a[distance=..100] run function bm:despawn_far',   # (3.4p: never a dungeon's own - its room keeps and clears them: a Dread wave went with you out of the room)     # (2.64: never the heist's own - a knocked-out crew left the vault boss to vanish, an instant win)
        # (2.82c) the Blood Moon's bosses come from a monster's spawn, anywhere up to 128 blocks off: at 100 the sweep took them the
        #  second they rose (the Arachno-Lantern "died" on the spot; a natural Monstrosity was never seen). They go at 160.
        # (3.0g, the owner: "it still immediately died when it naturally spawned") the Arachno-Lantern stays till the Blood Moon ends
        #  (phase82) - or nobody is online; only one grown from a gourd (bm.called) still goes when it's left 160 off
        'execute as @e[tag=bm.tiered,tag=!bm.hhm,tag=bm.salboss,tag=bm.called] at @s unless entity @a[distance=..160] run function bm:despawn_far',
        'execute unless entity @a as @e[tag=bm.tiered,tag=!bm.hhm,tag=bm.salboss] at @s run function bm:despawn_far',
        'execute as @e[tag=bm.tiered,tag=!bm.hhm] if entity @s[tag=bm.monstrosity] at @s unless entity @a[distance=..160] run function bm:despawn_far',
        'execute as @e[tag=bm.tiered,tag=!bm.hhm] if entity @s[tag=bm.herald] at @s unless entity @a[distance=..160] run function bm:despawn_far',
        'execute as @e[tag=bm.lucky] at @s run particle minecraft:wax_on ~ ~1 ~ 0.3 0.5 0.3 0 3',
        'execute as @e[tag=bm.goose] at @s run particle minecraft:wax_on ~ ~0.5 ~ 0.3 0.3 0.3 0 5',
        'execute as @e[tag=bm.prime] at @s run particle minecraft:happy_villager ~ ~0.8 ~ 0.3 0.3 0.3 0 1',
        'execute as @e[type=minecraft:marker,tag=bm.npc_spawn] at @s run function bm:npc/spawn',
        'execute as @e[type=minecraft:marker,tag=bm.market_hall] at @s run tp @e[type=#bm:hostile,distance=..26,tag=!bm.wil_body] ~ -400 ~',
        'execute as @e[type=minecraft:marker,tag=bm.crypt_ctrl] unless score @s bm.state = @s bm.state run scoreboard players set @s bm.state 0',
        'execute as @e[type=minecraft:marker,tag=bm.crypt_ctrl] at @s run effect give @a[distance=..26,gamemode=survival,tag=!bm.adv] minecraft:mining_fatigue 3 2 true',
        'execute as @e[type=minecraft:marker,tag=bm.crypt_ctrl,scores={bm.state=2}] at @s run function bm:crypt/watch',
        'execute as @e[type=minecraft:marker,tag=bm.crypt_ctrl,scores={bm.state=3}] at @s run function bm:crypt/cooldown',
        # 1.7: altar keys placed by older versions stop glowing through walls
        'execute as @e[type=minecraft:item_display,tag=bm.key_display,tag=!bm.kfix] run data merge entity @s {Glowing:0b}',
        'tag @e[type=minecraft:item_display,tag=bm.key_display,tag=!bm.kfix] add bm.kfix',
        'function bm:buffs/reapply',
        'execute as @a[scores={bm.deaths=1..}] run function bm:buffs/on_death',
        'execute as @a if items entity @s armor.head *[minecraft:custom_data~{bm:"lens_of_truth"}] run effect give @s minecraft:night_vision 15 0 true',
        'schedule function bm:loop/second 20t replace',
    ]
    fn('loop/second', second)


# ================================================================ TAGS / WORLDGEN / META
MARKET_BIOMES = ['badlands', 'bamboo_jungle', 'beach', 'birch_forest', 'cherry_grove', 'cold_ocean', 'dark_forest', 'deep_cold_ocean',
                 'deep_frozen_ocean', 'deep_lukewarm_ocean', 'deep_ocean', 'desert', 'dripstone_caves', 'eroded_badlands', 'flower_forest',
                 'forest', 'frozen_ocean', 'frozen_peaks', 'frozen_river', 'grove', 'ice_spikes', 'jagged_peaks', 'jungle', 'lukewarm_ocean',
                 'lush_caves', 'mangrove_swamp', 'meadow', 'mushroom_fields', 'ocean', 'old_growth_birch_forest', 'old_growth_pine_taiga',
                 'old_growth_spruce_taiga', 'pale_garden', 'plains', 'river', 'savanna', 'savanna_plateau', 'snowy_beach', 'snowy_plains',
                 'snowy_slopes', 'snowy_taiga', 'sparse_jungle', 'stony_peaks', 'stony_shore', 'sulfur_caves', 'sunflower_plains', 'swamp',
                 'taiga', 'warm_ocean', 'windswept_forest', 'windswept_gravelly_hills', 'windswept_hills', 'windswept_savanna',
                 'wooded_badlands']        # every Overworld biome except the Deep Dark (no sculk shriekers in market walls)
HOSTILE = ['zombie', 'husk', 'drowned', 'skeleton', 'stray', 'bogged', 'wither_skeleton', 'spider', 'cave_spider', 'creeper',
           'enderman', 'witch', 'blaze', 'slime', 'magma_cube', 'phantom', 'pillager', 'vindicator', 'evoker', 'silverfish',
           'endermite', 'zombie_villager', 'breeze', 'creaking', 'piglin_brute', 'hoglin', 'zoglin', 'ghast', 'shulker',
           'parched', 'ravager', 'vex', 'guardian']


def gen_tags_worldgen():
    wjson('minecraft/tags/function/load.json', {'values': ['bm:load']})
    wjson('minecraft/tags/function/tick.json', {'values': []})      # (3.4s: the clock - bm:tick, bm:zone/tick and the loops - is the Companion's: modtick.py)
    wjson('bm/tags/block/market_floor.json', {'values': sorted(set(S.MARKET_FLOOR) | {'minecraft:' + b for b in M2.FLOOR_BLOCKS})})
    wjson('bm/tags/block/zone_floor.json', {'values': sorted(set(S.MARKET_FLOOR + S.CRYPT_FLOOR) | {'minecraft:' + b for b in M2.FLOOR_BLOCKS})})
    wjson('bm/tags/entity_type/hostile.json', {'values': [{'id': f'minecraft:{h}', 'required': False} for h in HOSTILE]})
    # structures
    wjson('bm/tags/worldgen/biome/has_structure/black_market.json', {'values': [f'minecraft:{b}' for b in MARKET_BIOMES]})
    wjson('bm/tags/worldgen/biome/has_structure/graveyard.json', {'values': [
        {'id': f'minecraft:{b}', 'required': False} for b in
        ['plains', 'sunflower_plains', 'forest', 'flower_forest', 'birch_forest', 'dark_forest', 'taiga', 'snowy_taiga',
         'snowy_plains', 'swamp', 'meadow', 'savanna', 'pale_garden', 'old_growth_spruce_taiga', 'old_growth_pine_taiga']]})
    wjson('bm/tags/worldgen/structure/black_market.json', {'values': ['bm:black_market']})
    wjson('bm/tags/worldgen/structure/graveyard.json', {'values': ['bm:graveyard']})
    wjson('bm/tags/worldgen/structure/frog_hut.json', {'values': ['bm:frog_hut']})
    wjson('bm/tags/worldgen/structure/crash_site.json', {'values': ['bm:crash_site']})
    wjson('bm/tags/worldgen/biome/has_structure/crash_site.json', {'values': [f'minecraft:{b}' for b in (
        'plains', 'sunflower_plains', 'desert', 'savanna', 'savanna_plateau', 'badlands', 'wooded_badlands', 'snowy_plains', 'meadow',
        'taiga', 'snowy_taiga', 'forest', 'birch_forest', 'windswept_hills', 'cherry_grove', 'pale_garden')]})
    wjson('bm/tags/worldgen/biome/has_structure/frog_hut.json', {'values': ['minecraft:swamp', 'minecraft:mangrove_swamp']})
    # 1.15: motherships hover ~200 up over open land and sea (not over the high peaks, which reach the hull)
    wjson('bm/tags/worldgen/structure/mothership.json', {'values': ['bm:mothership']})
    wjson('bm/tags/worldgen/biome/has_structure/mothership.json', {'values': [f'minecraft:{b}' for b in MARKET_BIOMES if b not in (
        'dripstone_caves', 'lush_caves', 'sulfur_caves', 'jagged_peaks', 'frozen_peaks', 'stony_peaks', 'snowy_slopes', 'grove')]})
    wjson('bm/tags/worldgen/structure/red_mothership.json', {'values': ['bm:red_mothership']})
    wjson('bm/tags/worldgen/biome/has_structure/red_mothership.json', {'values': [f'minecraft:{b}' for b in MARKET_BIOMES if b not in (
        'dripstone_caves', 'lush_caves', 'sulfur_caves', 'jagged_peaks', 'frozen_peaks', 'stony_peaks', 'snowy_slopes', 'grove')]})
    for sid, step, height, proj, adapt, spacing, sep, salt in [
            ('black_market', 'underground_structures',
             {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': -40}, 'max_inclusive': {'absolute': -14}}, None, 'none', 36, 14, 73519421),
            ('graveyard', 'surface_structures', {'absolute': -1}, 'WORLD_SURFACE_WG', 'beard_thin', 64, 28, 19840313),     # 2.75: yard + crypt pieces
            ('frog_hut', 'surface_structures', {'absolute': -4}, 'WORLD_SURFACE_WG', 'none', 40, 14, 31415926),
            ('crash_site', 'surface_structures', {'absolute': 0}, 'WORLD_SURFACE_WG', 'none', 44, 16, 70707070),        # 2.13: a seed marker; carved at runtime
            ('mothership', 'surface_structures', {'absolute': R25.SKY_Y}, None, 'none', 200, 80, 19470708),          # 2.13: ~3x rarer again (was 120/50)
            ('red_mothership', 'surface_structures', {'absolute': R25.SKY_Y + 6}, None, 'none', 420, 160, 66613013)]:  # 2.13: the Vorn Dreadnought
        # 1.13: no natural monster spawns anywhere inside a market's bounds
        so = {'monster': {'bounding_box': 'full', 'spawns': []}} if sid in ('black_market', 'mothership', 'red_mothership') else {}
        s = {'type': 'minecraft:jigsaw', 'biomes': f'#bm:has_structure/{sid}', 'step': step, 'spawn_overrides': so,
             'terrain_adaptation': adapt, 'start_pool': f'bm:{sid}/start', 'size': 2 if sid == 'graveyard' else 1, 'start_height': height,
             'max_distance_from_center': 80, 'use_expansion_hack': False, 'liquid_settings': 'ignore_waterlogging'}
        if proj: s['project_start_to_heightmap'] = proj
        wjson(f'bm/worldgen/structure/{sid}.json', s)
        wjson(f'bm/worldgen/template_pool/{sid}/start.json', {'fallback': 'minecraft:empty', 'elements': [
            {'weight': 1, 'element': {'element_type': 'minecraft:single_pool_element', 'location': f'bm:{sid}_top' if sid == 'graveyard' else f'bm:{sid}',
                                      'projection': 'rigid', 'processors': 'minecraft:empty'}}]})
        wjson(f'bm/worldgen/structure_set/{sid}.json', {'structures': [{'structure': f'bm:{sid}', 'weight': 1}],
                                                         'placement': {'type': 'minecraft:random_spread', 'spacing': spacing,
                                                                       'separation': sep, 'salt': salt}})
    # 2.75: the graveyard's crypt hangs under its yard (structures.graveyard_pieces)
    wjson('bm/worldgen/template_pool/graveyard/crypt.json', {'fallback': 'minecraft:empty', 'elements': [
        {'weight': 1, 'element': {'element_type': 'minecraft:single_pool_element', 'location': 'bm:graveyard_crypt',
                                  'projection': 'rigid', 'processors': 'minecraft:empty'}}]})
    # templates
    MB = M2.build()                              # 2.81: the Black Market 3 rat town (market3.py; market2.py keeps the shared helpers)
    MB.export(path('data', 'bm', 'structure', 'black_market.nbt'))
    # (2.82b) the market's protected ground: every block the town has anyone standing on - shops' planks, docks, stairs, rugs,
    # the Lookout's rock - not just the street floors (a player who never stepped on one never went into adventure mode)
    stand = set()
    for (x, y, z), st in MB.b.items():
        if M2.is_full(st) or 'water' in st or 'lava' in st: continue
        below = MB.b.get((x, y - 1, z))
        if below and not below.startswith(('minecraft:air', 'minecraft:cave_air', 'minecraft:water', 'minecraft:lava', 'minecraft:light')):
            stand.add(below.split('[')[0])
    wjson('bm/tags/block/zone_floor_m.json', {'values': sorted(stand | set(S.MARKET_FLOOR) | {'minecraft:' + b for b in M2.FLOOR_BLOCKS})})
    # its static proofs run in a separate interpreter: they borrow the Phase 2 walker, whose package registers items
    import subprocess
    r = subprocess.run([sys.executable, '-c', 'import market3, sys; e = market3.check(market3.build()); print("\\n".join(e)); sys.exit(1 if e else 0)'],
                       cwd=os.path.dirname(os.path.abspath(__file__)), capture_output=True, text=True)
    if r.returncode: raise SystemExit('market3 check failed:\n' + r.stdout + r.stderr)
    GYB = S.build_graveyard()
    GYB.export(path('data', 'bm', 'structure', 'graveyard.nbt'))
    for nm, piece in zip(('top', 'crypt'), S.graveyard_pieces(GYB)):
        if nm == 'top' and PHASE2: R203.mark_graveyard(piece)          # 2.92: it settles into the land (phase203)
        piece.export(path('data', 'bm', 'structure', f'graveyard_{nm}.nbt'))
    S.build_frog_hut().export(path('data', 'bm', 'structure', 'frog_hut.nbt'))
    R32.build_crash_seed().export(path('data', 'bm', 'structure', 'crash_site.nbt'))         # 2.13: the crater is carved at runtime
    R32.build_crash_saucer().export(path('data', 'bm', 'structure', 'crash_saucer.nbt'))
    R25.build_mothership().export(path('data', 'bm', 'structure', 'mothership.nbt'))
    R32.build_dreadnought().export(path('data', 'bm', 'structure', 'red_mothership.nbt'))
    for red in (False, True):
        r = subprocess.run([sys.executable, '-c', f'import phase25, sys; e = phase25.check_mothership(phase25.build_mothership(red={red})); print("\\n".join(e)); sys.exit(1 if e else 0)'],
                           cwd=os.path.dirname(os.path.abspath(__file__)), capture_output=True, text=True)
        if r.returncode: raise SystemExit(f'mothership check failed (red={red}):\n' + r.stdout + r.stderr)
    # (3.1t) no lore line past items.LORE_MAX: tooltips don't wrap (a plain line given to item() is wrapped; one added later isn't)
    _flat = lambda n: n if isinstance(n, str) else (n.get('text', '') + ''.join(_flat(e) for e in n.get('extra', []))) if isinstance(n, dict) else ''.join(_flat(e) for e in n) if isinstance(n, list) else ''
    _long = [(iid, _flat(l)) for iid, it in ITEMS.items() for l in it.get('comps', {}).get('minecraft:lore', []) if len(_flat(l)) > I.LORE_MAX]
    assert not _long, f'lore lines over {I.LORE_MAX} characters (wrap them with items._wrap_dots): {_long[:5]}'
    # item loot tables (handy for /loot and for other packs)
    for iid in ITEMS:
        wjson(f'bm/loot_table/items/{iid}.json', {'pools': [{'rolls': 1, 'entries': [loot_entry(iid)]}]})


def build(out_dir):
    global OUT
    OUT = out_dir
    if os.path.exists(OUT): shutil.rmtree(OUT)
    os.makedirs(OUT)
    with open(path('pack.mcmeta'), 'w') as f:
        json.dump({'pack': {'description': [{'text': 'Black Market ', 'color': 'dark_purple', 'bold': True},
                                            {'text': (f'{VERSION2} (Java 26.4)' if PHASE2 else 'v1.28 (Java 26.4)'), 'color': 'gray'}],
                            'min_format': [129, 0], 'max_format': 129}}, f, indent=1)
    gen_npcs()
    second = gen_mobs()
    gen_feasts()
    gen_lucky()
    gen_maps_skins()
    gen_chest_loot()
    gen_structures_logic()
    gen_loops(second)
    P.generate(sys.modules[__name__])
    Q.generate(sys.modules[__name__])
    R.generate(sys.modules[__name__])
    R18.generate(sys.modules[__name__])
    R19.generate(sys.modules[__name__])
    R20.generate(sys.modules[__name__])
    R21.generate(sys.modules[__name__])
    R22.generate(sys.modules[__name__])
    R23.generate(sys.modules[__name__])
    R24.generate(sys.modules[__name__])
    R25.generate(sys.modules[__name__])
    R26.generate(sys.modules[__name__])
    R27.generate(sys.modules[__name__])
    R32.generate(sys.modules[__name__])
    if PHASE2: p2.generate(sys.modules[__name__])
    gen_admin()
    Q.post_admin(sys.modules[__name__])
    R22.post_admin(sys.modules[__name__])
    R24.post_admin(sys.modules[__name__])
    R25.post_admin(sys.modules[__name__])
    R27.post_admin(sys.modules[__name__])
    R32.post_admin(sys.modules[__name__])
    if PHASE2: p2.post_admin(sys.modules[__name__])
    # 1.18: after everything they hook into exists (trader offers, Phase 2 credits, admin help/uninstall)
    R28.generate(sys.modules[__name__])
    R29.generate(sys.modules[__name__])
    R30.generate(sys.modules[__name__])
    R31.generate(sys.modules[__name__])
    R33.generate(sys.modules[__name__])          # 2.13: after the 1.18 menus it adds to (p28/act)
    R34.generate(sys.modules[__name__])
    R35.generate(sys.modules[__name__])
    R36.generate(sys.modules[__name__])
    R37.generate(sys.modules[__name__])
    R38.generate(sys.modules[__name__])
    R39.generate(sys.modules[__name__])
    R40.generate(sys.modules[__name__])
    R41.generate(sys.modules[__name__])
    R42.generate(sys.modules[__name__])
    R43.generate(sys.modules[__name__])
    R44.generate(sys.modules[__name__])
    R45.generate(sys.modules[__name__])
    R46.generate(sys.modules[__name__])
    R47.generate(sys.modules[__name__])
    R48.generate(sys.modules[__name__])
    R49.generate(sys.modules[__name__])
    R50.generate(sys.modules[__name__])
    R51.generate(sys.modules[__name__])
    R52.generate(sys.modules[__name__])
    R53.generate(sys.modules[__name__])
    R54.generate(sys.modules[__name__])
    R55.generate(sys.modules[__name__])
    R56.generate(sys.modules[__name__])
    R57.generate(sys.modules[__name__])
    R58.generate(sys.modules[__name__])
    R59.generate(sys.modules[__name__])
    R60.generate(sys.modules[__name__])
    R61.generate(sys.modules[__name__])
    R62.generate(sys.modules[__name__])
    R63.generate(sys.modules[__name__])
    R64.generate(sys.modules[__name__])
    R65.generate(sys.modules[__name__])
    R66.generate(sys.modules[__name__])
    R67.generate(sys.modules[__name__])
    R68.generate(sys.modules[__name__])
    R69.generate(sys.modules[__name__])
    R70.generate(sys.modules[__name__])
    R71.generate(sys.modules[__name__])
    R72.generate(sys.modules[__name__])
    R73.generate(sys.modules[__name__])
    R74.generate(sys.modules[__name__])
    R75.generate(sys.modules[__name__])
    R76.generate(sys.modules[__name__])
    R77.generate(sys.modules[__name__])
    R78.generate(sys.modules[__name__])
    R79.generate(sys.modules[__name__])
    R80.generate(sys.modules[__name__])
    R81.generate(sys.modules[__name__])
    R82.generate(sys.modules[__name__])
    R83.generate(sys.modules[__name__])
    R84.generate(sys.modules[__name__])
    R85.generate(sys.modules[__name__])
    R86.generate(sys.modules[__name__])
    R87.generate(sys.modules[__name__])
    R88.generate(sys.modules[__name__])
    R89.generate(sys.modules[__name__])
    R90.generate(sys.modules[__name__])
    R91.generate(sys.modules[__name__])
    R92.generate(sys.modules[__name__])
    R93.generate(sys.modules[__name__])
    R94.generate(sys.modules[__name__])
    R96.generate(sys.modules[__name__])
    R97.generate(sys.modules[__name__])
    R98.generate(sys.modules[__name__])
    R99.generate(sys.modules[__name__])
    R100.generate(sys.modules[__name__])
    R101.generate(sys.modules[__name__])
    R102.generate(sys.modules[__name__])
    R103.generate(sys.modules[__name__])
    R104.generate(sys.modules[__name__])
    R105.generate(sys.modules[__name__])
    R110.generate(sys.modules[__name__])
    R111.generate(sys.modules[__name__])
    R112.generate(sys.modules[__name__])
    R113.generate(sys.modules[__name__])
    R114.generate(sys.modules[__name__])
    R115.generate(sys.modules[__name__])
    R116.generate(sys.modules[__name__])
    R117.generate(sys.modules[__name__])
    R118.generate(sys.modules[__name__])
    R119.generate(sys.modules[__name__])
    R120.generate(sys.modules[__name__])
    R121.generate(sys.modules[__name__])
    R122.generate(sys.modules[__name__])
    R123.generate(sys.modules[__name__])
    R124.generate(sys.modules[__name__])
    R125.generate(sys.modules[__name__])
    R126.generate(sys.modules[__name__])
    R127.generate(sys.modules[__name__])
    R128.generate(sys.modules[__name__])
    R129.generate(sys.modules[__name__])
    R130.generate(sys.modules[__name__])
    if PHASE2: R131.generate(sys.modules[__name__])
    if PHASE2: R132.generate(sys.modules[__name__])
    if PHASE2: R145.generate_early(sys.modules[__name__])
    if PHASE2: R163.generate_early(sys.modules[__name__])
    if PHASE2: R170.generate_early(sys.modules[__name__])
    if PHASE2: R185.generate_early(sys.modules[__name__])
    if PHASE2: R186.generate_early(sys.modules[__name__])
    if PHASE2: R187.generate_early(sys.modules[__name__])
    if PHASE2: R189.generate_early(sys.modules[__name__])
    if PHASE2: R190.generate_early(sys.modules[__name__])
    if PHASE2: R191.generate_early(sys.modules[__name__])
    if PHASE2: R193.generate_early(sys.modules[__name__])
    if PHASE2: R194.generate_early(sys.modules[__name__])
    if PHASE2: R195.generate_early(sys.modules[__name__])
    if PHASE2: R196.generate_early(sys.modules[__name__])
    if PHASE2: R197.generate_early(sys.modules[__name__])
    if PHASE2: R198.generate_early(sys.modules[__name__])
    if PHASE2: R227.generate_early(sys.modules[__name__])
    if PHASE2: R228.generate_early(sys.modules[__name__])
    if PHASE2: R229.generate_early(sys.modules[__name__])
    if PHASE2: R231.generate_early(sys.modules[__name__])
    if PHASE2: R232.generate_early(sys.modules[__name__])
    if PHASE2: R235.generate_early(sys.modules[__name__])
    if PHASE2: R236.generate_early(sys.modules[__name__])
    if PHASE2: R239.generate_early(sys.modules[__name__])
    if PHASE2: R243.generate_early(sys.modules[__name__])
    if PHASE2: R252.generate_early(sys.modules[__name__])      # [mireling hook]
    if PHASE2: R254.generate_early(sys.modules[__name__])      # [keeper hook]
    if PHASE2 and RKF.ON: R262.generate_early(sys.modules[__name__])      # 3.0k: the Rat King's Raid Contract
    for _m in (F5PH if PHASE2 else ()): _m.generate_early(sys.modules[__name__])      # 3.1: the new followers' Raid Contracts
    if PHASE2: R211.generate_early(sys.modules[__name__])
    if PHASE2: R213.generate_early(sys.modules[__name__])
    if PHASE2: R199.generate_early(sys.modules[__name__])
    if PHASE2: R200.generate_early(sys.modules[__name__])
    if PHASE2: R133.generate(sys.modules[__name__])
    if PHASE2: R134.generate(sys.modules[__name__])
    if PHASE2: R135.generate(sys.modules[__name__])
    if PHASE2: R136.generate(sys.modules[__name__])
    if PHASE2: R137.generate(sys.modules[__name__])
    if PHASE2: R138.generate(sys.modules[__name__])
    if PHASE2: R139.generate(sys.modules[__name__])
    R140.generate(sys.modules[__name__])
    if PHASE2: R141.generate(sys.modules[__name__])
    if PHASE2: R142.generate(sys.modules[__name__])
    if PHASE2: R144.generate(sys.modules[__name__])
    if PHASE2: R145.generate(sys.modules[__name__])
    if PHASE2: R163.generate(sys.modules[__name__])
    R146.generate(sys.modules[__name__])
    R147.generate(sys.modules[__name__])
    R148.generate(sys.modules[__name__])
    R149.generate(sys.modules[__name__])
    if PHASE2: R150.generate(sys.modules[__name__])
    if PHASE2: R151.generate(sys.modules[__name__])
    R152.generate(sys.modules[__name__])
    R250.settings(sys.modules[__name__])        # 2.99a: [market music hook] its switch in the settings dialog (before phase153 builds it)
    R153.generate(sys.modules[__name__])
    R154.generate(sys.modules[__name__])
    R155.generate(sys.modules[__name__])
    R156.generate(sys.modules[__name__])
    R157.generate(sys.modules[__name__])
    R158.generate(sys.modules[__name__])
    R159.generate(sys.modules[__name__])
    R160.generate(sys.modules[__name__])
    if PHASE2: R164.generate(sys.modules[__name__])
    if PHASE2: R165.generate(sys.modules[__name__])
    if PHASE2: R166.generate(sys.modules[__name__])
    if PHASE2: R167.generate(sys.modules[__name__])
    R168.generate(sys.modules[__name__])
    if PHASE2: R169.generate(sys.modules[__name__])
    if PHASE2: R170.generate(sys.modules[__name__])
    if PHASE2: R185.generate(sys.modules[__name__])
    if PHASE2: R186.generate(sys.modules[__name__])
    if PHASE2: R187.generate(sys.modules[__name__])
    if PHASE2: R189.generate(sys.modules[__name__])
    if PHASE2: R190.generate(sys.modules[__name__])
    if PHASE2: R191.generate(sys.modules[__name__])
    if PHASE2: R193.generate(sys.modules[__name__])
    if PHASE2: R194.generate(sys.modules[__name__])
    if PHASE2: R196.generate(sys.modules[__name__])
    if PHASE2: R195.generate(sys.modules[__name__])
    if PHASE2: R197.generate(sys.modules[__name__])
    if PHASE2: R198.generate(sys.modules[__name__])
    if PHASE2: R227.generate(sys.modules[__name__])      # 2.95d: Kettle
    if PHASE2: R228.generate(sys.modules[__name__])      # 2.96: Rufus
    if PHASE2: R229.generate(sys.modules[__name__])      # 2.97: Henry and Nia
    if PHASE2: R234.generate(sys.modules[__name__])      # 2.96c: riding Bender, the cuddle, the Dog Pile
    if PHASE2: R231.generate(sys.modules[__name__])      # 2.98: the Gem
    if PHASE2: R232.generate(sys.modules[__name__])      # 2.98: the Gutter Gentry
    if PHASE2: R233.generate(sys.modules[__name__])      # 2.96a: the Creative Forms' looks, on and off
    if PHASE2: R210.generate(sys.modules[__name__])
    if PHASE2: R211.generate(sys.modules[__name__])
    if PHASE2: R212.generate(sys.modules[__name__])
    if PHASE2: R213.generate(sys.modules[__name__])
    if PHASE2: R214.generate(sys.modules[__name__])
    if PHASE2: R235.generate(sys.modules[__name__])      # 2.97: the Doodles (after the Glitched Cartridge: the Cursor comes out of one)
    if PHASE2 and __import__('fol5flag').DOODLEMOB: __import__('phase263').generate(sys.modules[__name__])      # 3.1: the Doodle Mob's forms
    if PHASE2: R236.generate(sys.modules[__name__])      # 2.97: the Lightbringer and the Pale Dryad
    if PHASE2: R239.generate(sys.modules[__name__])      # 2.98: the Bound Sovereign
    if PHASE2: R243.generate(sys.modules[__name__])      # 2.99: Vexis, the Unlinked
    if PHASE2: R252.generate(sys.modules[__name__])      # 3.00: [mireling hook] the Mireling
    if PHASE2: R254.generate(sys.modules[__name__])      # 3.0: [keeper hook] the Keeper of Bonds (its meeting needs phase253's island: its box, its markers)
    if PHASE2 and RKF.ON: R262.generate(sys.modules[__name__])      # 3.0k: the Rat King, his coin and his Counting House (after phase76's pit: a friend's crew never draws him)
    for _m in (F5PH if PHASE2 else ()): _m.generate(sys.modules[__name__])      # 3.1: the new followers (after the Cartridge, Queen Pearl, the Gem: they're met through them)
    if PHASE2: R215.generate(sys.modules[__name__])
    if PHASE2: R216.generate(sys.modules[__name__])
    if PHASE2: R256.generate(sys.modules[__name__])      # 3.0b: the Pixel Creeper (its stock's in R216's, from import)
    if PHASE2: R199.generate(sys.modules[__name__])
    if PHASE2: R200.generate(sys.modules[__name__])
    if PHASE2: R201.generate(sys.modules[__name__])
    if PHASE2: R202.generate(sys.modules[__name__])
    if PHASE2: R203.generate(sys.modules[__name__])
    if PHASE2: R205.generate(sys.modules[__name__])
    if PHASE2: R206.generate(sys.modules[__name__])
    if PHASE2: R207.generate(sys.modules[__name__])
    if PHASE2: R188.generate(sys.modules[__name__])
    if PHASE2: R192.generate(sys.modules[__name__])
    if PHASE2: R208.generate(sys.modules[__name__])
    if PHASE2: R209.generate(sys.modules[__name__])
    if PHASE2: R210.hooks(sys.modules[__name__])
    R171.generate(sys.modules[__name__])
    R172.generate(sys.modules[__name__])
    R161.generate(sys.modules[__name__])
    if PHASE2: R162.generate(sys.modules[__name__])
    # 2.79: the mob rolls (elite, champion, lucky, prime, Blood Moon, invasion) leave alone a mob someone named or froze - a
    #  player's name-tagged pet, Wilfrey's body, the hidden trio's Eggbert, a statue: they were renamed and re-statted
    for _n, _lines in FUNCS.items():
        if _n.startswith('mobs/init/') and _lines and _lines[0] == 'tag @s add bm.seen':
            _lines[1:1] = ['execute if data entity @s CustomName run return 0', 'execute if data entity @s {NoAI:1b} run return 0',
                           # (3.4p: and one the pack summoned with tags of its own - Leo's drowned in their turtle shells came out of
                           #  the roll in diamond: #ptag, read before bm.seen goes on)
                           'execute if score #ptag bm.rng matches 1 run return 0']
            _lines[0:0] = ['scoreboard players set #ptag bm.rng 0', 'execute if data entity @s Tags[0] run scoreboard players set #ptag bm.rng 1']
    R95.generate(sys.modules[__name__])
    if PHASE2: R217.generate(sys.modules[__name__])      # 2.94m: Emma's Easter eggs (after her faces)
    if PHASE2: R218.generate(sys.modules[__name__])      # 2.94o: the raid reward overhaul (after every heist find)
    if PHASE2: R219.generate(sys.modules[__name__])      # 2.94r: more bonds (the pairs ride phase188's engine)
    R173.generate(sys.modules[__name__])        # 2.82t: it adjusts other phases' functions
    R174.generate(sys.modules[__name__])        # 2.83: it adjusts other phases' functions too
    R176.generate(sys.modules[__name__])        # 2.84a: hard mode
    R177.generate(sys.modules[__name__])        # 2.84a: Vesper
    if PHASE2: print('chips or tunings: %d of Vesper\'s tunings refuse a chipped item' % R216.finalize(sys.modules[__name__]))
    R178.generate(sys.modules[__name__])        # 2.84b: hard auctions, hard replays, community pots
    R179.generate(sys.modules[__name__])        # 2.84c: rebalance re-sync, alien gear, the Partner Wheel
    if PHASE2: R220.generate(sys.modules[__name__])      # 2.94r: the Follower Gallery (on the wheel's page; after the wheel)
    if PHASE2: R259.wheel(sys.modules[__name__])          # 3.0i: the wheel's Teams, Show/Sort, Sit all; Pearlman's card (after the wheel and its gallery)
    if PHASE2: R221.generate(sys.modules[__name__])      # 2.94t: shiny followers (after the wheel and the gallery)
    if PHASE2: R222.generate(sys.modules[__name__])      # 2.94u: dashes (after every follower's attacks)
    if PHASE2: R223.generate(sys.modules[__name__])      # 2.94u: signature moves
    if PHASE2: R224.generate(sys.modules[__name__])      # 2.94u: ...and the rest
    R225.generate(sys.modules[__name__])                 # 2.94x: the Smuggler's Waytoken
    if PHASE2: R226.generate(sys.modules[__name__])      # 2.95c: the Piercing Blow
    print('3.0g: Ethereal and Wraithfire forms - %d blow lines answer to them' % EFM.generate(sys.modules[__name__]))      # (every follower's blows written; before the attack kit and Might)
    print('3.4l: the form hidden, its powers kept - %d lines' % FTG.generate(sys.modules[__name__]))
    if PHASE2: print('bite impacts: %d followers' % atk.biters(sys.modules[__name__]))
    if PHASE2: print('alternate swings: %d followers' % atk.alternates(sys.modules[__name__]))
    if PHASE2: print('attack kit: %d follower blows with an impact, %d animations with a hit-stop' % atk.finalize(sys.modules[__name__]))
    R180.generate(sys.modules[__name__])        # 2.84d: Omni Token, golden dolls, Eldritch Panoply, King-beaters' hard mode
    R181.generate(sys.modules[__name__])        # 2.85a: Dread Nights, Stalkers, the golden cross, the Dread Totem
    R182.generate(sys.modules[__name__])        # 2.85b: angelic forging
    if PHASE2: R237.generate(sys.modules[__name__])      # 2.98: the Undercrown (after the Dread Nights: it ends them)
    if PHASE2: R238.generate(sys.modules[__name__])      # 2.98: the Dread Sovereign
    if PHASE2: R240.generate(sys.modules[__name__])      # 2.98a: the Undercrown's soundtrack (after the Sovereign: it reads its tags)
    if PHASE2: R241.generate(sys.modules[__name__])      # 2.99: the Vorn Armada (after the invasions and the reactors: it hooks them)
    if PHASE2: R242.generate(sys.modules[__name__])      # 2.99: Admiral Vexis (after the Armada: it reads its bridge)
    if PHASE2: R244.generate(sys.modules[__name__])      # 2.99: the Armada's soundtrack (after the Admiral: it reads its tags)
    if PHASE2: R245.generate(sys.modules[__name__])      # 2.99a: the Statue Knights (the Throne Gate's, the Command Lock's)
    if PHASE2: R246.generate(sys.modules[__name__])      # 2.99a: the Dread Mire (after phase181: it patches the Stalkers)
    if PHASE2: R252.late(sys.modules[__name__])          # 3.00: [mireling hook] a Mire's slayer credited, its seed; the Stalkers' nod (after phase246 and phase181)
    if PHASE2: print('3.0e: the Brood-Mire - its natural roll on %d mob kinds' % R258.generate(sys.modules[__name__]))      # (after phase241's waves, phase32's surge, phase52's jammer; before phase257: it asks for sprites)
    if PHASE2: R258.late(sys.modules[__name__])          # 3.0e: the Mireling's honour takes Brood Ichor; its Brood looks (after phase201, phase99 and phase252)
    if PHASE2: R257.generate(sys.modules[__name__])      # 3.0d: the death sprites (after the Sovereign, Vexis and the Mire: it makes the spawners they asked for)
    if PHASE2: R247.generate(sys.modules[__name__])      # 2.99a: holy bane
    R250.generate(sys.modules[__name__])                 # 2.99a: [market music hook] the market's music (after phase244/240/75: it yields to their music)
    print('2.99a: the Backpack - %d dungeon rebuilds fold open bags first' % len(R248.generate(sys.modules[__name__])))      # (after the boxes it reuses and the builds it guards)
    NOP.generate(sys.modules[__name__])                 # 3.0b: the Particle Toggler's menu
    if PHASE2: print('2.99a: the Rex mounts - %d parts a rex, the Mounts page on the wheel' % R249.generate(sys.modules[__name__]))      # (after the wheel, the Armada and Vexis it hooks; before phase184's escort row)
    for _m in (F5PH if PHASE2 else ()): getattr(_m, 'late', lambda G: None)(sys.modules[__name__])      # 3.1: what the new followers change of what's made after them (the Atomic Rex: phase249's mount)
    if PHASE2: print('3.0y: the Tide\'s Haste - on %d followers\' faint timers' % R201.late(sys.modules[__name__]))      # (after every follower is called in: phase98.CALLED)
    if PHASE2: print('3.0y: « Partners on %d partners\' own menus (%d dialogs)' % R179.late(sys.modules[__name__]))      # (after every follower's menu is made)
    if PHASE2: print('3.1a: Royal Pearl prices count the Rat Bank - %d counts, %d takes' % R199.late(sys.modules[__name__]))      # (after every pearl spender)
    if PHASE2: print('2.99a: the lockout - %d / %d boxes a second at most (the Undercrown / the Armada)' % R251.generate(sys.modules[__name__]))      # [lockout hook] (after phase237/241/245: it hooks their out, builds, solves and knights)
    if PHASE2: print('3.0a: no spawns in the deep - %d risers kept out of the boxes, %d mob rolls take a natural spawn there first' % R255.generate(sys.modules[__name__]))      # [no-spawn hook] (after phase237/241/246/181/32/82 and every mobs/init patch)
    if PHASE2: R253.generate(sys.modules[__name__])        # 3.0: the Loom Sanctuary (after every follower is registered: the compass counts them)
    if PHASE2: print('3.1v: The Fifty - %d dolls on the monument' % R281.generate(sys.modules[__name__]))      # (after the Loom Sanctuary: the compass's fifty)
    print('2.85c: the Rat Race - %d jobs, %d prizes in the draw' % R183.generate(sys.modules[__name__]))
    print('2.85d: %d new fight rooms, the rats\' calls, the Forge/Garden coin' % R184.generate(sys.modules[__name__]))
    print('2.83b: %d more kinds the den sells, %d coat-check lines widened' % R175.generate(sys.modules[__name__]))
    if PHASE2: print('3.0g: the heists mended and widened - %d hooks' % R3GH.generate(sys.modules[__name__]))      # (after phase175/184 and every room, guardian, bag and follower it hooks)
    if PHASE2: R259.bank(sys.modules[__name__])           # 3.0i: send to a player from the Rat Bank
    if PHASE2: R259.haul(sys.modules[__name__])           # 3.0i: the heist haul card (after every heist hook)
    if PHASE2: R259.bags(sys.modules[__name__])           # 3.0i: bags write what they hold into their lore (after phase248)
    print('2.88: the chatter switch in %d follower menus and on the wheel' % R123.finalize_chat(sys.modules[__name__]))
    if PHASE2: print('3.0j: handbook, settings -', R260.generate(sys.modules[__name__]))      # (after the chatter switch: it takes its place on the follower menus)
    if PHASE2: print('3.0k: the menus tidied -', __import__('phase261').generate(sys.modules[__name__]))      # (after phase260: it pages and words its menus too)
    if PHASE2: print('3.1: the guide -', __import__('phase276').generate(sys.modules[__name__]))      # (after phase260/261: its button joins the Handbook's front page)
    if PHASE2: R302.generate(sys.modules[__name__])      # (before the Rat Pack: it calls the jukebox's use)
    if PHASE2: print('3.1: the Rat Pack -', R277.generate(sys.modules[__name__]))
    if PHASE2: print('3.1: collector accounts -', R278.generate(sys.modules[__name__]))      # (after the Rat Pack: its Collectors page and auto-pack)      # (after the guide and every check of an item it holds; before the finalizers)
    if PHASE2: print('3.3a: life moments for the older followers - %d adopted' % __import__('life_old').adopt(sys.modules[__name__]))      # (before compsize: it twins their full-size moments too)
    if PHASE2: print('3.0d: companion size - %d rig functions twinned (Apophiss, Omega)' % __import__('compsize').finalize(sys.modules[__name__]))
    print('3.0g: protected ground - %d ways-in words rate-limited, %d places\' tags guarded' % __import__('guard').generate(sys.modules[__name__]))      # (after every place's way in is written)
    R28.finalize(sys.modules[__name__])
    print('market rebuild: %d entity tags cleared, %d per-market lines wait for the new town' % R168.finalize(sys.modules[__name__]))
    if PHASE2: print('3.1: the Rat Pack, late - %d more checks take the Pack' % R277.late(sys.modules[__name__]))      # (after the market rebuild and R28's finalize: their checks too)
    if PHASE2: print('3.1b: « Rat Pack on %d rows\' own menus (%d dialogs)' % R277.late_back(sys.modules[__name__]))
    if PHASE2:
        import phase279 as R279       # 3.1c: the Safekeeper - the Pack ID registry, the guard, the snapshots (after every objective is made)
        print('3.1c: the Safekeeper keeps %d objectives per player (%d chunks)' % R279.late(sys.modules[__name__]))
        import phase280 as R280       # 3.1f: hard mode hits back - Nullify (bosses, knights, mires, the Dread's mobs, the Armada's Vorn), Sunder, gift switches
        R280.generate(sys.modules[__name__])
        print('3.1f: Nullify in; Sunder on %d of Vexis\'s blows' % R280.late(sys.modules[__name__]))      # (after every item's menu is made)
        print('3.2h: a full house - %d followers\' calls ask who goes home (%d come back to their own menu)' % __import__('phase282').generate(sys.modules[__name__]))      # (after phase260's menus)
        __import__('phase283').generate(sys.modules[__name__])      # 3.2h: the companion mod's flag (#present bm.mod: 0 on every load, the mod sets 1 each tick)
        print('3.2i: the heist alarm is gone - %d tries pages without its switch; the Alarm Jammer bought back' % __import__('phase284').generate(sys.modules[__name__]))
        print('3.2l: the last %d bosses die staged (the Monstrosity, the Vorn three)' % __import__('phase285').generate(sys.modules[__name__]))      # (after phase16/32/67/149/241)
        print('3.2l: the characters\' themes - the Neighbor finds %d followers\' records' % __import__('phase286').generate(sys.modules[__name__]))      # (after phase79/97/124/152/187/199/260)
        print('3.2l: the hard fights, harder with the mod - %d datapack hooks' % __import__('phase287').generate(sys.modules[__name__]))      # (after phase197/238/242)
        print('3.2l: the kit with the mod - %d pairs and trios marked for it' % __import__('phase288').generate(sys.modules[__name__]))      # (after phase100/188's bonds)
        print('3.2l: protected ground with the mod - %d places and tags checked against Guard.java' % __import__('phase289').generate(sys.modules[__name__]))      # (after guard.py)
        print('3.2l: the Partner Wheel apart from the Rat Pack - %d partners on it' % __import__('phase290').generate(sys.modules[__name__]))      # (last: after every phase that adds to the Pack's use)
        print('3.2m: followers arrive on the floor before you - %d summons' % __import__('phase291').generate(sys.modules[__name__]))
        print('3.2n: battle modes and quiet followers - %d roots, %d functions, %d foe selectors, %d particle lines' % __import__('phase292').generate(sys.modules[__name__]))
        print('3.2n: one way back to Survival - %d ways out' % __import__('phase293').generate(sys.modules[__name__]))
        print('3.2p: Emma\'s menu, tidied - %d buttons on her page, %d in her Wraithfire Form' % __import__('phase294').generate(sys.modules[__name__]))
        print('3.2t: try them on - %d framed followers with a menu (%d looks, %d forms), %d figurines; %d owner reads asked of anchors too' % __import__('phase295').generate(sys.modules[__name__]))      # (last: phase68's, phase134's and every look's functions written)
        print('3.2t: on a stand - %d followers can stand on display on an armor stand (%d summoning items)' % __import__('phase296').generate(sys.modules[__name__]))      # (after phase295: its looks, forms and find)
        print('3.2t: a doll brings them back - %d dolls take a gift (%d different gifts)' % __import__('phase297').generate(sys.modules[__name__]))      # (after every doll's click is written)
        print('3.3c: 26.4\'s lists put to work - %d effects bosses shrug off, %d blocks mobs walk round' % __import__('phase298').generate(sys.modules[__name__]))
        print('3.4a: follower life - %d followers, %d duo and trio scenes, %d lines (the Companion reads bm:life/roster)' % __import__('phase299').generate(sys.modules[__name__]))
        print('3.5s: the Gem of Chaos, the pack\'s half - %d looks at the Tailor\'s, %d bonds' % R301.generate(sys.modules[__name__]))      # (last: after phase282's card, phase290's wheel)
        print('6.5: %d duos and %d trios for the new followers' % B6.finish(sys.modules[__name__]))
        print('4.4: an operator\'s switches - %d lines ask them' % __import__('phase303').generate(sys.modules[__name__]))      # (/bmcompanion switch)
    useitem.generate(sys.modules[__name__])
    R129.check(sys.modules[__name__])                     # 2.76: no menu button is shadowed by an earlier route
    if hasattr(sys.modules[__name__], 'HELP_BUILDER'): FUNCS['admin/help'] = HELP_BUILDER()      # 2.29: lists every admin command
    gen_tags_worldgen()
    print('allies:', allies.finalize(sys.modules[__name__]), 'friendly-fire lines now skip every follower')
    if PHASE2: print('royal might: %d follower damage lines scaled by Might (%d little functions)' % R201.finalize(sys.modules[__name__]))
    if PHASE2:
        import creative
        print('creative: %d lines set only the strings of a display\'s custom_model_data (the outfit flag beside them stays)' % creative.keep_flags(sys.modules[__name__]))      # 2.96a
    print('3.0b: the Particle Toggler - %d gear functions (%d particle lines) and %d loop lines answer to it' % NOP.apply(sys.modules[__name__]))      # (late: every phase's gear written; before noglow / optimize / prune)
    print('stillstand: %d rig animations hold still on a stand; %d arrival / going-home lines quiet on one' % stillstand.apply(sys.modules[__name__]))      # 3.4g
    print('noglow:', noglow.apply(sys.modules[__name__]), 'glow lines kept off invisible hosts')      # 2.80e
    print('3.4m outlive: %d invisibility lines leased; %d follow functions, %d host lines sent home at a stop (bm:mod/stop)' % __import__('outlive').apply(sys.modules[__name__]))
    print('3.4n parts placed by the Companion: %d place functions, %d parts; %d left to the pack' % __import__('modplace').apply(sys.modules[__name__]))
    print('3.4n the pack\'s dimensions kept by the Companion: %d loop lines in %d groups (bm:mod/dim/*)' % __import__('moddim').apply(sys.modules[__name__]))
    print('3.4n clicks answered by the Companion: %d loop lines, %d tags (bm:mod/click/*)' % __import__('modclick').apply(sys.modules[__name__]))
    print('3.4o faces kept by the Companion: %d followers (%d left to the pack)' % __import__('modfaces').apply(sys.modules[__name__]))
    print('3.4o honours kept by the Companion: %d followers, %d faint timers, regalia %d' % __import__('modhonours').apply(sys.modules[__name__]))
    print('3.4o display cases\' turning kept by the Companion: %d of 3' % __import__('modcases').apply(sys.modules[__name__]))
    print('3.4o looks kept by the Companion: %d auras, %d sparkles' % __import__('modlooks').apply(sys.modules[__name__]))
    print('3.4p leaps hold their move to the landing: %d moves' % __import__('leaphold').apply(sys.modules[__name__]))
    print('3.4p follow rules kept by the Companion: %d followers (%d left to the pack)' % __import__('modfollow').apply(sys.modules[__name__]))
    print('3.4q golden dolls\' gifts wait for someone near: %d dolls (%d left to the pack)' % __import__('moddolls').apply(sys.modules[__name__]))
    print('3.4q orphan checks kept by the Companion: %d hosts (%d left to the pack); %d fire-salve lines wait for a bm.gvfire player' % __import__('modorph').apply(sys.modules[__name__]))
    print('3.4r follower bookkeeping kept by the Companion: %d unridden, %d salve, %d blood, %d wheel keeps, %d come-backs, %d unlit (%d lines gone)' % __import__('modkeep').apply(sys.modules[__name__]))
    print('3.4q the Champion\'s regalia kept by the Companion: %d Champions, %d pieces' % __import__('modregalia').apply(sys.modules[__name__]))
    print('3.4p pairs and Champion strikes kept by the Companion: %d pair checks, %d strikes (%d left to the pack)' % __import__('modpairs').apply(sys.modules[__name__]))
    print('3.4n loop lines that wait for their entities: %d lines, %d tags (#<tag> bm.mtag)' % __import__('modtags').apply(sys.modules[__name__]))
    print('3.4p new-mob rolls that wait for a new mob: %d lines, %d kinds (#<kind> bm.mseen)' % __import__('modseen').apply(sys.modules[__name__]))
    print('3.4p loop lines that wait for an item on the ground: %d lines, %d items (#<id> bm.mdrop)' % __import__('moddrops').apply(sys.modules[__name__]))
    print('3.4n loop lines that wait for their item: %d lines, %d items (#<id> bm.mitem)' % __import__('moditems').apply(sys.modules[__name__]))
    print('3.4r the Companion is required: %d fallback lines, %d place functions trimmed, %d functions only they called dropped' % __import__('nofallback').apply(sys.modules[__name__]))
    print('omega tithe: %d custom-mob loot tables, %d currency pools tripled' % R172.finalize(sys.modules[__name__]))
    print('2.82t: %d loot tables, %d pools of map pieces / Skiff parts give one you lack' % R173.finalize(sys.modules[__name__]))
    for line in optimize.optimize(sys.modules[__name__]): print('optimize:', line)      # 2.15: cheaper entity selectors, quiet dungeons/markets
    print('prune:', len(prune.prune(sys.modules[__name__])), 'leftover functions dropped')
    # 1.13: every objective is created before any line of load uses it (phases prepend their own lines to load, and a
    # constant set before its objective exists silently fails - the 1.11 rat-pillar bug on brand-new worlds)
    ld = FUNCS['load']
    adds = [l for l in ld if l.startswith('scoreboard objectives add ')]
    FUNCS['load'] = adds + [l for l in ld if not l.startswith('scoreboard objectives add ')]
    R18.refresh_files(sys.modules[__name__], [i for i in ITEMS if i not in R18.DONE])     # (3.1j: items registered late - the Gilded Feather)
    for _n, _ls in LATE_PREPEND.items():
        if _n in FUNCS: FUNCS[_n][0:0] = _ls
    # 3.1j: the server's two crashes (11-06) were 12,000-40,000 falling blocks at once - a structure's sand let go. A hard stop: past
    #       2,500 at once they're removed (the blocks are lost; the server isn't) and operators are told
    FUNCS['loop/second'].append('execute store result score #fbn bm.rng if entity @e[type=minecraft:falling_block]')
    FUNCS['loop/second'].append('execute if score #fbn bm.rng matches 2500.. run function bm:admin/fb_flood')
    fn('admin/fb_flood', ['tellraw @a[gamemode=creative] ' + json.dumps({'text': '[Black Market] Thousands of falling blocks at once - removed to save the server.', 'color': 'red'}),
                          'say Black Market: a flood of falling blocks was removed to keep the server alive.',
                          'kill @e[type=minecraft:falling_block]'])
    print('3.4s the clock run by the Companion: %d groups, %d entity loops, %d programs, %d lines (%d done in Java), %d one-line functions, %d returns' % __import__('modtick').apply(sys.modules[__name__]))
    # 2.78: uninstall removes every objective the pack makes and clears everything it schedules (it was written before most
    #       phases had added theirs: 153 of ~950 objectives were left behind)
    import re as _re
    un = FUNCS['admin/uninstall']
    keep = [l for l in un if not l.startswith('scoreboard objectives remove ')]
    sched = sorted({m.group(1) for ls in FUNCS.values() for l in ls for m in [_re.search(r'schedule function (bm:[\w/]+)', l)] if m})
    clears = [f'schedule clear {s}' for s in sched if f'schedule clear {s}' not in keep]
    FUNCS['admin/uninstall'] = clears + keep[:-1] + list(dict.fromkeys(f'scoreboard objectives remove {l.split()[3]}' for l in adds)) + keep[-1:]
    # 3.1j: and every attribute modifier the pack can put on a player (max health from Heartstones and the like stayed behind) -
    #       removing one a player hasn't got just fails, harmlessly
    mods = sorted({(m.group(1), m.group(2)) for ls in FUNCS.values() for l in ls for m in _re.finditer(r'attribute @[sap]\S* (minecraft:[a-z_.]+) modifier add (bm:[a-z_0-9]+)\b', l)})
    mods = {x for x in mods if not x[1].endswith('_')} | {('minecraft:max_health', f'bm:arc_heart_{k}') for k in (1, 2, 3)}
    FUNCS['admin/uninstall'][-1:-1] = [f'execute as @a run attribute @s {a_} modifier remove {m_}' for a_, m_ in sorted(mods)]
    # 3.1q: and every chunk the pack holds loaded (the gutter's den, the Lounge and the Locker Hall are kept loaded for good; a
    #       build or a carve cut off mid-way leaves its box loaded) - a forceload added with set coordinates, let go in its dimension
    fls = sorted({(m.group(1) or 'minecraft:overworld', m.group(2)) for ls in FUNCS.values() for l in ls
                  for m in [_re.match(r'(?:execute (?:.* )?in ([a-z_:]+) run )?forceload add (-?\d+ -?\d+(?: -?\d+ -?\d+)?)$', l)] if m})
    FUNCS['admin/uninstall'][-1:-1] = [f'execute in {d_} run forceload remove {c_}' for d_, c_ in fls]
    for name, lines in FUNCS.items():
        with open(path('data', 'bm', 'function', name + '.mcfunction'), 'w') as f:
            f.write('\n'.join(mig263.inline_modifier(l) for l in lines) + '\n')     # 26.3: inline loot functions/conditions key on `type`
    if PHASE2:                                            # 2.76c: the button-code legend, rewritten from what was just built
        import buttons
        lg = buttons.write(out_dir, VERSION2)
        print(f"button legend: {lg['codes']} codes, {lg['dynamic']} built at run time, {lg['changes']} changes this version -> BUTTON_CODES.md")
        assert not lg['problems'], 'buttons nothing handles:\n  ' + '\n  '.join(lg['problems'])
        import tools.menu_inventory as MI                 # 3.0j: no menu change may leave a function no button reaches (tools/menu_baseline.json)
        if os.path.exists(MI.BASELINE):
            lost, rows = MI.check(out_dir, MI.BASELINE)
            print(f'menu inventory: {len(rows)} buttons; {len(lost)} functions lost their button (vs {os.path.basename(MI.BASELINE)})')
            assert not lost, 'menu changes left these without a button:\n  ' + '\n  '.join(f'{e} (was {w})' for e, w in sorted(lost.items()))
            print('menu lint (warnings):', MI.lint(out_dir))
    return FUNCS


OUTROOT = os.environ.get('BM_OUT') or ('/home/claude/bm_build/' + ('out_p2' if PHASE2 else 'out'))   # (3.1: BM_OUT - a scratch build, as the checkers read)


if __name__ == '__main__':
    # 2.94b: a stamp written only once the pack is whole - package.py refuses without it (2.94a shipped a zip taken while a
    #        rebuild was half-written: 3039 of 28453 files, and worlds wouldn't load)
    _done = OUTROOT + '/BlackMarket_DP.done'
    if os.path.exists(_done): os.remove(_done)
    f = build(OUTROOT + '/BlackMarket_DP')
    import plainwords; plainwords.apply(OUTROOT + '/BlackMarket_DP')       # 4.4c: every Settings page, in plain words
    print(len(f), 'functions;', len(ITEMS), 'items')
    open(_done, 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(_done[:-5]))))
