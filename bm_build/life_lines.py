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
fetch (bringing you something), idle (standing about with you), spot (back at your favorite spot together), days (an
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
     kill=['We did it! Did you see that? We DID it!', 'Mom is going to hear ALL about this!'],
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
           '(she spins her ice spear, fumbles it, and pretends she meant to drop it)', 'Is it always this boring up here?'],
     spot=['This place again. ...I don\'t mind it.'], days=['{days} days. You\'re still here. Huh.'], bond=['{level}? ...Don\'t make it weird.'],
     portal=['Right behind you. Obviously.'], sun=['(she naps in the shade instead, frowning at the sun)'], seat=['Hmph. A seat.'],
     wave=['Yes, yes. Hi.'], cheer=['Hah!'], hello=['Oh. It\'s you, {other}.'])

char('leo', V(NB + 'guitar', 1.05, 0.05), wet='fine', loves=['minecraft:cooked_cod'], likes=['minecraft:bread', 'minecraft:iron_ingot', 'minecraft:prismarine_shard'],
     hates=['minecraft:poisonous_potato'],
     thunder=['Steady. It\'s only the sky.', 'Stay close. Lightning likes tall things.'],
     hurt=['You alright?', 'I\'ve got your back.'],
     low=['Fall back. I\'ll hold them.', 'Stay with me, {you}.'],
     kill=['That\'s one for the songs.', 'Well fought.'],
     rain=['Rain on the armor. Sounds like home.'], cold=['Mail and frost. Not a good mix.'],
     dance=['I\'m a knight, not a dancer. ...Alright. A little.'], bed=['Rest. I\'ll take first watch.'], morning=['All quiet in the night. Morning, {you}.'],
     pet=['Ha. Alright, alright.', '(he ruffles your hair right back)', 'Steady there.'],
     love=['Cooked cod! Just like the barracks used to make. Thank you.'], like=['A {item}. I\'ll put it to good use.'], meh=['A {item}? ...Thank you, I suppose.'],
     hate=['I\'d sooner eat my boot.'], fetch=['You dropped this. Keep your kit together.'],
     idle=['A knight\'s first duty is to keep watch.', 'Stay sharp. Don\'t drop your guard.', 'The Kingdom will rise. I believe that.',
           '(he checks the edge of his trident)', 'Stay sharp. Quiet is when they come.'],
     spot=['Good ground here. Defensible.'], days=['{days} days in your service. An honor.'], bond=['{level}. I\'d say so.'],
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

# (3.5x: KillerWatt is the DREAD ELDRITCH: Democratus's hatred, left in his scythe a thousand years in the sea, fed the Dread by Apophiss until it
#  stood up and called him Father. Silky, patient, knows what everybody's ashamed of; can't understand love; hates the name Pearlman gave him)
char('kw', V(NB + 'didgeridoo', 0.75, 0.1), wet='likes', loves=['minecraft:lightning_rod'], likes=['minecraft:copper_ingot', 'minecraft:redstone', 'minecraft:raw_copper'],
     hates=['minecraft:sponge'],
     thunder=['There. That\'s how it feels, all the time.', '(he turns his face up to it, and for once he isn\'t looking at anybody)'],
     hurt=['Oh, you\'ll be sorry for that. I\'ll see to it personally.', '(the green in him goes white)'],
     low=['Get up. I haven\'t finished being curious about you.', 'You\'re bleeding. Stop it. That\'s an instruction.'],
     kill=['It did beg. In its way.', 'And that\'s the end of that.', 'So much fear in such a little thing.'],
     rain=['The sky\'s only sulking. Give it time.'], cold=['Cold. Things keep, in the cold. Grudges do.'],
     dance=['(he doesn\'t dance. One tendril keeps time, and he glares at it.)'], bed=['Sleep. I won\'t say a word. ...That is unusual, for me.'],
     morning=['You talk in your sleep. I didn\'t listen. I want that noted.'],
     pet=['What are you doing? ...No, I didn\'t say stop.', 'I could have your hand off. You do KNOW that.', '(the light in his chest skips, once)'],
     love=['This is for me? What do you want for it? ...NOTHING?'], like=['A gift. How very suspicious.'], meh=['And what does one do with this?'], hate=['No. It drinks.'],
     fetch=['You dropped this. I could have kept it. Think about that.'],
     idle=['I have time. You don\'t.', 'You\'re worrying about something. I can smell it from here.', 'KillerWatt. A thousand years of hatred, and a penguin got to name me.',
           '(three different voices hum the same tune, and stop when you look)', 'Nobody\'s tried to run away from me all day. It\'s very strange.', '(he reaches toward a passing beetle, thinks better of it, and folds his claws)'],
     spot=['This will do. I can see everyone from here.'], days=['{days} days. You could have thrown me back in the sea on any one of them.'],
     bond=['"{level}." You\'ve given it a NAME. Of course you have.'], portal=['Doors. I used to come in through people.'],
     sun=['Warm. I keep waiting for it to want something.'], seat=['I\'ll sit. I won\'t be comfortable, but I\'ll sit.'], wave=['(he lifts one gold claw, slowly, as if he\'d read about it)'],
     cheer=['(he watches everybody cheering, trying to work out how it\'s done)'], hello=['{other}. Still sleeping badly?', 'Ah, {other}. You smell of regret. It suits you.'])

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
     idle=['I ruined my own land reaching for dark power. I do not intend to repeat that mistake.', 'My brother was a better king than I ever was. I am trying, belatedly, to be worthy of his name.',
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
     idle=['That guard reminds me of the old watch, centuries back.', 'The kingdom forgot its dead. I didn\'t.', '(he tightens a strap with bony fingers)', 'I could use a harpoon target.'],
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

# (3.6c) Pearlman: a hawker, fast and brash, afraid of nothing; "pal", "sweetheart", drops his g's. The globe's the Seasonal Gem, and it isn't for sale
char('pearl', V(NB + 'cow_bell', 0.95, 0.14), wet='likes', chill='likes', loves=['minecraft:emerald'], likes=['minecraft:gold_ingot', 'minecraft:snowball', 'minecraft:paper', 'minecraft:leather_boots'],
     hates=['minecraft:rotten_flesh'],
     thunder=['That one\'s not mine! I only do small weather!', 'Lightnin\'! No charge! Ha! Get it? ...I\'ll workshop it.'],
     hurt=['HEY! That\'s my best customer!', 'Whoa, whoa! No refunds on that one, pal, I saw ya swing!'],
     low=['Sweetheart, you look terrible. Sit. SIT. This one\'s free.', 'Don\'t you go out of business on me!'],
     kill=['SOLD!', 'And stay sold!', 'Next customer!'],
     rain=['Rain! Umbrellas! Who wants umbrellas? I got one. It\'s mostly umbrella.'], cold=['Now THIS is a climate. Smell that? Nothin\'! Beautiful!'],
     dance=['(he does a quick two-step, coat flapping, hat in one flipper)', 'Every foot tappin\' is a customer standin\' still!'], bed=['Store\'s closed! Go on, get some sleep. I\'ll watch the till.'],
     morning=['Rise and shine! Early penguin gets the... I dunno. Fish. The answer\'s always fish.'],
     pet=['Heyyy, watch the hat! ...Eh, go on. Little to the left.', '(he leans right into it, one foot goin\' like a drum)', 'First one\'s free. Second one\'s also free. I\'m a terrible businessman.', 'Ya got good hands, sweetheart. Ya ever think about sales?'],
     love=['Emeralds?! For ME? What\'s the catch? ...There\'s no catch. I gotta sit down.'], like=['A {item}! I could get double for this. I ain\'t gonna. But I COULD.'], meh=['A {item}. Sure. Everything\'s worth somethin\' to somebody.'],
     hate=['Pal. PAL. I sold hair tonic made of pond, and I wouldn\'t touch that.'],
     fetch=['One slightly used {item}! For you, no mark-up!', 'Found it, dusted it, delivered it. That\'s service.'],
     idle=['(he polishes the globe on his coat, holds it up to the light, and puts it away very carefully)', 'Slow day. Slow days are when ya count the spoons.', 'Everybody\'s got somethin\' to trade. Most folks just don\'t know what it is.',
           '(he rehearses a pitch to a fence post. The fence post looks interested.)', 'I been everywhere, ya know. Sold a hat there, too.', 'See that rock? Two coppers. See THAT rock? Antique.', 'It\'s not a marble. I just want that on the record.',
           '(he counts his spoons. He counts them again. He looks at you.)'],
     spot=['Ahh, my old pitch! Good foot traffic here.'], days=['{days} days! That makes ya a loyalty customer. There\'s a card. I gotta make the card.'],
     bond=['{level}! Ya know what I usually charge for that?'], portal=['No toll?! Who\'s runnin\' this thing?'],
     sun=['(he dozes off with his hat over his beak and one flipper on the briefcase)'], seat=['(he hops up, feet danglin\' a good way off the ground)'], wave=['Hey hey! There\'s my favorite customer!'],
     cheer=['THAT\'S the stuff! Do it again, louder, there\'s folks at the back!'], hello=['{other}! Pal! Ya look like somebody who needs a hat!', 'Heyyy, {other}! Still got that thing I sold ya? Still works? HUH. Good!'])

char('dennis', V(NB + 'banjo', 0.8, 0.07), chill='fine', loves=['minecraft:gold_ingot', 'minecraft:raw_gold'], likes=['minecraft:diamond', 'minecraft:mushroom_stew', 'minecraft:iron_ingot'],
     hates=['minecraft:dirt'],
     thunder=['Ha! Just like the forge on a good day!'], hurt=['Oi! That\'s my mate!', 'You alright? Need a wrench?'],
     low=['Back off, {~lad/lad/lass}, I\'ll handle this!', 'Stay down, I\'ve got the beard for this.'],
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
     pet=['Careful, I run warm! Don\'t singe your fingers!', '(her flames flicker pink)', 'Ugh, fine. That\'s nice.'],
     love=['A blaze rod! Now THAT\'S a gift!'], like=['A {item}! It\'ll burn nicely.'], meh=['A {item}. It\'ll burn. Eventually.'], hate=['ICE?! Are you trying to put me out?'],
     fetch=['You dropped this. Don\'t worry, I didn\'t burn it.'], idle=['That one was for Buddie Haven!', 'Is that all? I\'m barely warm.', '(she flicks sparks at a dandelion)',
                                                                       'All clear! Who wants to celebrate?'],
     spot=['This place. It\'s warm here.'], days=['{days} days and I haven\'t burned you once.'], bond=['{level}! Don\'t make it mushy.'], portal=['To the Nether? Finally!'],
     sun=['(she stretches out in the sun like a cat)'], seat=['(she sits, kicking her heels, little sparks off each one)'], wave=['Yo!'], cheer=['BURN!'], hello=['{other}! Don\'t get too close.'])

char('chef', V(NB + 'banjo', 1.2, 0.08), loves=['minecraft:cake'], likes=['minecraft:sugar', 'minecraft:egg', 'minecraft:wheat', 'minecraft:salmon', 'minecraft:milk_bucket'],
     hates=['minecraft:rotten_flesh', 'minecraft:spider_eye'],
     thunder=['The oven of the gods!'], hurt=['Mon dieu! You are hurt!', 'Too much salt! On the monster!'],
     low=['You need SOUP. Immediately.', 'Sit! Rest! I will make you something!'],
     kill=['Magnifique!', 'Bon appetit, monster.'], rain=['Rain! Free stock for the soup!'], cold=['Cold kitchen, sad kitchen.'],
     dance=['Ah! A little dance before dinner!'], bed=['Sleep! I will have breakfast ready. In my mind.'], morning=['Breakfast! Taste! Always taste!'],
     pet=['Ha ha! The chef appreciates!', '(he twirls his great mustache)', 'Mm! Magnifique.'],
     love=['A CAKE! Ah, but who made it? Not bad. Not bad at all!'], like=['Ah! A {item}! I can cook with this!'], meh=['A {item}. I will... find a recipe.'],
     hate=['NON! This is not food! This is a crime!'], fetch=['You drop the ingredients! Here!'],
     idle=['In my kitchen, we do not run!', 'A pinch of this, a whack of that.', '(he sniffs the air) ...Somebody is burning something.', 'Queen Pearl still wants her cake.'],
     spot=['Ah, our favorite picnic place!'], days=['{days} days! We should bake a cake!'], bond=['{level}! A toast!'], portal=['Mind my hat!'],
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
     fetch=['You dropped this, dear.'], idle=['Emma used to hide behind my skirts, too.', 'The deep remembers every crown.', 'I forgave him once, and I meant it. Still, I will always stand between you and harm.',
                                              '(she hums an old lullaby)'],
     spot=['This place feels like home.'], days=['{days} days together. Time is kind to us.'], bond=['{level}. I am glad.'], portal=['Hold my hand.'],
     sun=['(she rests in the sunlight, eyes closed)'], seat=['(she sits as only a queen can sit on a stair)'], wave=['(a gentle, royal wave)'], cheer=['Oh, well done!'],
     hello=['{other}, dear.'])

char('pearlq', V(NB + 'iron_xylophone', 1.3, 0.12), loves=['minecraft:cake'], likes=['minecraft:cookie', 'minecraft:pumpkin_pie', 'minecraft:sweet_berries', 'minecraft:honey_bottle'],
     hates=['minecraft:dried_kelp'],
     thunder=['Ooh! Do it again!'], hurt=['Ow! On you, I mean. Ow on you.', 'Hey! Rude!'],
     low=['Don\'t you die, I\'d have to do paperwork.', 'Stay back, darling, I\'ve got a crown and I\'m not afraid to use it.'],
     kill=['Monsters! Alright, everybody behind me!', 'Did you see that? Swung like a sailor!'], rain=['Rain! Splash with me!'], cold=['Brrr! Feels like a winter squall out here.'],
     dance=['Dance with me! I insist!', '(she twirls and nearly falls over)'], bed=['Night! I\'ll be "in council".'], morning=['Is it lunchtime? It feels like lunchtime.'],
     pet=['Hah, easy there — I\'m supposed to be the regent!', '(she giggles)', 'More!'],
     love=['Cake! Now you\'re speaking my language — thank you!'], like=['Ooh, a {item}! Snack time!'], meh=['A {item}? Is it edible?'], hate=['Dried kelp? Tastes like old rigging rope. No thanks.'],
     fetch=['Found a thing! Is it yours? It\'s yours now.'], idle=['Don\'t tell the court I was here.', 'A crown is just a very heavy hat, hon.', 'Some days I miss the open deck. ...Still, someone\'s gotta run the place.',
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
     spot=['(he runs ahead to your favorite spot and waits, tail going)'], days=['(he brings you a stick. Today it\'s a special stick.)'], bond=['(he licks your whole face)'],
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
     spot=['(he does a happy loop - he knows this place)'], days=['(he brings you his favorite pebble)'], bond=['(he nuzzles you with his whole head)'],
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
     idle=['"Is this a cutscene? Should I stand still?"', '"The narrator paused, suspecting someone was reading over his shoulder."',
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
     dance=['(sways gently, wings half-open, glowing)'], bed=['Sleep. The Divine One keeps watch through me.'], morning=['The dawn. Always the dawn.'],
     pet=['(hums something very old and very kind)', 'Bless you.', '(the halo brightens softly)'],
     love=['A sunflower. It turns to the light, as we should.'], like=['A {item}. A small light.'], meh=['A {item}. Thank you, child.'], hate=['Sculk. The Dread\'s own. No.'],
     fetch=['What was lost is found.'], idle=['The Divine One sees you. Walk on.', 'Be not afraid - I am only the herald.', '(hums something very old and very kind)'],
     spot=['This place is blessed. You made it so.'], days=['{days} days in the Light together.'], bond=['{level}. The Light rejoices.'], portal=['Through the veil.'],
     sun=['(rests in the sunlight, which seems to rest in them)'], seat=['(sits calmly, wings folded)'], wave=['(a hand raised in blessing)'], cheer=['Glory!'], hello=['Peace, {other}.'])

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
     hate=['(a FEATHER?! She honks at you, scandalized)'], fetch=['(she brings it back in her beak, wings out, very proud)'],
     idle=['(she preens her gold leaf - a sparkle falls off it)', '(she honks at a passing chicken. "A chicken with ambitions," you think.)', '(she flips a gold coin with her beak, catches it, and looks smug)'],
     spot=['(she honks at your favorite spot, as if to claim it)'], days=['(she gives you a single golden feather)'], bond=['(she rests her head on your shoulder. HONK.)'],
     portal=['(she waddles through the portal, honking)'], sun=['(she naps in the sun, glittering)'], seat=['(she settles on the step like it\'s a nest)'],
     wave=['(HONK!)'], cheer=['(HONK HONK!)'], hello=['(she honks at {other}. Friendly. Probably.)'])


char('gem', V(NB + 'chime', 1.9, 0.25, 'once'), loves=['minecraft:emerald'], likes=['minecraft:paper', 'minecraft:ink_sac', 'minecraft:glow_ink_sac', 'minecraft:amethyst_shard'],
     hates=['minecraft:flint'],
     thunder=['(the Gem flickers with every flash: O_O)'], hurt=['(the Gem flashes red at whatever hit you: >_<)'], low=['(the Gem hovers close, glowing as bright as it can: ;-;)'],
     kill=['(the Gem: XD)', '(the Gem spins in a victory loop: :D)'], rain=['(raindrops run down its facets in little rainbows: owo)'], cold=['(frost creeps over its facets: :c)'],
     dance=['(the Gem bobs in time, flashing colors on the beat: ^-^)'], bed=['(the Gem dims to a soft night-light glow: zzz)'], morning=['(the Gem brightens with the sun: :D)'],
     pet=['(the Gem chimes softly: uwu)', '(it nuzzles your hand, warm as a sunbeam: <3)', '(the Gem: ^-^)'],
     love=['(an EMERALD! The Gem sparkles all over: <3 <3 <3)'], like=['(the Gem takes the {item} and doodles a thank-you in the air: :3)'],
     meh=['(the Gem turns the {item} over, puzzled: .-.)'], hate=['(flint - a thing for SCRATCHING. The Gem backs away: D:)'],
     fetch=['(the Gem floats it back to you on a ribbon of light: c:)'],
     idle=['(the Gem doodles a tiny star in the air, then rubs it out: :P)', '(it hums a chord only it can hear: owo)', '(the Gem draws a little smiley next to you: :))'],
     spot=['(the Gem draws a heart over your favorite spot: <3)'], days=['(the Gem draws a little cake in the air - {days} candles: :D)'], bond=['(the Gem glows warmer: {level}! <3)'],
     portal=['(the Gem zips through after you: :O)'], sun=['(the Gem soaks up the sun, every facet ablaze: ^-^)'], seat=['(the Gem settles on the step like a jewel on a cushion)'],
     wave=['(the Gem: o/)'], cheer=['(the Gem: \\o/)'], hello=['(the Gem draws a little hello for {other}: :D)'])

# 3.4e: THE KEEPER OF BONDS - the owner: "add idle animations for the Keeper of Bonds and interactions for her". She floats (her
# motes, wings and loom alive all the while - the client's Anim), weaves at an unseen loom now and then, spreads her six wings,
# and ties threads of light between you and the others (her scenes, below).
char('keeper', V('minecraft:block.amethyst_block.chime', 1.15, 0.05), chill='fine', naps=False, fetches=False,
     loves=['minecraft:string'], likes=['minecraft:pink_petals', 'minecraft:amethyst_shard', 'minecraft:white_wool', 'minecraft:glow_berries'],
     hates=['minecraft:shears'],
     thunder=['"Loud. The threads hum when the sky does that."', '(the motes draw in close, like chicks under a wing)'],
     hurt=['"{you}! Your thread just shook. Are you all right?"', '(every mote round her flares at once)'],
     low=['"Your thread is thin, {you}. Let me hold it a while."', '"Not yet. Not today. I won\'t let it go."'],
     kill=['"That one had no threads at all. How sad."', '(a mote pulses, pleased with you)'],
     rain=['"Rain on the loom. Everything smells like wet wool."', '(the threads bead with water, like dew on a web)'],
     cold=['"The threads go stiff in the cold. So do I."'],
     dance=['(the motes spin faster, in time)', '"Oh, I know this one. Every loom has a rhythm."'],
     bed=['"Sleep, {you}. I\'ll keep hold of every thread till morning."'], morning=['"Good morning. All sixty-five threads, still here. I counted."'],
     pet=['"Oh! ...That one was warm. Thank you."', '(the motes swirl round your hand, curious)', '"Careful - you\'ll tangle me."'],
     love=['"String! A whole skein of it! Oh, the things I could weave with this."'], like=['"A {item}. I\'ll weave it into something. Thank you."'],
     meh=['"A {item}... I\'ll find a thread in it somewhere."'], hate=['"Shears. ...Please put those away. Slowly."'],
     fetch=['"Here - it was tied to you all along."'],
     idle=['"Every friend you\'ve made is a thread. You have more than you think, {you}."', '(she hums, and the motes turn a little faster)',
           '"There is a knot in the loom I\'ve never untied. I think it\'s you and Emma."', '"Sixty-five. Sixty-five. ...Yes. All here."',
           '(she weaves a loose thread back into the air, humming)'],
     spot=['"This place has a thread of its own. Can you feel it?"'], days=['"{days} days of thread. That\'s a lot of weaving."'],
     bond=['"{level}. I tied that one myself."'], portal=['"Wait - the thread\'s caught on the frame - there."'],
     sun=['(the sun catches her wings, and every feather glows)'], seat=['(she floats down and hovers, just off the cushion)'],
     wave=['(she waves a sleeve, and a thread waves with it)'], cheer=['(the motes burst out in a ring of light!)'], hello=['"{other}. Your thread\'s looking bright today."'])

# 3.4e: how big each is (Bender brings each a stick sized to them: a twig for Nia, a log for Bloo)
# 3.6i: VEXIS, the Unlinked (armada_lore, phase243): ten thousand voices, once; now one, precise and curious, and rather taken with toast
char('vexis', V(NB + 'bit', 1.05, 0.05), wet='likes', chill='fine', loves=['minecraft:golden_carrot'], likes=['minecraft:cookie', 'minecraft:glow_berries', 'minecraft:dandelion', 'minecraft:amethyst_shard'],
     hates=['minecraft:rotten_flesh', 'minecraft:sculk'],
     thunder=['The sky is shouting. At nobody. It simply felt like it.', 'I counted the gap. Three seconds. Nobody asked me to.'],
     hurt=['STOP. There is only one of that person!', 'You have damaged my friend. I say that as a former expert in damage.'],
     low=['You are fading. No. I know what silence sounds like, and I will not have it from you.', 'Sit down. Please. That was not an order. I am only asking very hard.'],
     kill=['It has stopped. I do not cheer. I used to cheer.', 'Resolved.', 'One fewer. I have begun to count them as ones.'],
     rain=['It lands wherever it likes. I am delighted every time.'], cold=['The dark between stars was colder. Nobody had made gloves for it.'],
     dance=['(it sways, half a beat late, and then ON the beat, and looks astonished)', 'My foot is moving. I have checked. It is doing it for FUN.'],
     bed=['I shall keep watch. I am good at watching. I am learning to do it kindly.'], morning=['You came back. You close your eyes for eight hours and you simply come back. Every time!'],
     pet=['(it holds perfectly still, and then it leans)', 'What is that for? ...It is not for anything? Continue.', 'I had ten thousand hands, and nobody ever did that with one.', 'I have decided that I like this. I decided it myself.'],
     love=['For me? For - which one of - oh. There is only the one. Thank you.'], like=['{item}. I have chosen to like it.'], meh=['{item}. It is adequate. I am told that you can say that, and nobody is shot.'],
     hate=['No, thank you. ...Did you hear that? I said NO, and nothing happened. Marvelous.'], fetch=['I have retrieved {item}. Nobody retrieved it FOR me. I bent down.'],
     idle=['(it is watching an ant. It has been watching the same ant for some time.)', 'I had a thought just now, and nobody else had it. I looked round to check.', 'There are eleven kinds of silence. This is the ninth. It is a nice one.',
           '(it writes its name in the dirt with one finger. Once. It looks at it.)', 'What do you do, when nobody is telling you what to do? ...All of it? At ONCE?', 'I ate a cookie. Then I wanted another. The first one did not explain the second one.',
           '(it says "I", very quietly, to hear how it sounds)', 'I used to know where everyone was. Now I have to look up. I see much more this way.', 'Is that one a weed? Who decides? ...Then I say that it is a flower.'],
     spot=['We have stood here before. I remember it with only my own memory.'], days=['{days} days. I had a fleet for an age, and I could not tell you one day of it. I can tell you all of these.'],
     bond=['{level}. That is a link. But nobody is at the other end pulling it. I like this kind.'], portal=['A crossing. I will keep hold of your sleeve. It is not for navigation.'],
     sun=['(it has turned its face up, and shut all of its eyes)'], seat=['(it sits down, in stages, and seems pleased with each one)'], wave=['(it raises one hand, exactly as high as yours)', 'Hello! I am returning it! I like returning it!'],
     cheer=['Hooray. ...HOORAY! Oh, it is much better loud!'], hello=['{other}. Good. I hoped that it would be you. I did not know, and I HOPED.'],
     stick=['A stick. What is its function? ...Oh. OH. It is for THROWING. Again!'], interview=['State my name? Vexis. State my number? There is not a number. That is the whole of my answer.'])

# ---- 5.6: SIX MORE. Emerson, Axel and Aristocratus are the owner's (their lore doc: the king's stoic, kind and gentle, and broke with old tradition; the heir was spoiled, and changing); the other three are ours
char('emerson', V(NB + 'didgeridoo', 0.95, 0.05), wet='likes', loves=['minecraft:heart_of_the_sea', 'minecraft:nautilus_shell'], likes=['minecraft:bread', 'minecraft:cooked_cod', 'minecraft:honey_bottle', 'minecraft:blue_orchid'], hates=['minecraft:rotten_flesh'],
     thunder=['Only weather. Stay close anyway.', 'My mother used to say it was the sea moving furniture.'], hurt=['Behind me. Now.', 'That will be the last one you land.'], low=['Look at me. Breathe. I\'m right here.', 'You\'ve done enough. Let me.'],
     kill=['Done. Is everyone all right?', 'I take no joy in it. I do take care over it.'], rain=['It smells like home.', '(he turns his face up to it, and closes his eyes)'], cold=['Take the cloak. No, take it.'], dance=['(he dances one step, correctly, and then the same step again)', 'Ava taught me. I\'m afraid that this is all of it.'],
     bed=['Sleep. I\'ll take the first watch.'], morning=['Good morning. I let you have the extra minutes.'], pet=['(he goes quite still, and then he smiles)', 'Emma does that. Did she put you up to it?', 'Thank you. That was kind.'], love=['{item}. ...I haven\'t held one of these since I was a boy. Thank you.'], like=['{item}. That\'s thoughtful of you.'], meh=['I\'ll find a use for it.'],
     hate=['Ah. I\'ll... see that it\'s buried.'], fetch=['You dropped this. I do it myself.'], idle=['I keep listening for doors.', 'Emma\'s taller than I pictured. I had pictured it every day.', '(he\'s mending the hem of his cloak, not very well)', 'They told me a king doesn\'t carry his own bags. So I started with the bags.', 'It\'s quiet. I used to dread quiet.'],
     spot=['This place again. Good. I like a place you go back to.'], days=['{days} days. I\'ve counted worse ones. None better.'], bond=['{level}. I\'m honored. I mean that.'], portal=['Hold on to my sleeve. Humor me.'], sun=['(he sits with his back to a warm wall, like a cat)'], seat=['My knees thank you.'], wave=['(he raises a hand, and holds it there)'], cheer=['Well done. WELL done.'], hello=['{other}. It\'s good to see you.'],
     stick=['A fine stick. I\'ll keep it by the door, with the good ones.'], interview=['What would I like people to know? That I came home. The rest can wait.'])
char('axel', V(NB + 'flute', 1.15, 0.12), chill='likes', loves=['minecraft:pumpkin_pie'], likes=['minecraft:pumpkin', 'minecraft:apple', 'minecraft:honey_bottle', 'minecraft:red_dye', 'minecraft:orange_tulip'], hates=['minecraft:snowball'],
     thunder=['WHOA! Did you see it? Do another one!', 'The leaves love this. They told me. Kind of.'], hurt=['Hey! Pick on somebody with a pumpkin!', 'You\'re hurt! Okay. Okay okay okay. I\'ve got you.'], low=['Stay with me! We haven\'t even done the hayride yet!'], kill=['Phew! Is it over? It\'s over! Good job, us!', 'I got it with the lantern end! Did you SEE?'],
     rain=['Best smell in the world. Second best. Pie\'s first.'], cold=['Ooh! Proper scarf weather!', '(he puts half of his scarf around you)'], dance=['We do this at the harvest! You just sort of... kick!', '(leaves are coming off him in every direction)'], bed=['Good night! Dream of soup!'], morning=['Morning! There\'s mist! Come and SEE the mist!'],
     pet=['(he goes as red as his leaves)', 'Oh! Hi! That\'s... yes. Hello.', 'Careful, there might be an acorn in there.'], love=['PIE?! For me? You are my favorite person in two kingdoms!'], like=['{item}! Oh, that\'s going in the good pocket.'], meh=['{item}! Great! What do I do with it?'], hate=['Snow? Already? It\'s not even... no. No thank you.'], fetch=['Found it! It was under a leaf! Everything\'s under a leaf!'],
     idle=['Do you think Emma likes hayrides? Everybody likes hayrides. Right?', '(he\'s balancing an acorn on his nose)', 'My council wants me to wear shoes with buckles. I said I\'d think about it. I won\'t.', 'I can tell you what day it is by the color of that tree.', '(he\'s arranging leaves by color, and humming)', 'Is being king supposed to be this much paperwork? Nobody mentioned it.'],
     spot=['I know this spot! There\'s a really good leaf over there!'], days=['{days} days! At home we\'d have a parade for that! A small one!'], bond=['{level}! I\'m telling EVERYONE!'], portal=['Race you!'], sun=['(he lies flat on his back in the sun, arms out, covered in leaves)'], seat=['Scoot over! I brought cider! It\'s apple! Everything\'s apple!'], wave=['HI! HELLO! Over HERE!'], cheer=['YES! Harvest champions!'], hello=['{other}! You came! Have you eaten?'],
     stick=['That\'s maple! Good eye, Bender! GREAT nose!'], interview=['Is this about Emma? It\'s not about Emma? Oh, good. Phew. How\'s Emma?'])
char('gameboy', V(NB + 'bit', 1.45, 0.3), wet='hates', naps=False, loves=['minecraft:redstone_block'], likes=['minecraft:redstone', 'minecraft:comparator', 'minecraft:repeater', 'minecraft:lever', 'minecraft:stone_button'], hates=['minecraft:water_bucket'],
     thunder=['WARNING: BOSS MUSIC DETECTED!'], hurt=['PLAYER ONE HIT! -1 HEART!', 'DODGE! DODGE! ...NEXT TIME, DODGE!'], low=['BEEP. BEEP. BEEP. LOW HEARTS! BEEP!', 'EAT SOMETHING! PRESS THE EAT BUTTON!'], kill=['COMBO x2!', 'ENEMY DEFEATED! +100!', 'STAGE CLEAR!'], rain=['MOISTURE WARNING! ...I WILL ALLOW IT.'], cold=['BATTERY DOES NOT LIKE COLD.'],
     dance=['(it dances in exactly two frames. Left. Right. Left. Right.)', 'RHYTHM STAGE!'], bed=['PAUSE GAME? YES. GOOD NIGHT.'], morning=['LOADING NEW DAY... READY!'], pet=['(a tiny heart, four pixels wide)', 'BONUS POINTS! FOR BOTH OF US!', '(it plays the little tune you get for finding a secret)'], love=['RARE ITEM GET!!!'], like=['ITEM GET: {item}!'], meh=['INVENTORY: {item}. USE: UNKNOWN.'], hate=['WATER LEVEL. NO. NOT THE WATER LEVEL.'], fetch=['ITEM RETRIEVED! SIDE QUEST COMPLETE!'],
     idle=['TIP: YOU CAN JUMP!', '(it\'s playing itself, and losing)', 'DID YOU KNOW? THERE IS NO CHEAT CODE FOR FRIENDS. I LOOKED.', '(four notes. It waits.)', 'CREATIVITY MADE MY SHAPES. GLITCH MADE MY NOISES. I HAVE TWO PLAYERS OF ORIGIN.', 'TIP: HOLD DOWN TO CROUCH. TIP: CROUCHING IS CUTE.'],
     spot=['CHECKPOINT!'], days=['PLAYTIME: {days} DAYS. RECOMMENDED BREAKS TAKEN: 0.'], bond=['LEVEL UP! {level}!'], portal=['WARP ZONE!'], sun=['SCREEN GLARE. WORTH IT.'], seat=['PAUSED.'], wave=['HELLO, PLAYER ONE!'], cheer=['YOU WIN! YOU WIN! YOU WIN!'], hello=['NEW CHALLENGER: {other}! ...FRIENDLY MATCH!'],
     stick=['WEAPON FOUND: STICK. ATTACK +1.'], interview=['Q: FAVORITE GAME? A: THIS ONE.'])
char('aristo', V(NB + 'chime', 0.8, 0.06), loves=['minecraft:golden_apple'], likes=['minecraft:sweet_berries', 'minecraft:glow_berries', 'minecraft:cake', 'minecraft:gold_ingot', 'minecraft:red_tulip'], hates=['minecraft:rotten_flesh', 'minecraft:spider_eye'],
     thunder=['How dramatic. I approve.', 'Somebody up there wants attention. I know the feeling.'], hurt=['I say! We were TALKING!', 'You may apologize to {them}. Loudly.'], low=['Sit. SIT. I have watched a person fade before, and I did not care for it.'], kill=['Tidy.', 'One doesn\'t gloat. ...That was very good, though.'], rain=['My HAIR.', 'Ugh. The farmers will be pleased. ...Yes. Good. The farmers will be pleased.'],
     cold=['This coat is purely decorative. I am finding that out now.'], dance=['I had eleven years of lessons. Stand back.', '(it is, annoyingly, very good)'], bed=['Somebody turn down the bed. ...Fine. I\'ll turn down the bed.'], morning=['It\'s barely noon. ...It\'s seven? In the MORNING?'], pet=['The hair took an hour. ...You may do it once more.', '(he permits it, with one eyebrow)', 'Hm. My brother used to be patted. I was announced.'],
     love=['{item}? For me? I\'d usually have simply demanded one. This is nicer.'], like=['{item}. Charming. Genuinely.'], meh=['{item}. How... rustic.'], hate=['Take it away. Take it FAR away.'], fetch=['You dropped this. I BENT for it. Remember that.'],
     idle=['I used to have a man who did this. Whatever this is.', '"Be better." It sounds so short when you say it.', '(he\'s pretending not to practice smiling)', 'I counted the grain stores today. For the first time I counted what WASN\'T there.', 'Does one simply... ask the cook\'s name? One does? I see.', '(he swirls his glass, and watches the light go round it)'],
     spot=['We\'ve been here. I complained last time. It\'s rather nice.'], days=['{days} days in your company. I haven\'t been bored once. It\'s unnerving.'], bond=['{level}. I shall have it embroidered on something.'], portal=['After you. No, really. I insist. It\'s purple.'], sun=['(he has found the one patch of sun that flatters him)'], seat=['A chair. Civilization endures.'], wave=['(one hand, from the wrist)'], cheer=['Oh, WELL played!'], hello=['{other}. You look well. I\'m told that one says so.'],
     stick=['For me? How... damp. I shall treasure it, at a distance.'], interview=['Put this down: he was dreadful, and then he was a little less dreadful. Leave room for more.'])
char('axiom', V('minecraft:block.iron_trapdoor.open', 0.6, 0.06), wet='hates', naps=False, loves=['minecraft:netherite_scrap'], likes=['minecraft:raw_iron', 'minecraft:raw_copper', 'minecraft:raw_gold', 'minecraft:iron_ingot', 'minecraft:amethyst_shard'], hates=['minecraft:slime_ball'],
     thunder=['LIGHTNING DETECTED. I AM TALL AND METAL. I AM NOT CONCERNED. I AM SLIGHTLY CONCERNED.'], hurt=['HOSTILE HAS TOUCHED THE FRIEND. THIS WAS AN ERROR. ITS ERROR.', 'STAND BEHIND ME. I AM WIDE.'], low=['VITAL SIGNS: POOR. INSTRUCTION: DO NOT. REPEAT: DO NOT.'], kill=['THREAT: RESOLVED.', 'IT HAS STOPPED. I HAVE ALSO STOPPED. GOOD.'], rain=['RUST IS A MYTH. I AM TELLING MYSELF THIS.'], cold=['TEMPERATURE: LOW. YOU MAY STAND NEAR THE SHARD. IT IS WARM.'],
     dance=['(four feet, four beats. The ground joins in)', 'DANCING: IN PROGRESS. FLOOR: APOLOGIES.'], bed=['SLEEP. I DO NOT. IT IS AN EXCELLENT ARRANGEMENT.'], morning=['NIGHT REPORT: ONE OWL. IT WAS POLITE.'], pet=['CONTACT LOGGED UNDER: PLEASANT.', '(its eyes go green, one at a time)', 'I DO NOT HAVE NERVES THERE. DO IT AGAIN.'], love=['{item}. THIS IS THE GOOD KIND. I WILL SAVE IT FOR A BAD DAY.'], like=['{item}. ACCEPTED. CONSUMED. APPRECIATED.'], meh=['{item}. NOT METAL. STORED OUT OF POLITENESS.'], hate=['STICKY. JOINTS COMPROMISED. DIGNITY COMPROMISED.'], fetch=['ITEM RECOVERED. I USED THE SMALL CLAW.'],
     idle=['I WAS BUILT TO GUARD A GATE. THE GATE IS GONE. I HAVE CHOSEN YOU INSTEAD.', '(a leaf lands on its roof. It does not move for some time)', 'COUNTING BIRDS. TOTAL: MANY.', 'KING AXEL HUGGED MY LEG. NO DAMAGE TAKEN. SOMETHING TAKEN.', 'QUERY: WHY DO PEOPLE SAY "FINE" WHEN THEY ARE NOT? DATA INCONSISTENT.', '(all four eyes follow a butterfly, separately)'],
     spot=['LOCATION RECOGNIZED. PERIMETER: STILL GOOD.'], days=['{days} DAYS ON THIS POST. IT IS MY BEST POST.'], bond=['STATUS UPDATED: {level}. THIS CANNOT BE UNDONE. GOOD.'], portal=['DOORWAY: NARROW. I WILL MANAGE.'], sun=['SOLAR EXPOSURE: NICE.'], seat=['LOWERING.'], wave=['(it lifts one foot the size of a barrel, and moves it side to side)'], cheer=['VICTORY PROTOCOL: STOMP.'], hello=['{other}: CLEARED. {other}: ALWAYS CLEARED.'],
     stick=['WOOD. NOT EDIBLE. SENTIMENTAL VALUE: RISING.'], interview=['PURPOSE: GUARD. FAVORITE COLOR: LEAF.'])
char('patch', V('minecraft:block.amethyst_block.hit', 1.3, 0.35), loves=['minecraft:gold_ingot'], likes=['minecraft:string', 'minecraft:gold_nugget', 'minecraft:amethyst_shard', 'minecraft:brick', 'minecraft:flint'], hates=['minecraft:anvil'],
     thunder=['The SKY broke! Can we KEEP it?'], hurt=['Hey! That\'s MY person! You\'ll chip {them}!', 'You\'ve got a new crack! I\'ll get the GOLD!'], low=['Don\'t break! I mean, you CAN! But don\'t YET!'], kill=['It came apart! Any good bits?', 'BONK! And then it was BITS!'], rain=['My glue\'s going funny!'], cold=['My arm\'s stuck! My OTHER arm\'s stuck! I\'m a STATUE!'], dance=['(bits of it are dancing to different songs)', 'My leg knows this one!'],
     bed=['Night night! If I fall apart, just leave me in a pile!'], morning=['I put myself back together in the dark! Is this an elbow?'], pet=['Careful, that bit\'s loose! ...Do it again!', '(it jingles)', 'Hee hee! You found the spoon!'], love=['GOLD?! That\'s crack stuff! That\'s the BEST stuff!'], like=['{item}! I know JUST where that goes! ...It goes here now!'], meh=['{item}! Is it broken? No? Aw. I\'ll wait.'], hate=['NO! Not the FLATTENER!'], fetch=['Got it! I only swapped ONE piece of it!'],
     idle=['The spiky one says it made me by accident. It practiced FOUR TIMES.', '(it\'s trying its left arm on the right)', 'I\'ve got a bit of teapot in me. I get cozy at four o\'clock.', 'If you break something, tell me FIRST.', '(it holds a chip of glass up to the light, and looks at everything through it)', 'Everybody\'s got a crack. The good ones let the light through!'],
     spot=['I left a bit of me here last time! Hi, bit!'], days=['{days} days and nobody threw me OUT!'], bond=['{level}! I\'m going to glue that ON!'], portal=['Ooh, wobbly! If I come out backward, say so!'], sun=['(it\'s making rainbows on the ground, and chasing them)'], seat=['(it sits, and a button rolls off, and it lets it go)'], wave=['(it waves. The arm comes off. The arm keeps waving)'], cheer=['We BROKE it! I mean we WON!'], hello=['{other}! Got any bits you\'re not using?'],
     stick=['That\'s an ARM! He brought me an ARM! THANK you!'], interview=['I\'m Patch! I used to be a lot of things! Now I\'m ONE thing! Mostly!'])

# ---- 5.7: Allie Avenger (the owner's drawing: "Very goofy and clumsy fantasy based superhero"), and Steve, who types
char('allie', V(NB + 'bell', 1.35, 0.15), loves=['minecraft:cake', 'minecraft:cookie'], likes=['minecraft:sugar', 'minecraft:pink_dye', 'minecraft:firework_rocket', 'minecraft:nether_star', 'minecraft:pink_tulip'], hates=['minecraft:rotten_flesh'],
     thunder=['EEP! ...I mean, HA! Is that all you\'ve GOT, sky?!', 'That\'s my signal! ...Is it? What does two booms mean?'], hurt=['UNHAND that citizen!', 'Ow! That one landed! NICE one! I mean, STOP!'], low=['No no no, stay with me! I\'ve got a bandage! It\'s got STARS on it!'], kill=['JUSTICE! ...Did everybody see? Can I do it again?', 'Evil: zero! Allie: ONE! My elbow: zero!'],
     rain=['My cape\'s getting HEAVY! It weighs a TON! I\'m... (thump)'], cold=['Heroes don\'t feel the c-c-cold! They feel the FROSTY!'], dance=['This is my victory dance! I\'ve got nine! This one\'s got a CRASH in it!', '(she kicks high, and loses a boot)'], bed=['Good night, citizen! The city sleeps! So do I! ZZZ!'], morning=['GOOD MORNING, CITIZEN! Crime report: none! Toast report: BURNT!'],
     pet=['(she goes bright pink, right up to the buns)', 'Hee! Mind the bow! It\'s STRUCTURAL!'], love=['{item}?! For ME?! You\'re the best citizen in the whole TOWN!'], like=['Ooh! {item}! That\'s going in the BELT!'], meh=['Evidence! I\'ll file it!'], hate=['Urgh! Is it... is it a VILLAIN?'], fetch=['Citizen! You dropped this! I ran! I only fell TWICE!'],
     idle=['Do I look like I\'m scanning the horizon? I\'m scanning the horizon.', '(she practices a landing. She practices getting up)', 'If I had a nickel for every villain I\'ve caught, I\'d have a nickel! And a very nice coat rack!', 'Somebody asked me for directions today! ME! I helped them get SO lost!', 'My cape\'s caught in something. It\'s me. I\'m standing on it.', 'Being a hero is one part courage, and nine parts laundry.'],
     spot=['One of my patrol stops! I know every puddle in it! Personally!'], days=['{days} days of keeping you safe! And only SOME of it was my fault!'], bond=['{level}! That makes us a DYNAMIC DUO!'], portal=['A PORTAL! Every good comic\'s got one! Hold my cape!'], sun=['(she lies in the sun like a dropped star)'], seat=['Hero break! It\'s in the RULES!'], wave=['(she waves with both arms, and hits a wall)'], cheer=['YOU DID IT! I KNEW it! I told a PIGEON!'], hello=['HELLO, {other}! Is anybody in PERIL?'],
     stick=['A baton of JUSTICE! ...It\'s a stick. It\'s a stick of JUSTICE!'], interview=['My origin story? I tripped! Into some GLITTER! It was magic glitter! ...I think it was magic!'])
char('steve', V('minecraft:entity.item.pickup', 0.9, 0.1), loves=['minecraft:diamond', 'minecraft:cake'], likes=['minecraft:cooked_beef', 'minecraft:bread', 'minecraft:iron_ingot', 'minecraft:oak_log', 'minecraft:golden_apple'], hates=['minecraft:poisonous_potato'],
     thunder=['free charged creeper', '(he puts up a lightning rod)'], hurt=['i got this', 'behind you'], low=['eat something'], kill=['gg', 'ez', '(he picks up everything it dropped)'], rain=['good fishing'], cold=['need leather boots'], dance=['(he crouches. He stands up. He crouches. He stands up)', '(he spins in place, very fast)'], bed=['gn'], morning=['gm'],
     pet=['(he crouches at you, twice)', 'ty'], love=['{item}!! ty'], like=['nice. {item}'], meh=['ok'], hate=['no'], fetch=['you dropped this'], idle=['need wood', '(he looks at a wall for a while. He takes one block out. He puts it back)', 'you can tame pretty much anything', 'one time i fell in lava with everything', 'is that oak', '(he places a torch)'],
     spot=['this is home'], days=['day {days}'], bond=['{level}. nice'], portal=['bring gold'], sun=['(he squints. The sun\'s a square)'], seat=['afk'], wave=['(he swings his arm)'], cheer=['gg'], hello=['hey {other}'], stick=['need planks'], interview=['i\'m steve'])
# ---- 6.5: Vivienne Vault (the owner: "someone like Emma, but who is greedy for money and power", "Make her cutesy but with a mean/deadly side", "steampunk egomaniac. Born poor"). Sweet as anything, and it's an invoice
char('vivi', V(NB + 'bell', 1.7, 0.1), loves=['minecraft:gold_block', 'minecraft:gold_ingot'], likes=['minecraft:diamond', 'minecraft:emerald', 'minecraft:golden_apple', 'minecraft:clock', 'minecraft:copper_ingot'], hates=['minecraft:rotten_flesh', 'minecraft:potato'],
     thunder=['All that power, and nobody\'s charging for it.', '(she opens the parasol. She puts it up between the two of you, and then a bit more toward herself)'], hurt=['Excuse me. That one\'s MINE.', 'Do you know what I had to pay for this gown? You\'re about to.'], low=['Oh no you don\'t. You\'re an INVESTMENT. ...Sit down. Please sit down.'], kill=['Account closed.', 'And that\'s what we call a hostile takeover, darling.', '(she goes through its pockets, humming)'],
     rain=['It\'s raining on velvet. Somebody will be hearing from me.'], cold=['My gears are stiff. Do NOT laugh. I heard that.'], dance=['(a waltz, very exact. You can hear her ticking to it)', 'Do keep up. I\'m paying the band by the minute.'], bed=['Wind me up in the morning, darling. ...That\'s a joke. It\'s mostly a joke.'], morning=['Good morning! The market\'s been open for an HOUR.'],
     pet=['That\'ll be five... oh. ...Oh, go on, then.', '(tick. tick-tick. tickticktick)', 'If you tell anybody that I made that noise, I\'ll buy your street.'], love=['Is it real? (she bites it) ...It\'s REAL. Oh, you gorgeous person.'], like=['{item}! I\'ll put it with the others. All of the others.'], meh=['How... handmade.'], hate=['No. No. I ate that for a YEAR. Take it away.'], fetch=['You dropped this. I\'ve only charged you a small fee.'],
     idle=['(she winds the key in her back. Four turns. She never does five)', 'Do you know what\'s wrong with being rich? Nothing. I looked.', 'I started with one penny. I\'ve still got it. Ask me for anything but that.', '(she\'s counting something, and it seems to be you)', 'Emma had a castle at SIX. At six I had a very good box.', 'I don\'t hold grudges, darling. I hold SHARES.', '(she polishes one blade of the parasol, and smiles at herself in it)'],
     spot=['I nearly bought this place, once. I\'m still thinking.'], days=['{days} days. You\'ve gone up in value every one of them. Don\'t let it go to your head.'], bond=['{level}. I\'ve had it notarized.'], portal=['Is there a toll? Who gets it?'], sun=['(she shuts her eyes, and for a second she isn\'t selling anything)'], seat=['I\'ll sit. It\'s a very expensive thing to watch.'], wave=['(two fingers, a tiny wave, a dreadful smile)'], cheer=['WE\'RE RICH! ...I mean, well done.'], hello=['{other}. How nice. What do you do, and what does it make?'],
     stick=['It\'s a stick. ...He won\'t take it back. Does he know who I AM?'], interview=['Vivienne Vault. Industry, banking, and a small amount of ruin. I was born in a box, and I bought the box.'])
char('fract', V('minecraft:block.amethyst_block.chime', 1.1, 0.25, 'once'), naps=False, loves=['minecraft:glow_berries', 'minecraft:amethyst_cluster'], likes=['minecraft:glass', 'minecraft:amethyst_shard', 'minecraft:quartz', 'minecraft:prismarine_crystals', 'minecraft:candle'], hates=['minecraft:ink_sac', 'minecraft:coal'],
     thunder=['(the whole sky goes white, and so does it. It looks pleased to have company)'], hurt=['(it\'s gone hard, and bright, and it\'s between you)', '(it flashes, right in its eyes)'], low=['(it\'s got both wings round you, and all of its light turned in)'], kill=['(it dips its light, for a second)', '(it\'s folded up its edges)'], rain=['(each pane\'s running with colors)'], cold=['(there are frost ferns on every pane. It\'s turning, to show you)'], dance=['(it\'s throwing spots on everybody)', '(all of it sways, one pane after another)'],
     bed=['(it turns itself down to one small lamp)'], morning=['(it\'s let the morning in, and it\'s improved on it)'], pet=['(tink)', '(it goes warm under your hand)', '(one pane at a time, it turns your color)'], love=['({item}! It takes it right into the middle of itself, and it shines through it)'], like=['({item}. It holds it up to the light)'], meh=['(it looks at {item} politely)'], hate=['(it\'s moved round to the far side of you from the {item})'], fetch=['(it\'s brought it back, on the end of a beam)'],
     idle=['(it\'s moving a rainbow along the wall, an inch at a time)', '(it\'s got its eye shut, and it\'s humming)', '(one of the black panes has a star in it, just now)', '(it\'s picked up a pebble, to see how it takes the light)', '(it counts its pieces. It smiles, somehow)', '(it\'s watching your shadow. It moves round, to make it longer)'],
     spot=['(it dips to this place. It\'s been here before)'], days=['(it shows you {days} small lights, in a row)'], bond=['({level}! There\'s a new color in it. It\'s yours)'], portal=['(it goes through sideways, and comes out in a different order)'], sun=['(it opens all the way up)'], seat=['(it folds, and settles, and leaves the light on)'], wave=['(it tips one wing)'], cheer=['(it goes off like a chandelier!)'], hello=['({other}\'s got a rainbow on, now)'],
     ask=['(it turns all of its panes to you)'], sit=['(it comes down, slowly, to where you are)'])
char('galax', V('minecraft:entity.allay.ambient_without_item', 1.8, 0.35, 'once'), loves=['minecraft:cookie'], likes=['minecraft:sugar', 'minecraft:sweet_berries', 'minecraft:honey_bottle', 'minecraft:snowball', 'minecraft:slime_ball', 'minecraft:glowstone_dust'], hates=['minecraft:spider_eye', 'minecraft:beetroot'],
     thunder=['EEP! ...Hee! (again! AGAIN!)'], hurt=['NNN! (that\'s its PERSON!)', 'GRRR! (it\'s thrown a planet)'], low=['Waaa! (no! Don\'t go OUT!)'], kill=['Buh-bye!', 'Pbbbt!'], rain=['Plip! Hee!'], cold=['Brrrr! Hee!'], dance=['WEEEE! (round and round and round!)', 'Wiggle wiggle!'],
     bed=['Hwaaah. (it\'s got its blankie)'], morning=['BA! (it\'s up! It\'s UP!)'], pet=['Hee hee hee!', 'Mmmmm. (it\'s leaning into your hand, and going slower)', 'Goo!'], love=['NUM! NUM NUM NUM! ({item}! {item}!)'], like=['Oooh! {item}! (it\'s in orbit)'], meh=['Ba? (it\'s licked the {item})'], hate=['Bleh! (the {item}\'s back in your hand. It\'s wet)'], fetch=['Ba! (it\'s got it! It took it round the moon first)'],
     idle=['Goo... (it\'s watching its own arm go by)', 'Ba! Ba! (it\'s telling the red planet off)', 'Oooh. (a butterfly!)', '(it\'s humming. It\'s the note that everything\'s made of)', 'Pbbbbt. (bubbles. They\'ve got stars in)', 'Num? (it\'s only asking)'],
     spot=['Ba! (HERE! It knows HERE!)'], days=['BA! ({days}! It held up {days} stars. It dropped some)'], bond=['WEEEE! ({level}! It\'s got no idea what that is! WEEEE!)'], portal=['Oooooh! (a purple one!)'], sun=['Mmmmm. (that\'s a nice one. It\'d like one)'], seat=['Goo. (it\'s in your lap, going round)'], wave=['Buh-bye! ...Ba! (it always thinks that a wave\'s goodbye)'], cheer=['YAAAY!'], hello=['{other}! BA!'],
     ask=['Ba?'], sit=['Goo! (lap!)'])
# 7.3: Zib. The owner: "He should talk in alien chatter": what's written is what he MEANS. life/Zibbish says it in his own language, and puts this after it in brackets
char('zib', V(NB + 'bit', 1.55, 0.45), chill='hates', loves=['minecraft:cookie'], likes=['minecraft:glowstone_dust', 'minecraft:redstone', 'minecraft:glow_berries', 'minecraft:amethyst_shard', 'minecraft:bread', 'minecraft:compass'], hates=['minecraft:spider_eye', 'minecraft:lead'],
     thunder=['The sky is SHOOTING at us!', 'That was a warning shot. From WEATHER.'], hurt=['They have fired on the commander! Return fire!', 'Commander, you are losing your red!'], low=['Commander! Critical damage! Behind me! NOW!', 'Do not power down! That is an ORDER!'], kill=['Threat removed!', 'And STAY down!'], rain=['It is wet, and it is coming from ABOVE!'], cold=['I am losing contact with my toes.'],
     dance=['Behold! The victory dance of my people!', 'Shake the antennae!'], bed=['Lights down. Good night, commander.'], morning=['All systems awake! Mostly!'], pet=['Mmm. That is the good antenna.', 'I permit this. Continue.', 'It is strictly against regulations. Do not stop.'],
     love=['A {item}! For ME! I will never forget this day!'], like=['{item}! Excellent supplies!'], meh=['A {item}. It will go in the hold.'], hate=['Take the {item} away! I was in a CAGE! ...I am sorry. Take it away, please.'], fetch=['Payload recovered!'],
     idle=['On my planet, clouds are illegal.', 'I have counted your moons. You have ONE. Who is in charge of that?', '(he holds his ray gun up to the sky and listens to it)', 'What is a "Tuesday"? Is it dangerous?', 'I asked a cow for directions. It was no help at all.', 'Eleven, and me. That makes twelve. I still say it in the mornings.', 'You are the strangest species that I have ever liked.'],
     spot=['This is the place! I have it on my chart!'], days=['{days} days on Earth! I have stopped counting them as "stranded."'], bond=['{level}! I would like that on a badge!'], portal=['Finally! Proper TRAVEL!'], sun=['Recharging. Do not stand in my light.'], seat=['At ease, legs.'], wave=['(he salutes)'], cheer=['VICTORY! Sound the horn! Who has the horn?'], hello=['{other}! Fellow trooper!'], ask=['Orders, commander?'], sit=['Holding position!'])
SIZE = {'zib': 0.8, 'fract': 1.0, 'galax': 0.6, 'vivi': 0.8, 'emma': 0.8, 'allie': 0.8, 'steve': 1.0, 'emerson': 1.3, 'axel': 0.9, 'gameboy': 0.7, 'aristo': 1.1, 'axiom': 1.8, 'patch': 0.7,  'celi': 0.9, 'leo': 1.1, 'cecil': 0.9, 'kw': 0.6, 'demo': 1.2, 'apo': 1.4, 'tul': 1.1, 'omega': 1.5, 'fishy': 0.9, 'pearl': 0.8, 'dennis': 0.7,
        'pistachio': 0.7, 'ashur': 1.0, 'chef': 1.0, 'neighbor': 1.0, 'ava': 1.0, 'pearlq': 1.0, 'bloo': 1.9, 'bender': 1.0, 'bones': 0.8,
        'capshun': 1.0, 'kettle': 0.6, 'henry': 0.45, 'nia': 0.4, 'lightbringer': 1.3, 'sovereign': 1.6, 'glitch': 0.7, 'gdoodle': 0.9, 'gem': 0.5,
        'keeper': 1.3, 'vexis': 0.9}
# 3.4e: a follower's own idle moves - (gesture, ticks, particle, how many, a line to say (sometimes), the particles' height)
MOVES = {'keeper': [('weave', 70, 'end_rod', 6, 'idle', 1.3), ('spread', 60, 'wax_on', 12, '', 1.5), ('weave', 50, 'glow', 4, '', 1.2),
                    ('spread', 40, 'end_rod', 10, '', 1.6)]}

# 3.4e: the everyone-partners' extras - each one's answer when Bender brings them a stick ('stick'), and when Mr. Capshun
# interviews them ('interview')
for _k, (_stick, _iv) in {
    'emma': ('A stick! A royal scepter! I knight thee Sir Bender!', 'It\'s the best! Every day\'s an adventure. Can I say hi to Mom?'),
    'celi': ('...It\'s a good stick. Don\'t tell anyone I said that.', 'Cold. Fast. Mostly Leo complaining. Next question.'),
    'leo': ('A fine blade, good dog. I\'ll keep it by my trident.', 'An honor. I keep watch, and {you} keeps finding things that need watching.'),
    'cecil': ('A wand? For ME? ...It\'s crooked. I love it.', 'Darling, I am the main character. Everyone else follows ME.'),
    'kw': ('A stick. You went a long way for a stick. ...I\'ll hold on to it.', 'I was made to take things. This is the first time I\'ve been told to bring one back.'),
    'demo': ('(he takes it gravely, and tucks it in his belt)', 'I was a prince once. Do not mistake my cooperation for submission.'),
    'apo': ('A sceptre. Small. ...I have had worse.', 'I have served kings. This one feeds me. A marked improvement.'),
    'tul': ('Ha. A sword for a mutt. ...Thanks, I suppose.', 'No comment. ...Fine. The pay\'s bad and the company\'s worse. I stay anyway.'),
    'omega': ('A tribute. At last, someone in this realm understands protocol.', 'Write this down: I ALLOW {you} to lead. For now.'),
    'pearl': ('A stick! Vintage! ...Tell ya what, kid, on the house, we split the profits.', 'Best partner I ever had. Works for sausage. Never asks about the books.'),
    'fishy': ('A splendid specimen! Oak, I believe. It goes in the museum!', 'Splendid! A new exhibit every day! Do put that in the catalogue.'),
    'dennis': ('A stick? Any gold on it? ...No? Still nice.', 'Good digging, better company. And {you} hasn\'t robbed me. Yet.'),
    'pistachio': ('I shall serve it under the cloche. Presentation is everything.', 'Hospitality is a calling. {you} is my most demanding guest.'),
    'ashur': ('(it catches fire. Ashur winces.) ...Sorry, Bender.', 'Hot. Very hot. Sorry about the eyebrows, everyone.'),
    'chef': ('Firewood! The dog brings ingredients! Bravo!', 'Everyone is hungry, nobody washes up. It is just like a kitchen!'),
    'neighbor': ('A drumstick! And a one, and a two...', 'Oh, it\'s really lovely. Everyone stops by. Like a block party!'),
    'ava': ('Oh, how thoughtful. I\'ll put it in a vase.', 'I came to keep an eye on Emma. I stayed for everyone else.'),
    'pearlq': ('Hah, not bad! Handles better than a belaying pin!', 'Not bad at all, hon. Don\'t tell anyone I got misty at the sunset.'),
    'bloo': ('(Bloo takes the log Bender has dragged over. Snap. Toothpick.)', 'Hrrnh. Walk. Eat. Sleep. Keep the small ones safe. ...Good life.'),
    'bender': ('(Bender already has a stick. Bender has ALL the sticks.)', '(Bender licks the microphone. That\'s a yes.)'),
    'bones': ('(Bones swallows the stick whole. Bender stares.)', '(Bones grins. So many teeth. Interview over.)'),
    'capshun': ('[narrates: "He was given a stick. It was the best day of his life."]', '[narrates: "He interviewed himself. It went well."]'),
    'kettle': ('A STICK! It\'s a sword! It\'s a horse! It\'s a SWORD-HORSE!', 'It\'s like recess forever! Can I be on the next page?'),
    'henry': ('(Henry bats the tiny stick under the nearest bush. Gone forever.)', '(Henry turns his back on the microphone. No comment.)'),
    'nia': ('(Nia sniffs the twig, sits on it, and claims it)', '(Nia\'s bell jingles once. Make of that what you will.)'),
    'lightbringer': ('A staff for a pilgrim. The Light thanks you, small one.', 'I walk where the Light leads. Today it leads behind {you}.'),
    'sovereign': ('"...A branch. Mine was an empire." (it keeps it anyway)', '"Once, I ruled the dark. Now I follow. It is... quieter."'),
    'glitch': ('"ST1CK.3X3 R3C31V3D"', '"Q: H0W 1S 1T? A: 404 W0RDS N0T F0UND. G00D THOUGH."'),
    'gdoodle': ('(she snatches it and runs. HONK.)', '(she honks into the microphone. It is very loud.)'),
    'gem': ('(the Gem draws the stick a little crown: ^-^)', '(the Gem draws a heart, then a smiley, then {you}: <3)'),
    'keeper': ('"A gift, freely given. That\'s a thread too, you know."', '"Every bond is a thread. Following {you}, I can see all of them."'),
}.items():
    C[_k]['lines']['stick'] = [_stick]
    C[_k]['lines']['interview'] = [_iv]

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
# 'when': 'idle' (default), 'night', 'day', 'rain'. (3.4e's beats - props, cushions, threads - are listed with its scenes, at the end.)
S = []


def scene(name, who, beats, when='idle', weight=1.0, cushions=None, cmax=None):
    d = dict(name=name, who=list(who), when=when, weight=weight, beats=[list(b) for b in beats])
    if cushions is not None:
        d['cushions'] = cushions
    if cmax is not None:
        d['cmax'] = cmax
    S.append(d)


scene('mother_and_daughter', ['ava', 'emma'], [
    (0, 0, 'look', 1), (0, 1, 'look', 0), (2, 0, 'say', 'Emma. Come here, let me look at you.'), (40, 1, 'say', 'Mooom. Everyone\'s watching.'),
    (44, 1, 'face', 'happy', 40), (70, 0, 'g', 'hug', 50), (70, 1, 'g', 'hug', 50), (72, 0, 'px', 'heart', 4), (110, 0, 'say', 'You\'ve grown so tall.'),
    (150, 1, 'say', 'I\'ve grown EXACTLY as tall. ...Thanks, Mom.'), (152, 1, 'g', 'hop', 12)])
scene('sisters', ['pearlq', 'ava'], [
    (0, 0, 'look', 1), (0, 1, 'look', 0), (2, 0, 'say', 'Ava! You\'re slouching. Queens don\'t slouch.'), (44, 1, 'say', 'I\'m a ghost, Pearl. I float.'),
    (86, 0, 'say', 'Then float with some STYLE.'), (88, 0, 'g', 'spin', 20), (120, 1, 'g', 'laugh', 30), (122, 1, 'say', 'You haven\'t changed a bit.'),
    (160, 0, 'say', 'Never will, darling.'), (162, 0, 'face', 'happy', 40)])
scene('twirl_lesson', ['pearlq', 'emma'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'Emma, hon — keep your footing like you\'re on a rolling deck. Watch.'), (4, 0, 'g', 'spin', 24), (44, 1, 'say', 'Like this? Like THIS?'),
    (46, 1, 'g', 'spin', 20), (68, 1, 'g', 'spin', 20), (92, 1, 'g', 'flinch', 12), (94, 1, 'say', 'Whoa - dizzy - '), (120, 0, 'g', 'laugh', 30),
    (122, 0, 'say', 'Perfect! You get that from me.')])
scene('royal_family', ['ava', 'pearlq', 'emma'], [
    (0, 0, 'look', 2), (0, 1, 'look', 2), (0, 2, 'look', 0), (2, 2, 'say', 'Mom! Aunt Pearl! Group hug!'), (6, 2, 'g', 'hop', 12),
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
    (160, 0, 'say', 'You fight like the old guard. Centuries back.'), (200, 1, 'say', '...I remember.'), (202, 1, 'g', 'nod', 16)])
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
    (70, 1, 'say', 'Is it cake? Tell me it\'s cake.'), (110, 0, 'say', 'It is... soup.'), (150, 1, 'say', '...You know what? Bring me a slice of cake and call it a day.'),
    (154, 1, 'face', 'sad', 30), (190, 0, 'say', 'One day, Majesty. One day.')])
scene('dwarf_dinner', ['chef', 'dennis'], [
    (0, 1, 'say', 'Oi, chef. What\'s for dinner?'), (40, 0, 'say', 'Soufflé!'), (76, 1, 'say', 'Can you put gold in it?'), (110, 0, 'say', 'NON!'),
    (112, 0, 'g', 'shake', 20), (140, 1, 'g', 'laugh', 30)])
scene('thunder_jam', ['neighbor', 'kw'], [
    (0, 0, 'say', 'KillerWatt! Gimme a beat, neighbor!'), (30, 1, 'g', 'dance', 80), (30, 1, 'snd', 'minecraft:block.note_block.basedrum', 0.8), (40, 0, 'g', 'dance', 80),
    (44, 0, 'px', 'note', 6), (60, 1, 'px', 'electric_spark', 10), (80, 1, 'say', '(thunder. In perfect time. He looks appalled.)'), (120, 0, 'say', 'That\'s it! THAT\'S IT!'), (124, 0, 'px', 'note', 8)])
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
    (196, 1, 'face', 'happy', 50), (198, 1, 'say', 'A crown! Mom would LOVE this.'), (202, 1, 'g', 'cheer', 20)], weight=1.3)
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
    (0, 0, 'look', 1), (2, 0, 'say', 'You\'re tired, little queen. Let me carry it for a while. All of it.'), (4, 0, 'pxat', 'electric_spark', 8, 0, 1.4, 0, 0.4),
    (40, 1, 'look', 0), (42, 1, 'face', 'serious', 40), (44, 1, 'say', 'Don\'t. You. Dare.'),
    (80, 0, 'go', 1, 0.2, 1.6), (84, 0, 'g', 'lunge', 12), (92, 0, 'hide', '*', 80), (92, 1, 'pxat', 'electric_spark', 30, 0, 1.0, 0, 0.5),
    (92, 1, 'snd', 'minecraft:entity.lightning_bolt.impact', 1.8), (94, 1, 'g', 'shiver', 44), (94, 1, 'face', 'panic', 44),
    (98, 0, 'say', '(he pours into her like current down a wire)'), (110, 1, 'pxat', 'electric_spark', 16, 0, 1.0, 0, 0.4),
    (140, 1, 'face', 'angry', 50), (142, 1, 'say', 'Get - OUT!'), (144, 1, 'g', 'slap', 12),
    (146, 0, 'show', '*'), (146, 0, 'fling', 1, 1.1), (146, 0, 'g', 'tumble', 18), (148, 1, 'pxat', 'flash{color:[0.6,1.0,0.4,1.0]}', 1, 0, 1, 0.4, 0),
    (178, 0, 'say', '...There\'s no room in there. It\'s full of PEOPLE.'), (182, 1, 'say', 'Yeah. That\'s sort of how it works.'), (184, 1, 'g', 'shake', 16)], weight=1.2)
scene('possess_apo', ['kw', 'apo'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'Father. You used to have such a lot of room in you. May I look?'), (4, 0, 'pxat', 'electric_spark', 8, 0, 1.4, 0, 0.4),
    (40, 1, 'look', 0), (42, 1, 'face', 'smug', 40), (44, 1, 'say', 'You may try. You will find that I have redecorated.'),
    (80, 0, 'go', 1, 0.2, 1.6), (84, 0, 'g', 'lunge', 12), (92, 0, 'hide', '*', 80), (92, 1, 'pxat', 'electric_spark', 30, 0, 1.4, 0, 0.6),
    (92, 1, 'snd', 'minecraft:entity.lightning_bolt.impact', 1.6), (94, 1, 'g', 'shiver', 40), (94, 1, 'face', 'shock', 40),
    (100, 0, 'say', '(he crackles into the old king\'s coils)'), (126, 1, 'face', 'tired', 30),
    (130, 0, 'say', '...Where is it? Where\'s all the DREAD? What have you been DOING?'), (146, 1, 'g', 'swat', 12),
    (148, 0, 'show', '*'), (148, 0, 'fling', 1, 1.2), (148, 0, 'g', 'tumble', 18),
    (176, 1, 'face', 'smug', 50), (178, 1, 'say', 'Apologising, chiefly. It takes up the space.'), (210, 0, 'say', 'Disgusting. It\'s all swept.'), (212, 0, 'g', 'shiver', 30)], weight=1.2)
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

# ==================================================================================================================== 3.4e
# THE OWNER'S "do them all": props held and handed about, cushions raced for, a rewind gone wrong, lines of light, the
# everyone-partners' sticks and interviews - and the Keeper of Bonds. Beats new in 3.4e:
#   ('prop', item, ticks, motion, x, y, z, scale[, 'size:j'])   something held (item: minecraft:cake, bm:tul_coin - the pack's
#       own model - or 'doll:j', j's own doll) at x left / y up / z forward of them; motion: hold, flip (tossed up and caught),
#       spin, over (over their head); 'size:j' scales it to j (SIZE)
#   ('give', j, x, y, z)  the last prop, handed to j (-1: you)    ('pmove', motion)  the last prop moves another way    ('drop',)
#   ('grab', j, part)     j's part (Leo's trident), snatched: in their mouth now       ('return', j, part)  given back
#   ('seat', j, text)     onto a free cushion near you (beaten to it: another; none left - to j (-2: stay put) and say text,
#                         {me} their own name)       ('rise',)  up off it
#   ('back', j, ticks)    backing away from j, still facing it        ('circle', -1, ticks)  round you
#   ('thread', j, k, ticks, 'r,g,b' | 'col:i')   a line of light from j to k (i's own colour)
#   ('say', '@!hello')    one of its lines, backwards
#   ('say', 'spoken||wordless')  the wordless one for an animal (Bender, Bones, Henry, Nia, the Golden Doodle, the Gem) - they never talk
# A scene with cushions=N needs N free cushions near you (cmax: no more than that).
H = (-0.4, 0.95, 0.3)         # (a hand: where a held thing sits)

# ---- the first picks
scene('doll_appraisal', ['cecil', 'any'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'Hold still, {other}. I\'m appraising you.'), (4, 0, 'g', 'point', 24), (6, 1, 'look', 0),
    (26, 0, 'pxat', 'witch', 12, 0, 1.2, 0.7, 0.2), (26, 0, 'snd', 'minecraft:entity.illusioner.cast_spell', 1.4),
    (28, 0, 'prop', 'doll:1', 190, 'spin', 0, 1.15, 0.75, 0.6),
    (50, 1, 'face', 'surprised', 40), (52, 1, 'say', 'Is that... me?||({me} stares at the little doll of {me}, head on one side)'),
    (80, 0, 'g', 'sniff', 30), (82, 0, 'say', '(Cecil sniffs it, and squints)'), (84, 0, 'pmove', 'hold'),
    (120, 0, 'say', 'Hm. The likeness is... adequate. Eight out of ten.'), (124, 0, 'g', 'tilt', 24),
    (160, 0, 'say', 'The real one\'s a seven.'), (162, 0, 'face', 'smug', 40), (176, 1, 'say', 'HEY.||({me} lets out an offended huff)'), (178, 1, 'g', 'lunge', 12),
    (190, 0, 'drop'), (190, 0, 'pxat', 'witch', 16, 0, 1.2, 0.7, 0.25), (192, 0, 'say', '(and it\'s gone in a puff of purple smoke)')], weight=1.3)
scene('coin_flip', ['tul', 'leo'], [
    (0, 0, 'look', 1), (0, 1, 'look', 0), (2, 0, 'prop', 'bm:tul_coin', 330, 'hold', *H, 0.35),
    (4, 0, 'say', 'Settle it with a coin, Leo. Heads, I win. Tails, you lose.'), (40, 1, 'say', 'Fine. Toss it.'),
    (60, 0, 'g', 'throw', 16), (62, 0, 'pmove', 'flip'), (90, 0, 'face', 'smirk', 40), (92, 0, 'say', 'Heads! I win.'),
    (126, 1, 'say', 'Wait. Say the rules again.'), (128, 1, 'g', 'tilt', 24),
    (160, 0, 'say', 'Heads I win, tails you lose. I said it plain.'), (196, 1, 'face', 'angry', 40), (198, 1, 'say', 'That\'s - that isn\'t - REMATCH.'),
    (200, 1, 'g', 'fist', 30), (204, 0, 'g', 'laugh', 24),
    (240, 0, 'g', 'throw', 16), (242, 0, 'pmove', 'flip'), (270, 0, 'say', 'Tails! You lose.'), (300, 1, 'say', 'I\'m writing this down.'), (302, 1, 'g', 'shake', 16)],
      weight=1.3)
scene('cloche_trick', ['pistachio', 'chef'], [
    (0, 0, 'look', 1), (0, 1, 'look', 0), (2, 0, 'say', 'Chef. A little something, from my kitchen.'), (4, 0, 'g', 'bow', 20),
    (40, 0, 'hide', 'lid', 110), (40, 0, 'snd', 'minecraft:block.chain.place', 1.6), (42, 0, 'prop', 'minecraft:cake', 110, 'hold', -0.32, 0.72, 0.28, 0.35),
    (44, 0, 'pxat', 'happy_villager', 6, -0.3, 0.9, 0.3, 0.15), (46, 0, 'say', 'Voila.'),
    (70, 1, 'face', 'shock', 40), (72, 1, 'say', 'A CAKE? Under a cloche? In front of ME?'),
    (110, 1, 'face', 'angry', 50), (112, 1, 'say', 'THAT is an insult to pastry! An insult to the KITCHEN!'), (114, 1, 'g', 'fist', 30),
    (150, 0, 'drop'), (150, 0, 'show', 'lid'), (150, 0, 'snd', 'minecraft:block.chain.place', 1.3),
    (152, 0, 'say', 'Then you\'ll appreciate the presentation. Kitchen\'s closed.'), (190, 1, 'say', 'Mon dieu...'), (192, 1, 'g', 'shake', 16)], weight=1.3)
scene('cloche_reverse', ['pistachio', 'chef'], [
    (0, 0, 'look', 1), (0, 1, 'look', 0), (2, 0, 'say', 'Chef. Tonight\'s special. Do take a look.'),
    (40, 0, 'hide', 'lid', 110), (40, 0, 'snd', 'minecraft:block.chain.place', 1.6), (42, 0, 'prop', 'doll:1', 110, 'hold', -0.32, 0.78, 0.28, 0.35),
    (46, 0, 'say', 'Voila. A tiny Chef. Served warm.'),
    (70, 1, 'face', 'shock', 40), (72, 1, 'say', 'Is that ME? On a PLATTER?'), (74, 1, 'g', 'flinch', 14),
    (110, 0, 'say', 'You did say you were cake.'), (112, 0, 'face', 'happy', 40),
    (150, 0, 'drop'), (150, 0, 'show', 'lid'), (150, 0, 'snd', 'minecraft:block.chain.place', 1.3),
    (152, 1, 'say', 'I need to sit down.'), (154, 1, 'g', 'shake', 16)], weight=1.0)
scene('rewind_wrong', ['glitch', 'any'], [
    (0, 0, 'look', 1), (2, 1, 'say', '@hello'), (30, 0, 'say', '"<< R3W1ND <<"'), (32, 0, 'g', 'spin', 16), (34, 0, 'px', 'electric_spark', 10),
    (34, 1, 'pxat', 'electric_spark', 12, 0, 0.9, 0, 0.3), (36, 1, 'back', 0, 40), (40, 1, 'say', '@!hello||({me} trots backwards, tail first, looking very confused)'),
    (80, 1, 'face', 'surprised', 40), (82, 1, 'say', '...Why did I just walk backwards? And what did I SAY?||({me} sniffs the ground where it just was. Something is very wrong.)'),
    (120, 0, 'say', '"UND0. UND0. H3H3H3"'), (122, 0, 'g', 'laugh', 24)], weight=1.3)
scene('fire_and_ice_2', ['ashur', 'celi', 'leo'], [
    (0, 0, 'look', 1), (0, 1, 'look', 0), (2, 0, 'say', 'Out of the way, Leo. Ice-elf and I have business.'), (20, 2, 'look', 0),
    (40, 1, 'say', 'Stay right there, Leo. You make a lovely wall.'),
    (70, 0, 'px', 'flame', 10), (70, 1, 'px', 'snowflake', 10), (72, 2, 'pxat', 'flame', 10, 0.35, 1.0, 0, 0.15), (72, 2, 'pxat', 'snowflake', 10, -0.35, 1.0, 0, 0.15),
    (74, 2, 'g', 'shiver', 40), (76, 2, 'face', 'shock', 50),
    (110, 2, 'say', 'Half of me is on fire. The other half is frozen.'), (112, 2, 'pxat', 'smoke', 8, 0.35, 1.4, 0, 0.1),
    (150, 2, 'say', 'I\'d like a word. With both halves of you.'), (152, 2, 'face', 'angry', 50),
    (186, 0, 'say', 'Sorry! Sorry.'), (188, 0, 'g', 'bow', 16), (200, 1, 'g', 'laugh', 24), (202, 1, 'say', 'Hold still. I\'m evening you out.'),
    (206, 1, 'pxat', 'snowflake', 10, 0, 1.0, 0.5, 0.2)], weight=1.3)

# ---- on the cushions
scene('musical_cushions', ['any', 'any', 'any'], [
    (0, 0, 'say', 'Musical cushions! When the music stops - SIT!||({me} starts running circles round you - and everyone joins in)'), (4, 0, 'g', 'cheer', 20),
    (20, 0, 'circle', -1, 110), (20, 1, 'circle', -1, 110), (20, 2, 'circle', -1, 110),
    (24, 0, 'snd', 'minecraft:block.note_block.harp', 1.0), (40, 0, 'snd', 'minecraft:block.note_block.harp', 1.19), (56, 0, 'snd', 'minecraft:block.note_block.harp', 1.33),
    (72, 0, 'snd', 'minecraft:block.note_block.harp', 1.5), (88, 0, 'snd', 'minecraft:block.note_block.harp', 1.33), (104, 0, 'snd', 'minecraft:block.note_block.harp', 1.19),
    (120, 0, 'snd', 'minecraft:block.note_block.harp', 1.0), (130, 0, 'snd', 'minecraft:block.note_block.bass', 0.6),
    (132, 0, 'seat', -2, '(... {me} is left standing, and sulks)'), (132, 1, 'seat', -2, '(... {me} is left standing, and sulks)'),
    (132, 2, 'seat', -2, '(... {me} is left standing, and sulks)'),
    (200, 0, 'say', '@cheer'), (240, 1, 'say', '@cheer'), (330, 2, 'say', '@idle')], cushions=2, cmax=2, weight=1.6)
scene('story_time', ['cecil', 'kettle'], [
    (0, 0, 'seat', -2, ''), (4, 1, 'seat', 0, ''), (40, 0, 'look', 1), (40, 1, 'look', 0),
    (44, 0, 'say', 'Gather round, Kettle. This is the tale of the Hollow King.'), (80, 1, 'say', 'Is it scary?'),
    (110, 0, 'say', 'Terribly. He ate his own crown. Then he ate his own TEETH.'), (114, 0, 'face', 'smirk', 40), (120, 1, 'g', 'flinch', 14),
    (160, 0, 'say', '...and on stormy nights, you can still hear him chewing.'), (164, 0, 'snd', 'minecraft:entity.zombie.ambient', 0.6),
    (180, 1, 'face', 'shock', 50), (182, 1, 'g', 'shiver', 50), (210, 0, 'say', 'The end. Sleep well.'),
    (240, 1, 'say', 'I\'m never sleeping again.')], cushions=1, weight=1.4)
scene('story_time_gem', ['cecil', 'gem'], [
    (0, 0, 'seat', -2, ''), (40, 0, 'look', 1), (40, 1, 'look', 0),
    (44, 0, 'say', 'Gem. Draw this. A ghost, in a castle, and nobody remembers his name.'), (80, 1, 'say', '(the Gem draws: o.o)'),
    (84, 1, 'sketch', 'ghost', 150, 0), (86, 1, 'g', 'spin', 20),
    (110, 0, 'say', '...He wanders the halls. Forever. Saying "ooooo".'), (150, 0, 'say', 'Hm. He looks friendlier than I meant.'), (154, 0, 'g', 'tilt', 24),
    (190, 1, 'say', '(the Gem draws the ghost a little hat: ^-^)'), (220, 0, 'say', '...Fine. He can stay.')], cushions=1, weight=1.3)
scene('story_time_capshun', ['cecil', 'capshun'], [
    (0, 0, 'seat', -2, ''), (4, 1, 'seat', 0, ''), (40, 0, 'look', 1), (40, 1, 'look', 0),
    (44, 0, 'say', 'Once, there was a wizard more handsome than any king...'), (80, 1, 'say', '[narrates: "The wizard, it was clear, was Cecil."]'),
    (116, 0, 'say', '...and the whole kingdom fell into the sea. Because of the wizard.'), (120, 0, 'face', 'smirk', 40),
    (156, 1, 'say', '[narrates: "That is not how it happened."]'), (158, 1, 'g', 'scribble', 30), (194, 0, 'say', 'My story. My rules.'),
    (230, 1, 'say', '[narrates: "Fin. Sort of."]')], cushions=1, weight=1.3)
scene('nap_pile', ['henry', 'nia', 'bloo'], [
    (0, 2, 'seat', -2, ''), (10, 0, 'seat', 2, ''), (14, 1, 'seat', 2, ''),
    (50, 2, 'say', 'Hrrnh. ...Nap.'), (60, 0, 'g', 'nap', 220), (66, 1, 'g', 'nap', 220), (60, 0, 'face', 'sleepy', 200), (66, 1, 'face', 'sleepy', 200),
    (70, 0, 'say', '(Henry curls up, nose under his tail)'), (90, 1, 'say', '(Nia flops onto Henry. Henry allows it.)'),
    (120, 2, 'face', 'sleepy', 150), (122, 2, 'say', '(Bloo\'s eyes close. Something enormous starts to purr.)'), (126, 2, 'pxat', 'note', 3, 0, 1.6, 0, 0.3),
    (200, 0, 'pxat', 'note', 2, 0, 0.6, 0, 0.2), (260, 1, 'say', '(... a small, contented snore)')], weight=1.5)

# ---- the quick ones
scene('gdoodle_trident', ['gdoodle', 'leo'], [
    (0, 0, 'go', 1, 1.0), (24, 0, 'g', 'sniff', 20), (40, 0, 'grab', 1, 'trident'), (42, 0, 'say', '(HONK!)'), (44, 1, 'face', 'shock', 40),
    (46, 1, 'say', 'HEY! That\'s MINE! Give it back!'), (60, 1, 'chase', 0, 150),
    (120, 0, 'say', '(she runs in delighted circles, trident in her beak)'),
    (216, 0, 'return', 1, 'trident'), (218, 0, 'say', '(she drops it at his feet. Honk.)'),
    (240, 1, 'say', '...Thank you. Wipe your beak next time.'), (242, 1, 'g', 'shake', 16)], weight=1.3)
scene('gdoodle_coin', ['gdoodle', 'tul'], [
    (0, 1, 'prop', 'bm:tul_coin', 330, 'hold', *H, 0.35), (2, 1, 'say', 'Heads, I - '), (10, 1, 'g', 'throw', 16), (12, 1, 'pmove', 'flip'),
    (24, 0, 'give', 0, 0, 1.3, 0.75), (26, 0, 'say', '(SNATCH. HONK.)'), (30, 1, 'face', 'fury', 40), (32, 1, 'say', 'You FEATHERED THIEF!'),
    (50, 1, 'chase', 0, 150), (110, 1, 'say', 'That\'s pirate gold! Pirate! GOLD!'),
    (206, 0, 'give', 1, *H), (208, 0, 'say', '(she gives it back. She has, however, licked it.)'),
    (240, 1, 'say', '...Heads. I win. Obviously.')], weight=1.3)
scene('staring_contest', ['fishy', 'bones'], [
    (0, 0, 'look', 1), (0, 1, 'look', 0), (2, 0, 'say', 'A staring contest, Bones. First to blink loses. Begin!'), (6, 0, 'turn', 1), (8, 1, 'turn', 0),
    (40, 0, 'face', 'serious', 120), (60, 1, 'pxat', 'bubble', 4, 0, 0.6, 0.3, 0.1), (90, 0, 'pxat', 'bubble', 3, 0, 1.4, 0.2, 0.1),
    (130, 1, 'say', '(Bones blinks. Bones has never blinked before. Nobody knew he could.)'),
    (150, 0, 'g', 'cheer', 24), (152, 0, 'say', 'HA! Splendid! A new exhibit: "The Blink".'), (190, 1, 'g', 'wag', 30)], weight=1.2)
scene('staring_fish', ['fishy', 'bones'], [
    (0, 0, 'look', 1), (0, 1, 'look', 0), (2, 0, 'say', 'A staring contest, Bones. First to look away loses. Begin!'), (6, 0, 'turn', 1), (8, 1, 'turn', 0),
    (60, 0, 'prop', 'minecraft:tropical_fish', 100, 'hold', 1.6, 0.7, 1.2, 0.5), (62, 0, 'say', '(a fish swims lazily past)'),
    (90, 1, 'look', 0), (92, 1, 'give', 1, 0, 0.45, 0.7), (100, 1, 'drop'), (100, 1, 'snd', 'minecraft:entity.generic.eat', 0.8),
    (102, 1, 'say', '(CHOMP.)'), (130, 0, 'say', '...That counts as looking away.'), (132, 0, 'g', 'shake', 16), (160, 1, 'g', 'wag', 30)], weight=1.1)
scene('tape_measure', ['dennis', 'demo'], [
    (0, 0, 'go', 1, 1.2), (24, 0, 'look', 1), (26, 0, 'say', 'Hold still, big lad. Measuring you up for a suit of gold.'),
    (30, 0, 'thread', 0, 1, 110, '1.0,0.85,0.2'), (32, 0, 'g', 'scribble', 60), (50, 1, 'look', 0), (52, 1, 'say', 'Why.'),
    (90, 0, 'circle', 1, 60), (92, 0, 'say', 'Six foot... seven-ish... arms like tree trunks...'),
    (156, 1, 'face', 'serious', 80), (158, 1, 'g', 'fist', 60), (160, 1, 'pxat', 'electric_spark', 16, -0.55, 2.0, 0.15, 0.3),
    (162, 1, 'snd', 'minecraft:entity.lightning_bolt.impact', 2.0), (164, 1, 'say', '...Measure this.'),
    (180, 0, 'g', 'flinch', 14), (182, 0, 'say', 'Right! Right. Medium it is.')], weight=1.2)
scene('threats', ['omega', 'sovereign'], [
    (0, 0, 'look', 1), (0, 1, 'look', 0), (2, 0, 'say', 'I have buried kings.'), (4, 0, 'px', 'soul', 3),
    (36, 1, 'say', '"I have buried the sun."'), (38, 1, 'px', 'smoke', 5),
    (70, 0, 'say', 'I have buried MORE kings.'), (72, 0, 'px', 'soul', 8), (74, 0, 'px', 'soul_fire_flame', 6),
    (104, 1, 'say', '"I have buried - "'), (106, 1, 'px', 'large_smoke', 12), (108, 1, 'px', 'smoke', 14),
    (120, 1, 'g', 'flinch', 12), (122, 1, 'say', '(the Bound Sovereign coughs out a small cloud of smoke)'), (124, 1, 'px', 'poof', 8),
    (160, 0, 'say', '...Bless you.'), (196, 1, 'say', '"...Thank you."')], weight=1.2)
for _cat in ('henry', 'nia'):
    scene(f'lullaby_{_cat}', ['neighbor', _cat], [
        (0, 0, 'look', 1), (2, 0, 'say', '♪ Hush now, little whiskers, the moon\'s on the rise... ♪'),
        (4, 0, 'snd', 'minecraft:block.note_block.harp', 0.8), (20, 0, 'snd', 'minecraft:block.note_block.harp', 1.0), (36, 0, 'snd', 'minecraft:block.note_block.harp', 0.9),
        (10, 1, 'go', 0, 1.0, 0.35), (40, 1, 'face', 'sleepy', 120),
        (60, 0, 'say', '♪ ...close your eyes, little whiskers... ♪'), (62, 0, 'snd', 'minecraft:block.note_block.harp', 0.7),
        (70, 1, 'turn', 0), (70, 1, 'g', 'nap', 160), (72, 1, 'say', '(the cat falls asleep mid-step, one paw still in the air)'),
        (120, 0, 'say', 'Works every time.'), (122, 0, 'g', 'laugh', 20)], when='night', weight=1.2)

# ---- the trios
scene('old_team_2', ['emma', 'celi', 'leo'], [
    (0, 1, 'look', 2), (2, 1, 'g', 'tilt', 50), (24, 2, 'look', 1), (26, 2, 'face', 'blush', 100), (28, 2, 'say', '...What?'),
    (50, 0, 'look', 1), (52, 0, 'face', 'smirk', 60), (54, 0, 'say', 'Leo and Celi, sitting in a tree...'), (56, 0, 'g', 'dance', 40),
    (90, 1, 'look', 0), (92, 1, 'face', 'angry', 40), (94, 1, 'say', 'Emma.'),
    (120, 2, 'say', 'There\'s no tree! Where is there a tree?!'), (122, 2, 'g', 'lookup', 30),
    (150, 0, 'g', 'laugh', 30), (152, 0, 'say', 'K-I-S-S - '), (170, 1, 'g', 'swat', 12), (172, 0, 'g', 'flinch', 12), (174, 0, 'say', 'OW. Worth it.')], weight=1.5)
scene('kw_third_try', ['kw', 'emma', 'apo'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'Separately, you\'re stubborn. Together, one of you must blink first.'), (4, 0, 'pxat', 'electric_spark', 10, 0, 1.4, 0, 0.4),
    (30, 1, 'look', 0), (30, 2, 'look', 0), (32, 1, 'say', 'Don\'t you DARE.'), (50, 2, 'face', 'smug', 40), (52, 2, 'say', 'Oh, let him try.'),
    (80, 0, 'g', 'lunge', 12), (88, 0, 'hide', '*', 70), (88, 1, 'pxat', 'electric_spark', 24, 0, 1.0, 0, 0.5), (88, 2, 'pxat', 'electric_spark', 24, 0, 1.4, 0, 0.6),
    (88, 1, 'snd', 'minecraft:entity.lightning_bolt.impact', 1.8), (90, 1, 'g', 'shiver', 40), (90, 2, 'g', 'shiver', 40),
    (96, 0, 'say', '(he splits in two, and crackles into both of them at once)'),
    (130, 1, 'face', 'angry', 40), (132, 1, 'g', 'slap', 12), (134, 2, 'g', 'swat', 12),
    (136, 0, 'show', '*'), (136, 0, 'fling', 1, 1.2), (136, 0, 'g', 'tumble', 18), (138, 1, 'pxat', 'flash{color:[0.6,1.0,0.4,1.0]}', 1, 0, 1, 0.4, 0),
    (170, 0, 'say', '...You both thought about each other. Neither of you even thought about ME.'), (174, 0, 'g', 'shiver', 20), (200, 1, 'say', 'Aw. Did that hurt?'), (220, 2, 'say', 'Hah. Again tomorrow?')], weight=1.2)
# ---- 3.5x, the owner: "more scenes and chatters for this trio, the duos, and with other characters" - Democratus's hatred, the serpent who fed it, and it
scene('scythe_hand', ['kw', 'demo'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'You\'re holding it wrong. The scythe. I remember your hands from the inside.'), (56, 1, 'look', 0), (58, 1, 'face', 'serious', 60),
    (60, 1, 'say', 'I held it for years before you could so much as think.'), (112, 0, 'g', 'tilt', 24), (114, 0, 'say', 'And I held your temper for a thousand after. I\'d say we\'re even.'),
    (170, 1, 'say', '...Was it heavy?'), (204, 0, 'say', 'What?'), (228, 1, 'say', 'My temper. Was it heavy?'), (264, 0, 'g', 'flinch', 12), (268, 0, 'say', '...Nobody\'s ever asked me that.')], weight=1.5)
scene('storm_and_reaper', ['demo', 'kw'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'Stand up straight. You wear my face like a borrowed coat.'), (44, 1, 'g', 'bow', 24), (46, 1, 'say', 'Your Highness. Everything I know, I learned from you.'),
    (98, 0, 'face', 'angry', 50), (100, 0, 'say', 'Then you stopped learning early. I handed out bread, once.'), (150, 1, 'say', 'I know. It\'s in here somewhere. It\'s the only part that doesn\'t burn.'),
    (206, 0, 'face', 'shock', 50), (210, 0, 'say', '...Leave that part where it is.'), (250, 1, 'say', 'I wasn\'t going to touch it.')], weight=1.5)
scene('father_dear', ['kw', 'apo'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'Good evening, Father.'), (30, 1, 'g', 'flinch', 12), (34, 1, 'say', 'I have asked you not to call me that.'), (76, 0, 'say', 'And yet you always turn round.'),
    (112, 1, 'look', 0), (116, 1, 'say', 'I fed you for weeks. I never once asked what you would like.'), (170, 0, 'g', 'tilt', 30), (172, 0, 'say', 'Is this one of your apologies?'),
    (208, 1, 'say', 'It is a question. It is a good deal late.'), (246, 0, 'say', '...I\'ll have to think. I\'d only prepared for the apology.')], weight=1.5)
scene('back_on_the_table', ['apo', 'kw'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'You are standing in my light.'), (36, 1, 'say', 'I AM your light. You put out every lamp in the room to make me.'), (90, 0, 'g', 'shake', 20),
    (92, 0, 'say', 'And ran from the room when it worked. I remember.'), (140, 1, 'say', 'Walked. You walked. Very quickly.'), (180, 0, 'face', 'smirk', 50), (182, 0, 'say', 'With enormous dignity.'),
    (214, 1, 'g', 'nod', 16), (216, 1, 'say', 'With some.')], weight=1.5)
scene('three_of_one', ['demo', 'apo', 'kw'], [
    (0, 0, 'look', 1), (0, 1, 'look', 2), (0, 2, 'look', 0), (2, 2, 'say', 'The one who hated. The one who fed it. And me. What do people call this? A family?'),
    (64, 0, 'say', 'A crime.'), (92, 1, 'say', 'An experiment.'), (124, 0, 'look', 1), (126, 0, 'say', 'You dug up my grave and poured poison in it, serpent.'),
    (182, 1, 'say', 'It was not a grave. It was a fish. And I have regretted it daily.'), (236, 2, 'say', 'I\'m right here, you know.'), (270, 0, 'look', 2), (272, 0, 'say', '...Yes. That\'s the odd thing. You are.')], weight=2)
scene('whose_fault', ['apo', 'demo', 'kw'], [
    (0, 0, 'look', 1), (0, 1, 'look', 0), (2, 0, 'say', 'For the record: the hatred was yours.'), (40, 1, 'say', 'For the record: it was asleep.'), (76, 0, 'say', 'It was SULKING. At the bottom of the sea.'),
    (120, 2, 'look', 0), (122, 2, 'say', 'Go on. Fight over whose fault I am. I could listen all night.'), (174, 1, 'g', 'shake', 16), (178, 1, 'say', 'He\'d enjoy that.'), (206, 0, 'say', 'He would. We shall share it, then. Equally.'),
    (250, 2, 'g', 'flinch', 12), (254, 2, 'say', '...No, don\'t SHARE it. That\'s not how it works.')], weight=2)
scene('dread_court_rest', ['kw', 'demo', 'apo'], [
    (0, 0, 'look', -1), (2, 0, 'say', 'Hate doesn\'t leave an empty space. It just waits for the next spark.'), (62, 1, 'look', 0), (64, 1, 'say', 'Nothing, at first.'),
    (96, 2, 'look', 0), (98, 2, 'say', 'It is remarkably draughty.'), (134, 1, 'say', 'Then somebody asks you to carry something. Or hands you a plate.'), (186, 0, 'say', 'And that\'s ENOUGH?'),
    (212, 2, 'say', 'No. But one does so like the plate.')], weight=2)
scene('not_the_bow', ['emma', 'kw'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'You\'re staring at me again.'), (34, 1, 'say', 'You remember everything. Every cruel word, every bad day. It should have made you mine.'), (92, 0, 'say', 'I remember the good ones too, you know. EVERY good one.'),
    (140, 1, 'g', 'tilt', 24), (142, 1, 'say', '...I hadn\'t counted those.'), (176, 0, 'face', 'smirk', 40), (178, 0, 'say', 'Yeah. Rookie mistake.')], weight=1.5)
scene('few_words', ['kw', 'leo'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'You still count the people you didn\'t reach, guard.'), (46, 1, 'look', 0), (48, 1, 'say', 'Yes.'), (72, 0, 'say', '...You\'re supposed to argue.'), (106, 1, 'say', 'It\'s true.'),
    (130, 0, 'say', 'It\'s meant to HURT.'), (160, 1, 'say', 'It does. Coming?'), (190, 0, 'g', 'shiver', 14), (192, 0, 'say', '...What do you mean, "coming"?')], weight=1.5)
scene('fetch_with_teeth', ['bender', 'kw'], [
    (0, 0, 'look', 1), (2, 0, 'say', '(he growls, very low, and stands in front of you)'), (44, 1, 'say', 'Every one of you doubts something. Not him. He has never doubted anything in his LIFE.'), (100, 0, 'g', 'sniff', 24),
    (126, 0, 'say', '(he sniffs a gold claw. He sneezes.)'), (160, 1, 'g', 'flinch', 12), (164, 1, 'say', '...Was that a verdict?'), (196, 0, 'say', '(he goes on standing in front of you. But he lies down to do it.)')], weight=1.5)
scene('sideways', ['kettle', 'kw'], [
    (0, 0, 'look', 1), (2, 0, 'g', 'spin', 16), (4, 0, 'say', '(turns sideways. Vanishes.)'), (36, 1, 'g', 'lookup', 24), (38, 1, 'say', 'Where did it go? WHERE did it go?'), (74, 0, 'g', 'hop', 12), (76, 0, 'say', '(ta-da!)'),
    (100, 1, 'say', 'I can find any soul in the world by what it dreads. I can\'t find a DRAWING.'), (152, 0, 'g', 'spin', 16), (154, 0, 'say', '(gone again)'), (180, 1, 'say', 'STOP that. ...Do it again. Slowly.')], weight=1.5)
scene('the_loud_staff', ['cecil', 'kw'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'Eyes off the staff, sparky.'), (32, 1, 'say', 'There\'s a voice in it. It won\'t speak while I\'m near.'), (78, 0, 'say', 'Yeah, well. It\'s got standards.'),
    (112, 1, 'say', 'You blame yourself for that night on the seawall.'), (152, 0, 'face', 'serious', 50), (156, 0, 'say', 'I fought the guy you\'re MADE of. You think I\'m scared of the leftovers?'), (206, 1, 'g', 'tilt', 20), (208, 1, 'say', '...Leftovers.')], weight=1.5)
scene('sugar_for_dread', ['fishy', 'kw'], [
    (0, 0, 'look', 1), (2, 0, 'g', 'bow', 20), (4, 0, 'say', 'Do forgive me. Is it Mr. Watt, or do you prefer Mr. Eldritch?'), (56, 1, 'look', 0), (58, 1, 'say', '...The second one. Nobody\'s ever ASKED.'), (98, 0, 'say', 'Then Mr. Eldritch it is. Do you take tea?'),
    (138, 1, 'say', 'What do you want for it?'), (166, 0, 'say', 'The cup back, dear fellow. Whenever you\'re finished.')], weight=1.5)
# ---- 3.6c: Pearlman, with everybody
scene('named_by_a_penguin', ['pearl', 'kw'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'Big green! Ya got a second to talk about your image?'), (50, 1, 'look', 0), (52, 1, 'say', 'I devour hope.'), (84, 0, 'say', 'See, that\'s the TAGLINE, that\'s great, but the scowl? Lose the scowl.'),
    (140, 1, 'g', 'lunge', 12), (142, 1, 'say', 'I am going to lose YOU.'), (176, 0, 'g', 'laugh', 24), (178, 0, 'say', 'He\'s a natural!')], weight=1.5)
scene('hat_for_a_king', ['pearl', 'apo'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'Big fella! Got a hat in your size.'), (38, 1, 'look', 0), (40, 1, 'say', 'No hat is in my size.'), (74, 0, 'g', 'tilt', 20), (76, 0, 'say', 'It\'s a tent. I put a feather on it.'),
    (118, 1, 'face', 'smug', 50), (122, 1, 'say', '...What sort of feather?'), (156, 0, 'g', 'hop', 12), (158, 0, 'say', 'There he is!')], weight=1.8)
scene('partners_in_crime', ['pearl', 'bender'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'Alright, partner. Same as we practiced. Big eyes.'), (46, 1, 'g', 'tilt', 40), (48, 1, 'say', '(big eyes. ENORMOUS eyes.)'), (90, 0, 'say', 'Now the paw.'), (112, 1, 'g', 'playbow', 24),
    (114, 1, 'say', '(the paw)'), (142, 0, 'g', 'laugh', 24), (144, 0, 'say', 'I\'d buy a cart off this dog. I HAVE a cart!')], weight=1.8)
scene('useless_thing', ['pearl', 'emma'], [
    (0, 0, 'look', 1), (2, 1, 'say', 'Pearlman. That lucky shell you sold me.'), (44, 0, 'say', 'Still lucky?'), (66, 1, 'say', 'A gull dropped it on my head.'), (104, 0, 'say', 'And did it kill ya?'), (130, 1, 'say', '...No?'),
    (152, 0, 'g', 'bow', 20), (154, 0, 'say', 'LUCKY. SHELL.'), (184, 1, 'g', 'laugh', 24)], weight=1.8)
scene('purple_again', ['pearl', 'cecil'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'Magician!'), (20, 1, 'say', 'WIZARD.'), (40, 0, 'say', 'I found ya a cloak. It\'s blue.'), (76, 1, 'look', 0), (78, 1, 'say', 'I don\'t want a blue cloak.'), (112, 0, 'say', 'Ya touched it.'), (134, 1, 'say', 'I was checking the stitching.'),
    (166, 0, 'say', 'Ya touched it TWICE.')], weight=1.6)
scene('hard_sell', ['pearl', 'leo'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'Leo! Helmet polish! Helmet STAND! Little helmet for the helmet!'), (58, 1, 'say', 'No.'), (76, 0, 'say', 'Ya didn\'t let me finish.'), (104, 1, 'say', 'You\'d never finish.'), (134, 0, 'g', 'laugh', 24), (136, 0, 'say', 'He\'s FUNNY! Did you know he\'s funny?')], weight=1.5)
scene('small_weather', ['pearl', 'celi'], [
    (0, 0, 'look', 1), (2, 1, 'say', 'Your marble does snow? I do snow.'), (38, 0, 'say', 'It\'s not a marble. Watch. C\'mon, little fella...'), (80, 0, 'px', 'snowflake', 14), (84, 0, 'say', 'HA! Flurry!'), (106, 1, 'g', 'laugh', 24), (110, 1, 'say', 'That\'s ADORABLE. Watch this.'),
    (138, 1, 'px', 'snowflake', 40), (150, 0, 'g', 'shiver', 30), (154, 0, 'say', '...What do ya charge for that?')], weight=1.5)
scene('two_pearls', ['pearl', 'pearlq'], [
    (0, 0, 'look', 1), (2, 1, 'say', 'Pearl.'), (20, 0, 'say', 'Pearlman.'), (40, 1, 'say', 'I was named first, hon.'), (72, 0, 'say', 'I\'m the one with it on the cart.'), (108, 1, 'g', 'laugh', 24), (110, 1, 'say', 'Fine. What do you want for the "man"?')], weight=1.5)
scene('light_breaks', ['leo', 'tul', 'lightbringer'], [
    (0, 0, 'look', 1), (0, 1, 'look', 0), (2, 1, 'say', 'Say that again, Leo. I dare you.'), (4, 1, 'face', 'sneer', 40),
    (36, 0, 'say', 'Gladly. You\'re a coward and a - '), (38, 0, 'g', 'point', 30), (40, 1, 'g', 'aim', 120), (42, 0, 'g', 'block', 120),
    (50, 2, 'look', 0), (52, 2, 'pxat', 'flash{color:[1.0,0.95,0.7,1.0]}', 1, 0, 1.5, 0.4, 0), (52, 2, 'px', 'end_rod', 20),
    (54, 2, 'snd', 'minecraft:block.beacon.activate', 1.6), (56, 0, 'face', 'shock', 60), (56, 1, 'face', 'shock', 60),
    (60, 2, 'say', 'ENOUGH.'), (100, 2, 'say', 'The Light is tired of you both. Put. It. Down.'),
    (140, 0, 'say', 'He started it.'), (140, 1, 'say', 'He started it.'), (176, 2, 'say', 'And I am finishing it.'), (178, 2, 'g', 'bow', 20),
    (204, 0, 'look', 1), (204, 1, 'look', 0), (206, 1, 'g', 'shake', 16)], weight=1.2)

# ---- the everyone-partners' extras
scene('bender_stick', ['bender', 'any'], [
    (0, 0, 'prop', 'minecraft:stick', 220, 'hold', 0, 0.5, 0.62, 0.8, 'size:1'), (2, 0, 'go', 1, 1.1),
    (30, 0, 'say', '(Bender trots up with a stick - just {other}-sized)'), (32, 0, 'g', 'wag', 40), (34, 1, 'look', 0),
    (60, 0, 'give', 1, *H), (62, 0, 'g', 'playbow', 30), (64, 1, 'say', '@stick'), (66, 1, 'g', 'catch', 14),
    (110, 0, 'g', 'wag', 50)], weight=1.2)
scene('capshun_interview', ['capshun', 'any'], [
    (0, 0, 'go', 1, 1.6), (26, 0, 'look', 1), (28, 0, 'say', '[Mr. Capshun narrates: "{other}, in your own words. What\'s it like, following {you} around?"]'),
    (30, 0, 'g', 'point', 30), (60, 1, 'look', 0), (62, 1, 'say', '@interview'),
    (110, 0, 'g', 'scribble', 40), (112, 0, 'say', '[narrates: "Riveting stuff."]')], weight=1.2)

# ---- the Keeper of Bonds: its threads
scene('keeper_ties', ['keeper', 'any'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'Hold still, {other}. Your thread to {you} has come loose.'), (6, 1, 'look', 0),
    (30, 0, 'g', 'weave', 90), (34, 0, 'thread', 1, -1, 120, 'col:1'), (36, 0, 'px', 'end_rod', 8),
    (70, 0, 'say', '...There. Tied. Brighter than yesterday.'), (100, 1, 'say', '@pet'), (130, 0, 'g', 'spread', 40)], weight=1.3)
scene('keeper_knot', ['keeper', 'any', 'any'], [
    (0, 0, 'look', 1), (2, 0, 'say', 'You two. Hold out your hands.'), (6, 1, 'look', 0), (6, 2, 'look', 0),
    (30, 0, 'g', 'weave', 90), (34, 0, 'thread', 1, 2, 150, 'col:1'), (36, 0, 'thread', 2, 1, 150, 'col:2'), (40, 0, 'px', 'end_rod', 10),
    (70, 0, 'say', 'There. A double knot. You\'re stuck with each other now.'),
    (110, 1, 'look', 2), (110, 2, 'look', 1), (112, 1, 'say', '@hello'), (150, 2, 'g', 'laugh', 24)], weight=1.2)
scene('keeper_counts', ['keeper', 'any'], [
    (0, 0, 'g', 'spread', 60), (2, 0, 'say', '(the motes slow round the Keeper - and one of them glows {other}\'s colour)'), (6, 0, 'px', 'end_rod', 12),
    (40, 1, 'look', 0), (44, 0, 'look', 1), (46, 0, 'say', 'That one\'s yours, {other}. It\'s grown since you met {you}.'),
    (80, 1, 'say', '@hello'), (110, 0, 'g', 'weave', 50)], weight=1.1)
scene('keeper_bender', ['keeper', 'bender'], [
    (0, 1, 'circle', 0, 100), (2, 1, 'say', '(Bender chases a mote round and round the Keeper, tail going like mad)'), (4, 0, 'g', 'spread', 50),
    (60, 0, 'say', 'Yes, that one\'s yours. The brightest gold in the whole loom.'),
    (110, 0, 'look', 1), (112, 0, 'g', 'weave', 50), (114, 0, 'thread', 0, 1, 60, '1.0,0.8,0.4'),
    (116, 0, 'say', '(she ties a loose thread round his collar, in a little bow)'), (150, 1, 'g', 'sit', 60), (152, 1, 'say', '(Bender sits very straight. He is so proud.)')],
      weight=1.4)
scene('keeper_capshun', ['keeper', 'capshun'], [
    (0, 1, 'look', 0), (2, 1, 'say', '[Mr. Capshun narrates: "And at the end of every story, a loom - and every thread of it, a friend."]'),
    (40, 0, 'look', 1), (42, 0, 'say', 'You tell it well. I only weave it.'), (44, 0, 'g', 'weave', 50),
    (90, 1, 'say', '[narrates: "He tried to count the threads. He lost count. He started again, happily."]'), (92, 1, 'g', 'scribble', 40),
    (130, 0, 'say', 'Sixty-four. Sixty-five, now - counting me.'), (132, 0, 'g', 'spread', 40)], weight=1.4)
scene('keeper_emma', ['keeper', 'emma'], [
    (0, 1, 'look', 0), (2, 1, 'say', 'Keeper! Which one\'s mine? Which mote?'), (4, 1, 'g', 'hop', 12),
    (30, 0, 'say', 'The pink one. It never sits still.'), (32, 0, 'g', 'spread', 40), (34, 0, 'thread', 0, 1, 80, 'col:1'),
    (70, 1, 'face', 'happy', 50), (72, 1, 'say', 'It\'s just like me!'), (74, 1, 'g', 'spin', 20),
    (110, 0, 'say', 'Exactly like you.')], weight=1.2)
