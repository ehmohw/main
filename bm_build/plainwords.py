"""4.4c: PLAIN WORDS. (The owner: "ensure the options on the menus read well and don't have confusing text or descriptions. For all menus (do and audit)".) Every follower's Settings page (p260/fs/dlg), as it's written: what a switch does, and no more.
apply(datapack) goes over the built files, at the end of gen_dp; on its own (python3 plainwords.py) over the pack already built. New words for a button of that page go here, or say it plainly to begin with."""
import glob, os, re

WORDS = [   # (what a text is, or starts with; what it is now. \1 the follower's name)
    (r'Quips and banter from all your followers.*', 'Followers make small talk on their own. This setting is only for you.'),
    (r"A partner left behind comes back to your side.*", 'Followers who fall behind teleport to you once you land or enter water.'),
    (r"(.+)'s particles - their attacks', moves', arrivals'\..*", r"Shows \1's particle effects."),
    (r"(.+)'s looks\.", r"Change what \1 wears."), (r'The menu you came from\.', 'Go back.'), (r'« Back', '← Back'),
    (r'Back after a faint', 'Return after fainting'), (r'On: once the 2-minute rest after a faint is over, (.+) comes back to you\.', r'\1 comes back on their own 2 minutes after fainting.'),
    (r'(.+) hands back the Ethereal Gem or the Wraithfire Heart.*', r'\1 returns the gem or heart you gave them, and loses that form.'), (r'He gives you back the Ethereal Gem and the Wraithfire Heart he holds.*', 'Returns the gem and heart you gave him, and he loses those forms.'),
    (r'Give back the gem / heart', 'Return gem or heart'), (r'Take back the gem / heart', 'Return gem or heart'), (r'Give back the gem & heart', 'Return gem and heart'),
    (r'(.+)\'s form: on or off\. Right-click him.*', r"Turns \1's form on or off. To unlock it, right-click them with an Ethereal Gem or Wraithfire Heart."), (r'His Ethereal or Wraithfire form: on or off\..*', 'Turns his form on or off. To unlock it, right-click him with an Ethereal Gem or Wraithfire Heart.'),
    (r'With the Ethereal Gem or the Wraithfire Heart in him: show the form.*', 'Shows or hides the look of his form. Its powers stay on either way.'),
    (r'(?:.+ at companion size - .*|Makes .+ small enough to walk beside you.*)', 'On: small enough to walk beside you. Off: full size. Powers stay the same.'), (r"On: the wyrm's own size.*", 'On: about 7.6 blocks tall. Off: about 2.5 blocks tall.'),
    (r'His loans now and then, and the King\'s Cut.*', 'He sometimes gives you items, plus a bonus from your kills.'), (r'Emma throws her hands up now and then as she buffs you.*', 'Emma sometimes cheers when she gives you a buff.'), (r'Buff cheer: ', 'Cheer animation: '),
    (r"(.+): a rare aura around (.+) - a heist find, or the Tailor's dearest stock\. On or off here\.", r'A rare particle aura for \2. Found in heists or sold by the Tailor.'),
    (r'Its look from the story art.*', 'On: a detailed look based on the story art. Off: the plain gem.'), (r'Its Ethereal and Wraithfire Forms in the art skin.*', 'Uses the art skin for the Ethereal and Wraithfire forms too.'),
    (r'His elemental form: his own light.*', 'Switches between his normal, Ethereal and Wraithfire forms. To unlock one, right-click him with an Ethereal Gem or Wraithfire Heart.'), (r'Honoured by Queen Ava to rank III: the herald.*', 'Turns him into the Ophanim, a wheel of eyes. Unlocked at honor rank III.'),
    (r'Its FULL-GROWN form.*', 'Switches between the small and fully grown forms. Unlocked at honor rank III.'), (r'Its three forms as it stood against you.*', 'Bound is small. Armored, Broken and True are its huge boss forms, unlocked by beating the Sovereign twice.'),
    (r'Switch between his Gutter Gentry look and the chibi costume\.', 'Switches between his Gutter Gentry and chibi looks.'), (r'Switch between her living form \(shields and the tide\) and her ghost.*', 'Living form: shields and tide powers. Ghost form: draining and protection powers.'),
    (r'Switches for ', 'Settings for '), (r' in one place\. ', '. '), (r'✦ = the same for all your followers\.', 'Options marked ✦ apply to all your followers.'), (r'Grown / Little', 'Size: grown / little'), (r'Joke form', 'Joke form'),
]


def apply(dp):
    n = 0
    for f in glob.glob(dp + '/data/bm/function/p260/fs/dlg/*.mcfunction'):
        s = open(f, encoding='utf-8').read()
        def one(m):
            t = m.group(1)
            for a, b in WORDS:
                if re.fullmatch(a, t): return 'text:"' + re.fullmatch(a, t).expand(b) + '"'
            return m.group(0)
        o = re.sub(r'text:"((?:[^"\\]|\\.)*)"', one, s)
        if o != s: open(f, 'w', encoding='utf-8').write(o); n += 1
    print(f'plainwords: {n} settings pages'); return n


if __name__ == '__main__': apply(os.path.dirname(os.path.abspath(__file__)) + '/out_p2/BlackMarket_DP')
