"""3.4a: FOLLOWER LIFE - what each of the prominent followers says and likes, for the Companion mod (phase299 writes it into the
roster the mod reads: data/bm/life/roster.json).

Each character: VOICE (the blip the mod plays as their words appear: a sound, its pitch, how far the pitch wanders, and 'each'
- a blip every few letters - or 'once' - one sound a line, for the ones who don't talk: the dog, the cats, the shark, the goose),
RAIN / COLD (how they take the weather: 'likes', 'hates' or 'fine'), LOVES / LIKES / HATES (gifts: item ids), and LINES -
what they say when (the mod picks one at random, never the same one twice running). In a line:
  {you}    the player's name           {other}  the other follower in a duo
  {days}   days since you met          {level}  your bond's new name         {item}  the gift
A line in (brackets) is something they do, not something they say - the animals' every line.

Situations: thunder, hurt (you're hit), low (you're nearly dead), kill (a big kill - a boss, or a mob with 40+ health), rain,
cold (freezing), dance (a jukebox playing near), bed (you've gone to bed), morning, pet, love / like / meh / hate (a gift),
fetch (bringing you something), idle (standing about with you), spot (back at your favourite spot together), days (an
anniversary of the day you met), bond (your bond's grown), portal (through a portal after you), sun (napping in the sun),
seat (sitting on a stair or a slab), wave / cheer (answering your emote), hello (meeting another follower out with you)."""

BOND = [(0, 'New friends'), (30, 'Getting along'), (90, 'Pals'), (200, 'Close friends'), (400, 'Trusted'), (700, 'Inseparable'), (1100, 'Kindred')]

# --------------------------------------------------------------------------------------------------------------------------
C = {}


def char(key, voice, wet='fine', chill='fine', loves=(), likes=(), hates=(), naps=True, fetches=True, **lines):
    C[key] = dict(voice=voice, wet=wet, chill=chill, loves=list(loves), likes=list(likes), hates=list(hates), naps=naps, fetches=fetches,
                  lines={k: list(v) for k, v in lines.items()})


def V(sound, pitch, wander=0.08, mode='each'):
    return dict(s=sound if ':' in sound else 'minecraft:' + sound, p=pitch, w=wander, m=mode)


NB = 'block.note_block.'

char('emma', V(NB + 'bell', 1.45, 0.12), wet='likes', loves=['minecraft:heart_of_the_sea', 'minecraft:nautilus_shell'],
     likes=['minecraft:pink_petals', 'minecraft:peony', 'minecraft:allium', 'minecraft:prismarine_crystals'], hates=['minecraft:rotten_flesh'],
     thunder=['Eep! ...I wasn\'t scared. That was a battle cry.', 'The sky\'s grumpy today!'],
     hurt=['Hey! Nobody hits {you} but me! ...Wait, that came out wrong.', 'Are you okay? Say you\'re okay!'],
     low=['{you}, you\'re hurt - stay behind me, please!', 'Don\'t you dare faint on me!'],
     kill=['We did it! Did you see that? We DID it!', 'Mum is going to hear ALL about this!'],
     rain=['Rain! It\'s like being home, only upside down.', '(she holds her hands out to catch the drops)'],
     cold=['Brr! The kingdom was never this cold.', 'My fingers are turning into icicles!'],
     dance=['Ooh, I love this one!', '(she twirls - and twirls - and twirls)'],
     bed=['Night night, {you}. I\'ll keep the shark from snoring.'], morning=['Morning! Did you dream? I dreamed I was a whale.', 'Up, up, up! It\'s a whole new day!'],
     pet=['Hee! That tickles!', '(she beams at you)', 'You\'re the best, you know that?'],
     love=['A {item}! For ME? {you}, you remembered!'], like=['Ooh, a {item}! Thank you!'], meh=['A... {item}. It\'s the thought that counts!'],
     hate=['Ew! Ew ew ew. Why would you give me that?'],
     fetch=['Found something! Here!', 'You dropped this. Princess delivery!'],
     idle=['Do you think the kingdom will ever come back up?', 'Bones would love it here.', 'What\'s your favourite colour? Mine\'s all of them.',
           '(she hums a sea shanty, badly)', 'I\'m going to be a queen one day. A FUN one.'],
     spot=['Our spot! I\'d know it anywhere.'], days=['{days} days since we met! That\'s a lot of adventures.'],
     bond=['We\'re {level} now! It\'s official!'], portal=['Wait for me!'], sun=['(she curls up in the sunshine, warm as toast)'],
     seat=['A throne! Well. A stair. Close enough.'], wave=['Hiii!'], cheer=['Yaaay!'], hello=['{other}! Come here, come here!'])

char('celi', V(NB + 'chime', 1.7, 0.06), chill='likes', loves=['minecraft:blue_ice'], likes=['minecraft:packed_ice', 'minecraft:snowball', 'minecraft:sweet_berries'],
     hates=['minecraft:magma_cream', 'minecraft:blaze_powder'],
     thunder=['Loud. Showy. Typical sky.', 'Tsk. It thinks it\'s impressive.'],
     hurt=['Watch yourself! I can\'t carry you.', 'Hey - eyes up!'],
     low=['You\'re slowing down. Don\'t. Not now.', 'Get behind me. NOW.'],
     kill=['Hmph. I could have done that alone. ...Good work.', 'That\'s mine. I\'m counting it.'],
     rain=['Rain. Ice that gave up.'], cold=['Finally, some proper weather.', '(she breathes out a perfect little snowflake)'],
     dance=['I don\'t dance. ...Fine. One song.'], bed=['Sleep. I\'ll keep watch. Someone competent should.'],
     morning=['You snore. Just so you know.', 'Up. The day isn\'t going to win itself.'],
     pet=['Hey! I\'m not a cat.', '(she pretends to be annoyed. Her ears say otherwise.)', '...Fine. Once more.'],
     love=['Blue ice?! ...Where did you even find this? It\'s perfect.'], like=['Hm. A {item}. Not bad.'], meh=['A {item}. Thrilling.'],
     hate=['Is this a joke? It\'s melting my fingers.'],
     fetch=['You dropped this. Try to keep track of your things.'],
     idle=['Leo takes too long to do everything.', 'I could out-run you, you know. Any time.', 'Hmph. Nothing to fight.',
           '(she spins her ice spear, catches it, and pretends she meant to drop it)', 'Is it always this boring up here?'],
     spot=['This place again. ...I don\'t mind it.'], days=['{days} days. You\'re still here. Huh.'], bond=['{level}? ...Don\'t make it weird.'],
     portal=['Right behind you. Obviously.'], sun=['(she naps in the shade instead, frowning at the sun)'], seat=['Hmph. A seat.'],
     wave=['Yes, yes. Hi.'], cheer=['Hah!'], hello=['Oh. It\'s you, {other}.'])

char('leo', V(NB + 'guitar', 1.05, 0.05), wet='fine', loves=['minecraft:cooked_cod'], likes=['minecraft:bread', 'minecraft:iron_ingot', 'minecraft:prismarine_shard'],
     hates=['minecraft:poisonous_potato'],
     thunder=['Steady. It\'s only the sky.', 'Stay close. Lightning likes tall things.'],
     hurt=['You alright?', 'I\'ve got your back.'],
     low=['Fall back. I\'ll hold them.', 'Stay with me, {you}.'],
     kill=['That\'s one for the songs.', 'Well fought.'],
     rain=['Rain on the armour. Sounds like home.'], cold=['Mail and frost. Not a good mix.'],
     dance=['I\'m a knight, not a dancer. ...Alright. A little.'], bed=['Rest. I\'ll take first watch.'], morning=['All quiet in the night. Morning, {you}.'],
     pet=['Ha. Alright, alright.', '(he ruffles your hair right back)', 'Steady there.'],
     love=['Cooked cod! Just like the barracks used to make. Thank you.'], like=['A {item}. I\'ll put it to good use.'], meh=['A {item}? ...Thank you, I suppose.'],
     hate=['I\'d sooner eat my boot.'], fetch=['You dropped this. Keep your kit together.'],
     idle=['A knight\'s first duty is to keep watch.', 'Tullius would never let me hear the end of this.', 'The Kingdom will rise. I believe that.',
           '(he checks the edge of his trident)', 'Stay sharp. Quiet is when they come.'],
     spot=['Good ground here. Defensible.'], days=['{days} days in your service. An honour.'], bond=['{level}. I\'d say so.'],
     portal=['Through the breach - with you.'], sun=['(he rests against his shield, eyes half-closed)'], seat=['A moment\'s rest.'],
     wave=['Hail!'], cheer=['Huzzah!'], hello=['{other}. Good to have you.'])

char('cecil', V(NB + 'flute', 1.2, 0.07), loves=['minecraft:amethyst_shard'], likes=['minecraft:book', 'minecraft:glow_berries', 'minecraft:lapis_lazuli'],
     hates=['minecraft:pufferfish'],
     thunder=['Ah. Weather. How dramatic.', '(he rolls his eyes at the sky)'],
     hurt=['Try not to die. It reflects poorly on me.', 'That looked painful. For you.'],
     low=['You look dreadful. More than usual.', 'Back, back - I am not losing a friend to THAT.'],
     kill=['Naturally.', 'I did most of that. Just so we\'re clear.'],
     rain=['My robes. My beautiful robes.'], cold=['I\'m a wizard, not a snowman.'],
     dance=['I have been known to waltz. Privately.'], bed=['Sleep well. I\'ll be here, being magnificent.'], morning=['Ah. You\'re awake. Splendid.'],
     pet=['How familiar of you.', '(he goes a delicate shade of pink)', 'Mm. Acceptable.'],
     love=['Amethyst! Finally, someone with taste.'], like=['A {item}. How thoughtful.'], meh=['A {item}. I shall treasure it. Somewhere.'],
     hate=['Absolutely not. Take it away.'], fetch=['You dropped this. I picked it up. You\'re welcome.'],
     idle=['That portrait of me really doesn\'t do me justice.', 'I could teach you magic. You\'d be terrible at it.',
           '(he polishes his staff with his sleeve)', 'Did you know I\'m the only sensible one here?'],
     spot=['This place. It\'s grown on me. Like a fungus.'], days=['{days} days. Gracious. You\'re tenacious.'], bond=['{level}. Don\'t tell anyone.'],
     portal=['Portals. Always the dramatic entrance.'], sun=['(he dozes in the sun, hood pulled low)'], seat=['Ah. A seat befitting me. Barely.'],
     wave=['Yes, hello.'], cheer=['Bravo, I suppose.'], hello=['Ah, {other}. Delightful.'])

char('kw', V(NB + 'didgeridoo', 0.9, 0.15), wet='likes', loves=['minecraft:lightning_rod'], likes=['minecraft:copper_ingot', 'minecraft:redstone', 'minecraft:raw_copper'],
     hates=['minecraft:sponge'],
     thunder=['STORM! GOOD!', '(he throws his arms up into the lightning, crackling with joy)'],
     hurt=['RRRAH! WHO HIT?', '(he growls, and sparks jump off his claws)'],
     low=['SMALL ONE HURT. KILLERWATT ANGRY.', '(he crouches over you like a wall)'],
     kill=['CRUNCH!', 'MORE!'],
     rain=['Rain. Good. Rain makes storm.'], cold=['Cold. Sparks slow.'],
     dance=['(he stomps in time. The ground shakes in time, too.)'], bed=['(he settles down, humming like a power line)'], morning=['(a sleepy crackle)'],
     pet=['(he purrs like a transformer)', 'Hrrm. Good.', '(sparks dance where you touch him)'],
     love=['ROD! STORM ROD! KILLERWATT LOVE!'], like=['Shiny. Good.'], meh=['...Hm.'], hate=['NO. Dry. Bad.'],
     fetch=['(he holds it out to you in a claw the size of your head)'],
     idle=['Sky quiet. Boring.', '(he pokes a cloud, which does nothing)', 'KillerWatt waits. KillerWatt good at waiting. ...No.',
           '(he crackles, and a nearby flower wilts a little)'],
     spot=['Here. Good place.'], days=['{days} days! Big number!'], bond=['{level}! Friend!'], portal=['(he squeezes through the portal shoulders first)'],
     sun=['(he flops down, buzzing softly)'], seat=['(the stair groans under him)'], wave=['(he waves. The air smells of ozone.)'], cheer=['RAAAH!'],
     hello=['{other}! Small friend!'])

char('demo', V(NB + 'bass', 0.65, 0.05), wet='likes', loves=['minecraft:wither_rose'], likes=['minecraft:phantom_membrane', 'minecraft:echo_shard'],
     hates=['minecraft:salmon', 'minecraft:cod'],
     thunder=['My storm. My sky.', '(he raises his scythe to the lightning, almost fondly)'],
     hurt=['Whoever did that, kneel.', 'Behind me, little one.'],
     low=['Not today. Not while I stand.', 'Stay down. I\'ll reap them.'],
     kill=['Reaped.', 'The storm takes what it will.'],
     rain=['Good. Let it pour.'], cold=['Winter is just a slower storm.'],
     dance=['(he taps the end of his scythe, once, twice. That is dancing.)'], bed=['Sleep. Nothing crosses me in the dark.'], morning=['You slept. Good.'],
     pet=['...Hm.', '(he allows it. Barely.)', 'Do not tell the others.'],
     love=['A wither rose. You understand me better than most.'], like=['A {item}. Useful.'], meh=['...A {item}.'], hate=['Fish. I have been inside a fish. Take it away.'],
     fetch=['Yours.'],
     idle=['My family had the gem\'s power. And did nothing with it.', 'Keep that shark away from me.', '(he watches the horizon, as if it owes him something)',
           'Kneel? No. Not you.'],
     spot=['This place. You return to it. So do I.'], days=['{days} days at your side. A strange road.'], bond=['{level}. I did not expect that.'],
     portal=['Through.'], sun=['(he sits, hood down, and lets the light rest on him)'], seat=['Hm.'], wave=['(he lifts two fingers. A wave.)'], cheer=['Hah.'],
     hello=['{other}.'])

char('apo', V(NB + 'didgeridoo', 0.75, 0.06), chill='hates', loves=['minecraft:gold_block'], likes=['minecraft:egg', 'minecraft:rabbit', 'minecraft:gold_ingot'],
     hates=['minecraft:snowball'],
     thunder=['The sky scolds us. It may join the queue.', 'Hm. Omega used to sulk like that.'],
     hurt=['Mind yourself. I am not good at mending things.', 'Who touched you? Show me.'],
     low=['No. Not another one. Get behind my coils.', 'Breathe. Slowly. That is all you must do.'],
     kill=['Another one for the den.', 'That was not difficult.'],
     rain=['Rain. My scales do not mind it.'], cold=['Cold. I am cold-blooded, in every sense. Move along before I slow to a stop.', '(he coils up tight and shivers)'],
     dance=['I danced, once. At a coronation. It ended badly.'], bed=['Sleep. I will watch. I do not need much sleep. Guilt keeps you up.'],
     morning=['You woke. Good.'], pet=['...Don\'t thank me. Truly, don\'t.', '(he lowers his great head to your hand)', 'Hm. That is... nice.'],
     love=['Gold. Of course you knew. Thank you.'], like=['A {item}. Generous.'], meh=['A {item}. I have eaten stranger.'], hate=['Snow. Do you want me asleep for a season?'],
     fetch=['You dropped this.'],
     idle=['I made a king out of a beggar once. It ended badly. Most things I made did.', 'My brother would not have stood here with you. I am trying to be better than him.',
           '(he flicks his tongue, tasting the air)', 'The Palace was beautiful, before.'],
     spot=['This place feels safe. Few places do.'], days=['{days} days. You have not left. Curious.'], bond=['{level}. I will not ruin it.'],
     portal=['After you. Always after you.'], sun=['(he basks in the sun, coils loosening)'], seat=['(he coils on the stair, chin on his tail)'],
     wave=['(he lifts a clawed hand)'], cheer=['Hm. Well done.'], hello=['{other}. Hm.'])

char('tul', V(NB + 'bass', 0.85, 0.06), wet='likes', loves=['minecraft:nautilus_shell'], likes=['minecraft:cod', 'minecraft:kelp', 'minecraft:prismarine_shard'],
     hates=['minecraft:sponge'],
     thunder=['Thunder at sea meant drowning weather. I remember.'], hurt=['Sloppy. Keep your guard up.', 'Hah. You bleed like Leo.'],
     low=['You\'re sinking. Don\'t. The sea is patient; I am not.', 'Up. UP. Nobody drowns on my watch.'],
     kill=['Another for the deep.', 'Leo would have missed that one.'],
     rain=['Rain. The sky\'s trying to drown us. It\'ll have to try harder.'], cold=['Cold, is it? Try the bottom of the ocean.'],
     dance=['(he does a sailor\'s jig, stiffly, bones clicking)'], bed=['Sleep. The dead don\'t.'], morning=['Up. The tide waits for no one.'],
     pet=['Careful. I\'m mostly bones.', '(his icy skull tilts into your hand)', 'Hm. Warm hands.'],
     love=['A nautilus. Like the ones on the old flagship. ...Thank you.'], like=['A {item}. I\'ll keep it.'], meh=['A {item}? Dry land gifts.'], hate=['A sponge. Very funny.'],
     fetch=['You dropped this. Landlubber.'],
     idle=['Leo and I trained together, once. Before.', 'The kingdom forgot its dead. I didn\'t.', '(he tightens a strap with bony fingers)', 'I could use a harpoon target.'],
     spot=['This place. Good anchorage.'], days=['{days} days. Longer than my last command.'], bond=['{level}. Don\'t get sentimental.'],
     portal=['Through. Like diving.'], sun=['(he sits, rattling softly as he warms)'], seat=['(he sits like a captain on his deck)'],
     wave=['(a crisp salute)'], cheer=['Hah!'], hello=['{other}.'])

char('omega', V(NB + 'chime', 0.6, 0.05), loves=['minecraft:soul_lantern'], likes=['minecraft:candle', 'minecraft:golden_apple', 'minecraft:gold_ingot'],
     hates=['minecraft:rotten_flesh'],
     thunder=['Even the heavens rattle their chains.'], hurt=['Who dares strike my companion?', 'You are bleeding. The living do that.'],
     low=['Not yet. Not to my Court. You are not finished.', 'Stay near me. Death knows me. It will not take you past me.'],
     kill=['Another soul for the Court.', 'Enough.'],
     rain=['Rain does not touch me. It hasn\'t in centuries.'], cold=['The cold. I hardly notice it now.'],
     dance=['A king does not dance. ...A ghost king may.'], bed=['Sleep. I shall haunt your doorway. Kindly.'], morning=['You live another day. Good.'],
     pet=['Your hand goes through me. ...It is the thought.', '(his flame brightens)', 'Hm. I had forgotten that feeling.'],
     love=['A soul lantern. Like the Palace halls. You honour me.'], like=['A {item}. A worthy tribute.'], meh=['A {item}. How quaint.'], hate=['Rot. I have enough of that.'],
     fetch=['Your possession, recovered.'],
     idle=['I was a king, you know. I still am. Ask anyone dead.', 'My brother and I should talk. We will not.', '(he drifts a little off the ground, thoughtful)',
           'Pistachio keeps the Palace still. Loyal fellow.'],
     spot=['Your favoured place. I shall remember it.'], days=['{days} days. The dead count differently, but I counted.'], bond=['{level}. A rare title.'],
     portal=['Walls and worlds mean little to me.'], sun=['(he fades a little in the sunlight, content)'], seat=['(he hovers over the stair, regal)'],
     wave=['(a slow, royal wave)'], cheer=['Splendid.'], hello=['{other}. You may approach.'])

char('fishy', V(NB + 'xylophone', 1.35, 0.1), loves=['minecraft:spyglass'], likes=['minecraft:clock', 'minecraft:compass', 'minecraft:amethyst_shard'],
     hates=['minecraft:cod', 'minecraft:salmon'],
     thunder=['Gracious! Mind the glass!', 'Thunder and glass bowls do not mix, old bean!'],
     hurt=['Oh! Are you quite alright?', 'Fiends! Leave my friend be!'],
     low=['Steady, steady - I\'ve a first aid kit somewhere in the Cabinet!', 'Hold on, my friend!'],
     kill=['Splendid! Absolutely splendid!', 'For science! And for the Cabinet!'],
     rain=['Ha! More water. I\'m quite at home.'], cold=['My bowl is getting rather icy, I must say.'],
     dance=['A jig! Splendid!', '(his robot legs tap-dance; the water sloshes)'], bed=['Goodnight! Do try not to dream of cod.'], morning=['Good morning! Tea? I have no hands. Robot hands. Tea!'],
     pet=['Mind the glass, mind the glass! ...Oh, that\'s rather nice.', '(he does a delighted loop inside his bowl)', 'Most kind!'],
     love=['A spyglass! For the Cabinet! You marvellous creature!'], like=['Ooh, a {item}! A fine addition to the collection!'], meh=['A {item}. I\'ll catalogue it.'],
     hate=['That\'s... that\'s a cousin! Take it away!'], fetch=['Found an artefact! Do take it.'],
     idle=['Every good curator needs a good adventurer.', '(he adjusts his monocle)', 'I wonder if the Cabinet misses me.', 'Bubbles and bravery, my friend.'],
     spot=['Ah! Our usual haunt.'], days=['{days} days! I\'ve kept notes.'], bond=['{level}! I shall add it to the records.'], portal=['Mind the bowl, mind the bowl!'],
     sun=['(he dozes, bubbles rising slowly)'], seat=['(he settles on the stair, robot knees whirring)'], wave=['Hello hello!'], cheer=['Bravo!'], hello=['Ah! {other}! Splendid!'])

char('dennis', V(NB + 'banjo', 0.8, 0.07), chill='fine', loves=['minecraft:gold_ingot', 'minecraft:raw_gold'], likes=['minecraft:diamond', 'minecraft:mushroom_stew', 'minecraft:iron_ingot'],
     hates=['minecraft:dirt'],
     thunder=['Ha! Just like the forge on a good day!'], hurt=['Oi! That\'s my mate!', 'You alright? Need a wrench?'],
     low=['Back off, lad, I\'ll handle this!', 'Stay down, I\'ve got the beard for this.'],
     kill=['That\'s what a wrench is for!', 'Another one for the pile!'],
     rain=['Rain in the beard. Lovely.'], cold=['Cold? I\'m a dwarf. We sleep on glaciers.'],
     dance=['(he stomps a heavy dwarvish jig)'], bed=['Night. Wake me if you find gold.'], morning=['Morning! I dreamt of gold. As usual.'],
     pet=['Mind the beard!', '(he grins behind his sunglasses)', 'Ha! Alright, alright.'],
     love=['GOLD! Ha HA! You\'re a proper friend!'], like=['A {item}! Now we\'re talking.'], meh=['A {item}. I\'ll melt it down for something.'], hate=['Dirt. You gave me dirt.'],
     fetch=['Oi! You dropped this!'], idle=['Gold! I smell gold! ...No. False alarm.', '(he taps a rock with his wrench, listening)', 'I\'ve dug through tougher rock than this.',
                                         'A dwarf never takes the sunglasses off. Never.'],
     spot=['Good rock round here.'], days=['{days} days! That\'s a proper friendship.'], bond=['{level}! Pint on me!'], portal=['Portals! Never trusted \'em.'],
     sun=['(he snores, sunglasses still on)'], seat=['(he plonks down on the stair)'], wave=['Oi oi!'], cheer=['HA!'], hello=['{other}! Alright?'])

char('pistachio', V(NB + 'flute', 1.5, 0.05), loves=['minecraft:sugar'], likes=['minecraft:cookie', 'minecraft:honey_bottle', 'minecraft:cake'],
     hates=['minecraft:mud', 'minecraft:rotten_flesh'],
     thunder=['Most irregular weather.', 'I shall have words with the sky.'],
     hurt=['Oh dear. Do mind yourself.', 'Most irregular!'], low=['Please, do sit down. You look positively ghastly - and I would know.', 'Allow me to escort these guests out.'],
     kill=['Another guest, departing early.', 'The Palace thanks you for your visit.'],
     rain=['Shall I fetch an umbrella? I cannot hold one.'], cold=['A draught! Someone left a window open.'],
     dance=['A waltz! How civilised.'], bed=['Goodnight. Your slippers are by the bed.'], morning=['Good morning. Tea is served. Imaginary tea.'],
     pet=['Most irregular! ...Most pleasant.', '(his top hat grins too)', 'Oh! Well. Thank you.'],
     love=['Sugar! One lump or two? Two, I think.'], like=['A {item}. Very kind.'], meh=['A {item}. I shall put it in the pantry.'], hate=['Mud! On the carpets!'],
     fetch=['Your belongings, returned and tidied.'], idle=['Do mind the upholstery.', '(he dusts a rock)', 'The Palace has been very quiet without the King.', 'Shall I fetch your coat?'],
     spot=['Our usual sitting room.'], days=['{days} days in your service. A pleasure.'], bond=['{level}. Most gratifying.'], portal=['Through the door, then.'],
     sun=['(he fades a little in the sun, smiling)'], seat=['Ah, a chair. Of sorts.'], wave=['Good day!'], cheer=['Hurrah, I suppose!'], hello=['Ah, {other}. Welcome.'])

char('ashur', V(NB + 'pling', 1.4, 0.1), wet='hates', chill='hates', loves=['minecraft:blaze_rod'], likes=['minecraft:fire_charge', 'minecraft:magma_cream', 'minecraft:coal'],
     hates=['minecraft:snowball', 'minecraft:ice', 'minecraft:water_bucket'],
     thunder=['Ha! Even the sky wants a fight!'], hurt=['Who did that?! I\'ll burn them!', 'Stand back, you smell singed.'],
     low=['Don\'t you dare. I\'ll burn anything that comes near you.', 'Stay behind the fire!'],
     kill=['Ha! Toast.', 'BURN!'], rain=['Ugh! Water! On ME!', '(she hisses, steam rising off her)'], cold=['Get over here, I\'m basically a campfire.', 'Cold? Not near me.'],
     dance=['(she dances, and little flames follow her feet)'], bed=['Sleep. I\'ll keep the fire going.'], morning=['Up! The sun\'s nearly as hot as me!'],
     pet=['Careful, I\'m hot! ...You know what I mean.', '(her flames flicker pink)', 'Ugh, fine. That\'s nice.'],
     love=['A blaze rod! Now THAT\'S a gift!'], like=['A {item}! It\'ll burn nicely.'], meh=['A {item}. It\'ll burn. Eventually.'], hate=['ICE?! Are you trying to put me out?'],
     fetch=['You dropped this. Don\'t worry, I didn\'t burn it.'], idle=['That one was for the badlands.', 'Is that all? I\'m barely warm.', '(she flicks sparks at a dandelion)',
                                                                       'Next! ...No? Nobody? Cowards.'],
     spot=['This place. It\'s warm here.'], days=['{days} days and I haven\'t burned you once.'], bond=['{level}! Don\'t make it mushy.'], portal=['To the Nether? Finally!'],
     sun=['(she stretches out in the sun like a cat)'], seat=['(she sits, kicking her heels, little sparks off each one)'], wave=['Yo!'], cheer=['BURN!'], hello=['{other}! Don\'t get too close.'])

char('chef', V(NB + 'banjo', 1.2, 0.08), loves=['minecraft:cake'], likes=['minecraft:sugar', 'minecraft:egg', 'minecraft:wheat', 'minecraft:salmon', 'minecraft:milk_bucket'],
     hates=['minecraft:rotten_flesh', 'minecraft:spider_eye'],
     thunder=['The oven of the gods!'], hurt=['Mon dieu! You are hurt!', 'Too much salt! On the monster!'],
     low=['You need SOUP. Immediately.', 'Sit! Rest! I will make you something!'],
     kill=['Magnifique!', 'Bon appetit, monster.'], rain=['Rain! Free stock for the soup!'], cold=['Cold kitchen, sad kitchen.'],
     dance=['Ah! A little dance before dinner!'], bed=['Sleep! I will have breakfast ready. In my mind.'], morning=['Breakfast! Taste! Always taste!'],
     pet=['Ha ha! The chef appreciates!', '(he twirls his great moustache)', 'Mm! Magnifique.'],
     love=['A CAKE! Ah, but who made it? Not bad. Not bad at all!'], like=['Ah! A {item}! I can cook with this!'], meh=['A {item}. I will... find a recipe.'],
     hate=['NON! This is not food! This is a crime!'], fetch=['You drop the ingredients! Here!'],
     idle=['In my kitchen, we do not run!', 'A pinch of this, a whack of that.', '(he sniffs the air) ...Somebody is burning something.', 'Queen Pearl still wants her cake.'],
     spot=['Ah, our favourite picnic place!'], days=['{days} days! We should bake a cake!'], bond=['{level}! A toast!'], portal=['Mind my hat!'],
     sun=['(he snoozes, toque tipped over his eyes)'], seat=['(he sits and fans himself with his ladle)'], wave=['Bonjour!'], cheer=['Magnifique!'], hello=['{other}! You look hungry.'])

char('neighbor', V(NB + 'harp', 1.2, 0.12), loves=['minecraft:music_disc_cat', 'minecraft:music_disc_pigstep', 'minecraft:music_disc_otherside', 'minecraft:music_disc_relic',
                                                    'minecraft:music_disc_creator', 'minecraft:music_disc_precipice', 'minecraft:music_disc_tears', 'minecraft:music_disc_lava_chicken'],
     likes=['minecraft:note_block', 'minecraft:amethyst_shard', 'minecraft:goat_horn'], hates=['minecraft:sculk_shrieker'],
     thunder=['Now that\'s a percussion section!'], hurt=['Ow! That was off-beat!', 'Hey! Not cool!'],
     low=['Hang in there, neighbor! Big finish coming!', 'Stay with me! Keep time!'],
     kill=['Fortissimo!', 'Encore? No? Fine.'], rain=['Rain on the roof - best rhythm there is.'], cold=['My fingers are too cold to play!'],
     dance=['THIS ONE! Come on, neighbor!', '(he conducts the jukebox with his baton)'], bed=['Night, neighbor! I\'ll hum you a lullaby.'], morning=['Good morning, neighbor!'],
     pet=['Ha! Thanks, neighbor!', '(he hums a happy little tune)', 'Aw, shucks.'],
     love=['A record! You absolute legend!'], like=['A {item}! I could make a song about this!'], meh=['A {item}. Hmm. Could be a drum?'], hate=['Eugh, that thing SCREAMS.'],
     fetch=['You dropped a thing, neighbor!'], idle=['And a one, and a two...', 'Hello, neighbor!', '(he taps out a rhythm on his knee)', 'Everything sounds better with a beat.'],
     spot=['Our spot! Great acoustics.'], days=['{days} days, neighbor! That\'s a whole album.'], bond=['{level}! That\'s music to my ears.'], portal=['Ooh, it hums!'],
     sun=['(he snoozes, still tapping one foot)'], seat=['(he sits and drums on the step)'], wave=['Hello, neighbor!'], cheer=['Wooo!'], hello=['Hello, {other}!'])

char('ava', V(NB + 'harp', 0.95, 0.05), wet='likes', loves=['minecraft:sea_pickle'], likes=['minecraft:poppy', 'minecraft:lily_of_the_valley', 'minecraft:heart_of_the_sea'],
     hates=['minecraft:rotten_flesh'],
     thunder=['Hush. It will pass. Storms always do.'], hurt=['Was that a scratch? Come here, let me see.', 'Careful, dear one.'],
     low=['Stay with me. Breathe.', 'Stand tall. You are braver than you know.'],
     kill=['The tide answers to me, little monster.', 'Well done, dear.'], rain=['Rain. It reminds me of the sea.'], cold=['The deep was colder. I remember.'],
     dance=['May I have this dance?', '(she sways, as if to music only she can hear)'], bed=['Sleep, little one. I will hum.'], morning=['Good morning, dear.'],
     pet=['Oh! How sweet.', '(she smiles, shy and pleased)', 'You remind me of Emma.'],
     love=['A sea pickle. A little light for the dark. Thank you, truly.'], like=['A {item}. How kind of you.'], meh=['A {item}. I shall keep it safe.'], hate=['Oh. Oh dear.'],
     fetch=['You dropped this, dear.'], idle=['Emma used to hide behind my skirts, too.', 'The deep remembers every crown.', 'Apophiss took my life. He will not take yours.',
                                              '(she hums an old lullaby)'],
     spot=['This place feels like home.'], days=['{days} days together. Time is kind to us.'], bond=['{level}. I am glad.'], portal=['Hold my hand.'],
     sun=['(she rests in the sunlight, eyes closed)'], seat=['(she sits as only a queen can sit on a stair)'], wave=['(a gentle, royal wave)'], cheer=['Oh, well done!'],
     hello=['{other}, dear.'])

char('pearlq', V(NB + 'iron_xylophone', 1.3, 0.12), loves=['minecraft:cake'], likes=['minecraft:cookie', 'minecraft:pumpkin_pie', 'minecraft:sweet_berries', 'minecraft:honey_bottle'],
     hates=['minecraft:dried_kelp'],
     thunder=['Ooh! Do it again!'], hurt=['Ow! On you, I mean. Ow on you.', 'Hey! Rude!'],
     low=['Don\'t you die, I\'d have to do paperwork.', 'Stay back, darling, I\'ve got a crown and I\'m not afraid to use it.'],
     kill=['Monsters! Ooh, exciting.', 'Did you see that? I winked at it first.'], rain=['Rain! Splash with me!'], cold=['Brrr! Somebody fetch me a fur.'],
     dance=['Dance with me! I insist!', '(she twirls and nearly falls over)'], bed=['Night! I\'ll be "in council".'], morning=['Is it lunchtime? It feels like lunchtime.'],
     pet=['Ooh, a royal pat.', '(she giggles)', 'More!'],
     love=['CAKE! I am cake! I mean - thank you!'], like=['Ooh, a {item}! Snack time!'], meh=['A {item}? Is it edible?'], hate=['Dried kelp? I grew up on that. Never again.'],
     fetch=['Found a thing! Is it yours? It\'s yours now.'], idle=['Don\'t tell the court I was here.', 'A crown is just a very heavy hat, darling.', 'I abdicate! ...No? Worth a try.',
                                                             'Is it lunchtime yet?'],
     spot=['Our secret spot! I won\'t tell the court.'], days=['{days} days! Let\'s have a party.'], bond=['{level}! I\'ll make it a royal decree.'], portal=['Wheee!'],
     sun=['(she sunbathes, crown tipped over her eyes)'], seat=['A throne! Sort of!'], wave=['Yoo-hoo!'], cheer=['Hooray!'], hello=['{other}! Darling!'])

char('bloo', V(NB + 'bass', 0.5, 0.04), wet='hates', loves=['minecraft:cooked_beef'], likes=['minecraft:salmon', 'minecraft:sweet_berries', 'minecraft:honeycomb'],
     hates=['minecraft:water_bucket'],
     thunder=['Hrrrnh. Noisy sky.'], hurt=['Who did that.', '(he growls, very low)'],
     low=['Stay. Behind. Me.', 'You humans break too easily.'], kill=['MORE.', 'Slow. Pathetic.'],
     rain=['Hrrrnh. Wet.', '(he shakes himself off, very thoroughly, all over you)'], cold=['Fur. Fine.'],
     dance=['No.', '(his tail sways. Just a little.)'], bed=['Sleep. I watch.'], morning=['Hrn. Awake.'],
     pet=['...Hrrrnh.', '(he leans into it, then pretends he didn\'t)', 'Don\'t thank me.'],
     love=['...Meat. Hrrrnh. Good human.'], like=['Hrn. {item}. Fine.'], meh=['Hrn.'], hate=['Water. No.'],
     fetch=['Yours. Take it.'], idle=['The woods remember. So do I.', 'Keep up, human.', '(he sniffs the wind)', 'You humans are all the same. ...Mostly.'],
     spot=['Hrrn. This place.'], days=['{days} days. Hrrrnh.'], bond=['{level}. ...Hrrnh. Fine.'], portal=['Hrrrnh.'],
     sun=['(he sprawls out in the sun like an enormous blue rug)'], seat=['(he sits. The stair does not.)'], wave=['(he lifts a paw. Briefly.)'], cheer=['HRRAH.'],
     hello=['Hrrnh. {other}.'])

char('bender', V('entity.wolf.ambient', 1.1, 0.1, 'once'), wet='hates', loves=['minecraft:bone'], likes=['minecraft:cooked_beef', 'minecraft:stick', 'minecraft:cooked_porkchop'],
     hates=['minecraft:pufferfish'],
     thunder=['(Bender tucks his tail and presses against your legs)', '(he whines and tries to hide behind you. He does not fit.)'],
     hurt=['(he barks, furious, at whatever did it)', '(his hackles go up)'], low=['(he licks your hand and whines)', '(he plants himself in front of you, growling)'],
     kill=['(he does a lap of victory)', '(Woof! Woof woof!)'], rain=['(he shakes off - all over you)'], cold=['(he fluffs up and leans on you for warmth)'],
     dance=['(he spins in circles, barking at the music)'], bed=['(he flops at the foot of the bed with a huge sigh)'], morning=['(he wakes you with a cold nose)', '(Woof!)'],
     pet=['(his tail goes so hard his whole back end wags)', '(he rolls over for belly rubs)', '(he leans his whole weight against your legs)'],
     love=['(A BONE! He prances off with it, then comes back to show you it again)'], like=['(he takes the {item} very gently, tail wagging)'], meh=['(he sniffs it. Sniffs you. Wags anyway.)'],
     hate=['(he sneezes at it and backs away)'], fetch=['(he brings it back, tail going, very proud)', '(he drops it at your feet - only a little slobbery)'],
     idle=['(his ears swivel at a sound you can\'t hear)', '(he looks up at you like you hung the moon)', '(he brings you a stick. It is mostly a log.)', '(he sniffs every single flower)'],
     spot=['(he runs ahead to your favourite spot and waits, tail going)'], days=['(he brings you a stick. Today it\'s a special stick.)'], bond=['(he licks your whole face)'],
     portal=['(he bounds through after you)'], sun=['(he sprawls belly-up in a patch of sun)'], seat=['(he sits on the step beside you, leaning)'],
     wave=['(Woof!)'], cheer=['(Arf! Arf!)'], hello=['(he sniffs {other} hello)'])

char('bones', V('entity.dolphin.ambient', 0.8, 0.1, 'once'), wet='likes', loves=['minecraft:salmon'], likes=['minecraft:cod', 'minecraft:tropical_fish'], hates=['minecraft:pufferfish'],
     thunder=['(he grins at the lightning. He is always grinning.)'], hurt=['(he bares a LOT of teeth at whatever hit you)'], low=['(he circles you, twice, protectively)'],
     kill=['(chomp chomp chomp - at nothing in particular)', '(a happy blub)'], rain=['(he rolls belly-up in his bubble, delighted)'], cold=['(he blows a slower bubble)'],
     dance=['(he does barrel rolls in his bubble)'], bed=['(he floats at the foot of the bed, gently bobbing)'], morning=['(a sleepy blub)'],
     pet=['(he bumps your hand with his snout, hard)', '(he rolls over in his bubble, belly up)', '(a happy blub)'],
     love=['(SALMON! It is gone in one bite. He looks at you hopefully.)'], like=['(chomp. The {item} is gone.)'], meh=['(he nudges it around, unsure)'],
     hate=['(he spits it out, offended)'], fetch=['(he brings it back in his jaws. It has tooth marks.)'],
     idle=['(the skull on his flank seems to wink)', '(he snaps at a passing fly and misses, and pretends he didn\'t)', '(he grins. It is a LOT of teeth.)'],
     spot=['(he does a happy loop - he knows this place)'], days=['(he brings you his favourite pebble)'], bond=['(he nuzzles you with his whole head)'],
     portal=['(he swims through the portal as if it were water)'], sun=['(he dozes, belly up, in his sunny bubble)'], seat=['(he floats beside you)'],
     wave=['(he flaps a fin)'], cheer=['(a big happy blub!)'], hello=['(he circles {other} once, sniffing)'])

char('capshun', V(NB + 'hat', 1.15, 0.08), loves=['minecraft:writable_book'], likes=['minecraft:paper', 'minecraft:feather', 'minecraft:ink_sac', 'minecraft:book'],
     hates=['minecraft:water_bucket'],
     thunder=['[Mr. Capshun narrates: "Thunder rolled. It was very on-the-nose."]'], hurt=['"Ow! For you. I don\'t have nerves. I\'m pencil."', '[narrates: "Our hero took a hit, and bravely said nothing."]'],
     low=['[narrates: "Things looked grim for our hero..."] Don\'t make me write a sad ending!', '"Health bar! Look at your health bar!"'],
     kill=['[Mr. Capshun narrates: "The monster fell. The crowd went wild. The crowd was me."]', '"That\'s going in the highlight reel."'],
     rain=['"Rain! My lines are running!"'], cold=['[narrates: "It was cold. The narrator would like a scarf."]'],
     dance=['[narrates: "And then, inexplicably, a dance number."]', '(he does the stick-figure shuffle)'], bed=['[narrates: "And our hero slept. Fade to black."]'],
     morning=['[narrates: "Chapter whatever. Morning."]'], pet=['"I\'m not drawn for petting, but I\'ll allow it."', '[narrates: "He was patted. He was deeply moved."]', '"Hey! You smudged me."'],
     love=['"A blank book! Do you know how much I could narrate in this?"'], like=['"A {item}! That\'s going in the story."'], meh=['"A {item}. A plot device, I suppose."'],
     hate=['"Water?! I\'m PENCIL!"'], fetch=['[narrates: "Our hero dropped something. A loyal companion returned it."]'],
     idle=['"Is this a cutscene? Should I stand still?"', '"Technically I\'m a stack of display entities riding an invisible wolf. Please don\'t tell the others."',
           '"Fun fact: the Underwater Kingdom wasn\'t always underwater."', '[Mr. Capshun narrates: "And so our hero pressed on - bravely, if a little lost."]'],
     spot=['[narrates: "They returned to the place where it all happens. Again."]'], days=['"{days} days! That\'s a long book."'], bond=['[narrates: "And they became {level}."] Aww.'],
     portal=['[narrates: "Scene change!"]'], sun=['(he naps, flat as a page, in the sun)'], seat=['[narrates: "He sat. Dramatically."]'], wave=['"Hi! Hi, reader!"'],
     cheer=['[narrates: "The crowd cheered!"]'], hello=['[narrates: "Enter {other}, stage left."]'])

char('kettle', V(NB + 'xylophone', 1.8, 0.15), loves=['minecraft:paper'], likes=['minecraft:cookie', 'minecraft:feather', 'minecraft:egg', 'minecraft:slime_ball'],
     hates=['minecraft:water_bucket'],
     thunder=['WHOA! Do it again, sky!'], hurt=['Hey! That\'s cheating!', 'Are you okay? Kiss it better?'],
     low=['No no no, you can\'t be out! That\'s not the rule!', 'Tag, you\'re SAFE! That\'s the rule now!'],
     kill=['We WON! Again! Again!', 'Did you see? Did you see?'], rain=['Puddles! PUDDLES!'], cold=['Snowball fight? SNOWBALL FIGHT!'],
     dance=['DANCE PARTY!', '(he flails in time. Roughly in time.)'], bed=['Is it bedtime? Five more minutes!'], morning=['Is it morning? It\'s MORNING!'],
     pet=['Hee hee!', 'Again! Again!', '(he spins round and round)'],
     love=['Paper! I\'m gonna make the BEST plane!'], like=['A {item}! Cool!'], meh=['A {item}? ...What\'s it do?'], hate=['Water?! Capshun says I\'ll smudge!'],
     fetch=['Fetch! I win fetch!'], idle=['Tag! You\'re it!', 'Is it recess yet? It\'s ALWAYS recess.', 'Look! A cloud shaped like a duck!', 'Wanna see me do a cartwheel? Watch! WATCH!'],
     spot=['This is our base! No grown-ups allowed!'], days=['{days} days! Is that a lot? It sounds like a lot!'], bond=['We\'re {level}! Best friends forever!'],
     portal=['Wheee!'], sun=['(he naps, finally, in the sun)'], seat=['(he sits, kicking his legs)'], wave=['HI!'], cheer=['YAAAY!'], hello=['{other}! Wanna play?'])

char('henry', V('entity.cat.ambient', 0.9, 0.1, 'once'), wet='hates', loves=['minecraft:cod'], likes=['minecraft:salmon', 'minecraft:string'], hates=['minecraft:water_bucket'],
     thunder=['(Henry\'s fur goes up in a ridge. He glares at the sky.)'], hurt=['(Henry hisses at whatever did it)'], low=['(Henry presses close and purrs, very loud)'],
     kill=['(Henry looks back at you: did you see that?)', '(Henry flicks his tail. That one\'s handled.)'], rain=['(Henry shakes each paw in disgust)'],
     cold=['(Henry fluffs up into a small black cloud)'], dance=['(Henry watches the jukebox with deep suspicion)'],
     bed=['(Henry curls up on your feet)'], morning=['(Henry sits on your chest. It is breakfast time.)'],
     pet=['(a low, satisfied "mrrp")', '(he headbutts your hand)', '(slow blink. A cat\'s "I love you".)'],
     love=['(COD. Henry purrs so hard he vibrates.)'], like=['(Henry accepts the {item}, graciously)'], meh=['(Henry sniffs it and walks away)'], hate=['(Henry gives you a look of pure betrayal)'],
     fetch=['(Henry drops it at your feet, as if he\'d hunted it)'], idle=['(Henry yawns. Monsters are boring.)', '(Henry sits, and washes a paw, very pleased with himself.)',
                                                                             '(Henry stares at nothing. Something is definitely there.)'],
     spot=['(Henry claims his usual spot)'], days=['(Henry brings you a "present". It\'s a leaf.)'], bond=['(Henry kneads your arm, purring)'],
     portal=['(Henry steps through after you, unbothered)'], sun=['(Henry stretches out in the sun, eyes slitted)'], seat=['(Henry loafs on the step)'],
     wave=['(mrrp?)'], cheer=['(Henry\'s tail goes straight up)'], hello=['(Henry touches noses with {other})'])

char('nia', V('entity.cat.ambient', 1.35, 0.1, 'once'), wet='hates', loves=['minecraft:salmon'], likes=['minecraft:string', 'minecraft:cod'], hates=['minecraft:water_bucket'],
     thunder=['(Nia bolts behind your legs, bell jingling)'], hurt=['(Nia puffs up, hissing, bell ringing furiously)'], low=['(Nia winds round your legs, crying softly)'],
     kill=['(a small, proud "mew")', '(Nia\'s bell jingles as she trots back to you)'], rain=['(Nia glares at the rain, then at you, as if you did it)'],
     cold=['(Nia tucks her paws in tight)'], dance=['(Nia bats at the music notes)'], bed=['(Nia curls up by your pillow, purring)'], morning=['(Nia bats your nose. Up.)'],
     pet=['(Nia purrs)', '(Nia flops over to show you her belly. It is a trap.)', '(Nia gives you a slow blink: all\'s well)'],
     love=['(SALMON. Nia chirps and makes off with it)'], like=['(Nia bats the {item} around, pleased)'], meh=['(Nia sniffs it. No.)'], hate=['(Nia hisses at it. And you.)'],
     fetch=['(Nia brings it back, bell jingling, very proud)'], idle=['(Nia washes behind one ear, entirely unbothered)', '(Nia chases a butterfly. Misses. Pretends she meant to.)',
                                                                          '(Nia\'s bell jingles as she trots in a circle)'],
     spot=['(Nia trots ahead to your usual spot)'], days=['(Nia brings you a flower. She is very proud.)'], bond=['(Nia climbs onto your shoulders and purrs)'],
     portal=['(Nia leaps through after you)'], sun=['(Nia curls up in the warmest patch of sun)'], seat=['(Nia loafs on the step, tail tucked)'],
     wave=['(mew!)'], cheer=['(Nia\'s bell jingles!)'], hello=['(Nia rubs against {other})'])

char('lightbringer', V(NB + 'bell', 1.0, 0.05), loves=['minecraft:sunflower'], likes=['minecraft:glowstone_dust', 'minecraft:candle', 'minecraft:torch'], hates=['minecraft:sculk'],
     thunder=['Be not afraid. Light follows even the storm.'], hurt=['Be still. Let me see.', 'The Light shields you.'],
     low=['Rest a moment. I will keep watch.', 'Light holds. It always holds. Hold with it.'],
     kill=['The Dread cannot abide the dawn.', 'Light holds.'], rain=['Even rain catches the light.'], cold=['The Light is warm. Come closer.'],
     dance=['(she sways, wings half-open, glowing)'], bed=['Sleep. The Divine One keeps watch through me.'], morning=['The dawn. Always the dawn.'],
     pet=['(she hums something very old and very kind)', 'Bless you.', '(her halo brightens)'],
     love=['A sunflower. It turns to the light, as we should.'], like=['A {item}. A small light.'], meh=['A {item}. Thank you, child.'], hate=['Sculk. The Dread\'s own. No.'],
     fetch=['What was lost is found.'], idle=['The Divine One sees you. Walk on.', 'Be not afraid - I am only the herald.', '(she hums something very old and very kind)'],
     spot=['This place is blessed. You made it so.'], days=['{days} days in the Light together.'], bond=['{level}. The Light rejoices.'], portal=['Through the veil.'],
     sun=['(she rests in the sunlight, which seems to rest in her)'], seat=['(she sits, wings folded)'], wave=['(a hand raised in blessing)'], cheer=['Glory!'], hello=['Peace, {other}.'])

char('sovereign', V(NB + 'didgeridoo', 0.5, 0.04), loves=['minecraft:lantern'], likes=['minecraft:candle', 'minecraft:glow_berries', 'minecraft:torch'], hates=['minecraft:sculk_catalyst'],
     thunder=['(the chains on it clink. It looks up at the storm for a long time.)'], hurt=['"...no."', '(it steps between you and the blow, too late, and its eye flares)'],
     low=['"I will not watch another light go out."', '(it stands very still, and very tall, between you and the dark)'],
     kill=['"...It did not have to end like that. But it did."', '(its eye dims, and brightens, like something breathing)'],
     rain=['"Rain. The Undercrown had none."'], cold=['"Cold. I am used to the cold."'],
     dance=['(it sways. Its chains keep time.)'], bed=['"Sleep. I will stand. I do not sleep any more."'], morning=['"...light. There was light, once. And again."'],
     pet=['(it flinches - then leans, very slightly, into your hand)', '"...thank you."', '(its chains go quiet)'],
     love=['"A lantern. ...I remember the shape of it. Thank you."'], like=['"A {item}. Light, in a small way."'], meh=['"...A {item}."'], hate=['"No. Not that. Never that."'],
     fetch=['"You dropped this."'], idle=['"You broke me. I am... grateful. I think."', '"The Dread still listen for my voice. I have nothing to say to them."',
                                         '(the chains on it clink. It looks at them for a long time.)'],
     spot=['"This place. You stop here, often. I like it."'], days=['"{days} days free. ...Free."'], bond=['"{level}. I did not know I could be that."'],
     portal=['(it strides through, chains dragging)'], sun=['(it stands in the sun, eye closed)'], seat=['(it kneels by the stair)'], wave=['(it lifts a chained hand)'],
     cheer=['(its eye flares bright)'], hello=['"...{other}."'])

char('glitch', V(NB + 'bit', 1.2, 0.5), loves=['minecraft:redstone'], likes=['minecraft:glowstone_dust', 'minecraft:comparator', 'minecraft:repeater'], hates=['minecraft:water_bucket'],
     thunder=['"P0W3R SURG3! P0W3R SURG3!"'], hurt=['"PL4YER 0NE T00K D4M4GE. N0T C00L."'], low=['"PL4YER 0NE: 1 H34RT. D0 N0T G4ME 0V3R. D0 N0T."'],
     kill=['"3N3MY D3F34T3D!! +100 PTS"', '"%%THANK Y0U%% for playing!!"'], rain=['"W4T3R D3T3CT3D. SH0RT CIRCU1T 1MM1N3NT."'], cold=['"FR4M3R4T3 DR0PP1NG..."'],
     dance=['"D4NC3 M0D3 4CT1V4T3D"', '(it jitters in time. Mostly.)'], bed=['"S4V1NG... D0 N0T TURN 0FF Y0UR C0NS0L3."'], morning=['"PR3SS ST4RT. PR3SS ST4RT."'],
     pet=['(its screen shows a little heart. Then the heart tears in half. Then it\'s fine again.)', '"H3H3H3"', '"<3 <3 <3"'],
     love=['"R3DST0N3!!! M0R3 P0W3R!!!"'], like=['"1T3M G0T: {item}!"'], meh=['"1T3M G0T: ...?"'], hate=['"N0 N0 N0 W4T3R"'],
     fetch=['"1T3M R3TR13V3D!"'], idle=['"H3LL0 PL4YER 0NE. ...H3LL0 PL4YER 0NE."', '"1 AM N0T A BUG. 1 AM A F3ATURE."', '(it rewinds the last two seconds, watches them again, and seems pleased)'],
     spot=['"CH3CKP01NT R34CH3D."'], days=['"D4Y {days}. ST1LL N0T C0RRUPT3D."'], bond=['"FR13NDSH1P L3V3L UP: {level}"'], portal=['"L04D1NG..."'],
     sun=['"SCR33NS4V3R M0D3"'], seat=['"S1TT1NG.EXE"'], wave=['"H3LL0!"'], cheer=['"W1NN3R!"'], hello=['"N3W PL4Y3R: {other}"'])

char('gdoodle', V(NB + 'didgeridoo', 1.6, 0.1, 'once'), loves=['minecraft:gold_ingot'], likes=['minecraft:wheat_seeds', 'minecraft:bread', 'minecraft:gold_nugget'],
     hates=['minecraft:feather'],
     thunder=['(HONK! at the thunder. The thunder does not honk back.)'], hurt=['(she honks furiously at whatever hit you)'], low=['(she spreads her wings over you, hissing)'],
     kill=['(HONK.)', '(she waddles beside you, very proud of herself)'], rain=['(she fluffs up and quacks at the rain. She is not a duck. She is offended.)'],
     cold=['(she tucks her head under one wing)'], dance=['(she bobs her head in time, honking on the beat)'], bed=['(she settles down, golden and gleaming)'],
     morning=['(HONK! It is morning. Everyone must know.)'], pet=['(she preens your hair in return)', '(a soft, pleased honk)', '(she pecks at your boot, then looks innocent)'],
     love=['(GOLD. She tucks it under a wing and honks in triumph)'], like=['(she gobbles the {item}, honking happily)'], meh=['(she pecks it once. No.)'],
     hate=['(a FEATHER?! She honks at you, scandalised)'], fetch=['(she brings it back in her beak, wings out, very proud)'],
     idle=['(she preens her gold leaf - a sparkle falls off it)', '(she honks at a passing chicken. "A chicken with ambitions," you think.)', '(she flips a gold coin with her beak, catches it, and looks smug)'],
     spot=['(she honks at your favourite spot, as if to claim it)'], days=['(she gives you a single golden feather)'], bond=['(she rests her head on your shoulder. HONK.)'],
     portal=['(she waddles through the portal, honking)'], sun=['(she naps in the sun, glittering)'], seat=['(she settles on the step like it\'s a nest)'],
     wave=['(HONK!)'], cheer=['(HONK HONK!)'], hello=['(she honks at {other}. Friendly. Probably.)'])


char('gem', V(NB + 'chime', 1.9, 0.25, 'once'), loves=['minecraft:emerald'], likes=['minecraft:paper', 'minecraft:ink_sac', 'minecraft:glow_ink_sac', 'minecraft:amethyst_shard'],
     hates=['minecraft:flint'],
     thunder=['(the Gem flickers with every flash: O_O)'], hurt=['(the Gem flashes red at whatever hit you: >_<)'], low=['(the Gem hovers close, glowing as bright as it can: ;-;)'],
     kill=['(the Gem: XD)', '(the Gem spins in a victory loop: :D)'], rain=['(raindrops run down its facets in little rainbows: owo)'], cold=['(frost creeps over its facets: :c)'],
     dance=['(the Gem bobs in time, flashing colours on the beat: ^-^)'], bed=['(the Gem dims to a soft night-light glow: zzz)'], morning=['(the Gem brightens with the sun: :D)'],
     pet=['(the Gem chimes softly: uwu)', '(it nuzzles your hand, warm as a sunbeam: <3)', '(the Gem: ^-^)'],
     love=['(an EMERALD! The Gem sparkles all over: <3 <3 <3)'], like=['(the Gem takes the {item} and doodles a thank-you in the air: :3)'],
     meh=['(the Gem turns the {item} over, puzzled: .-.)'], hate=['(flint - a thing for SCRATCHING. The Gem backs away: D:)'],
     fetch=['(the Gem floats it back to you on a ribbon of light: c:)'],
     idle=['(the Gem doodles a tiny star in the air, then rubs it out: :P)', '(it hums a chord only it can hear: owo)', '(the Gem draws a little smiley next to you: :))'],
     spot=['(the Gem draws a heart over your favourite spot: <3)'], days=['(the Gem draws a little cake in the air - {days} candles: :D)'], bond=['(the Gem glows warmer: {level}! <3)'],
     portal=['(the Gem zips through after you: :O)'], sun=['(the Gem soaks up the sun, every facet ablaze: ^-^)'], seat=['(the Gem settles on the step like a jewel on a cushion)'],
     wave=['(the Gem: o/)'], cheer=['(the Gem: \\o/)'], hello=['(the Gem draws a little hello for {other}: :D)'])

# --------------------------------------------------------------------------------------------------------------------------
# DUOS AND TRIOS: little scenes two or three of them play out together, standing about with you. Beats: (tick, who (0, 1, 2),
# what, ...) -
#   ('say', text)          a line                         ('g', gesture, ticks)    a move (the mod's: wave, nod, shake, cheer, hop,
#   ('look', j)            turn to face j                  spin, bow, dance, sit, nap, flinch, shiver, hug, tilt, laugh, wag, lookup,
#   ('face', mood, ticks)  an expression                    point, lunge, swat, sniff, scribble, lean)
#   ('go', j, dist)        walk to j                       ('chase', j, ticks) run after j     ('circle', j, ticks) round j
#   ('px', particle, n)    particles round them            ('snd', sound, pitch)
#   3.4b: ('turn', j)  turn the whole body to j       ('toss', part, dist, ticks)  throw that part of it (Leo's trident) - it flies and lands
#   ('fetchp', j)      run to what was tossed, carry it back to j (who catches it: the part is back in their hand)
#   ('wait', most)     hold the scene till the fetch is done (at most that long)    ('fling', j, power)  thrown off j, tumbling
#   ('hide', part|'*', ticks) / ('show', part|'*')     a part (or all of it) gone - KillerWatt inside someone
#   ('pxat', particle, n, x, y, z, spread)  particles at a point on it (x left, y up, z forward)    ('dp', function, hold)  the pack's
#   own moment (bm:<function>, run as it, the others tagged bm.life_o; posed by the pack for hold ticks)
#   ('sketch', kind, ticks, j)  the Gem's drawing in the air, for j (duck, capshun, butterfly, crown)    j = -1: you
# A scene with 'with' names who must be in it; one named 'any' (in 'with') plays with ANYONE out beside them ({other} is them).
# 'when': 'idle' (default), 'night', 'day', 'rain'.
S = []


def scene(name, who, beats, when='idle', weight=1.0):
    S.append(dict(name=name, who=list(who), when=when, weight=weight, beats=[list(b) for b in beats]))


scene('mother_and_daughter', ['ava', 'emma'], [
    (0, 0, 'look', 1), (0, 1, 'look', 0), (2, 0, 'say', 'Emma. Come here, let me look at you.'), (40, 1, 'say', 'Muuum. Everyone\'s watching.'),
    (44, 1, 'face', 'happy', 40), (70, 0, 'g', 'hug', 50), (70, 1, 'g', 'hug', 50), (72, 0, 'px', 'heart', 4), (110, 0, 'say', 'You\'ve grown so tall.'),
    (150, 1, 'say', 'I\'ve grown EXACTLY as tall. ...Thanks, Mum.'), (152, 1, 'g', 'hop', 12)])
scene('sisters', ['pearlq', 'ava'], [
    (0, 0, 'look', 1), (0, 1, 'look', 0), (2, 0, 'say', 'Ava! You\'re slouching. Queens don\'t slouch.'), (44, 1, 'say', 'I\'m a ghost, Pearl. I float.'),
    (86, 0, 'say', 'Then float with some STYLE.'), (88, 0, 'g', 'spin', 20), (120, 1, 'g', 'laugh', 30), (122, 1, 'say', 'You haven\'t changed a bit.'),
    (160, 0, 'say', 'Never will, darling.'), (162, 0, 'face', 'happy', 40)])
scene('twirl_lesson', ['pearlq', 'emma'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'Emma, darling - a princess must twirl. Watch.'), (4, 0, 'g', 'spin', 24), (44, 1, 'say', 'Like this? Like THIS?'),
    (46, 1, 'g', 'spin', 20), (68, 1, 'g', 'spin', 20), (92, 1, 'g', 'flinch', 12), (94, 1, 'say', 'Whoa - dizzy - '), (120, 0, 'g', 'laugh', 30),
    (122, 0, 'say', 'Perfect! You get that from me.')])
scene('royal_family', ['ava', 'pearlq', 'emma'], [
    (0, 0, 'look', 2), (0, 1, 'look', 2), (0, 2, 'look', 0), (2, 2, 'say', 'Mum! Aunt Pearl! Group hug!'), (6, 2, 'g', 'hop', 12),
    (40, 0, 'g', 'hug', 50), (40, 1, 'g', 'hug', 50), (40, 2, 'g', 'hug', 50), (42, 2, 'px', 'heart', 6), (96, 1, 'say', 'The kingdom\'s finest, together again.'),
    (140, 0, 'say', 'One day it will rise, little one. And you\'ll be there.'), (180, 2, 'say', 'WE\'LL be there.'), (182, 2, 'g', 'cheer', 20)], weight=2)
scene('shark_and_princess', ['bones', 'emma'], [
    (0, 0, 'circle', 1, 60), (2, 1, 'say', 'Bones! Who\'s a good shark? You are!'), (4, 1, 'g', 'hop', 12), (64, 0, 'look', 1), (66, 1, 'g', 'lean', 40),
    (66, 0, 'say', '(he bumps her hand with his snout, hard - she nearly falls over)'), (70, 1, 'g', 'flinch', 10), (100, 1, 'g', 'laugh', 30)])
scene('old_team', ['emma', 'celi', 'leo'], [
    (0, 0, 'look', 1), (0, 1, 'look', 2), (0, 2, 'look', 0), (2, 0, 'say', 'The team! All together!'), (40, 1, 'say', 'Don\'t get mushy.'),
    (76, 2, 'say', 'Hands in.'), (78, 2, 'g', 'point', 30), (80, 0, 'g', 'point', 30), (90, 1, 'say', 'Ugh. FINE.'), (92, 1, 'g', 'point', 26),
    (124, 0, 'g', 'cheer', 24), (124, 1, 'g', 'cheer', 24), (124, 2, 'g', 'cheer', 24), (126, 0, 'say', 'GOOOO TEAM!'), (128, 0, 'px', 'firework', 12)], weight=2)
scene('rivals', ['leo', 'tul'], [
    (0, 0, 'look', 1), (0, 1, 'look', 0), (2, 1, 'say', 'Still holding that trident like a pitchfork, Leo?'), (44, 0, 'say', 'Still holding a grudge, Tullius?'),
    (84, 1, 'g', 'lunge', 14), (86, 0, 'g', 'flinch', 10), (100, 0, 'g', 'lunge', 14), (102, 1, 'g', 'flinch', 10), (120, 1, 'say', 'Hah. Not bad. For a landlubber.'),
    (160, 0, 'say', 'We trained together once. Remember?'), (200, 1, 'say', '...I remember.'), (202, 1, 'g', 'nod', 16)])
scene('brothers', ['apo', 'omega'], [
    (0, 0, 'look', 1), (0, 1, 'look', 0), (2, 1, 'say', 'Brother.'), (30, 0, 'say', 'Brother.'), (60, 1, 'say', 'You took my Palace. My Court. My life.'),
    (100, 0, 'say', 'I know. I have had a very long time to know.'), (104, 0, 'g', 'bow', 30), (140, 1, 'say', '...Stand up. You look ridiculous, bowing with no legs.'),
    (180, 0, 'g', 'laugh', 24), (182, 0, 'say', 'There you are. I missed you.')], weight=1.5)
scene('housekeeping', ['pistachio', 'omega'], [
    (0, 0, 'go', 1, 1.8), (30, 0, 'look', 1), (32, 0, 'g', 'bow', 26), (34, 0, 'say', 'Your Majesty. The Palace is in order. Mostly.'), (74, 1, 'say', 'Mostly?'),
    (100, 0, 'say', 'There is a skeleton in the east wing. A new one. I have given him a duster.'), (150, 1, 'g', 'nod', 14), (152, 1, 'say', 'Good man, Pistachio.')])
scene('the_palace', ['pistachio', 'apo', 'omega'], [
    (0, 0, 'go', 1, 2.0), (30, 0, 'say', 'Tea, gentlemen? One lump or two?'), (34, 0, 'g', 'bow', 20), (60, 1, 'say', 'Two.'), (62, 2, 'say', 'He always took two.'),
    (100, 2, 'look', 1), (100, 1, 'look', 2), (104, 1, 'say', 'You remember that?'), (140, 2, 'say', 'I remember everything. That is the trouble.'),
    (180, 0, 'say', 'Most irregular. Tea is served. Imaginary tea.'), (184, 0, 'px', 'cloud', 4)])
scene('drawing_together', ['capshun', 'kettle'], [
    (0, 0, 'look', 1), (2, 1, 'say', 'Capshun! Capshun! Let\'s draw!'), (6, 1, 'g', 'hop', 12), (30, 0, 'g', 'scribble', 50), (30, 1, 'g', 'scribble', 50),
    (34, 0, 'px', 'dust{color:[0.3,0.3,0.3],scale:0.7}', 6), (84, 1, 'say', 'Look! It\'s a duck!'), (124, 0, 'say', '[narrates: "It was not a duck."] ...It\'s a lovely duck.'),
    (168, 1, 'g', 'cheer', 20)])
scene('tag', ['kettle', 'any'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'Tag! You\'re it, {other}!'), (4, 0, 'g', 'hop', 10), (16, 1, 'chase', 0, 70), (90, 0, 'say', 'Ha! Missed me!'),
    (92, 0, 'g', 'laugh', 30)], weight=0.6)
scene('fetch_game', ['bender', 'kettle'], [
    (0, 1, 'say', 'Bender! Fetch! ...I don\'t have a stick. FETCH ANYWAY!'), (6, 1, 'g', 'point', 20), (20, 0, 'chase', 1, 60), (24, 0, 'g', 'wag', 60),
    (90, 1, 'say', 'Good boy! The goodest boy!'), (92, 1, 'g', 'hug', 30)])
scene('grooming', ['henry', 'nia'], [
    (0, 0, 'go', 1, 0.9), (24, 0, 'look', 1), (24, 1, 'look', 0), (26, 0, 'say', '(Henry washes behind Nia\'s ear)'), (28, 0, 'g', 'sniff', 50),
    (80, 1, 'say', '(Nia purrs - then bats him on the nose)'), (82, 1, 'g', 'swat', 10), (96, 0, 'chase', 1, 50), (100, 1, 'snd', 'minecraft:entity.cat.ambient', 1.3)])
scene('nose_bop', ['bender', 'henry'], [
    (0, 0, 'go', 1, 1.0), (22, 0, 'g', 'sniff', 30), (24, 0, 'say', '(Bender sniffs Henry all over, tail wagging)'), (56, 1, 'g', 'swat', 10),
    (58, 1, 'say', '(Henry bops Bender on the nose. Once. Claws in.)'), (60, 0, 'g', 'flinch', 10), (80, 0, 'g', 'wag', 50), (82, 0, 'say', '(Bender is delighted. This is the best game.)')])
scene('the_goose', ['gdoodle', 'bender'], [
    (0, 0, 'look', 1), (2, 0, 'say', '(HONK.)'), (4, 0, 'g', 'lunge', 12), (20, 1, 'say', '(Bender barks back)'), (22, 1, 'g', 'hop', 10), (40, 0, 'chase', 1, 60),
    (44, 1, 'say', '(Bender runs. He is a big dog. He is scared of a goose.)'), (110, 0, 'g', 'cheer', 20), (112, 0, 'say', '(victory HONK)')])
scene('fishbowl', ['fishy', 'bones'], [
    (0, 1, 'circle', 0, 60), (4, 0, 'say', 'I say - why is he looking at me like that?'), (8, 0, 'g', 'flinch', 12), (50, 1, 'say', '(Bones grins. It is a LOT of teeth.)'),
    (90, 0, 'say', 'Mind the glass! MIND THE GLASS!'), (92, 0, 'g', 'shiver', 30), (130, 1, 'say', '(Bones blows a single friendly bubble at the bowl)'),
    (170, 0, 'say', '...Oh. Well. Splendid chap, really.')])
scene('i_am_cake', ['chef', 'pearlq'], [
    (0, 0, 'go', 1, 1.8), (28, 0, 'look', 1), (30, 0, 'say', 'Your Majesty! A little something, from my kitchen.'), (34, 0, 'g', 'bow', 20),
    (70, 1, 'say', 'Is it cake? Tell me it\'s cake.'), (110, 0, 'say', 'It is... soup.'), (150, 1, 'say', '...I am cake. I want someone to finish the cake.'),
    (154, 1, 'face', 'sad', 30), (190, 0, 'say', 'One day, Majesty. One day.')])
scene('dwarf_dinner', ['chef', 'dennis'], [
    (0, 1, 'say', 'Oi, chef. What\'s for dinner?'), (40, 0, 'say', 'Soufflé!'), (76, 1, 'say', 'Can you put gold in it?'), (110, 0, 'say', 'NON!'),
    (112, 0, 'g', 'shake', 20), (140, 1, 'g', 'laugh', 30)])
scene('thunder_jam', ['neighbor', 'kw'], [
    (0, 0, 'say', 'KillerWatt! Give me a beat!'), (30, 1, 'g', 'dance', 80), (30, 1, 'snd', 'minecraft:block.note_block.basedrum', 0.8), (40, 0, 'g', 'dance', 80),
    (44, 0, 'px', 'note', 6), (60, 1, 'px', 'electric_spark', 10), (80, 1, 'say', 'BOOM. BOOM. BOOM.'), (120, 0, 'say', 'That\'s it! THAT\'S IT!'), (124, 0, 'px', 'note', 8)])
scene('serenade', ['neighbor', 'any'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'This one\'s for you, {other}!'), (6, 0, 'g', 'dance', 70), (8, 0, 'px', 'note', 6), (40, 1, 'g', 'dance', 50),
    (90, 0, 'say', 'Thank you, thank you! I\'m here all week.'), (92, 0, 'g', 'bow', 20)], weight=0.6)
scene('fire_and_ice', ['ashur', 'celi'], [
    (0, 0, 'look', 1), (0, 1, 'look', 0), (2, 0, 'say', 'Don\'t stand so close, ice-elf. You\'ll melt.'), (40, 1, 'say', 'Don\'t stand so close, matchstick. You\'ll go out.'),
    (80, 0, 'px', 'flame', 10), (80, 1, 'px', 'snowflake', 10), (90, 0, 'g', 'lunge', 12), (90, 1, 'g', 'lunge', 12), (120, 0, 'say', '...Steam. Ugh.'),
    (124, 1, 'g', 'laugh', 24), (160, 1, 'say', 'Hah. Rematch later.')])
scene('dawn_and_dusk', ['lightbringer', 'sovereign'], [
    (0, 1, 'look', 0), (2, 1, 'say', '"...You. Herald. You fought me."'), (44, 0, 'say', 'I did. And now we walk the same road.'), (84, 1, 'say', '"Why?"'),
    (110, 0, 'say', 'Because the Light does not hold grudges. It holds on.'), (112, 0, 'px', 'end_rod', 10), (160, 1, 'say', '(its eye dims, and brightens, like something breathing)'),
    (162, 1, 'g', 'bow', 30)], weight=1.5)
scene('rewind', ['glitch', 'capshun'], [
    (0, 1, 'say', '[narrates: "And then the Glitch - "]'), (30, 0, 'say', '"<< R3W1ND <<"'), (32, 0, 'g', 'spin', 16), (34, 0, 'px', 'electric_spark', 8),
    (50, 1, 'say', '[narrates: "And then the Glitch - "] ...Wait. Did I already say that?'), (100, 0, 'say', '"H3H3H3"'), (102, 0, 'g', 'laugh', 24)])
scene('shark_trouble', ['demo', 'bones'], [
    (0, 1, 'circle', 0, 50), (4, 0, 'say', 'Keep that shark away from me.'), (6, 0, 'g', 'flinch', 12), (56, 1, 'say', '(Bones grins up at him, very hopefully)'),
    (96, 0, 'say', 'I have been inside a shark. You will not be the second.'), (136, 1, 'say', '(Bones rolls belly-up. Democratus sighs, and pats him. Once.)'), (138, 0, 'g', 'lean', 20)])
scene('the_hug', ['emma', 'cecil'], [
    (0, 0, 'go', 1, 1.2), (24, 0, 'look', 1), (26, 0, 'face', 'happy', 40), (28, 0, 'say', 'Ceciiiil!'), (30, 0, 'g', 'hop', 12),
    (34, 1, 'look', 0), (36, 1, 'face', 'deadpan', 40), (38, 1, 'say', 'No.'),
    (50, 0, 'dp', 'p299/hug', 96),
    (54, 0, 'say', 'C\'mere, you! You\'re the BEST.'), (64, 1, 'say', 'Hey - HEY. Personal space, Emma. I\'m holding a staff here.'),
    (96, 1, 'say', '...Mrph. Fine. Just this once.'), (100, 1, 'pxat', 'heart', 2, 0, 1.6, 0.2, 0.25),
    (118, 0, 'say', '(she squeezes tighter, eyes shut, very pleased with herself)'), (122, 0, 'pxat', 'heart', 3, 0, 1.7, 0, 0.3),
    (150, 1, 'say', 'Tell no one.'), (154, 1, 'face', 'blush', 40), (174, 0, 'say', 'I\'m telling EVERYONE.'), (178, 0, 'g', 'laugh', 24),
    (180, 1, 'face', 'roll', 30)], weight=1.5)
scene('big_cat_little_cats', ['bloo', 'nia'], [
    (0, 1, 'go', 0, 1.0), (24, 1, 'say', '(Nia curls up against Bloo\'s side)'), (26, 1, 'g', 'nap', 120), (40, 0, 'say', 'Hrrrnh.'), (80, 0, 'say', '...Fine. Stay.'),
    (84, 0, 'g', 'nap', 80), (86, 0, 'px', 'heart', 2)])
scene('cat_pile', ['bloo', 'henry'], [
    (0, 1, 'go', 0, 1.0), (24, 1, 'say', '(Henry kneads Bloo\'s enormous paw)'), (26, 1, 'g', 'nap', 110), (40, 0, 'g', 'tilt', 20), (60, 0, 'say', 'Hrrrnh. Small cat.'),
    (100, 0, 'say', '(Bloo does not move for a very long time, so as not to wake him)')])
scene('zoomies', ['bender', 'henry', 'nia'], [
    (0, 1, 'chase', 2, 60), (6, 0, 'chase', 1, 70), (10, 2, 'say', '(Nia bolts, bell jingling)'), (40, 0, 'say', '(Bender joins in - nobody knows the rules)'),
    (90, 0, 'g', 'wag', 40), (92, 1, 'g', 'sit', 40), (92, 2, 'g', 'sit', 40), (94, 1, 'say', '(Henry sits down abruptly. Game over. He won.)')], when='day', weight=1.5)
scene('the_buddies', ['capshun', 'kettle', 'glitch'], [
    (0, 0, 'say', '[narrates: "The Buddies gathered for their weekly meeting."]'), (40, 1, 'say', 'Is there snacks?'), (60, 2, 'say', '"SN4CKS N0T F0UND"'),
    (90, 1, 'g', 'shake', 20), (92, 1, 'say', 'Then I call a game of tag!'), (120, 2, 'g', 'spin', 16), (124, 0, 'say', '[narrates: "Meeting adjourned."]'), (126, 1, 'chase', 2, 60)])
scene('warm_up', ['ashur', 'any'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'You\'re shivering, {other}. Come here.'), (6, 1, 'go', 0, 1.2), (30, 0, 'px', 'flame', 8), (34, 1, 'g', 'lean', 40),
    (60, 1, 'face', 'happy', 40)], when='cold', weight=1.5)
# 3.4b, the owner's ideas: "Emma chasing and playing with Bender, Emma and Leo training, Leo using his trident to play fetch with
# Bender, the GoC animating little sketches to entertain Kettle, Capshun, or Emma, Democratus closing his fist as his eye glows and
# staff crackles, KillerWatt trying to possess Apophiss or Emma and being slapped / thrown off, Tullius 'accidentally' aiming his gun
# at Leo, Leo blushing when Celi eyes him"
scene('emma_and_bender', ['emma', 'bender'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'Bender! Bender, look at me! ...Wanna play?'), (4, 0, 'g', 'hop', 12),
    (26, 1, 'look', 0), (28, 1, 'g', 'playbow', 40), (30, 1, 'say', '(Bender drops into a play bow, tail going like mad)'),
    (66, 0, 'say', 'You can\'t catch me!'), (68, 0, 'g', 'laugh', 20), (72, 1, 'chase', 0, 80),
    (156, 0, 'say', 'My turn! Come back here!'), (160, 0, 'chase', 1, 70),
    (234, 1, 'turn', 0), (236, 1, 'g', 'pounce', 14), (238, 1, 'say', '(Bender wheels round and pounces - she goes down giggling)'), (242, 0, 'g', 'sit', 60),
    (246, 0, 'say', 'Hahaha - okay, OKAY, you win!'), (276, 1, 'g', 'wag', 50), (280, 0, 'pxat', 'heart', 4, 0, 1.1, 0.3, 0.3)], when='day', weight=1.4)
scene('training', ['emma', 'leo'], [
    (0, 0, 'look', 1), (0, 1, 'look', 0), (2, 1, 'turn', 0), (4, 1, 'say', 'Stance, Emma. Feet apart. Like I showed you.'), (42, 0, 'turn', 1),
    (44, 0, 'say', 'Like this?'), (46, 0, 'g', 'block', 30),
    (80, 1, 'say', 'Good. Now - block!'), (86, 1, 'g', 'lunge', 14), (88, 0, 'g', 'block', 18), (92, 0, 'snd', 'minecraft:item.shield.block', 1.2), (92, 0, 'pxat', 'crit', 6, 0, 1.2, 0.5, 0.1),
    (110, 1, 'g', 'lunge', 14), (112, 0, 'g', 'flinch', 12), (114, 0, 'face', 'hurt', 20), (116, 0, 'say', 'Ow! Too fast!'),
    (148, 1, 'say', 'Again. The Kingdom won\'t wait for you to be ready.'), (150, 1, 'face', 'serious', 40),
    (188, 1, 'g', 'lunge', 14), (190, 0, 'g', 'block', 18), (194, 0, 'snd', 'minecraft:item.shield.block', 1.0), (194, 0, 'pxat', 'crit', 8, 0, 1.2, 0.5, 0.1),
    (214, 0, 'g', 'lunge', 14), (218, 1, 'g', 'flinch', 10), (220, 0, 'face', 'happy', 50), (222, 0, 'say', 'HA! Got you!'),
    (252, 1, 'face', 'smile', 50), (254, 1, 'say', '...You did. Well done, Princess.'), (258, 1, 'g', 'nod', 16), (276, 0, 'g', 'cheer', 24)], weight=1.4)
scene('trident_fetch', ['leo', 'bender'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'Bender. You want it? You want the trident?'), (4, 0, 'g', 'tilt', 24),
    (22, 1, 'look', 0), (24, 1, 'g', 'playbow', 34), (26, 1, 'say', '(Bender wants the trident more than anything in the world)'),
    (58, 0, 'face', 'smile', 40), (60, 0, 'g', 'throw', 18), (68, 0, 'toss', 'trident', 9, 22), (70, 0, 'say', 'Go on, then - fetch!'),
    (72, 1, 'fetchp', 0), (74, 1, 'wait', 300),
    (76, 1, 'g', 'wag', 40), (78, 1, 'say', '(Bender trots back, very proud, trident in his jaws)'),
    (106, 0, 'say', 'Good boy. ...It\'s slobbery. Of course it\'s slobbery.'), (110, 0, 'g', 'shake', 16), (140, 1, 'g', 'playbow', 30),
    (142, 1, 'say', '(Again? Again. AGAIN.)')], when='day', weight=1.4)
scene('sketch_duck', ['gem', 'kettle'], [
    (0, 0, 'look', 1), (0, 1, 'look', 0), (2, 1, 'say', 'Gem! Gem! Draw me something!'), (6, 1, 'g', 'hop', 12),
    (30, 0, 'say', '(the Gem spins, and draws in the air with light: :D)'), (32, 0, 'g', 'spin', 20), (36, 0, 'pxat', 'end_rod', 8, 0, 0.8, 0.5, 0.3),
    (44, 0, 'sketch', 'duck', 150, 1), (66, 1, 'say', 'A DUCK! It\'s a duck! It\'s waddling!'), (70, 1, 'g', 'cheer', 22),
    (116, 1, 'say', 'It can FLY?!'), (118, 1, 'g', 'lookup', 50), (170, 1, 'say', 'Again! AGAIN!'), (172, 1, 'g', 'hop', 12), (176, 0, 'say', '(the Gem: ^-^)')], weight=1.3)
scene('sketch_capshun', ['gem', 'capshun'], [
    (0, 0, 'look', 1), (0, 1, 'look', 0), (2, 0, 'say', '(the Gem draws a tiny Mr. Capshun in the air, clipboard and all: :3)'), (4, 0, 'g', 'spin', 20),
    (8, 0, 'sketch', 'capshun', 150, 1), (40, 1, 'say', '[narrates: "A small, glowing man appeared."] ...Is that me?'),
    (84, 1, 'say', '[narrates: "He was, frankly, very handsome."]'), (88, 1, 'g', 'laugh', 24), (126, 1, 'g', 'scribble', 30),
    (128, 1, 'say', '[narrates: "And they all lived happily ever after. Fin."]'), (166, 0, 'say', '(the Gem: c:)')], weight=1.3)
scene('sketch_butterfly', ['gem', 'emma'], [
    (0, 0, 'look', 1), (0, 1, 'look', 0), (2, 1, 'say', 'Gem, can you make something pretty?'), (28, 0, 'say', '(the Gem twirls: <3)'), (30, 0, 'g', 'spin', 20),
    (34, 0, 'sketch', 'butterfly', 130, 1), (58, 1, 'face', 'happy', 60), (60, 1, 'say', 'A butterfly! Look - it likes me!'), (64, 1, 'g', 'wave', 30),
    (104, 1, 'g', 'spin', 22), (150, 1, 'say', 'Can I keep it? ...Oh. It\'s gone.'), (152, 1, 'face', 'sad', 30),
    (172, 0, 'sketch', 'crown', 90, 1), (174, 0, 'say', '(the Gem draws a little crown over her head: ^-^)'),
    (196, 1, 'face', 'happy', 50), (198, 1, 'say', 'A crown! Mum would LOVE this.'), (202, 1, 'g', 'cheer', 20)], weight=1.3)
scene('demo_power', ['demo', 'any'], [
    (0, 1, 'look', 0), (2, 0, 'say', '(Democratus goes very still)'), (20, 0, 'face', 'serious', 110), (22, 0, 'g', 'fist', 96),
    (26, 0, 'pxat', 'dust{color:[0.72,0.42,1.0],scale:0.6}', 6, 0.1, 1.62, 0.28, 0.02), (28, 0, 'snd', 'minecraft:block.beacon.power_select', 1.7),
    (34, 0, 'pxat', 'electric_spark', 14, -0.55, 2.1, 0.15, 0.25), (36, 0, 'snd', 'minecraft:entity.lightning_bolt.impact', 2.0),
    (44, 0, 'pxat', 'dust{color:[0.72,0.42,1.0],scale:0.6}', 8, 0.1, 1.62, 0.28, 0.02), (48, 0, 'pxat', 'electric_spark', 20, -0.55, 2.1, 0.15, 0.3),
    (56, 0, 'pxat', 'electric_spark', 26, -0.55, 2.0, 0.15, 0.35), (58, 0, 'snd', 'minecraft:block.respawn_anchor.charge', 1.4),
    (62, 0, 'say', '"I remember what this hand did. What it can still do."'), (66, 0, 'pxat', 'dust{color:[0.72,0.42,1.0],scale:0.7}', 10, 0.1, 1.62, 0.28, 0.03),
    (70, 1, 'g', 'flinch', 12), (72, 1, 'face', 'surprised', 40), (74, 0, 'pxat', 'electric_spark', 30, -0.55, 2.0, 0.15, 0.4),
    (124, 0, 'face', 'smirk', 50), (126, 0, 'say', '...Relax. I am only stretching.'), (150, 1, 'say', '@hello')], weight=0.8)
scene('possess_emma', ['kw', 'emma'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'Bzzt. Bzzzt. Hey, princess. Nice body you got there.'), (4, 0, 'pxat', 'electric_spark', 8, 0, 1.4, 0, 0.4),
    (40, 1, 'look', 0), (42, 1, 'face', 'serious', 40), (44, 1, 'say', 'Don\'t. You. Dare.'),
    (80, 0, 'go', 1, 0.2, 1.6), (84, 0, 'g', 'lunge', 12), (92, 0, 'hide', '*', 80), (92, 1, 'pxat', 'electric_spark', 30, 0, 1.0, 0, 0.5),
    (92, 1, 'snd', 'minecraft:entity.lightning_bolt.impact', 1.8), (94, 1, 'g', 'shiver', 44), (94, 1, 'face', 'panic', 44),
    (98, 0, 'say', '(KillerWatt pours into her like current down a wire)'), (110, 1, 'pxat', 'electric_spark', 16, 0, 1.0, 0, 0.4),
    (140, 1, 'face', 'angry', 50), (142, 1, 'say', 'Get - OUT!'), (144, 1, 'g', 'slap', 12),
    (146, 0, 'show', '*'), (146, 0, 'fling', 1, 1.1), (146, 0, 'g', 'tumble', 18), (148, 1, 'pxat', 'flash{color:[0.6,1.0,0.4,1.0]}', 1, 0, 1, 0.4, 0),
    (178, 0, 'say', 'Ow. Okay. OKAY. Worth a try.'), (182, 1, 'say', 'Every. Single. Time.'), (184, 1, 'g', 'shake', 16)], weight=1.2)
scene('possess_apo', ['kw', 'apo'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'Bzzt. Wings. A mace. A whole KING. I could do a lot with that.'), (4, 0, 'pxat', 'electric_spark', 8, 0, 1.4, 0, 0.4),
    (40, 1, 'look', 0), (42, 1, 'face', 'smug', 40), (44, 1, 'say', 'Little spark. You would not like it in here.'),
    (80, 0, 'go', 1, 0.2, 1.6), (84, 0, 'g', 'lunge', 12), (92, 0, 'hide', '*', 80), (92, 1, 'pxat', 'electric_spark', 30, 0, 1.4, 0, 0.6),
    (92, 1, 'snd', 'minecraft:entity.lightning_bolt.impact', 1.6), (94, 1, 'g', 'shiver', 40), (94, 1, 'face', 'shock', 40),
    (100, 0, 'say', '(KillerWatt crackles into the old king\'s coils)'), (126, 1, 'face', 'tired', 30),
    (130, 0, 'say', '...Oh. Oh no. There are a LOT of ghosts in here.'), (146, 1, 'g', 'swat', 12),
    (148, 0, 'show', '*'), (148, 0, 'fling', 1, 1.2), (148, 0, 'g', 'tumble', 18),
    (176, 1, 'face', 'smug', 50), (178, 1, 'say', 'I did warn you.'), (210, 0, 'say', 'Nope. Nope nope nope.'), (212, 0, 'g', 'shiver', 30)], weight=1.2)
scene('accidental_aim', ['tul', 'leo'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'Just cleaning it. Don\'t mind me.'), (6, 0, 'turn', 1), (8, 0, 'g', 'aim', 170),
    (26, 1, 'look', 0), (28, 1, 'face', 'worried', 50), (30, 1, 'say', 'Tullius. That\'s pointed at me.'),
    (66, 0, 'look', -1), (68, 0, 'face', 'sneer', 60), (70, 0, 'say', 'Is it? Huh. So it is.'),
    (106, 1, 'face', 'serious', 50), (108, 1, 'say', '...Put. It. Down.'), (112, 0, 'look', 1),
    (144, 0, 'say', 'Accidents happen at sea, Leo. Terrible accidents.'),
    (184, 0, 'g', 'laugh', 24), (186, 0, 'say', 'Relax! It isn\'t even loaded. ...Probably.'), (220, 1, 'say', 'I\'m sleeping with one eye open.'), (222, 1, 'g', 'shake', 16)], weight=1.2)
scene('leo_blushes', ['celi', 'leo'], [
    (0, 0, 'look', 1), (2, 0, 'g', 'tilt', 50), (20, 1, 'look', 0), (22, 1, 'face', 'surprised', 18),
    (40, 1, 'face', 'blush', 100), (42, 1, 'say', 'What? What is it? Is there something on my face?'), (46, 1, 'g', 'lookup', 30),
    (80, 0, 'say', 'No. Just looking.'),
    (118, 1, 'say', '...Right. Good. Fine. Lovely weather we\'re having.'), (122, 1, 'g', 'shake', 14),
    (158, 0, 'say', 'Leo. You\'re as red as a beet.'), (160, 0, 'g', 'laugh', 22), (164, 1, 'face', 'blush', 60), (166, 1, 'say', 'I am NOT.')], weight=1.2)
scene('chattering', ['any', 'any'], [(0, 0, 'look', 1), (0, 1, 'look', 0), (2, 0, 'say', '@idle'), (60, 1, 'g', 'nod', 14), (62, 1, 'say', '@idle'), (110, 0, 'g', 'laugh', 20)],
      weight=0.4)

# the everyone-partners (CLAUDE.md: Bender, Mr. Capshun, Henry and Nia have something with every character): a scene each with
# anyone out with them - {other} answering with a line of their own ('@pet': one of the other's pet lines, '@hello' their hello)
scene('bender_greets', ['bender', 'any'], [
    (0, 0, 'go', 1, 1.0), (22, 0, 'g', 'sniff', 30), (24, 0, 'say', '(Bender sniffs {other} hello, tail going)'), (50, 0, 'g', 'wag', 60), (56, 1, 'look', 0),
    (58, 1, 'say', '@pet'), (60, 1, 'g', 'lean', 30)], weight=1.2)
scene('capshun_narrates', ['capshun', 'any'], [
    (0, 0, 'look', 1), (2, 0, 'say', '[Mr. Capshun narrates: "And here we have {other}, in their natural habitat."]'), (6, 0, 'g', 'point', 30),
    (50, 1, 'look', 0), (52, 1, 'say', '@hello'), (80, 0, 'say', '[narrates: "Fascinating."]'), (82, 0, 'g', 'scribble', 30)], weight=1.2)
scene('henry_legs', ['henry', 'any'], [
    (0, 0, 'go', 1, 0.8), (22, 0, 'g', 'lean', 40), (24, 0, 'say', '(Henry winds round {other}\'s legs, purring)'), (50, 1, 'look', 0), (52, 1, 'say', '@pet')], weight=1.2)
scene('nia_sits', ['nia', 'any'], [
    (0, 0, 'go', 1, 0.9), (22, 0, 'g', 'sit', 80), (24, 0, 'say', '(Nia sits down next to {other}, very close, and looks up)'), (54, 1, 'look', 0),
    (56, 1, 'say', '@pet'), (90, 0, 'say', '(Nia\'s bell jingles. She approves.)')], weight=1.2)
