"""WHO SPEAKS HOW. The owner: "Emma and others keep calling cookies biscuits, but that's very british sounding. Only a few select characters in the pack would have Britich accents. Emma and her family speak in an American accent."
Everybody's American but for BRITISH (and Dennis's and Tulvir's own ways of talking). `python3 accents.py` puts right what it knows how to in every line there is (the mod's words, and life_lines' in source and built pack), and lists what's left to be read."""
import glob, json, os, re, sys
HERE = os.path.dirname(os.path.abspath(__file__)); D = HERE + '/mod/src/main/resources/data/bmcompanion/'
BRITISH, OWN, FAMILY = {'pistachio', 'fishy'}, {'dennis', 'tul'}, {'emma', 'ava', 'pearlq'}

SAYS = [  # (the family: from, to)
    ("Penny for them, love", "Penny for your thoughts, honey"), ("Is somebody ill? No? Then budge up", "Is somebody sick? No? Then scooch over"), ("You needn't say anything", "You don't have to say anything"), ("You needn't be anything", "You don't have to be anything"),
    ("We needn't talk", "We don't have to talk"), ("You needn't feel", "You don't have to feel"), ("You needn't. I'm only saying", "You don't have to. I'm only saying"), ("ever such a long time", "such a long time"), ("ever so late", "so late"), ("ever so far", "so far"), ("ever so proud", "so proud"),
    ("Budge up", "Scooch over"), ("budge up", "scooch over"), ("Are you poorly", "Are you feeling sick"), ("was poorly", "was sick"), ("Very cheeky", "Very sassy"), ("Cheeky!", "Rude! I LOVE it!"), ("Skiving!", "Playing hooky!"), ("Nor me!", "Me neither!"), ("NIGHTIE", "NIGHTGOWN"),
    ("I've got plasters! How many arms have you got?", "I've got Band-Aids! How many arms do you have?"), ("I've got a plaster!", "I've got a Band-Aid!"), ("I'm not cross with {other}. I've just tidied AT them", "I'm not mad at {other}. I just cleaned up AT them"), ("I'm not cross.", "I'm not mad."), ("be CROSS", "get MAD"), ("be cross with", "stay mad at"),
    ("We'd so much rather not fight you", "We really don't want to fight you"), ("lads. Somebody", "boys. Somebody"), ("Good lad!", "Good boy!"), ("I'll not lose", "I'm not losing"), ("I don't quite know what to do", "I don't really know what to do"), ("it's on the latch", "it's open"), ("You gave me a turn!", "You gave me a scare!"),
    ("having a little sit", "sitting down for a minute"), ("Have you got a SCROLL?", "Do you have a SCROLL?"), ("I wish that I'd a painter", "I wish I had a painter"), ("Shall I? ...It HELD", "Should I? ...It HELD"), ("I'd a compass", "I had a compass"), ("I'm rubbish at gardens", "I'm terrible at gardens"), ("I ate biscuit", "I ate hardtack"),
    ("great pudding of a thing", "great marshmallow of a thing"), ("That's a proper haunted look", "That's a real haunted look"), ("Autumn's the best", "Fall's the best"), ("You mustn't be sad", "Don't be sad"), ("Mind your head", "Watch your head"), ("I should like to see", "I'd love to see"), ("goodbye to it properly", "goodbye to it the right way"),
    ("I'm frightened stiff", "I'm scared stiff"), ("you daft thing", "you silly thing"), ("A proper one.", "A real one."), ("That's my luck, that is, so mind it", "That's my luck, right there, so take care of it"), ("you've your cards", "you've got your cards"), ("Biscuits all round, then", "Cookies for everybody, then"),
    ("looks proper royal", "looks downright royal"), ("More pudding.", "More dessert."), ("a proper thank you", "a real thank you"), ("the proper one", "the real one"), ("never quite got over it", "never really gotten over it"), ("Not properly!", "Not really!"), ("I've not read this one", "I haven't read this one"), ("I've only got the TWO", "I only have TWO"),
    ("You've gone quite pink across the nose. It's rather sweet", "You're all pink across the nose. It's kind of sweet"), ("A dreadful one.", "A terrible one."), ("you're DREADFUL", "you're TERRIBLE"), ("Or a dreadful painting. I love a dreadful painting", "Or a terrible painting. I love a terrible painting"),
    ("We haven't a boat", "We don't have a boat"), ("I shan't stay", "I won't stay"), ("I shan't say it", "I won't say it"), ("I shan't ask", "I won't ask"), ("Now I shan't be", "Now I won't be"), ("Not in? I'll", "Nobody home? I'll"), ("You've an eye", "You've got an eye"), ("a tea towel over", "a dish towel over"),
    ("a frame going spare? I've a loaf that I want to keep for ever", "a frame to spare? I've got a loaf I want to keep forever"), ("I've a flower that I'd like up", "I've got a flower I'd like to hang up"), ("I've a doubloon", "I've got a doubloon"), ("Shall we look in?", "Should we peek in?"), ("It's like a pudding!", "It's like brownies!"),
    ("I've only the one foot", "I've only got the one foot"), ("properly visiting", "really visiting"), ("Shall we show them", "Should we show them"), ("Shall we STEAL", "Should we STEAL"), ("Shall we?", "Should we?"), ("the lot of you!", "all of you!"), ("You've the other one", "You've got the other one"), ("Proper figurehead", "A real figurehead"),
    ("Anybody in? ...", "Anybody home? ..."), ("like PUDDINGS", "like PANCAKES"), ("Can I have a go after", "Can I have a turn after"), ("I'd just got it warm", "I just got it warm"), ("I've {thing} of my own", "I've got {thing} of my own"), ("royal sceptre", "royal scepter"), ("Very proper. Very nearly", "Very proper. Almost")]
CALLS = {'ava': ['honey', 'sweetheart', 'honey', 'sweetie'], 'pearlq': ['kid', 'hon', 'kiddo', 'hon'], 'emma': ['silly']}
LEFT = re.compile(r"\b(draughts?|biscuits?|mum|shan't|needn't|mustn't|I'd a|I've a|you've a|ever so|budge|poorly|cheeky|daft|rubbish|cross with|plaster|nightie|skiving|proper|lads?|whilst|trousers|telly|dreadful(ly)?|fancy a|nor me|have a go|bloke|queue|holiday)\b", re.I)


def fix(who, t):
    if who in BRITISH: return t
    if who in FAMILY:
        for a, b in SAYS: t = t.replace(a, b)
        n = [sum(map(ord, t))]
        def call(m): n[0] += 1; w = CALLS[who][n[0] % len(CALLS[who])]; return m.group(1) + w + m.group(2)
        t = re.sub(r"((?:^|[\w!'\"}])[,.] )love([.,!?;:])", call, t); t = re.sub(r"^()Love(,)", lambda m: call(m).capitalize(), t)
    t = re.sub(r"\bMum\b", 'Mom', t); t = re.sub(r"\bmum\b", 'mom', t)
    if who in OWN or re.search(r"[Ss]hip's biscuit|making biscuits|by biscuit, I", t): return t
    for a, b in (('biscuit', 'cookie'), ('Biscuit', 'Cookie'), ('BISCUIT', 'COOKIE')): t = re.sub(a + r"(s|S)?\b", lambda m: b + (m.group(1) or ''), t)
    return t


def main():
    n = 0; left = []
    for p in sorted(glob.glob(D + '*.txt')):
        who = ''; out = []
        for l in open(p, encoding='utf-8').read().split('\n'):
            m = re.match(r'@(\w+)', l)
            if m: who = m.group(1)
            elif not l.startswith('#') and ':' in l:
                k, t = l.split(':', 1); w = re.sub(r'^[+\-~]', '', k.strip()); by = w if w in FAMILY | BRITISH | OWN else ('cecil' if who in BRITISH | OWN | FAMILY and w in ('cecil', 'leo', 'celi') else who)
                new = k + ':' + ' | '.join(fix(by, x) for x in t.split(' | '))
                if new != l: n += 1
                l = new
                if by in FAMILY: left += [f'{by} {os.path.basename(p)}: {x.strip()}' for x in t.split(' | ') if LEFT.search(fix(by, x))]
            else: l = fix(who, l) if not l.startswith('#') else l
            out.append(l)
        s = '\n'.join(out)
        if s != open(p, encoding='utf-8').read(): open(p, 'w', encoding='utf-8').write(s)
    # life_lines and its like: every line the roster has, found in the source it's from
    done = 0; pairs = {}
    built = HERE + '/out_p2/BlackMarket_DP/data/bm/life/roster.json'
    if os.path.exists(built):
        j = json.load(open(built, encoding='utf-8'))
        def walk(o, who):
            if isinstance(o, dict): return {k: walk(v, k if k in j['f'] else (o.get('w') or o.get('who') or who) if isinstance(o.get('w') or o.get('who') or '', str) else who) for k, v in o.items()}
            if isinstance(o, list):
                if len(o) >= 2 and isinstance(o[0], str) and o[0] in j['f']: who = o[0]
                return [walk(v, who) for v in o]
            if isinstance(o, str) and ' ' in o:
                f = fix(who, o)
                if f != o: pairs[o] = f
                return f
            return o
        j2 = walk(j, '')
        if pairs: json.dump(j2, open(built, 'w', encoding='utf-8'), ensure_ascii=False, separators=(',', ':'))
    for p in ('life_lines.py', 'lore_chatter_expansion.py', 'phase299.py'):
        if not os.path.exists(HERE + '/' + p): continue
        s = was = open(HERE + '/' + p, encoding='utf-8').read()
        for a, b in pairs.items():
            for q in (lambda x: x, lambda x: x.replace("'", "\\'"), lambda x: x.replace('"', '\\"')):
                if q(a) in s: s = s.replace(q(a), q(b)); done += 1
        if s != was: open(HERE + '/' + p, 'w', encoding='utf-8').write(s)
    print(n, 'lines of the mod\'s,', len(pairs), 'of the roster\'s,', done, 'put right in their source'); print('\n'.join(left))


if __name__ == '__main__': main()
