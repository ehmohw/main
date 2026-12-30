"""6.5: THE NEW FOLLOWERS' DUOS AND TRIOS, done as everyone's are. The owner: "I don't think you added the duos/trios like you normally have (with an achievement and unique chatter)." 6.3 had them in the mod alone, with a line in chat. Now they're phase188's pairs and
phase100's trios: what they give each second side by side, how they meet, what they say to each other after, a card on the wall and an achievement. The mod keeps only their joint blow (life/Ensemble)."""
import phase100 as P100, phase125 as P125, phase188 as P188
O, REGEN = P188.O, P188.REGEN
NEWS = ('emerson', 'axel', 'gameboy', 'aristo', 'axiom', 'patch', 'allie', 'steve', 'vivi', 'fract', 'galax')
e = lambda x, t=3, a=0: f'effect give {O} minecraft:{x} {t} {a} true'
me = lambda x, t=3, a=0: f'effect give @s minecraft:{x} {t} {a} true'
foes = lambda x, a=0: f'effect give @e[{P188.FOE},distance=..8] minecraft:{x} 3 {a}'
OR = f'execute as {O} run {REGEN}'
PAIRS = {
    'n6_emma_axel': ('emma', 'axel', 'Falling for You', '#ff9ac8', 'Emma and King Axel - the petals and the leaves', [OR, e('speed'), REGEN, me('speed')],
        [('axel', 'I tidied the whole forest for you! It fell down again! That\'s what it DOES!'), ('emma', '(she\'s got a leaf in her hair) Leave it. I like it there.')],
        [('emma', 'Do you ever get tired of orange?', 'axel', 'Do you ever get tired of singing? ...See?'), ('axel', 'I was going to say something kingly. Then you looked at me.', 'emma', 'Say it anyway!'), ('emma', 'Race you to that tree!', 'axel', 'They\'re all my trees! I ALWAYS win! ...Wait, come back!')]),
    'n6_axel_axiom': ('axel', 'axiom', 'The King\'s Guard', '#c8925a', 'King Axel and Axiom - a very small king, and a very large guard', [e('resistance'), e('strength'), me('resistance'), me('strength')],
        [('axiom', 'KING LOCATED. TALLER THAN LAST TIME: BY ONE HAND.'), ('axel', 'You WAITED for me! All that time! Did you even sit down?'), ('axiom', 'NEGATIVE. YOU MIGHT HAVE COME BACK.')],
        [('axel', 'Did you know my grandfather?', 'axiom', 'AFFIRMATIVE. HE ALSO HID COOKIE CRUMBS IN MY LEG.'), ('axiom', 'THREAT TO KING: ONE WASP. RESOLVED.', 'axel', 'You knocked down a TREE!'), ('axel', 'Up! Up! Higher!', 'axiom', 'THIS IS THE ALTITUDE FOR KINGS.')]),
    'n6_emma_axiom': ('emma', 'axiom', 'Fresh Coat', '#8ab8f0', 'Emma and Axiom - she picked the blue', [e('resistance'), e('speed'), me('resistance'), me('speed')],
        [('emma', 'You\'re still BLUE! I did that bit! And that bit! That bit\'s a handprint.'), ('axiom', 'HANDPRINT: PRESERVED. I GO AROUND IT WHEN I WASH.')],
        [('emma', 'Does it tickle when I polish here?', 'axiom', 'I DO NOT KNOW THAT WORD. DO IT AGAIN.'), ('axiom', 'QUERY: MAY I HAVE A FLOWER ON THE OTHER SIDE.', 'emma', 'You can have TWELVE!')]),
    'n6_emerson_ava': ('emerson', 'ava', 'Home at Last', '#5ac8f0', 'King Emerson and Queen Ava - the long way round', [OR, e('resistance'), REGEN, me('resistance')],
        [('ava', 'You\'re late for supper.'), ('emerson', 'I know. I\'m so sorry. Is there any left?'), ('ava', 'I always made enough.')],
        [('emerson', 'You\'ve moved the good chair.', 'ava', 'I moved it closer to the door, dear. I sat in it a great deal.'), ('ava', 'That beard.', 'emerson', 'I can shave it.'), ('emerson', 'I counted the days with stones. I ran out of stones.', 'ava', 'Then stop counting, and hold my hand.')]),
    'n6_emerson_emma': ('emerson', 'emma', 'Checked Every Door', '#7ad0e8', 'King Emerson and Emma - she looked for him', [e('resistance'), OR, me('resistance'), REGEN],
        [('emma', 'Dad? ...DAD!'), ('emerson', 'There she is. There\'s my girl. Look how you\'ve GROWN.')],
        [('emma', 'I learned to do your whistle! Listen!', 'emerson', '...That\'s it. That\'s it exactly. Do it again.'), ('emerson', 'Is that axe as heavy as it looks?', 'emma', 'It\'s made of LIGHT, Dad. That\'s the joke.'), ('emma', 'Are you staying?', 'emerson', 'Until you\'re sick of me. And then a bit.')]),
    'n6_emerson_pearlq': ('emerson', 'pearlq', 'Two Crowns', '#b8e0f0', 'King Emerson and Queen Pearl - family, and it shows', [e('resistance'), e('luck'), me('resistance'), me('luck')],
        [('pearlq', 'So. You remembered where we live.'), ('emerson', 'Good to see you too, Pearl.')],
        [('pearlq', 'You still owe me a game of chess.', 'emerson', 'You were about to lose.'), ('emerson', 'Thank you. For watching over them.', 'pearlq', 'Don\'t you dare make me cry in this gown.')]),
    'n6_aristo_demo': ('aristo', 'demo', 'Unfinished Business', '#9a6ae0', 'Aristocratus and Democratus - brothers', [e('strength', 3, 1), me('strength', 3, 1)],
        [('demo', '...You.'), ('aristo', 'Me. You\'ve got taller. Or your collar has.')],
        [('aristo', 'Father would have hated this.', 'demo', 'Father hated everything. It was his one consistent policy.'), ('demo', 'Do not touch the scythe.', 'aristo', 'I wasn\'t going to. I was going to say that it\'s crooked.'), ('aristo', 'I kept your room, you know.', 'demo', 'You kept your wine in it.')]),
    'n6_aristo_cecil': ('aristo', 'cecil', 'The First Laugh', '#8a86f0', 'Aristocratus and Cecil - he laughed first', [e('luck'), e('speed'), me('luck'), me('speed')],
        [('cecil', 'I know that laugh! That\'s the first laugh I ever got!'), ('aristo', 'It was a very good fall. I\'d been so bored for so many years.')],
        [('aristo', 'Do the one with the bucket.', 'cecil', 'There ISN\'T one with a... oh, now there is.'), ('cecil', 'What do you call a prince with nothing to do?', 'aristo', 'Me. Go on, what\'s the joke?')]),
    'n6_gameboy_gem': ('gameboy', 'gem', 'Drawn Together', '#b8cc4a', 'The GameBoy and the Gem of Creativity - it draws the levels', [e('haste'), e('speed'), me('haste'), me('speed')],
        [('gameboy', 'NEW LEVEL FOUND! WHO MADE THIS?!'), ('gem', '(it points at itself, very shyly: >///<)')],
        [('gem', '(it draws a door in the air. It draws a key, a long way off. >:3)', 'gameboy', 'THAT IS EXCELLENT DESIGN! THAT IS ALSO MEAN!'), ('gameboy', 'I ONLY HAVE FOUR GREENS!', 'gem', '(it colors one in. Then there are five. ^o^)')]),
    'n6_gameboy_glitch': ('gameboy', 'glitch', 'Two Players', '#5ae0a0', 'The GameBoy and the Glitch - it isn\'t a bug, it\'s a friend', [e('speed', 3, 1), me('speed', 3, 1)],
        [('gameboy', 'ERROR! ERROR! ...HI, ERROR!'), ('glitch', 'h-h-hi. most games put me o-o-out.'), ('gameboy', 'PLAYER 2 HAS JOINED!')],
        [('glitch', 'i walked through the w-w-wall again', 'gameboy', 'SECRET AREA! TEACH ME!'), ('gameboy', 'DO YOU HAVE A HIGH SCORE?', 'glitch', 'it says my name is a c-c-comma')]),
    'n6_gameboy_steve': ('gameboy', 'steve', 'Block by Block', '#9ac05a', 'The GameBoy and Steve - different squares', [e('haste', 3, 1), me('haste', 3, 1)],
        [('gameboy', 'YOU ARE MADE OF SQUARES! I AM MADE OF SQUARES!'), ('steve', 'nice')],
        [('steve', 'whats your render distance', 'gameboy', 'ONE SCREEN!'), ('gameboy', 'DO YOU HAVE LIVES?', 'steve', 'yeah. i drop all my stuff tho')]),
    'n6_patch_chaos': ('patch', 'chaos', 'Kept for Once', '#d08af0', 'Patch and the Gem of Chaos - the one thing it ever put back', [e('resistance'), e('luck'), me('resistance'), me('luck')],
        [('patch', 'It\'s YOU! You broke all my bits! THANK you!'), ('chaos', '(it turns away. It turns back. It has saved you a piece.)')],
        [('patch', 'Break me again! Do it in the shape of a DUCK!', 'chaos', '(it considers the duck)'), ('chaos', '(it straightens one of the seams, when it thinks that nobody\'s looking)', 'patch', 'I SAW that!')]),
    'n6_patch_kettle': ('patch', 'kettle', 'Odds and Ends', '#e8b06a', 'Patch and Kettle - somebody\'s got a spout', [e('luck'), OR, me('luck'), REGEN],
        [('kettle', 'You\'ve got a TEAPOT in you! I\'m a KETTLE! We\'re COUSINS!'), ('patch', 'COUSINS! Do you want my spoon?!')],
        [('kettle', 'Let\'s play tea party! I\'ll be the tea!', 'patch', 'I\'ll be the cups! ALL of them!'), ('patch', 'If you get a dent, I know a gold guy! It\'s me!', 'kettle', 'I want a dent! Can it be a STAR?')]),
    'n6_allie_steve': ('allie', 'steve', 'Hero and Helper', '#ff8ad8', 'Allie Avenger and Steve - he builds what she lands on', [e('haste'), e('jump_boost'), me('haste'), me('jump_boost')],
        [('allie', 'Citizen! Are you in PERIL?!'), ('steve', 'no'), ('allie', 'You\'re so BRAVE!')],
        [('allie', 'Catch me!', 'steve', '(he puts down a bucket of water)'), ('steve', 'made you a hay bale', 'allie', 'It\'s my own LANDING PAD! It\'s got my NAME on it! It\'s got straw on it!')]),
    'n6_allie_zib': ('allie', 'zib', 'Hats and Capes', '#8ae05a', 'Allie Avenger and Zib - truth, justice, and take us to your leader', [e('speed'), e('jump_boost'), me('speed'), me('jump_boost')],
        [('allie', 'An ALIEN! A GOOD alien! It\'s a CROSSOVER!'), ('zib', 'Zib like loud pink one!')],
        [('zib', 'Why hero wear underpants outside?', 'allie', 'They\'re SHORTS! It\'s a SKORT!'), ('allie', 'Does your planet need a hero?', 'zib', 'Zib planet need dentist!')]),
    'n6_steve_axiom': ('steve', 'axiom', 'Down to Bedrock', '#5ab0d0', 'Steve and Axiom - neither of them says much, and there\'s a very big hole', [e('haste', 3, 1), e('resistance'), me('haste', 3, 1), me('resistance')],
        [('steve', '(he looks up at Axiom. He looks at his pickaxe. He puts it away)'), ('axiom', 'YOU ALSO DIG. I RESPECT THIS.')],
        [('axiom', 'DIAMONDS: TWELVE BLOCKS LEFT.', 'steve', 'marry me'), ('steve', 'never dig straight down', 'axiom', 'WHY. IT IS THE SHORTEST WAY.')]),
    'n6_axiom_kw': ('axiom', 'kw', 'High Voltage', '#ffe84a', 'Axiom and KillerWatt - he conducts', [e('strength'), me('strength'), foes('slowness')],
        [('kw', 'All that metal. Standing so very straight. Doesn\'t it ever ache to be good?'), ('axiom', 'STORM DETECTED. STORM MAY STAND BEHIND ME. NOT ON ME.')],
        [('kw', 'I could stop your heart, you know. It\'s only a stone.', 'axiom', 'YOU COULD. THEN WHO WOULD CARRY YOU.'), ('axiom', 'CHARGE AT ONE HUNDRED PERCENT. THANK YOU.', 'kw', '...I was trying to hurt you.')]),
    # Vivienne: she thinks that Emma's her rival. Emma thinks that they're friends
    'n7_fract_chaos': ('fract', 'chaos', 'Broken on Purpose', '#c8a8ff', 'Fractured Light and the Gem of Chaos - it never said sorry. It made it wings', [e('night_vision'), e('resistance'), me('night_vision'), REGEN],
        [('chaos', '(it goes all round it, slowly, looking at the breaks. It did those)'), ('fract', '(it holds quite still, and lets it look)')],
        [('fract', '(it throws a rainbow over it)', 'chaos', '(it pretends that it hasn\'t seen)'), ('chaos', '(it nudges one of the panes, a hair to the left)', 'fract', '(that\'s better. It chimes)')]),
    'n7_fract_light': ('fract', 'lightbringer', 'Before the Lamp', '#fff0b8', 'Fractured Light and the Lightbringer - one\'s got light to spare, and the other knows where to put it', [e('regeneration'), REGEN, me('resistance'), foes('weakness')],
        [('lightbringer', 'Ah. I have not seen that color since the first morning.'), ('fract', '(it opens, all the way, and the whole hill lights up)')],
        [('lightbringer', 'You are not less for being broken. You go further.', 'fract', '(it\'s got no answer, in seven colors)'), ('fract', '(it shows them its black panes)', 'lightbringer', 'Yes. Those, too.')]),
    'n7_galax_gem': ('galax', 'gem', 'Crayon and Comet', '#ff9ad4', 'Galax-Wee and the Gem of Creativity - it drew that. It\'s never been so proud of a drawing', [e('speed'), e('luck'), OR, me('luck')],
        [('galax', 'BA! BA BA! (it\'s HER! It\'s IT! It\'s its GEM!)'), ('gem', '<3 <3 <3 :D')],
        [('gem', '(it draws a cookie) :3', 'galax', 'NUM! ...Ptoo. (paper)'), ('galax', 'Goo! (it\'s drawn it a picture)', 'gem', 'T_T <3')]),
    'n7_galax_light': ('galax', 'lightbringer', 'Under a Wing', '#ffe9a0', 'Galax-Wee and the Lightbringer - bedtime\'s at eight. That\'s eight in the evening, of the whole universe', [e('regeneration'), e('slow_falling'), REGEN],
        [('lightbringer', 'Come here, little one. You have jam on your spiral.'), ('galax', 'Nnn! ...Goo. (all right)')],
        [('galax', 'Ba? (up?)', 'lightbringer', 'Up, then. Mind the halo.'), ('lightbringer', 'I have seen a great many of you begin. None of them ever called me "Ba."', 'galax', 'Ba!')]),
    'n7_fract_galax': ('fract', 'galax', 'Night Sky', '#b8b0ff', 'Fractured Light and Galax-Wee - one\'s the oldest light there is, and one\'s the newest', [e('speed'), e('night_vision'), OR, me('luck')],
        [('galax', 'OOOOOH. (pretty! PRETTY!)'), ('fract', '(it lowers a wing. Galax-Wee slides down it)')],
        [('galax', 'WEE! (again!)', 'fract', '(the other wing)'), ('fract', '(it\'s made a small sky, on the ground)', 'galax', 'Ba! (that\'s its STREET!)')]),
    'n7_galax_kettle': ('galax', 'kettle', 'Two Small Things', '#ffb0a0', 'Galax-Wee and Kettle - somebody ought to be watching them', [e('jump_boost'), e('speed'), OR, me('jump_boost')],
        [('kettle', 'It\'s a BABY! I\'m the BIG one! I\'ve never been the BIG one!'), ('galax', 'BA!')],
        [('kettle', 'Say "Kettle"! Ket-tle!', 'galax', 'Buh-buh!'), ('galax', 'WEEE! (it\'s in the teapot)', 'kettle', 'That\'s MY lid!')]),
    'n6_vivi_emma': ('vivi', 'emma', 'Best Frenemies', '#ff7ab8', 'Vivienne Vault and Emma - a rivalry that only one of them has noticed', [e('luck'), e('speed'), OR, me('luck'), REGEN],
        [('vivi', 'So. We meet at last. My RIVAL.'), ('emma', 'Hi! Oh, I love your hat! Do you want to be friends?'), ('vivi', '...That isn\'t what a rival is.')],
        [('emma', 'I made you a bracelet!', 'vivi', 'What\'s it worth? ...What do you mean, NOTHING? ...Give it here.'), ('vivi', 'I have MORE than you now. I have more than ANYONE.', 'emma', 'That\'s great! Do you want half my sandwich?'), ('emma', 'You\'re wearing the bracelet!', 'vivi', 'It\'s EVIDENCE.'), ('vivi', 'Doesn\'t it ever make you ANGRY? Being this... this NICE?', 'emma', 'Sometimes! Then I chop something. Want to chop something?')]),
    'n6_vivi_axiom': ('vivi', 'axiom', 'Not for Sale', '#e0a040', 'Vivienne Vault and Axiom - she\'s made nine offers', [e('strength'), e('resistance'), me('strength'), me('resistance')],
        [('vivi', 'Look at the SIZE of him. Everybody, stop. How much?'), ('axiom', 'I AM A GUARDIAN. I AM NOT A PRODUCT.'), ('vivi', 'Darling, everything\'s a product. ...That wasn\'t a no.')],
        [('vivi', 'Ten thousand.', 'axiom', 'NO.'), ('axiom', 'YOUR SPRING IS LOOSE. SHALL I TIGHTEN IT.', 'vivi', 'Don\'t you... oh. Oh, that\'s MUCH better. Don\'t tell anyone.'), ('vivi', 'My machines do as they\'re told.', 'axiom', 'DO THEY STAY WHEN THEY ARE NOT.')]),
    'n6_vivi_aristo': ('vivi', 'aristo', 'Old Money, New Money', '#b06a9a', 'Vivienne Vault and Aristocratus - he was born with it', [e('luck', 3, 1), me('luck', 3, 1), foes('weakness')],
        [('aristo', 'One doesn\'t talk about money, my dear.'), ('vivi', 'One doesn\'t have to, when one\'s never been without it. MY DEAR.')],
        [('aristo', 'I\'ve never carried a coin in my life.', 'vivi', 'I\'ve never put one down.'), ('vivi', 'What did you DO, exactly, to get all that?', 'aristo', 'I was very careful about who my father was.')]),
    'n6_vivi_steve': ('vivi', 'steve', 'Free Market', '#d8b05a', 'Vivienne Vault and Steve - he gives it away', [e('haste'), e('luck'), me('haste'), me('luck')],
        [('steve', '(he drops a diamond at her feet, and crouches twice)'), ('vivi', 'What\'s the catch. What\'s the CATCH? ...Why\'s he JUMPING?')],
        [('vivi', 'You\'ve got nine chests of cobblestone. What\'s it FOR?', 'steve', 'later'), ('steve', 'free diamonds', 'vivi', 'You\'ll RUIN me. Say that again quietly.')]),
}
TRIOS = {
    'n6t_autumn': ('The Autumn Court', '#f0902a', ('emma', 'axel', 'axiom'), 'The Autumn Court', 'Walk with Emma, King Axel and Axiom at once'),
    'n6t_supper': ('All Home for Supper', '#5ac8f0', ('emerson', 'ava', 'emma'), 'All Home for Supper', 'Walk with King Emerson, Queen Ava and Emma at once'),
    'n6t_score': ('High Score', '#b8cc4a', ('gameboy', 'gem', 'glitch'), 'High Score', 'Walk with the GameBoy, the Gem of Creativity and the Glitch at once'),
    'n6t_olddays': ('The Old Days', '#9a6ae0', ('aristo', 'demo', 'cecil'), 'The Old Days', 'Walk with Aristocratus, Democratus and Cecil at once'),
    'n6t_fixit': ('The Fix-It Crew', '#3ac0c0', ('steve', 'allie', 'patch'), 'The Fix-It Crew', 'Walk with Steve, Allie Avenger and Patch at once'),
    'n6t_takeover': ('Hostile Takeover', '#e0a040', ('vivi', 'emma', 'axiom'), 'Hostile Takeover', 'Walk with Vivienne Vault, Emma and Axiom at once'),
}
TALK = {
    'n6t_autumn': [('axel', 'My two favorite people! One of them\'s a FORTRESS!', 'axiom', 'I AM HONORED TO BE A PEOPLE.'), ('emma', 'Can we ride him? Both of us?', 'axel', 'I\'m the king! I decree it! ...Is that all right, Axiom?')],
    'n6t_supper': [('ava', 'Everyone\'s here. I keep counting.', 'emerson', 'Count again. I like hearing it.'), ('emma', 'Dad, Mom\'s crying.', 'ava', 'It\'s the onions, honey.'), ('emerson', 'What did I miss?', 'emma', 'Sit down. It\'s going to take a WHILE.')],
    'n6t_score': [('gameboy', 'THREE PLAYERS! I ONLY HAVE ONE CABLE!', 'glitch', 'i can be the c-c-cable'), ('gem', '(it draws a trophy. It draws three handles on it. \\o/)', 'gameboy', 'WE ALL WIN! NEW RECORD!')],
    'n6t_olddays': [('cecil', 'A king with no crown, a prince with no job, and ME! It\'s a joke already!', 'demo', 'I am surrounded.'), ('aristo', 'We used to eat supper like this.', 'demo', 'In silence.')],
    'n6t_fixit': [('allie', 'I\'ll BREAK it! Patch will mend it! Steve will... Steve?', 'steve', 'already built a new one'), ('patch', 'Best crew EVER! Nobody throw anything out!', 'allie', 'I threw a wall out! By ACCIDENT!')],
    'n6t_takeover': [('vivi', 'With HER smile and HIS cannons, I could own the MOON.', 'emma', 'We could just go and visit it?'), ('axiom', 'PLAN: UNCLEAR. COMPANY: ACCEPTABLE.', 'vivi', 'That\'s going on the brochure.')],
}
GIFTS = {'n6t_autumn': (('strength', 'resistance'), 1), 'n6t_supper': (('resistance', 'luck'), 1), 'n6t_score': (('speed', 'haste'), 0), 'n6t_olddays': (('strength', 'luck'), 0), 'n6t_fixit': (('haste', 'jump_boost'), 1), 'n6t_takeover': (('luck', 'strength', 'resistance'), 0)}
SAMPLE = {'emerson': 'kings_signet', 'axel': 'maple_signet', 'gameboy': 'pocket_cartridge', 'aristo': 'heirs_goblet', 'axiom': 'guardian_key', 'patch': 'golden_seam', 'allie': 'hero_beeper', 'steve': 'grass_block_steve', 'vivi': 'worn_penny', 'fract': 'broken_beam', 'galax': 'tiny_orrery'}


def apply():
    """(gen_dp, as the phases are read in: after phase301)"""
    who = {w for a in PAIRS.values() for w in a[:2]} | {w for t in TRIOS.values() for w in t[2]}
    for w in sorted(who):
        if w not in P125.WHO and w in P100.WHO: continue
        r = P125.WHO[w]; P100.WHO.setdefault(w, (r[3], r[4])); nm = P188.VNAME.setdefault(w, r[0][:1].upper() + r[0][1:]); P100.VOICE.setdefault(nm, (r[2], '#e8e4f0'))
    new = lambda *ws: next((w for w in ws if w in SAMPLE), None)
    P188.PAIRS.update(PAIRS); P188.ICON.update({k: 'bm:' + SAMPLE[new(*p[:2])] for k, p in PAIRS.items()}); P188.ICON.update({k: 'bm:' + SAMPLE[new(*t[2])] for k, t in TRIOS.items()})
    P100.TRIOS.update(TRIOS); P188.TRIOS.update(TRIOS); N = lambda w: P188.VNAME.get(w) or P125.WHO[w][0]
    P100.BANTER.update({k: [(N(a), x, N(b), y) for a, x, b, y in v] for k, v in TALK.items()})


def finish(G):
    """their trios' gifts, and their achievements"""
    from phase188 import T
    mine = lambda k: f'@e[type=minecraft:{P100.WHO[k][0]},tag={P100.WHO[k][1]},distance=..24]'
    for k, (nm, col, mem, at, desc) in TRIOS.items():
        fx, regen = GIFTS[k]; each = lambda cmd: [f'execute as {mine(m)} if function bm:p100/is_mine run {cmd}' for m in mem]
        G.fn(f'p100/{k}', ([REGEN] if regen else []) + [me(x) for x in fx] + [l for x in fx[:2] for l in each(me(x))] + (each(REGEN) if regen else []) + ['function bm:p100/banter_tick'])
        G.wjson(f'bm/advancement/story/trio_{k}.json', {'parent': 'bm:story/root', 'criteria': {'done': {'trigger': 'minecraft:impossible'}}, 'display': {'icon': {'id': 'minecraft:totem_of_undying', 'components': {'minecraft:item_model': P188.ICON[k]}}, 'title': T(at, 'yellow'), 'description': T(desc, 'gray'), 'frame': 'goal', 'show_toast': True, 'announce_to_chat': True, 'hidden': True}})
    return len(PAIRS), len(TRIOS)
