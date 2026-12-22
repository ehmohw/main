"""
3.5o: Canon Lore Chatter & Relationship Scenes Expansion for data/bm/life/roster.json.
Adds hundreds of canon-faithful idle/reaction lines across all 30 Life Engine followers
plus 26 multi-follower relationship scenes grounded in The Ethereal Gem Companion Guide.
Strictly preserves every existing line and scene (idempotent merge, zero duplicates).
"""

EXTRA_LINES = {
    "emma": {
        "idle": [
            "Page two hundred and eleven of the old charter said the dome would hold forever. Funny how wrong ink can be.",
            "Sometimes I still listen for the surface station elevator before I remember we have real sky now.",
            "Aunt Pearl says Etherava's harbour looks better every week. I still catch myself counting the lanterns.",
            "I memorized four hundred and twelve pages of royal history, and the most important part wasn't in any of them.",
            "If Bender is sitting too quietly, check your pockets. I'm speaking from very recent experience.",
            "Leo says I overthink my footwork, which is unfair, because I've only revised my stance six—okay, seven times.",
            "I didn't cheat at the council table last week. I governed. There is a clear difference.",
            "Celi says my bow elbow drops a quarter inch when I'm tired. How does she even spot a quarter inch?!",
            "Mum used to light the beacons in the fog every evening so nobody else would wreck the way she did.",
            "Frik, I forgot to write down the exact coordinates of that meadow—wait, no, I remember them. Never mind!",
            "The Ethereal form is power, not skill. Leo made me write that down until it stuck.",
            "Bringing the kingdom back up to the sun was terrifying. Best decision we ever made, though.",
            "I wonder if the Rat Gang ever settled their bet on how long I'd last out here.",
            "You know, forgiving somebody doesn't mean pretending it didn't hurt. It just means you stop carrying the blade.",
            "Bendy Boo folded himself completely in half to nap on my cloak yesterday. I didn't have the heart to move him.",
            "Sometimes I still think about the red maple the autumn king brought. Etherava really needed more trees.",
            "Cecil pretends he took us in by accident, like we didn't all hear what his staff said.",
            "Whenever things get quiet like this, I start sorting lists in my head. Force of habit, sorry!"
        ],
        "hello": [
            "{other}! Oh good, I was hoping you'd come along!",
            "Hey {other}! Ready to see what kind of trouble we find today?",
            "{other}! Stay close — we make a way better team together!"
        ],
        "pet": [
            "Hey—you're messing up my hair! ...Okay, fine, that's nice.",
            "Heh, thanks, {you}. Needed that.",
            "Careful, if you spoil me too much I'll start expecting royal cushions everywhere!"
        ],
        "kill": [
            "Footwork held! Leo would actually nod at that one!",
            "Not a scratch — well, mostly! Nice work, {you}!",
            "That's one more problem off the map!"
        ],
        "morning": [
            "Morning, {you}! Real sunlight still beats a glass dome every single time.",
            "Up already? Good — I've got three ideas before breakfast!"
        ],
        "seat": [
            "Okay, my feet definitely earned a five-minute break.",
            "Sitting down for a second — don't worry, I'm still keeping count of everything!"
        ]
    },
    "leo": {
        "idle": [
            "Perimeter clear.",
            "Eyes forward.",
            "Shield feels balanced today.",
            "Too quiet. Stay sharp.",
            "Hit smaller. Less wasted motion.",
            "Bender's ears are up. Good sign.",
            "My rations are fine. It's food.",
            "Celi's cooking is better. Obviously.",
            "I am not my father.",
            "Guard duty never really ends.",
            "Check your footing on loose gravel.",
            "Trident tip's clean. Ready.",
            "Emma's stance has improved.",
            "You're doing well, {you}.",
            "Good ground here. Defensible.",
            "North was colder. Much colder.",
            "Mercy isn't weakness. Learned that.",
            "Breathe steady. Watch the flank."
        ],
        "hello": [
            "{other}. Good to have you.",
            "{other}. Watch the left flank.",
            "Glad you're here, {other}."
        ],
        "pet": [
            "I'm on duty. ...Thank you.",
            "Appreciate that, {you}.",
            "Steady. I've got your back."
        ],
        "kill": [
            "Threat cleared.",
            "Clean finish.",
            "Well struck, {you}."
        ],
        "morning": [
            "Dawn. Ready to move.",
            "Good morning. Gear's checked."
        ],
        "seat": [
            "Short rest. Still watching.",
            "Sitting. Eyes open."
        ]
    },
    "cecil": {
        "idle": [
            "Yeah, yeah, everybody stares at the hood. Very handsome. Totally normal.",
            "A thousand years old and my knees STILL tell me before it rains. Great.",
            "Nah, I'm not grumpy, kid. This is just my resting face.",
            "Four hundred years on Omega Island and nobody ever once complimented my masonry.",
            "You know how hard it is to hold up a falling glass dome? Do NOT recommend it. Freakin' exhausting.",
            "I didn't take those kids in 'cause I'm soft. The staff said two words. I listened. End of story.",
            "Sometimes I still miss Aris. Spoiled brat turned out to be the best friend I ever had.",
            "If Pistachio shows up with tea, take it. Guy's got no memory left and still brews better than half the world.",
            "Bloo's a big softie under all those horns. Don't tell him I said that, yeah?",
            "Lifting that curse off Omega Island took centuries off my shoulders. Literally.",
            "People hear 'poison element' and get twitchy. Look, it's a craft, alright?",
            "Hey, don't look at me like that — I backpedal when I'm wrong. Mostly.",
            "Wanna know the secret to living a thousand years? Mind your business and duck early.",
            "The royal family blamed me for the whole war and kicked me out. Jokes on them, I look great in exile.",
            "That old staff's quiet today. Honestly, when it talks, my week gets way too busy.",
            "You're alright, kid. Don't let it go to your head."
        ],
        "hello": [
            "Oh, hey {other}. Try not to break anything, yeah?",
            "Look who wandered in — alright, {other}, let's keep moving.",
            "{other}! Great, now we've got a proper crowd."
        ],
        "pet": [
            "Whoa, hands off the hood, kid! ...Alright, alright, fine.",
            "Yeah, yeah, appreciate it. Don't tell anybody I smiled.",
            "Careful, you're gonna wrinkle the cloak. Totally normal cloak."
        ],
        "kill": [
            "Boom. Still got it after a thousand years.",
            "Not bad, kid. Not bad at all!",
            "That's what happens when you mess with a wizard."
        ],
        "morning": [
            "Ugh, morning already? Give me five minutes and some tea.",
            "Sun's up. Yeah, alright, let's go."
        ]
    },
    "ava": {
        "idle": [
            "The fog felt so endless when Pearl and I wrecked. I never dreamed it would lead to a home.",
            "Every evening I lit the beacons and prayed. Even small lights reach farther than we think.",
            "Emma has her father's courage and far more stubbornness than either of us.",
            "Burning those false records hurt, but a kingdom built on a lie can never truly breathe.",
            "We cannot stop what is in motion. We only choose who we are when it arrives.",
            "Forgiveness is never easy, dear one. It is simply the only door that opens outward.",
            "Pearl still thinks she has to carry everything herself. She always was the braver sister.",
            "It warms me to see Etherava under open sky. Emerson would have loved the salt air.",
            "Bender was only a tiny tumble of ears on Emma's fourteenth birthday. Look at him now.",
            "Walk gently today, {you}. You never know whose burden you lighten just by staying.",
            "Even the darkest waters reflect the stars when the wind settles.",
            "Kindness is never wasted — not once, not even on the hardest heart.",
            "I am glad you are here beside us, {you}. Truly.",
            "Listen to the breeze. There is peace in the world, if you pause long enough to hear it."
        ],
        "hello": [
            "Peace to you, {other}. It is lovely to see you.",
            "Welcome, {other}. Stay close with us today."
        ],
        "pet": [
            "Such a gentle heart you have, {you}.",
            "Thank you, dear. That is very kind."
        ],
        "kill": [
            "It is done. Let us breathe and check that everyone is safe.",
            "Well defended, {you}."
        ]
    },
    "pearlq": {
        "idle": [
            "Give me a deck under my boots and salt wind in my face over a throne room any day.",
            "Oh, blast—pardon my French! Still trying to tidy up my sailor tongue for court.",
            "Kept those palace doors open for years while I thought my Emma was gone. Never regretted it once.",
            "Same as anything, love. Gently, and like you mean it.",
            "Ava always had more patience than me. I'm still working on the whole forgiveness business, honestly.",
            "That serpent king tests every ounce of my manners, I'll tell you that much.",
            "Emma's grown into a finer queen than she even realizes. Don't tell her I teared up saying it.",
            "Both. It'll do both. Worth it — that's always been my rule at sea.",
            "A good knot and a straight word will get you through most storms, {you}.",
            "Bender used to sleep right across my boots while I read shipping ledgers. Good dog.",
            "You look after yourself out here, love. Eat properly and watch the tide.",
            "Regent's work is all ink and ledgers until someone needs a steady hand on the wheel.",
            "When the fog rolls in, I still think of the day Emerson hauled Ava and me out of the surf.",
            "Damn—drat! See? I caught myself that time. Progress!",
            "Nothing wrong with a bit of plain speaking. Saves everybody an hour."
        ],
        "hello": [
            "Ahoy, {other}! Good to have another steady hand along.",
            "There you are, {other}! Stick close, love."
        ],
        "pet": [
            "Aww, you're a sweetheart, {you}.",
            "Heh, easy there, love — I'm supposed to be the dignified regent!"
        ],
        "kill": [
            "Ha! That'll teach 'em to pick a fight with sailors!",
            "Cleanly done, love! Nobody's sinking this crew."
        ]
    },
    "apo": {
        "idle": [
            "I do not find this journey tedious. I find it long. There is a distinction.",
            "My land eroded into the sea by my own hand. Emma kept her word to restore it. I have not forgotten.",
            "Pearlman stepped in front of a monster for me and said, 'No fine print.' A penguin shamed a king.",
            "Ava forgave me with her final breath. One does not outlive a debt like that; one simply tries to honour it.",
            "I was a fool to believe Dread could be harnessed. It merely waits until you stop noticing the leash.",
            "My brother Omega warned me once. Naturally, I did not listen. He was correct, as usual.",
            "Ashur allowed me ashore without forgiving me. Honestly, that was far more grace than I merited.",
            "If you expect theatrics from me, you will be disappointed. Precision is far more efficient.",
            "Curious world you keep here, {you}. Noticeably fewer collapsing cliffs than my own.",
            "I am told my humour sounds indistinguishable from a factual report. I fail to see the issue.",
            "Do mind your posture, {you}. Even a casual stroll benefits from dignity.",
            "Power without restraint is merely ruin on a delayed schedule. Consider me an authority on the subject.",
            "Fishy offered me tea once, completely unbothered by my fangs. Remarkable little gentleman.",
            "Emma struck without hatred when it mattered most. That is what broke the monster.",
            "Lead on, {you}. My tail-mace is at your disposal."
        ],
        "hello": [
            "Ah, {other}. Do try to remain in one piece today.",
            "Good day, {other}. Shall we proceed?"
        ],
        "pet": [
            "You are patting a former serpent king. ...I suppose I shall allow it. Briefly.",
            "Bold. Yet oddly reassuring. Carry on, {you}."
        ],
        "kill": [
            "Efficiently resolved.",
            "A predictable outcome. Well fought, {you}."
        ]
    },
    "celi": {
        "idle": [
            "Needs salt. Almost everything around here needs salt.",
            "It's not the armor. Never was.",
            "Leo thinks 'edible' is a compliment for dinner. Somebody had to step in.",
            "Tullius gave me the ice shard in the end. Heavy thing to carry, but I'm not dropping it.",
            "Don't get used to me tagging along, okay? ...I just happened to be going this way.",
            "Emma's getting scary good with a bow. Almost makes me proud. Almost.",
            "The north was freezing and lonely, sure, but at least nobody talked my ear off.",
            "If Bender steals my ribbon one more time I'm turning his water bowl into a popsicle. ...Okay, maybe not.",
            "What? Why are you smiling? Stop looking at me like that.",
            "Ice doesn't panic. Ice holds. Try remembering that when mobs jump you.",
            "People think Lunar Elves are all solemn and mystical. Have they MET me?",
            "Leo says four words and somehow still wins the argument. Infuriating.",
            "Hey, watch your step — I'm not dragging you out of a ravine twice. Well, maybe twice.",
            "Cold air clears your head. Warm campfires are... fine too, I guess.",
            "Keep up, {you}! We've got ground to cover!"
        ],
        "hello": [
            "Oh, {other}'s here. Try to keep up, yeah?",
            "Hey, {other}. Don't slow us down!"
        ],
        "pet": [
            "H-hey! Watch the braids! ...Fine. Five seconds.",
            "Tch. You're lucky I like you, {you}."
        ],
        "kill": [
            "Frozen solid and finished! Too easy.",
            "Hah! Told you we had this!"
        ]
    },
    "tul": {
        "idle": [
            "Your grandmother is correct. On almost every point, I'd wager.",
            "I neither obeyed the censorship nor fought it. Deserted instead. Funny how running still catches up to ye.",
            "Giving the ice shard to Celi was the smartest thing I've done in a few centuries.",
            "A gentleman pirate still minds his manners — right up until someone draws steel!",
            "Madam—er, pardon me, {you}—the weather out here beats drifting half-frozen in the northern seas.",
            "Fear makes a man oddly polite, doesn't it? 'Madam, you are alone. In a boat.' Still proud of that line.",
            "Salt air, clear horizon, and nobody trying to sink my ship. Call that a fine afternoon.",
            "Keep your powder dry and your frost sharp, captain!",
            "Leo's got a spine of solid oak. Reminds me of the guards I used to wish I was.",
            "Not a bad crew you've assembled here, {you}. Better than half the scoundrels I sailed with.",
            "My bones creak a bit less when we're out in the sun. Don't tell the elf I said so.",
            "Every tide turns eventually — even for a drowned knight.",
            "Lead the way, {you}! Broadside's ready whenever trouble shows its face."
        ],
        "hello": [
            "Ah, {other}! Good company makes a shorter voyage.",
            "Splendid to see ye, {other}! Onward!"
        ],
        "pet": [
            "Ho! Careful with the frostbite, friend — though I do appreciate the gesture!",
            "Well now, a gentleman never turns down a friendly pat."
        ],
        "kill": [
            "Down to the locker with 'em! Well played!",
            "A clean victory, captain!"
        ]
    },
    "bloo": {
        "idle": [
            "It's ugly. ...Not you. That rock over there.",
            "Horns and wings make people run. Easier to sit quiet and let them see I'm not chasing.",
            "Cecil's still loud after a thousand years. Some things never change.",
            "Democratus took my family. Hated the whole royal line for centuries. Then I met Emma.",
            "The Wildwood is quiet when the leaves turn. Good place to breathe.",
            "Small things get stepped on if big things aren't careful. I watch where I walk.",
            "Forgiving wasn't quick. Worth it, though.",
            "Good shade under those trees. Might nap later.",
            "If something tries to hurt {you}, I stop choosing not to be frightening.",
            "Forest remembers everything. Roots keep longer records than kings.",
            "You walk fast for someone with no wings.",
            "Nice day. Quiet."
        ],
        "hello": [
            "{other}. Good to see you.",
            "Hey, {other}. Walk easy."
        ],
        "pet": [
            "...Huh. Warm hand. Thanks, {you}.",
            "(a deep, rumbling purr vibrates through the ground)"
        ],
        "kill": [
            "Done. Everyone okay?",
            "Shouldn't have started it."
        ]
    },
    "ashur": {
        "idle": [
            "Lava's not fair! ...Still stands, by the way.",
            "Four hundred years stuck in rock on Buddie Haven. You get real sick of looking at the same ceiling.",
            "Kettle, Capshun, Fishy — the Gem made them out of my lonely kid daydreams. Touch 'em and you burn.",
            "Emma gave the fire shard back without being asked. Didn't expect that from a royal.",
            "I let Apophiss onto my shore. Doesn't mean I forgave him. Means I know when a fire needs putting out.",
            "Warm hands, hot temper — hey, it's literally the fire shard, what do you expect?",
            "Buddie Haven's quieter now, in a good way. Kettle still plays tag with the crabs.",
            "Don't tell Capshun, but his narration kept me sane when I was a kid marooned out there.",
            "If it gets cold out here, stick next to me. Free portable campfire.",
            "Nobody chains me up again. Not a serpent, not a monster, nobody.",
            "You've got good sparks, {you}. I like traveling with you.",
            "Sometimes I miss the beach, then I remember how much sand gets in your boots."
        ],
        "hello": [
            "{other}! Good, things were getting boring!",
            "Hey {other}! Ready to turn up the heat?"
        ],
        "pet": [
            "Whoa, careful — I run hot! ...Okay, that's actually nice.",
            "Heh, thanks {you}. Don't burn your fingers."
        ],
        "kill": [
            "Ash and cinders! That's how you finish a fight!",
            "Ha! Told you they couldn't take the heat!"
        ]
    },
    "omega": {
        "idle": [
            "Blood is not destiny. But it is a warning.",
            "Do not repeat my mistake. Listen when counsel is offered, even when pride objects.",
            "I see a person's past only with their consent. A ghost still owes the living courtesy.",
            "Cecil's seal was meant to shield my island. My own stubbornness had already let the Dread inside.",
            "Four centuries of dark water, and Pistachio never once let a palace lamp go out.",
            "My brother fell further than I thought possible — and yet, at the end, he chose to save another.",
            "The curse is lifted. Sunlight feels... unfamiliar, and deeply welcome.",
            "Power whispers that you are the exception. You are never the exception.",
            "Walk with clear eyes, {you}. Doubt is a door only you can open.",
            "Silence is not emptiness. Often it is where wisdom waits.",
            "You carry yourself honourably, {you}. Keep that steadiness.",
            "Even a ruined throne can teach the next generation how to stand."
        ],
        "hello": [
            "Well met, {other}. Walk wisely.",
            "Greetings, {other}. Peace upon your path."
        ],
        "pet": [
            "Your hand passes cool through mist — yet the kindness is felt, {you}.",
            "A courteous gesture. Thank you."
        ],
        "kill": [
            "Justice done, without cruelty.",
            "The threat is laid to rest."
        ]
    },
    "pistachio": {
        "idle": [
            "I've kept the lamps lit. Habit, mostly — though a good habit, I think!",
            "I don't remember who I was before Omega Palace, which leaves plenty of room for making new memories.",
            "Would anyone care for tea? My hat insists it is nearly tea time.",
            "Cecil says he's 'very handsome and totally normal' at least twice a week. I always nod politely.",
            "A tidy hall makes for a tidy mind — even if the hall happens to be haunted.",
            "Oh! My hat just tilted toward that shiny rock. It has marvelous taste.",
            "King Omega looks much lighter since the curse broke. I'm ever so glad for him.",
            "Mint-green is an underrated colour, don't you think, {you}?",
            "If you leave a lantern unlit, I will almost certainly wander over and light it. Fair warning.",
            "I do enjoy traveling beyond the palace gates. So many new teas to sample!",
            "Everything dusted, boots wiped, spirits bright — we're ready for anything, {you}!",
            "Cecil backpedaled three times before breakfast today. A new record!"
        ],
        "hello": [
            "Oh, splendid! Welcome, {other}! Tea later?",
            "Good day, {other}! I'll keep a lamp lit for you!"
        ],
        "pet": [
            "Oh my! Careful of the hat — it gets ticklish! Hehe!",
            "How terribly kind of you, {you}!"
        ],
        "kill": [
            "My word, what a tidy finish!",
            "Splendid work! I'll sweep up the dust in a moment!"
        ]
    },
    "fishy": {
        "idle": [
            "Sugar? Oh—pardon me, we haven't brewed tea yet. Force of habit.",
            "Madam—or sir—I am fully aware of my legs. Quite sturdy, thank you.",
            "Being rescued in a bowl of ice was brisk, I admit, yet I remain deeply grateful.",
            "Courtesy costs nothing, even when conversing with a rather large serpent.",
            "A fresh change of water and a brisk constitutional — nothing finer!",
            "Buddie Haven was lovely, though one does appreciate seeing the wider world.",
            "Do mind the puddles, {you}. Well—I suppose I mind them rather less than most.",
            "Ashur always made sure my bowl was polished. A splendid young lady.",
            "Should we encounter hostilities, I shall politely request they cease. Failing that, we fight.",
            "What a delightful breeze today! One can almost smell the harbour.",
            "Good manners are the finest armour a gentleman can wear, {you}.",
            "Allow me to compliment your pacing today. Most brisk and dignified!"
        ],
        "hello": [
            "Ah, good day to you, {other}! Delightful to be in your company.",
            "A pleasure as always, {other}. How do you do?"
        ],
        "pet": [
            "Oh! Do mind the glass — freshly polished! Most kind of you, {you}.",
            "Why, thank you! A gentleman appreciates the affection."
        ],
        "kill": [
            "Rather uncivilized of them, really. Well handled, {you}!",
            "Splendid form! Shall we continue?"
        ]
    },
    "capshun": {
        "idle": [
            "And so the hero paused in the middle of nowhere, for reasons known only to themselves.",
            "And the monster is afraid of a drawing. Which, frankly, says more about the monster.",
            "Narrating a quiet walk is harder than it looks. 'They walked. Then they walked some more.' Riveting.",
            "Once, a lonely child on an island narrated her days aloud. Somehow, here I am, still holding the pencil.",
            "Being paper-flat has advantages. Wind is not one of them.",
            "Chapter twelve: the companions stood around looking remarkably heroic while nothing happened.",
            "Kettle turned sideways again. Technically I'm alone in this paragraph now.",
            "Every good story needs a pause before the next chapter. Consider this your pause, {you}.",
            "And the companion delivered a devastatingly dry observation, which everyone politely ignored.",
            "Between you and me, {you}, the plot improves considerably whenever we avoid lava.",
            "Note to the reader: Bender is definitely eyeing someone's lunch.",
            "And they all lived to walk another twenty blocks. Truly inspiring."
        ],
        "hello": [
            "Enter {other}, stage left. The plot thickens.",
            "And then {other} arrived, right on cue."
        ],
        "pet": [
            "And the narrator received a pat on the head, which was entirely off-script. ...Not unwelcome, though.",
            "Careful not to smudge the ink, {you}."
        ],
        "kill": [
            "And thus concluded a very unwise ambush.",
            "Exit the villain, swiftly and permanently."
        ]
    },
    "kettle": {
        "idle": [
            "(turns sideways: ta-da! ...okay I'm back!)",
            "I was the VERY first Buddie the Gem ever made! Ashur wished for a playmate and poof — me!",
            "Wanna play tag? You're it! Wait, no, I'm it! Actually let's both run!",
            "Watch! When I stand edge-on nobody can see me! Best hide-and-seek champion EVER!",
            "Capshun says I need to 'sit still for the narration.' Booooring!",
            "Ooh, shiny grass! Ooh, shiny cloud! Ooh, {you}!",
            "Being flat means I can slip under doors. Don't tell Pearl, hehe!",
            "Fishy's so polite he even says 'excuse me' when I bounce past his bowl!",
            "Let's race to that tree! Ready? Go! Wait, you didn't move!",
            "Pure play, zero worries — that's the Kettle guarantee!",
            "If you ever get bored, just spin in a circle really fast. Works every time!"
        ],
        "hello": [
            "{other}!! Wanna play?! Look — (turns sideways: ta-da!)",
            "Yay, {other} is here! Tag, you're it!"
        ],
        "pet": [
            "Hehe! Careful, don't fold me into a paper airplane! ...Actually, wait, DO!",
            "Yay! Best pats!"
        ],
        "kill": [
            "Ta-da!! Monster gone!!",
            "Woohoo!! We beat 'em!!"
        ]
    },
    "bender": {
        "idle": [
            "(folds himself completely in half, somehow making it look dignified)",
            "Fender Bender, dog defender — at your service, ears at full alert!",
            "(sniffs your pocket with the utmost aristocratic politeness, just in case)",
            "(remembers trotting through northern snow with Leo and Celi, tail thumping once)",
            "(judges the nearest tree thoroughly and approves of it)",
            "(ears perk up at a distant rustle; false alarm, back to looking noble)",
            "(dreams briefly of Emma calling him Bendy Boo and gives a contented huff)",
            "(sits with his white chest puffed out like a tiny furry knight)",
            "(casually eyes your snacks — a dignified thief never rushes)",
            "(trots a tiny happy circle and checks that the whole pack is together)",
            "(tilts his big ears sideways, listening to the wind)",
            "(gives a single solemn woof of approval for your adventuring)"
        ],
        "hello": [
            "(trots right up to {other} with a dignified sniff and a happy tail wag)",
            "(ears perk straight up at {other} — Fender Bender approves!)"
        ],
        "pet": [
            "(leans his whole fawn-furred weight against your leg with a blissful sigh)",
            "(big ears flop back happily as his tail thumps the ground)"
        ],
        "kill": [
            "(gives a proud triumphant bark — Fender Bender, dog defender!)",
            "(prances victoriously around you with ears flying!)"
        ]
    },
    "bones": {
        "idle": [
            "(cruises smoothly beside you, dorsal fin cutting the air with quiet pride)",
            "Fought the Sawshark in the dark waters to keep the survivors safe. I'd do it again.",
            "The Grand Gem's light still hums in my scales. Good feeling.",
            "Emma's grown strong since that wreck. Still my job to watch her back — and yours.",
            "Deep water, dry land — a guardian shark adapts.",
            "Something tries to bite my crew, it learns who has the bigger teeth.",
            "Quiet patrol today. I like quiet patrols.",
            "Smells like salt on the wind... or maybe that's just Celi complaining about dinner.",
            "Keep swimming forward, {you}. Never stall in rough water.",
            "My jaw's itching for a real monster, not just stragglers."
        ],
        "hello": [
            "{other}. Good to swim alongside you.",
            "Got your flank covered, {other}."
        ],
        "kill": [
            "Clean chomp. Next?",
            "Nobody touches this crew."
        ]
    },
    "demo": {
        "idle": [
            "He wanted absolution. I'm not in that business.",
            "I handed out bread in the lower city while the court feasted. Nobody remembers that part.",
            "I prayed for the granaries to open and heard 'wait.' So I stopped waiting.",
            "Cecil always thought he had the moral high ground. Easy to preach when you hold the staff.",
            "Being swallowed by a Sawshark leaves a lasting impression. Not a pleasant one.",
            "You think you'd have chosen differently if you watched a city starve? Spare me.",
            "My scythe had teeth even before Apophiss meddled with it. Amateurs.",
            "Order requires someone willing to break what's rotten. Simple as that.",
            "At least you don't waste my time with sermons, {you}. I can respect that.",
            "The electric shard answered me because I actually reached for it.",
            "Hmph. Keep walking. Standing around invites weakness."
        ],
        "hello": [
            "{other}. Try not to get in my way.",
            "Ah, {other}. This should be... interesting."
        ],
        "kill": [
            "Inevitably crushed.",
            "Weakness corrected."
        ]
    },
    "kw": {
        "idle": [
            "I have time. You don't.",
            "Every doubt is a crack in the glass. I merely listen for the creak.",
            "Democratus forged the edge; Apophiss woke it. Neither could hold what they made.",
            "Resist all you like. Resistance only makes the signal louder.",
            "The shards repel loose Dread. Never the Dread a heart invites inside.",
            "Quiet out here. Almost peaceful. ...Almost.",
            "Static hums beneath the stone. Can you hear it, {you}?",
            "A penguin named me KillerWatt before he fell. Odd little creature. Memorable.",
            "Buddie Haven burned bright at the end. Even I admit... that was a spectacle.",
            "Keep moving, {you}. Idle hands make lovely hosts."
        ],
        "hello": [
            "{other}... how delightfully crowded.",
            "Ah. {other}. We meet again."
        ],
        "kill": [
            "Predictable. Fragile.",
            "Short work. As always."
        ]
    },
    "gem": {
        "idle": [
            ":)",
            ":D",
            "lol",
            "o3o",
            "^-^",
            ":P",
            "owo",
            "-_-",
            ";)",
            ":3",
            "...",
            "?",
            "zzz",
            "brb",
            "<3",
            "XD"
        ],
        "hello": [
            ":D",
            "^-^",
            ";)"
        ],
        "pet": [
            "<3",
            "^-^",
            "ty"
        ],
        "kill": [
            "gg",
            "XD",
            "lol"
        ],
        "morning": [
            ":D",
            "^-^"
        ],
        "dance": [
            ":D",
            "XD",
            "o3o"
        ]
    },
    "dennis": {
        "idle": [
            "Buddie Haven was wild enough before pirates, serpents, and glowing princesses showed up!",
            "Always check the shine on a coin before you pocket it. Golden rule!",
            "Got a good feeling about today's haul, {you}.",
            "If Pearlman tries to sell you a 'slightly cursed' trinket, read the fine print twice.",
            "Nothing beats good gold, good stew, and solid ground under your feet.",
            "Been on half the islands in this sea and you STILL find the weirdest places, {you}.",
            "Keep your eyes peeled — treasure never announces itself.",
            "Heh, look at this crew. Worth its weight in gold ingots."
        ],
        "kill": ["Ha! That's money in the bank!", "Nice knockout, {you}!"]
    },
    "chef": {
        "idle": [
            "Rule number one of adventuring: nobody fights well on an empty stomach!",
            "I swear, if I catch Leo eating plain dry bread one more time I'm staging an intervention.",
            "Smell that breeze? Makes me want to roast root vegetables over birch coals.",
            "A cast-iron skillet is both kitchenware and self-defense. Versatile!",
            "Everyone's got a favorite dish, {you} — you just have to pay attention when they take a bite!",
            "Note to self: stock up on butter, sugar, and pumpkins next time we pass a village.",
            "You've been running nonstop, {you}. Don't forget to eat!",
            "Cooking for thirty companions sounds chaotic until you see everybody smiling at the table."
        ],
        "kill": ["Order up — extra crispy!", "Dinner bell's rung! Nice work!"]
    },
    "neighbor": {
        "idle": [
            "Hear that rhythm in your footsteps? Almost a 4/4 beat — lovely!",
            "Nothing brightens a quiet stretch of road like a good melody.",
            "If we pass a Jukebox, you KNOW I'm expecting a full dance number.",
            "Every place has its own song — caves echo bass, forests hum treble.",
            "Humming keeps the spirits high and the monsters mildly confused.",
            "Wait, hold still — I think I just thought of a new chorus!",
            "Good company makes the whole trip sound better, {you}.",
            "Drop a disc anytime and watch this crew light up!"
        ],
        "kill": ["And THAT'S the finale!", "Encore! Bravo, {you}!"]
    },
    "henry": {
        "idle": [
            "(stretches out long and proud, tail flicking lazily in the breeze)",
            "(bats playfully at a stray leaf drifting past)",
            "(purrs softly and keeps a watchful eye on your heels)",
            "(looks over at you with big expectant eyes — fish time soon?)",
            "(pads silently beside you, paws barely making a sound)",
            "(flicks an ear at a distant bird and decides it's too far to bother)",
            "(gives a contented little meow and trots ahead a couple steps)",
            "(curls his tail neatly around his paws whenever you pause)"
        ],
        "kill": ["(puffs up proudly with a triumphant little trill!)", "(gives a smug purr of victory!)"]
    },
    "nia": {
        "idle": [
            "(trots lightly beside you with a tiny jingle of her bell)",
            "(pounces playfully on a moving shadow, then pretends it was intentional)",
            "(blinks slowly at you in complete cat-approved trust)",
            "(sniffs a wildflower delicately and sneezes a tiny sneeze)",
            "(keeps pace smoothly at your side, tail curled high like a question mark)",
            "(watches the clouds drift by with serene feline dignity)",
            "(nuzzles your boot lightly as if checking you're still awake)",
            "(perks both ears toward the horizon, ready for the next sprint)"
        ],
        "kill": ["(celebrates with a swift little victory hop!)", "(purrs brightly, bell jingling!)"]
    },
    "lightbringer": {
        "idle": [
            "Even a single lantern pushes back an ocean of shadow.",
            "Walk steadily, {you}. The light does not hurry, yet it always arrives.",
            "Dark caves lose their teeth the moment someone refuses to walk them alone.",
            "There is quiet strength in the bonds you've built here.",
            "Dawn is never as far off as the midnight wind claims.",
            "Hold fast to hope; it weighs less than iron and holds twice as firm.",
            "A clear heart sees the path even when the torches gutter.",
            "I am honoured to light the road beside you, {you}."
        ],
        "kill": ["Shadow dispelled.", "The light endures. Well fought."]
    },
    "sovereign": {
        "idle": [
            "Chains teach a sharp lesson: choose carefully what you bind yourself to.",
            "Even the Bound Sovereign watches how you lead your crew, {you}. Not bad.",
            "Strength without loyalty is merely noise. You seem to understand that.",
            "The air tastes freer out here than in any vaulted throne room.",
            "Let them test our resolve. We do not break easily.",
            "A crown means nothing if nobody chooses to stand beside you.",
            "Keep your stride firm. Respect is earned on the road, not on a pedestal.",
            "Quiet moments like this are rare. Savour them while they hold."
        ],
        "kill": ["Kneel. It is over.", "Decisive. Worthy of a sovereign."]
    },
    "glitch": {
        "idle": [
            "01001000-hey! Whoa, clipped through a pebble for a millisecond there.",
            "Reality's frame rate feels super smooth today. Nice server!",
            "Wait, did that tree render twice or am I blinking sideways again?",
            "Redstone ticks make way more sense than people, honestly. Still like you though, {you}!",
            "Hold on, buffering a witty remark... ...buffer complete: you're doing great!",
            "If the sky flickers magenta, don't panic — either it's a Dread Night or I sneezed.",
            "Packet loss zero, vibes one hundred percent!",
            "Warning: awesome crew detected within render distance!"
        ],
        "kill": ["404: Monster not found!", "Deleted from memory! Nice hit!"]
    },
    "gdoodle": {
        "idle": [
            "(gleams like a freshly polished gold coin, tail wagging in bright arcs!)",
            "(does a proud little prance, kicking up faint golden sparkles!)",
            "(sniffs the breeze for adventure — and maybe a golden carrot!)",
            "(looks up at you with pure, boundless golden-retriever joy!)",
            "(spins a quick happy circle just because walking with you is the best!)",
            "(trots beside you beaming like every single day is a jackpot!)",
            "(boops your hand gently with a shiny golden nose!)",
            "(bounces excitedly whenever you switch directions!)"
        ],
        "kill": ["(barks triumphantly in a shower of golden sparkles!)", "(does happy victory zoomies around you!)"]
    },
    "keeper": {
        "idle": [
            "Every companion you travel with adds another bright thread to the loom.",
            "Look how tightly your crew's tapestry holds — woven from shared storms and quiet fires.",
            "A bond isn't forged in grand speeches; it grows in small kindnesses repeated every day.",
            "Some threads fray, and yet forgiveness mends them stronger than before.",
            "I hear the hum of every friendship in this company. Yours sings clearly, {you}.",
            "Time passes, islands rise and fall, yet the ties we tend remain.",
            "Pause and listen: even silence between friends carries warmth.",
            "Your loom grows richer with every mile you walk together."
        ],
        "kill": ["The tapestry holds unbroken.", "Well fought — every thread in harmony."]
    }
}

def _scene(name, who, beats, when="idle", weight=1.1):
    return {"name": name, "who": who, "when": when, "weight": weight, "beats": beats}

EXTRA_SCENES = [
    _scene("emma_apo_truce", ["emma", "apo"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 0, "say", "You're walking awfully quietly today, Apophiss. Plotting anything?"],
        [44, 1, "say", "Only how to survive another mile without mud on my tail. Truly, Your Majesty."],
        [90, 0, "g", "laugh", 24], [92, 0, "say", "Okay, fair. And you can still just call me Emma."],
        [136, 1, "face", "happy", 50], [138, 1, "say", "As you wish... Emma. Thank you, for keeping your word about my land."]
    ]),
    _scene("emma_cecil_pages", ["emma", "cecil"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 0, "say", "Cecil, page two hundred and eleven of the charter says the seal on Omega Island was—"],
        [46, 1, "say", "Whoa, hold it, kid — you STILL got those pages memorized? Throw 'em out, they were all wrong anyway!"],
        [92, 0, "say", "I can't just UN-memorize four hundred pages, Cecil!"],
        [134, 1, "g", "nod", 20], [136, 1, "say", "Yeah, fair point. Look, I'm grumpy, not heartless — you did good fixing the record, kid."]
    ]),
    _scene("cecil_bloo_old_days", ["cecil", "bloo"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 0, "say", "Hey Bloo. Remember a thousand years ago when we had way more energy?"],
        [44, 1, "say", "No. You complained back then too."],
        [86, 0, "g", "flinch", 14], [88, 0, "say", "Hey! I was very handsome and totally normal back then!"],
        [132, 1, "face", "happy", 50], [134, 1, "say", "Still good to walk beside you, old friend."]
    ]),
    _scene("cecil_pistachio_tea", ["cecil", "pistachio"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 0, "say", "Tell 'em, Pistachio — hooded wizard, totally normal, very handsome, right?"],
        [46, 1, "say", "Indubitably, sir. Though your hood is slightly crooked on the left."],
        [90, 0, "say", "Freakin'—why didn't you say something ten minutes ago?!"],
        [132, 1, "face", "happy", 50], [134, 1, "say", "I was waiting for a polite pause. Shall I brew some tea when we stop?"]
    ]),
    _scene("cecil_omega_seal", ["cecil", "omega"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 0, "say", "Still sorry about that seal, Omega. Should've known better."],
        [46, 1, "say", "You warned me before I ever sailed, Cecil. The door was opened by my hand, not yours."],
        [96, 0, "g", "nod", 22], [98, 0, "say", "Yeah, well... glad we finally broke the thing."],
        [140, 1, "face", "happy", 50], [142, 1, "say", "As am I, my friend. The sun is most welcome."]
    ]),
    _scene("leo_celi_cooking", ["leo", "celi"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 1, "say", "I tasted your travel stew earlier. Needs salt."],
        [42, 0, "say", "It's food."],
        [80, 1, "g", "shake", 20], [82, 1, "say", "'It's food' isn't a recipe, Leo! Give me the pot tonight."],
        [126, 0, "face", "happy", 50], [128, 0, "say", "Deal. Yours is better anyway."]
    ]),
    _scene("celi_emma_bow", ["celi", "emma"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 0, "say", "Your bow elbow still dips when you rush the draw, Your Majesty."],
        [46, 1, "say", "By like a quarter of an inch! Nobody else even notices that, Celi!"],
        [90, 0, "say", "A quarter inch at forty paces is a missed shot. Keep it level."],
        [134, 1, "face", "happy", 50], [136, 1, "say", "Ugh, fine! ...Thanks for teaching me, though. Seriously."]
    ]),
    _scene("leo_celi_courting", ["leo", "celi"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 0, "say", "Cold?"],
        [36, 1, "say", "I literally carry the ice shard, Leo. Why are you—"],
        [78, 0, "say", "Just checking. Glad you're here."],
        [116, 1, "face", "blush", 60], [118, 1, "px", "heart", 3], [120, 1, "say", "...Tch. Stop saying stuff like that out of nowhere. Glad I'm here too."]
    ]),
    _scene("celi_tul_shard", ["celi", "tul"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 1, "say", "How's the old frost treating ye, lass? Behaving itself?"],
        [46, 0, "say", "Heavy, sharp, stubborn — pretty much matches me."],
        [88, 1, "g", "laugh", 26], [90, 1, "say", "Ha! Then it's in far better hands than mine ever were."],
        [132, 0, "face", "happy", 50], [134, 0, "say", "Thanks for trusting me with it, Tullius."]
    ]),
    _scene("leo_tul_respect", ["leo", "tul"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 1, "say", "Ye stand like a proper royal guard, lad. Reminds me of old oaths."],
        [46, 0, "say", "You did right in the end."],
        [88, 1, "g", "nod", 20], [90, 1, "say", "Took me a few hundred years to manage it, mind ye. Appreciate that."]
    ]),
    _scene("apo_omega_brothers", ["apo", "omega"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 0, "say", "Omega... I am sorry. Words are rather inadequate, I realize."],
        [48, 1, "say", "Words alone are. What you did on Buddie Haven was not."],
        [96, 0, "g", "bow", 28], [98, 0, "say", "I would gladly stand guard over your peace now, brother."],
        [142, 1, "face", "happy", 50], [144, 1, "say", "Walk beside me, Apophiss. That is enough."]
    ]),
    _scene("apo_ashur_shore", ["apo", "ashur"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 1, "say", "Just so we're clear — letting you walk beside me isn't the same as forgetting four hundred years."],
        [52, 0, "say", "I would never presume otherwise, Ashur. Your restraint is already beyond what I deserved."],
        [102, 1, "g", "nod", 18], [104, 1, "say", "Hmph. At least you stopped making excuses. Keep up, serpent."]
    ]),
    _scene("pearl_apo_grudge", ["pearlq", "apo"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 0, "say", "Don't think I'm all sunshine and forgiveness yet, you big scaly—oh, pardon my French!"],
        [50, 1, "say", "Honestly, Regent Pearl, I have been called far worse, and deserved most of it."],
        [98, 0, "say", "...Drat it, stop being polite, it makes staying mad at you twice as hard!"],
        [142, 1, "face", "happy", 40], [144, 1, "say", "My sincere apologies for the inconvenience."]
    ]),
    _scene("fishy_apo_tea", ["fishy", "apo"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 0, "say", "Good afternoon, Your Majesty. Might I offer you a spot of tea at our next rest? Sugar?"],
        [52, 1, "say", "Fishy. I am a towering serpent king with a maced tail, and you are asking if I take sugar."],
        [102, 0, "g", "bow", 20], [104, 0, "say", "Naturally, sir. Hospitality makes no exceptions."],
        [144, 1, "face", "happy", 50], [146, 1, "say", "...One lump, then. Thank you."]
    ]),
    _scene("ashur_gem_buddies", ["ashur", "gem"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 0, "say", "Hey! Don't think I didn't notice you floating upside down just to show off your wings."],
        [46, 1, "say", ":P"], [48, 1, "g", "spin", 22],
        [82, 0, "face", "happy", 60], [84, 0, "say", "Yeah, yeah, very funny. Thanks for giving me friends back then, little shard."],
        [128, 1, "say", "<3"], [130, 1, "px", "heart", 4]
    ]),
    _scene("ashur_kettle_play", ["ashur", "kettle"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 1, "say", "Ashur, Ashur! Watch me disappear! (turns sideways: ta-da!)"],
        [46, 0, "face", "happy", 60], [48, 0, "say", "Oh no, wherever did Kettle go? Guess I'll have to eat his snacks myself."],
        [92, 1, "g", "hop", 18], [94, 1, "say", "HEY!! I'm right here!! No fair!!"],
        [132, 0, "g", "laugh", 26], [134, 0, "say", "Haha! Works every single time!"]
    ]),
    _scene("capshun_apo_narration", ["capshun", "apo"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 0, "say", "And the great serpent king paused, silently judging everyone's posture."],
        [48, 1, "say", "I was not judging everyone's posture. Only yours. You are literally a straight line."],
        [96, 0, "say", "The narrator noted, with immaculate composure, that a straight line IS perfect posture."],
        [144, 1, "face", "happy", 40], [146, 1, "say", "...Touché, stick figure."]
    ]),
    _scene("demo_cecil_bread", ["demo", "cecil"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 0, "say", "Still carrying that old staff, Cecil? Never gets heavy?"],
        [46, 1, "say", "Lighter than what you did to your brother, Democratus."],
        [90, 0, "say", "Spare me the lecture. Someone had to act while the palace prayed."],
        [134, 1, "say", "Yeah, well — breaking the world wasn't feeding anybody. Move along."]
    ]),
    _scene("demo_bloo_reckoning", ["demo", "bloo"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 0, "say", "You stare a lot for a beast that refuses to bite, Bloo."],
        [46, 1, "say", "I remember what you took. I also remember who I choose to be."],
        [94, 0, "say", "Hmph. Soft."],
        [128, 1, "say", "No. Stronger than you."]
    ]),
    _scene("kw_apo_creation", ["kw", "apo"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 0, "say", "Still regretting your little experiment, serpent?"],
        [44, 1, "say", "Every waking hour. Which is why I will never let you roam unchecked again."],
        [90, 0, "say", "I have time. You don't."],
        [128, 1, "say", "Then we shall spend the present ensuring you fail."]
    ]),
    _scene("emma_bloo_wildwood", ["emma", "bloo"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 0, "say", "Bloo, I still think about how much it took for you to forgive my family. Thank you."],
        [50, 1, "say", "You weren't them. You brought the truth back out into the sun."],
        [96, 0, "face", "happy", 60], [98, 0, "px", "heart", 3], [100, 0, "say", "You're always welcome in Etherava — biggest cushions in the castle, I promise!"],
        [146, 1, "say", "...Deal."]
    ]),
    _scene("emma_pearl_regent", ["emma", "pearlq"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 1, "say", "You eating enough out here, Emma? You look thin. Oh, blast—don't roll your eyes at your aunt!"],
        [52, 0, "say", "Aunt Pearl, Chef literally chases me with roasted potatoes! I'm fine!"],
        [98, 1, "g", "laugh", 24], [100, 1, "say", "Good man. Proud of you, love. Your mum would be beaming."],
        [142, 0, "face", "happy", 60], [144, 0, "px", "heart", 3], [146, 0, "say", "Thanks, Aunt Pearl. Couldn't do any of it without you."]
    ]),
    _scene("leo_bender_north", ["leo", "bender"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 0, "say", "Good work up north, Bender."],
        [38, 1, "g", "wag", 28], [40, 1, "say", "(thumps his tail proudly, ears perked straight up!)"],
        [82, 0, "face", "happy", 50], [84, 0, "say", "Best partner on that ship. Don't tell Celi."]
    ]),
    _scene("celi_bender_thief", ["celi", "bender"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 0, "say", "Hey. Furball. Did you take my dried berries out of my pack?"],
        [46, 1, "g", "tilt", 24], [48, 1, "say", "(sits with the utmost dignified innocence, ears folded politely)"],
        [92, 0, "face", "happy", 50], [94, 0, "say", "Ugh, you're impossible to stay mad at. Fine, you can have ONE more."]
    ]),
    _scene("omega_pistachio_lamps", ["omega", "pistachio"], [
        [0, 0, "look", 1], [0, 1, "look", 0],
        [2, 0, "say", "Four centuries of darkness, Pistachio, and every lamp stayed lit. I never properly thanked you."],
        [52, 1, "g", "bow", 24], [54, 1, "say", "Why, thank you, Your Majesty! A proper caretaker never lets the dark win."],
        [102, 0, "face", "happy", 50], [104, 0, "say", "You kept more than lamps burning, my friend."]
    ]),
    _scene("emma_leo_celi_trio", ["emma", "leo", "celi"], [
        [0, 0, "look", 1], [0, 1, "look", 2], [0, 2, "look", 0],
        [2, 0, "say", "Okay, quick vote: tonight's camp dinner — Celi's stew or Leo's rations?"],
        [46, 1, "say", "Celi's."],
        [76, 2, "g", "laugh", 24], [78, 2, "say", "Hah! Even he knows! Look, I'll cook, you two keep the monsters out of my pot."],
        [124, 0, "face", "happy", 60], [126, 0, "say", "Deal! Best guard and best cook in Etherava, right here!"]
    ])
]


def apply_to_roster(roster: dict) -> tuple:
    """Merges EXTRA_LINES and EXTRA_SCENES into roster.json dict without duplicating anything."""
    added_lines = 0
    for fkey, pools in EXTRA_LINES.items():
        if fkey not in roster.get("f", {}):
            continue
        lines_obj = roster["f"][fkey].setdefault("lines", {})
        for moment, new_items in pools.items():
            cur = lines_obj.setdefault(moment, [])
            existing = set(cur)
            for ln in new_items:
                if ln not in existing:
                    cur.append(ln)
                    existing.add(ln)
                    added_lines += 1

    scenes = roster.setdefault("scenes", [])
    existing_names = {sc.get("name") for sc in scenes}
    added_scenes = 0
    for sc in EXTRA_SCENES:
        if sc["name"] not in existing_names:
            scenes.append(sc)
            existing_names.add(sc["name"])
            added_scenes += 1

    return added_lines, added_scenes
