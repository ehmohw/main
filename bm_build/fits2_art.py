"""5.2: MORE TO WEAR. The owner: "add Lucky, Bloodmoon, Donadian, Vorn, Dread, and Holy outfit variants for our titular characters ... I'd also add Cecil to the list, with seasonal robe outfits, nether/end/hollow, and these new ones"; "cowboy/western outfits ... for badland biomes"; "Halloween themed
outfits for Pale Gardens & Sculk outfits for Deep Dark"; "aurora themed outfits for Ice Spikes"; "Explorer outfits for jungles"; "Royal garbs to Cecil's outfits", "Emma also unlocks a more regal outfit (similar to what she'd wear as queen)"; "a plague doctor costume variant for Democratus ... + his original royal garbs"; "none of Cecil's new
outfits remove his hood".
Cut and sewn as fits_art's are (its shapes, its Cloth): bm:fit_<code>_<part>. lu Lucky, bl Blood Moon, do Donadian, vo Vorn, dr Dread, hy Holy, ws Western, hw Halloween, sc Sculk, ar Aurora, ex Explorer, st Steampunk (trial chambers), pi Pirate (warm oceans), mu Mushroom (mushroom islands), at Athletic (for games outside), co Cool (savanna; its sunglasses are Eyewear's), and for the day itself xm Christmas, ea Easter, tg Thanksgiving, va Valentine's, ha Halloween (makeup and all: MAKEUP); ro royal (Cecil, Democratus), qu queen (Emma), pd plague doctor (Democratus).
Cecil's are his own robe, stave and hood in other cloth, with something over the front. apply(root) is run by gen_rp after fits_art and emma_casual_art; on its own, over the pack already built."""
import copy, glob, json, math, os, random, re
from PIL import Image
import fits_art as F
import pajama_art as P
from fits_art import Cloth, box, tuck, lace, fur, rgb, front

F.PIC.update({k: v.split('|') for k, v in {
    'clover': '.##.##.|###o###|.#####.|..#o#..|.##.##.|...#...|....#..', 'horseshoe': '.##.##.|##...##|#.....#|#o...o#|#.....#|##...##|.##.##.', 'drip': '..###..|.#####.|##ooo##|##ooo##|.#####.|..#.#..|..#....', 'ringed': '..###..|.#...#.|##ooo##|#.ooo.#|##ooo##|.#...#.|..###..',
    'skull': '.#####.|##.#.##|#o.#.o#|###.###|.#####.|.#.#.#.|.......', 'wing': '#.....#|##...##|###o###|.##o##.|..#o#..|...o...|...o...', 'badge': '...#...|.#####.|##ooo##|.#ooo#.|##ooo##|.#####.|...#...', 'pumpkin': '...o...|.#####.|##.#.##|#######|#.###.#|##...##|.#####.', 'bat': '.......|#.....#|##.#.##|#######|.#####.|..#.#..|.......',
    'tree': '...o...|..###..|.#####.|..###..|.#####.|#######|...o...', 'cane': '..##...|.#..#..|....#..|....#..|....#..|....#..|....#..', 'egg': '..###..|.#####.|.o#o#o.|#######|#o#o#o#|.#####.|..###..', 'carrot': '..o.o..|...o...|..###..|..###..|...#...|...#...|...#...', 'bone': '##...##|###.###|..###..|..###..|..###..|###.###|##...##', 'turkey': '#.#.#..|.#####.|#.###.#|.#####.|..ooo..|..ooo..|..o.o..', 'web': '#..#..#|.#.#.#.|..###..|#######|..###..|.#.#.#.|#..#..#', 'bolt': '....##.|...##..|..##...|.#####.|...##..|..##...|.##....', 'palm': '.##.##.|#######|#..#..#|...#...|...#...|...#...|..###..', 'n7': '.#####.|.....#.|....#..|...#...|...#...|..#....|..#....', 'n1': '...#...|..##...|...#...|...#...|...#...|...#...|..###..', 'n2': '..###..|.#...#.|.....#.|...##..|..#....|.#.....|.#####.', 'n3': '..###..|.#...#.|.....#.|...##..|.....#.|.#...#.|..###..', 'n4': '....#..|...##..|..#.#..|.#..#..|.#####.|....#..|....#..', 'n9': '..###..|.#...#.|.#...#.|..####.|.....#.|....#..|..##...', 'shroom': '..###..|.##o##.|#o###o#|#######|..o.o..|..ooo..|..ooo..', 'gear': '.#.#.#.|#######|.##o##.|##ooo##|.##o##.|#######|.#.#.#.', 'anchor': '...#...|..#o#..|...#...|.#####.|#..#..#|#..#..#|.#####.', 'jolly': '.#####.|#o###o#|##.#.##|.#####.|#.#.#.#|.#...#.|#.....#',
    'ghost': '..###..|.#####.|.#o#o#.|.#####.|.#####.|.#####.|.#.#.#.', 'sculk': '.#...#.|#o#.#o#|.#.#.#.|..#o#..|.#.#.#.|#o#.#o#|.#...#.', 'paw': '.#.#.#.|.#.#.#.|.......|..###..|.#####.|.#####.|..#.#..', 'wheat': '...#...|.#.#.#.|..###..|.#.#.#.|..###..|...#...|...#...', 'beaker': '.#####.|..#.#..|..#.#..|.#...#.|#ooooo#|#ooooo#|.#####.', 'lys': '...#...|..###..|#..#..#|##.#.##|.#####.|..###..|.##o##.'}.items()})

NEW = ('lu', 'bl', 'do', 'vo', 'dr', 'hy', 'ws', 'hw', 'sc', 'ar', 'ex', 'ro', 'qu', 'pd', 'st', 'pi', 'mu', 'at', 'co', 'xm', 'ea', 'tg', 'va', 'ha', 'bk')
# above, below, what's on it, the light of that, trim, its picture. A row for everybody; each has one or two of these its own way
PAL = {
    'lu': dict(_=('#2f7a3c', '#24592e', '#f0c040', '#fff2b0', '#e8c04a', 'clover'), celi=('#f2ead0', '#2b6b38', '#3fae50', '#d8ffc8', '#e8c04a', 'horseshoe'), ava=('#1f5a34', '#efe6c4', '#f0c040', '#fff2b0', '#f0c040', 'clover'), pearlq=('#7ac86a', '#f4ecd0', '#f0c040', '#fff8d0', '#2f7a3c', 'clover'), leo=('#24592e', '#3a3020', '#f0c040', '#fff2b0', '#c89a30', 'horseshoe'), cecil=('#1e5a30', '#123a1e', '#f0c040', '#fff2b0', '#f0c040', 'clover')),
    'bl': dict(_=('#5a0f18', '#2a0a10', '#d8283a', '#ff9a8a', '#c8a878', 'moon'), celi=('#241318', '#6a1420', '#e03848', '#ffb0a0', '#8a8a96', 'moon'), ava=('#2a0a14', '#7a1222', '#ff4a50', '#ffd0c0', '#d8b04a', 'drip'), pearlq=('#8a1a2c', '#3a0c18', '#ffb0a0', '#fff0e8', '#e8d0b0', 'moon'), leo=('#3a0e16', '#1c1014', '#d8283a', '#ff9a8a', '#8a2a30', 'moon'), cecil=('#4a0c18', '#22060c', '#e03040', '#ffa090', '#d8a050', 'moon')),
    'do': dict(_=('#e4eaee', '#2f8a90', '#3cc8b8', '#dffff8', '#ffc84a', 'ringed'), celi=('#26325e', '#1c2444', '#3cc8b8', '#c8fff4', '#ffd24a', 'ringed'), ava=('#1f9a94', '#eef4f4', '#ffd24a', '#fff8d8', '#ffffff', 'ringed'), pearlq=('#f4f6f8', '#4ad0c0', '#ff9ac0', '#ffe8f2', '#ffd24a', 'paw'), leo=('#26325e', '#2a3040', '#3cc8b8', '#c8fff4', '#ffd24a', 'ringed'), cecil=('#dfe8ec', '#2a8088', '#3cc8b8', '#e8fffa', '#ffd24a', 'ringed')),
    'vo': dict(_=('#25272d', '#1d1a26', '#5cff70', '#e8ffe8', '#6c5f80', 'ringed'), celi=('#2b2538', '#1a1c22', '#5cff70', '#e8ffe8', '#565e6c', 'eye'), ava=('#1d1f26', '#352c48', '#8aff8a', '#f0fff0', '#7c708f', 'eye'), pearlq=('#3a3050', '#1f2128', '#b0ff5a', '#f8ffe0', '#8a7ab0', 'ringed'), leo=('#2a2c33', '#1a1b20', '#5cff70', '#e8ffe8', '#4a505c', 'eye'), cecil=('#221c30', '#14121c', '#5cff70', '#e8ffe8', '#6c5f80', 'eye')),
    'dr': dict(_=('#1c1226', '#120a1a', '#d03af0', '#ffc8ff', '#5a3a78', 'eye'), celi=('#241a34', '#150d20', '#ff4ac0', '#ffd8f4', '#6a5a8a', 'skull'), ava=('#160c20', '#3a1450', '#e060ff', '#ffe0ff', '#9a7ac0', 'eye'), pearlq=('#3a1446', '#1a0a24', '#ff70e0', '#ffe8fc', '#c8a0e0', 'crown'), leo=('#1a1420', '#100c16', '#c83af0', '#f8d0ff', '#4a3a60', 'skull'), cecil=('#140a1e', '#0a0610', '#d03af0', '#ffc8ff', '#5a3a78', 'eye')),
    'hy': dict(_=('#fbf6ea', '#f4ead0', '#e8b840', '#fffbe0', '#f0cc60', 'wing'), celi=('#eef2fa', '#dfe6f4', '#e8b840', '#fffbe0', '#9ac0f0', 'star'), ava=('#fffaf0', '#f0dca0', '#e8a830', '#fff8d0', '#f0cc60', 'sun'), pearlq=('#fff4f4', '#f8e4c8', '#e8b840', '#fffbe0', '#ffc8d8', 'wing'), leo=('#f0ece0', '#c8c0b0', '#e8b840', '#fffbe0', '#d8a838', 'sun'), cecil=('#f6f0e0', '#e0d0a0', '#e8b840', '#fffbe0', '#e8b840', 'sun')),
    'ws': dict(_=('#e8dcc4', '#8a5a34', '#c84a3a', '#ffe0b0', '#6a4024', 'badge'), celi=('#3f6090', '#5a3a24', '#e8c04a', '#fff2c0', '#8a5a34', 'star'), ava=('#a83c30', '#7a4a2a', '#f0d08a', '#fff4d0', '#e8c04a', 'horseshoe'), pearlq=('#f8f2e6', '#4a78a8', '#c84a3a', '#fff0d8', '#8a5a34', 'badge'), leo=('#8a7a60', '#3c4a68', '#e8c04a', '#fff2c0', '#5a3a22', 'badge'), cecil=('#7a4e2e', '#4a2c18', '#e8c04a', '#fff2c0', '#c89a5a', 'badge')),
    'hw': dict(_=('#e8802a', '#2a1c34', '#2a1c34', '#ffd24a', '#8a4ac0', 'pumpkin'), celi=('#3a2a4a', '#1e1628', '#e8802a', '#ffd24a', '#a8c84a', 'bat'), ava=('#4a2a68', '#221430', '#f0903a', '#ffe08a', '#e8802a', 'bat'), pearlq=('#f0a04a', '#5a2a7a', '#fff4e0', '#5a2a7a', '#fff0d8', 'ghost'), leo=('#2c2430', '#1c1820', '#e8802a', '#ffd24a', '#6a4a34', 'pumpkin'), cecil=('#33224a', '#1a1026', '#f08a2a', '#ffe08a', '#f08a2a', 'pumpkin')),
    # (7.4, the owner: "Black market outfits for our main followers would be a fun thing to add, unlocked when visiting a black market for the first time. Shady and rugged looking")
    'bk': dict(emma=('#4a4254', '#352e3c', '#e0b040', '#fff0b0', '#74502f', 'key'), celi=('#3c4a42', '#3a3a42', '#5ad0a0', '#d8fff0', '#5e4430', 'eye'), ava=('#54304a', '#33283a', '#d8a040', '#fff0c0', '#57392a', 'coin'), pearlq=('#2f4454', '#28303e', '#e0b878', '#ffffff', '#6e4c3a', 'coin'), leo=('#524a3a', '#3a352c', '#c8743a', '#ffd8a8', '#4a3222', 'key'), cecil=('#443a50', '#2c2538', '#8ad05a', '#f0ffc8', '#5e4532', 'eye')),
    'sc': dict(_=('#0e2c36', '#071820', '#29dfeb', '#d8ffff', '#1f6a78', 'sculk'), celi=('#1c3440', '#0a1a22', '#38e8f0', '#e0ffff', '#8a9aa0', 'soul'), ava=('#08222c', '#0f4450', '#29dfeb', '#d8ffff', '#c8d8c8', 'sculk'), pearlq=('#14505c', '#0a2630', '#70f8f0', '#f0ffff', '#3a9aa0', 'sculk'), leo=('#122830', '#0a161c', '#29dfeb', '#d8ffff', '#2a5a66', 'soul'), cecil=('#0a2630', '#05141a', '#29dfeb', '#d8ffff', '#1f6a78', 'sculk')),
    'ar': dict(_=('#dff2fc', '#3a68b8', '#6af0b8', '#f4fff8', '#b48aff', 'flake'), celi=('#28406e', '#1a2850', '#5af0c0', '#e8fff8', '#c8e8ff', 'flake'), ava=('#20305e', '#4a3a9a', '#6affc0', '#f0fff8', '#e8f4ff', 'star'), pearlq=('#e8e0ff', '#5aa8d8', '#ff9ae8', '#fff0fc', '#8affd0', 'flake'), leo=('#3a5878', '#26364e', '#5af0c0', '#e8fff8', '#c8e8ff', 'flake'), cecil=('#223868', '#14224a', '#6affc0', '#f0fff8', '#b48aff', 'star')),
    'ex': dict(_=('#d8c08a', '#6a7a3e', '#8a5a34', '#f4e4b8', '#7a4a28', 'leaf'), celi=('#6a7a4a', '#8a7450', '#e0a040', '#ffe8b8', '#5a4028', 'pick'), ava=('#c8a868', '#5a6a38', '#e86a4a', '#ffe0c8', '#6a4424', 'leaf'), pearlq=('#e8dcb0', '#8a9a50', '#f08a5a', '#fff0d0', '#8a5a34', 'leaf'), leo=('#8a8058', '#5a5236', '#c89a50', '#f0dcae', '#4a3420', 'leaf'), cecil=('#7a7440', '#4a4a28', '#c8a050', '#f4e4b8', '#8a5a34', 'leaf')),
    'st': dict(_=('#e4d4b4', '#6a4428', '#c8803a', '#ffe0a0', '#b87333', 'gear'), celi=('#54707a', '#4a3426', '#d8953f', '#ffe8b0', '#b87333', 'gear'), ava=('#5a2a34', '#3c2a24', '#d8a040', '#fff0c0', '#c8964a', 'gear'), pearlq=('#8ab8a8', '#7a5238', '#d8953f', '#ffe8b0', '#b87333', 'gear'), leo=('#5a4a3a', '#382e28', '#d08a3a', '#ffe0a0', '#a8682e', 'gear'), cecil=('#4a3428', '#2a1e1a', '#d8953f', '#ffe8b0', '#b87333', 'gear')),
    'xm': dict(_=('#2f7a42', '#c8303a', '#f4f0e8', '#ffffff', '#f4f0e8', 'cane'), celi=('#7a4a2c', '#5a3420', '#e8d4b8', '#fff4e0', '#c8303a', 'tree'), ava=('#c02c38', '#a02430', '#f4f0e8', '#ffffff', '#f8f6f2', 'cane'), pearlq=('#f4f8fc', '#c8d8f0', '#f0c040', '#fff6d0', '#f0c040', 'star'), leo=('#a82a34', '#2c4a34', '#f4f0e8', '#ffffff', '#f4f0e8', 'tree'), cecil=('#c02c38', '#8a1c28', '#f4f0e8', '#ffffff', '#f8f6f2', 'cane')),
    'ea': dict(_=('#ffd0e4', '#fff4c0', '#8ad0a8', '#ffffff', '#b8a0f0', 'egg'), celi=('#b8dcf8', '#8ab8e8', '#ff9ac8', '#ffffff', '#fff0a0', 'egg'), ava=('#fff0a8', '#ffffff', '#ff9ac0', '#8ad0a8', '#8ad0a8', 'blossom'), pearlq=('#c8f0dc', '#e8d0ff', '#ff8ab8', '#ffffff', '#ffd870', 'egg'), leo=('#c8e0c0', '#a89878', '#f08a3a', '#5aa04a', '#f4ecd8', 'carrot'), cecil=('#d8c0f8', '#a88ad8', '#ffe070', '#ff9ac8', '#ffe070', 'egg')),
    'tg': dict(_=('#c8642a', '#7a3a1e', '#f0b040', '#ffe0a0', '#f4e4c0', 'turkey'), celi=('#8a4a24', '#4a3426', '#e8a030', '#ffe0a0', '#5a6a34', 'leaf'), ava=('#a83c2a', '#e8d8b8', '#e8a030', '#fff0c0', '#5a6a34', 'wheat'), pearlq=('#e8a840', '#8a2c34', '#fff0c8', '#ffffff', '#f4d890', 'wheat'), leo=('#5a4636', '#3a2e26', '#e8a030', '#ffe0a0', '#e8dcc4', 'leaf'), cecil=('#8a4a24', '#5a2a18', '#e8622a', '#ffd870', '#f0b040', 'turkey')),
    'va': dict(_=('#ff8ab8', '#ffe4f0', '#e8304a', '#ffffff', '#ffffff', 'heart'), celi=('#8a1424', '#2a1016', '#ff4a6a', '#ffc0cc', '#17171c', 'heart'), ava=('#d83a52', '#fff0f2', '#ffffff', '#ffb0c0', '#ffffff', 'heart'), pearlq=('#ff5a8a', '#c81e4a', '#ffffff', '#ffe0ea', '#f0c040', 'heart'), leo=('#f8f4f2', '#5a1a26', '#d02a44', '#ff9aa8', '#a81e34', 'heart'), cecil=('#ffd8e6', '#ff9ac0', '#e8304a', '#ffffff', '#f0c040', 'heart')),
    'ha': dict(_=('#7a94a0', '#55505e', '#5a2a2a', '#8a3a34', '#4a4a44', 'web'), celi=('#1a1218', '#3a0a16', '#c81e30', '#ff8a8a', '#a8162a', 'bat'), ava=('#2a1a3c', '#1a1026', '#9a5ae0', '#c8ff6a', '#6a3aa0', 'web'), pearlq=('#5a9a94', '#2c5a5c', '#c8fff0', '#ffffff', '#c8b070', 'jolly'), leo=('#141418', '#141418', '#f0ece0', '#ffffff', '#1c1c22', 'bone'), cecil=('#e8782a', '#a84c14', '#ffd24a', '#fff2a0', '#4a7a34', 'pumpkin')),
    'co': dict(_=('#f4f2ee', '#3a5a8a', '#ff5aa0', '#ffd0e4', '#1c1c22', 'bolt'), celi=('#c8ccd4', '#24262c', '#ffd24a', '#fff2b0', '#17171c', 'bolt'), ava=('#20b0a8', '#f4ecd8', '#ff9a4a', '#ffe8b0', '#fff4e0', 'palm'), pearlq=('#ff7a9a', '#2a2a32', '#ffe066', '#fff8d0', '#1c1c22', 'palm'), leo=('#f0f0ee', '#33507c', '#c83a3a', '#ffb0a0', '#1a1a1f', 'bolt'), cecil=('#1c1c22', '#101014', '#ff5aa0', '#ffd0e4', '#5ae0ff', 'bolt')),
    'at': dict(_=('#ff7ab8', '#e8f0f8', '#ffffff', '#ffffff', '#ffffff', 'n7'), celi=('#1e3a6a', '#16284a', '#ff8a2a', '#ffc080', '#ff8a2a', 'n1'), ava=('#20a098', '#f0f4f4', '#ffffff', '#ffffff', '#f0c040', 'n2'), pearlq=('#ff6a5a', '#fff0e8', '#ffffff', '#ffffff', '#40c0c8', 'n3'), leo=('#3a6ac0', '#2a3448', '#ffffff', '#ffffff', '#c8d0dc', 'n4'), cecil=('#5a2a9a', '#2a1448', '#ffffff', '#ffe066', '#ffe066', 'n9')),
    'mu': dict(_=('#f4ead6', '#c8343a', '#c8343a', '#ffffff', '#e8d8b8', 'shroom'), celi=('#8a6a4c', '#6a4a34', '#d8b48a', '#fff4e0', '#c8a078', 'shroom'), ava=('#f0e4d0', '#8a3a2e', '#c8343a', '#fff4ec', '#d8c4a0', 'shroom'), pearlq=('#fff0f4', '#d85a8a', '#d85a8a', '#ffffff', '#f4d8e4', 'shroom'), leo=('#7a5e46', '#4c3a2c', '#c8a070', '#fff0d8', '#a88460', 'shroom'), cecil=('#a82e34', '#5a1a1e', '#f4ead6', '#ffffff', '#f4ead6', 'shroom')),
    'pi': dict(_=('#f6f0e2', '#a02c34', '#2a2430', '#f0c040', '#2c3a5c', 'jolly'), celi=('#ece6d8', '#26304c', '#f0c040', '#fff2b0', '#a02c34', 'anchor'), ava=('#7a1e34', '#2a2030', '#f0c040', '#fff2b0', '#e8c04a', 'jolly'), pearlq=('#fbf6ea', '#1f7a80', '#f0c040', '#fff2b0', '#e0605a', 'anchor'), leo=('#d8d0c0', '#3a2e28', '#f0c040', '#fff2b0', '#26304c', 'jolly'), cecil=('#23243c', '#141424', '#e8e0d0', '#f0c040', '#a02c34', 'jolly')),
    'ro': dict(cecil=('#4a1a5e', '#2c0e3a', '#f0c040', '#fff2b0', '#f0c040', 'lys'), demo=('#1f4a78', '#17304e', '#f0c040', '#fff2b0', '#f0c040', 'wheat')), 'qu': dict(emma=('#ff9ccc', '#f6eefc', '#f0c040', '#fff6d0', '#f0c040', 'heart')), 'pd': dict(demo=('#2a2622', '#1c1a18', '#6ab04a', '#c8f09a', '#5a4630', 'beaker')),
    # (Cecil's of what the others have already)
    'sp': dict(leo=('#8aa878', '#8a7a58', '#f4d0dc', '#fff4b8', '#c8b080', 'blossom'), cecil=('#8ab86a', '#5a7a44', '#ff9ac8', '#fff4b8', '#f4e8c0', 'blossom')), 'su': dict(leo=('#e8dcc0', '#7a8a98', '#e8a040', '#fff0b0', '#5a7a9a', 'sun'), cecil=('#f0d490', '#c88a4a', '#f08a3a', '#fff4b8', '#5ab8c0', 'sun')), 'au': dict(leo=('#8a4a2a', '#4a3c30', '#d8a040', '#ffe0a0', '#6a4428', 'leaf'), cecil=('#a8502a', '#6a2e1c', '#f0b040', '#ffe8a8', '#7a5a2a', 'leaf')), 'wi': dict(leo=('#3a5470', '#2c3440', '#e8eef4', '#ffffff', '#e8e4dc', 'flake'), cecil=('#5a86b8', '#34547e', '#ffffff', '#e8f8ff', '#f4f8fc', 'flake')),
    'ne': dict(cecil=('#3a2028', '#1e1014', '#ff7a1f', '#ffe27a', '#d8502a', 'flame')), 'en': dict(cecil=('#2a1c50', '#160e2e', '#e4b8ff', '#ffffff', '#ece6ae', 'chorus')), 'hl': dict(cecil=('#23303a', '#141c22', '#3fd0c8', '#d8fffb', '#c8a24a', 'crown')), 'cv': dict(cecil=('#5a4a3a', '#33291f', '#a56ae0', '#f0d8ff', '#c89a50', 'crystal')),
}
import retro_art                                                 # (5.5: rt rp gz g4)
pal = lambda s, who: PAL[s].get(who) or PAL[s]['_']
GLOWS = {'vo', 'dr', 'sc', 'ar', 'do', 'ne', 'hl', 'bl'}


def cloths(s, who):
    """{t sleeves, f front, s below, l trim, x something else, e what's lit}"""
    c0, below, c1, c2, tr, pic = pal(s, who); id = 'n2' + who + s; T = lambda c, w='twill', f=2, n='t': Cloth(c, id + n, w, f)
    satin = 'satin' if s in ('do', 'hy', 'qu', 'ro') or who == 'ava' and s in ('bl', 'dr', 'ar', 'lu') else 'none' if s == 'vo' else 'knit' if s == 'sc' and who in ('celi', 'leo') else 'twill'
    t, f, k, l, x, e = T(c0, satin, 2), T(c0, satin, 1, 'f'), T(below, 'satin' if s in ('hy', 'qu', 'ar') else 'twill', 3, 's'), T(tr, 'twill' if s in ('ws', 'ex', 'lu', 'pd', 'pi', 'bk') else 'none' if s == 'st' else 'satin', 0, 'l'), T(below, 'twill', 1, 'x'), T(c1, 'none', 0, 'e'); q = (t, f)
    [e.shade(x_, y, 40 * (1 - ((x_ % 16 - 8) ** 2 + (y % 16 - 8) ** 2) ** .5 / 9)) for x_ in range(64) for y in range(64)]
    seam = lambda c, xs, col, a=0, b=64: [c.put(x_, y, col, 0, .85) for x_ in xs for y in range(a, b) if y % 4 < 2]
    if s == 'lu':
        for c in q: c.stripes(below if who != 'celi' else '#e0d4ac', 12, 4)
        front(f, tr, 'b', '#ffd24a'); f.pic(pic, 40, 12, c1, c2, 2); f.band(56, 6, tr, c1, 'dot'); k.plaid(c0 if who != 'celi' else '#4a9a58', c1); k.band(54, 6, tr, c2, 'zig'); [k.pic('clover', 3 + i * 16, 28, '#7ad86a' if who != 'ava' else '#2f7a3c', c2) for i in range(4)]
    elif s == 'bl':
        [c.stars(12, (c1,)) for c in q]; front(f, tr, 'd', tr); f.pic(pic, 25, 10, c1, c2, 2); f.band(57, 5, c1, tr, 'zig'); k.gathers(); k.down(below, .1, .9); k.cracks(c1, c2, 7, 30); [k.pic('moon' if i % 2 else 'drip', 3 + i * 16, 24, c1, c2) for i in range(4)]; k.torn('#12060a', 56); t.band(4, 3, c1)
    elif s == 'do':
        seam(f, (14, 49), c1); front(f, c1, 'z'); f.pic(pic, 8, 14, c1, tr, 2); f.band(28, 5, c1, tr, 'dot'); f.band(57, 5, tr); t.band(10, 4, c1); t.band(16, 1, tr); k.pleats(16, .7); k.band(50, 4, c1); k.band(56, 5, tr, c2, 'dot'); [k.pic('ringed', 4 + i * 16, 28, c1, tr) for i in range(4)]
    elif s == 'vo':
        for c in (t, f, k):
            for y in range(64):
                for x_ in range(64): d = (y + 3 * math.sin(x_ % 16 / 16 * math.pi)) % 10; c.shade(x_, y, 18 if d < 1 else -14 if d > 8.6 else 2); x_ % 16 == 0 and c.shade(x_, y, -16)
        for c, y0 in ((f, 30), (t, 28), (k, 46)):
            for y in range(y0 - 2, y0 + 5): [c.put(x_, y, c1, 34 - 16 * abs(y - y0 - 1), 1 if abs(y - y0 - 1) < 2 else .3) for x_ in range(64)]
        f.pic(pic, 25, 8, c1, c2, 2); [f.put(x_, y, tr, 20) for x_ in (12, 51) for y in (8, 22, 42, 54)]; [k.put(x_, y, c1, 10, .8) for x_ in (15, 16, 47, 48) for y in range(6, 44)]
        x = T(tr, 'none', 0, 'x'); [x.shade(a, b, 16 if b % 8 < 1 else -12 if b % 8 > 6 else 0) for a in range(64) for b in range(64)]
    elif s == 'dr':
        [c.cracks(c1, c2, 5, 24) for c in q]; f.pic(pic, 22, 12, c1, c2, 3); [f.chains(y, tr) for y in (40,)]; f.band(57, 5, tr, c1, 'zig'); k.gathers(); k.down('#0a0610', .2, .8); k.cracks(c1, c2, 11, 42); [k.pic('eye', 4 + i * 16, 22, c1, c2) for i in range(4)]; k.torn('#07040c', 52)
    elif s == 'hy':
        [c.stars(16, (c2, '#ffffff')) for c in q]; front(f, tr, 'p' if who != 'leo' else 'l', c1); f.pic(pic, 25, 8, c1, c2, 2); f.band(56, 6, c1, c2, 'cross'); t.band(8, 4, c1, c2, 'dot'); k.gathers(); k.vine(26, c1, c2, 'star', tr); k.band(46, 2, c1); k.band(52, 8, c1, c2, 'cross')
    elif s == 'ws':
        [seam(c, (10, 53), tr) for c in q]; front(f, tr, 'b', '#d8c8a0'); f.pic(pic, 8, 12, '#e8c04a', c2, 2); [[f.put(x_, y, tr, -8 if y != 28 else 14, .9) for x_ in range(40, 56)] for y in (28, 29, 40)]
        if who in ('celi',): [c.plaid('#2c4468', '#e8dcc4') for c in q]
        for i in range(0, 64, 3): h = 46 + (i * 7) % 5; [k.put(i, y, below, -26) for y in range(h, 64)]; [k.put(i + 1, y, below, 14) for y in range(h, 64)]
        seam(k, (15, 47), '#e8c888'); k.band(40, 4, tr, '#e8c04a', 'zig'); [k.pic('star', 4 + i * 16, 24, '#e8c04a', c2) for i in range(4)]
    elif s == 'hw':
        [c.stripes(tr if who in ('_',) else below, 16, 5) for c in (t,)]; f.pic(pic, 22, 14, c1, c2, 3); front(f, tr, 'n'); f.band(57, 5, tr, c1, 'zig'); k.gathers(); k.stars(26, (c2, '#e8802a')); [k.pic(('pumpkin', 'bat', 'ghost', 'bat')[i], 4 + i * 16, 26, ('#f08a2a', '#0e0a14', '#f8f0e8', '#0e0a14')[i], ('#4a2a10', c2, '#2a1c34', c2)[i]) for i in range(4)]; k.scallop(54, '#e8802a')
    elif s == 'sc':
        for c in (t, f, k):
            for _ in range(24): a, b, r = c.r.randrange(64), c.r.randrange(64), c.r.uniform(1, 3.4); [c.put(a + i, b + j, c1, 20 - 16 * math.hypot(i, j), .8 if math.hypot(i, j) < r * .5 else .35) for i in range(-3, 4) for j in range(-3, 4) if math.hypot(i, j) < r]
        f.pic(pic, 25, 14, c1, c2, 2); f.band(57, 5, tr, c1, 'wave'); k.down('#041016', .2, .7); k.vine(24, c1, c2, 'sculk', tr); k.torn('#030c10', 55)
    elif s == 'ar':
        for c, a0, w in ((f, 14, 14), (t, 10, 12), (k, 20, 26)):
            for y in range(64):
                for x_ in range(64):
                    d = (y - a0 - 5 * math.sin(x_ / 9)) / w
                    if 0 <= d <= 1: g = [int(p + (u - p) * d) for p, u in zip(rgb(c1), rgb(tr if tr[1] > '9' or who != '_' else '#b48aff'))]; c.put(x_, y, tuple(g), 16 * math.sin(x_ / 3), .85 * (1 - abs(d - .4)))
        [c.stars(26, (c2, '#ffffff')) for c in (t, f)]; k.stars(50, (c2, '#ffffff')); [k.pic('flake', 4 + i * 16, 44, '#ffffff', c2) for i in range(4)]; f.pic(pic, 25, 32, '#ffffff', c2, 2); k.band(58, 5, c2, tr, 'wave')
    elif s == 'ex':
        [seam(c, (8, 55), tr) for c in q]; front(f, tr, 'b', '#c8a050')
        for a in (8, 42): [[f.put(x_, y, c0, -16 if y in (18, 31) or x_ in (a, a + 13) else 9 if y == 19 else -4) for x_ in range(a, a + 14)] for y in range(18, 32)]; [f.put(x_, 22, tr) for x_ in range(a, a + 14)]; f.put(a + 6, 21, '#e8c878', 30); f.put(a + 7, 21, '#e8c878', 10)
        [k.pic(('leaf', 'paw', 'leaf', 'pick')[i], 4 + i * 16, 24, c1, c2) for i in range(4)]; seam(k, (15, 31, 47, 63), tr); k.band(54, 7, tr, c1, 'dot')
    elif s == 'xm':
        if who in ('leo', 'emma'):
            for c in q: [[c.put(x_, y, c1, 0, .95) for x_ in range(64) for y in rows if (x_ + y) % 4 < 2] for rows in ((10, 11), (20, 21), (46, 47))]; c.band(30, 2, below, c1)
            [f.pic(pic if i % 2 else 'flake', 4 + i * 15, 34, c1, '#ffd24a', 1) for i in range(4)]
        else: front(f, tr if who != 'pearlq' else '#f0c040', 'b', '#ffd24a'); [c.stars(18, (c2, '#ffe9a0')) for c in q if who == 'pearlq']; who == 'celi' and [c.shade(a, b, 10 if (a * 7 + b * 5) % 11 < 4 else -4) for c in q for a in range(64) for b in range(64)]
        k.gathers(); [k.pic(('tree', 'flake', 'cane', 'star')[i], 4 + i * 16, 24, '#f4f0e8' if below != '#c8d8f0' else '#ffffff', '#ffd24a') for i in range(4)]; k.band(48, 3, tr); l = fur('#f8f6f2', id + 'w') if who != 'celi' and who != 'pearlq' else l
    elif s == 'ea':
        [[c.pic(pic, a, b, ('#ff9ac8', '#8ad0a8', '#b8a0f0', '#ffd870', '#8ac8f0')[(a + b) % 5], c2, 1) for a, b in ((4, 6), (24, 4), (46, 10), (12, 26), (36, 24), (54, 32), (6, 46), (28, 46), (48, 52))] for c in q]; front(f, tr, 'b', c1)
        k.stripes('#ffffff', 8, 3); [k.pic('egg', 4 + i * 16, 22, ('#ff9ac8', '#8ad0a8', '#b8a0f0', '#8ac8f0')[i], '#ffffff') for i in range(4)]; k.scallop(46, '#ffffff'); k.band(56, 6, tr, '#ffffff', 'zig'); t.band(8, 4, tr, '#ffffff', 'zig')
    elif s == 'tg':
        [c.plaid(below if who not in ('ava',) else '#7a2a1c', c1) for c in q]; front(f, tr, 'b', c1); f.pic(pic, 40, 14, c1, c2, 1); k.gathers(); [k.pic(('leaf', 'wheat', 'pumpkin', 'turkey')[i], 4 + i * 16, 26, ('#e8a030', '#f0d080', '#f08a2a', '#c8642a')[i], c2) for i in range(4)]; k.vine(46, c1, '#c8382a', 'leaf', '#6a7a34'); k.band(56, 6, tr, c1, 'dot')
    elif s == 'va':
        [[c.pic('heart', a, b, c1, c2, 1) for a, b in ((4, 8), (26, 4), (48, 12), (14, 30), (40, 28), (4, 50), (30, 50), (52, 46))] for c in q if who not in ('leo', 'celi')]; front(f, tr, 'l' if who != 'leo' else 'b', c1); f.pic('heart', 22, 12, c1, c2, 3); k.gathers(); [k.pic('heart', 2 + i * 11, 20 + 12 * (i % 2), c1, c2) for i in range(6)]; k.scallop(48, '#ffffff' if who != 'celi' else '#ff4a6a'); k.band(57, 4, tr)
    elif s == 'ha':
        if who == 'emma':                                    # (what's left of a very nice dress)
            for c in (t, f, k): [c.shade(a, b, c.r.uniform(-16, 6)) for a in range(64) for b in range(64)]; c.torn('#2a2630', 50); [[c.put(a + i, b + (i % 2), '#2a2220', 0, .9) for i in range(9)] for a, b in ((8, 16), (38, 30), (20, 44))]
            [[f.put(a + i, b + j, c1, c.r.uniform(-10, 10), .8) for i in range(-4, 5) for j in range(-4, 5) if math.hypot(i, j) < c.r.uniform(2, 4.6)] for a, b in ((16, 22), (44, 40), (30, 52))]
        elif who == 'leo':                                     # (bones, on black)
            [[f.put(a, b, c1, 0, 1) for a in range(8, 56) if abs(a - 32) > 3 and abs(a - 32) < 22 - (b - 10) * .16] for y0 in (12, 21, 30, 39) for b in range(y0, y0 + 4)]; [[f.put(a, b, c1, 0, 1) for a in range(29, 36)] for b in range(6, 60) if b % 6 < 5]; [[t.put(a, b, c1, 0, 1) for a in range(64) if 5 <= a % 16 <= 10 or b % 31 < 3 and 3 <= a % 16 <= 12] for b in range(64)]; k.band(20, 8, c1)
        elif who == 'celi': front(f, '#f4f0ec', 'b', c1); k.stripes('#5a0e1c', 8, 2); k.torn('#0a0508', 56); f.pic('bat', 42, 12, c1, c2, 1)
        elif who == 'ava': [c.stars(18, (c1, c2)) for c in (t, k)]; front(f, c1, 'd', c2); [k.pic(('moon', 'web', 'bat', 'star')[i], 4 + i * 16, 24, c1, c2) for i in range(4)]; k.torn('#0c0814', 54)
        elif who == 'pearlq': [[c.shade(a, b, 14 * math.sin(a * .3 + b * .2)) for a in range(64) for b in range(64)] for c in (t, f, k)]; front(f, tr, 'd', tr); k.down('#0e2c30', .3, .7); k.torn('#0a2024', 50); [k.pic(('jolly', 'anchor')[i % 2], 4 + i * 16, 22, c1, below) for i in range(4)]
        else: [c.pleats(8, 1.3) for c in q]; f.pic('pumpkin', 18, 10, '#2a1408', c2, 4)
    elif s == 'co':
        if who in ('ava', 'pearlq'): [[c.pic(pic, a, b, c1 if (a + b) % 3 else '#ffffff', c2, 1) for a, b in ((3, 4), (20, 12), (38, 3), (52, 16), (8, 24), (28, 30), (46, 36), (4, 44), (22, 50), (50, 54))] for c in q]; front(f, tr, 'b', '#fff4e0')
        elif who == 'cecil': [f.pic(pic, a, b, c1, c2, 1) for a, b in ((25, 14), (6, 40), (48, 40))]; [[t.put(x_, y, tr, 0, .9) for x_ in range(64)] for y in (20, 21)]
        else: f.pic(pic, 22, 14, c1, c2, 3)
        [seam(k, (13, 29, 45, 61), '#e0b070') for _ in (0,)]; k.band(4, 2, '#e0b070'); [k.cracks('#c8d8ea', '#ffffff', 5, 10) for _ in (0,) if who in ('emma', 'leo')]; [x.shade(a, b, 14 if (a - b) % 13 < 2 else 0) for a in range(64) for b in range(64)]
        x = Cloth('#1c1c22' if who not in ('ava', 'pearlq') else tr, 'cool' + who, 'none', 1); [x.shade(a, b, 20 if (a * 3 + b) % 17 < 2 else 0) for a in range(64) for b in range(64)]
    elif s == 'at':
        for c in q: [[c.put(x_ + j, y, tr, 0, .95) for j in range(3)] for x_ in ((3, 58) if c is f else (6, 26, 46)) for y in range(64)]
        f.pic(pic, 22, 16, c1, c1, 3); f.band(6, 2, tr); t.band(4, 2, tr); [[k.put(x_ + j, y, c0, 0, .95) for j in range(3)] for x_ in (5, 21, 37, 53) for y in range(64)]; k.band(56, 5, c0)
    elif s == 'mu':
        for _ in range(9): a, b, q0 = k.r.randrange(64), k.r.randrange(6, 58), k.r.uniform(2.2, 4.4); [k.put(a + i, b + j, c2, 6 - 5 * math.hypot(i, j)) for i in range(-5, 6) for j in range(-5, 6) if math.hypot(i, j) < q0]
        [c.pleats(8, .5) for c in (t,)]; front(f, tr, 'b', c1); f.pic(pic, 8, 14, c1, c2, 2); f.pic(pic, 44, 34, c1, c2, 1); k.scallop(56, tr); [l.shade(a, b, -14 if a % 4 == 0 else 4) for a in range(64) for b in range(64)]
        if who == 'cecil': [[[c.put(a + i, b + j, c2, 6 - 5 * math.hypot(i, j)) for i in range(-5, 6) for j in range(-5, 6) if math.hypot(i, j) < q0] for a, b, q0 in ((9, 9, 3.4), (30, 22, 4.2), (52, 12, 3), (14, 40, 4), (46, 44, 3.6), (28, 56, 2.8), (60, 32, 2.6))] for c in q]
    elif who == 'leo' and s in ('sp', 'su', 'au', 'wi'):
        if s == 'sp': [c.stripes('#7a9868', 16, 3) for c in q]; front(f, '#f4ead0', 'b', '#8a6a3a'); f.pic(pic, 44, 12, c1, c2, 1); f.band(56, 6, tr, c1, 'dot')
        elif s == 'su': [c.stripes('#c8d4dc', 9, 2) for c in q]; front(f, '#e8dcc0', 'b', '#c8a060'); f.pic(pic, 44, 12, c1, c2, 1)
        elif s == 'au': [c.plaid('#5a2a1c', '#e0a850') for c in q]; front(f, '#6a3018', 'b', '#e8d0a0')
        else: [[c.put(x_, y, c1, 0, .9) for x_ in range(64) for y in (14, 15, 26, 27) if (x_ + y) % 4 < 2] for c in q]; [f.pic(pic, a, 32, c1, c2, 1) for a in (8, 28, 48)]; [c.band(38, 2, c1) for c in q]
        k.shade(0, 0, 0)
    elif s == 'st':
        [seam(c, (12, 51), '#8a5a30') for c in q]; [c.stripes(below, 16, 2) for c in (t,)]; front(f, tr, 'd', '#e8b860'); f.pic(pic, 6, 12, c1, c2, 2); f.pic(pic, 46, 34, tr, c2, 2); f.band(56, 6, tr, '#ffe0a0', 'dot'); t.band(10, 3, tr, '#ffe0a0', 'dot')
        k.pleats(16, .6); [k.pic(pic, 4 + i * 16, 20 + 8 * (i % 2), c1 if i % 2 else '#5ab09a', c2) for i in range(4)]; k.band(44, 2, tr); k.band(54, 7, tr, '#ffe0a0', 'dot'); [l.shade(a, b, 26 if (a % 8, b % 8) == (2, 2) else 18 if b % 16 < 2 else 0) for a in range(64) for b in range(64)]; [l.put(a, b, '#5ab09a', 0, .35) for a in range(64) for b in range(64) if (a * 7 + b * 13) % 41 == 0]
    elif s == 'pi':
        [c.stripes(below if who in ('_', 'emma', 'pearlq') else tr if who == 'celi' else tr if who == 'cecil' else below, 10, 4) for c in (t,)]; front(f, tr, 'l' if who != 'ava' else 'd', '#f0c040'); f.pic(pic, 25, 12, c1 if who != 'ava' else '#f6f0e2', c2, 2); k.gathers(); k.band(20, 3, '#f0c040'); [k.pic(('jolly', 'anchor')[i % 2], 4 + i * 16, 28, '#f6f0e2' if who != 'ava' or 1 else c1, below) for i in range(4)]; k.torn('#120e14', 57)
    elif s == 'qu':
        [c.stars(12, (c2, '#ffffff')) for c in q]; front(f, '#fff8fc', 'p', c1); f.pic('heart', 26, 26, c1, '#ff5aa0', 2); f.band(56, 7, c1, c2, 'cross'); t.band(6, 5, c1, '#ff5aa0', 'dot'); k.gathers(); k.down('#ffc8e4', .3, .8); k.vine(18, '#ff7ab8', c1, 'blossom', c1); k.vine(38, c1, '#ff5aa0', 'heart', '#7ac0a0'); k.scallop(46, '#ffffff'); k.band(54, 8, c1, '#ff5aa0', 'cross')
    elif s == 'ro':
        front(f, tr, 'd', c1); f.pic(pic, 25, 10, c1, c2, 2); f.band(56, 7, tr, c0, 'cross'); t.band(8, 4, tr, c0, 'dot'); k.gathers(); [k.pic(pic, 4 + i * 16, 22, c1, c2) for i in range(4)]; k.band(50, 9, tr, c0, 'cross'); [c.pic(pic, a, b, c1, c2) for c in q for a, b in ((4, 34), (52, 34))]
    elif s == 'bk':                                              # (worn through and mended, more than once, with whatever there was)
        def mend(c, a, b, w, h, col):
            [c.put(a + i, b + j, col, (7 if (i + j) % 4 == 0 else 0) - 9 * (j > h - 2), 1) for i in range(w) for j in range(h)]; [c.put(a + i, b + j, '#d8c8a0', 0, .9) for i in range(-1, w + 1) for j in range(-1, h + 1) if (i in (-1, w) or j in (-1, h)) and (i + j) % 3 == 0]
        old = ('#6a5a40', '#5a3a38', '#4a5a50'); front(f, tr, 'd', '#b08a48'); f.pic(pic, 40, 36, c1, c2, 1); mend(f, 8, 30, 11, 9, old[0]); mend(f, 45, 12, 8, 10, old[1]); mend(t, 10, 40, 12, 9, old[2]); mend(t, 42, 20, 9, 8, old[0]); k.gathers()
        for a, b, w, h, q_ in ((6, 20, 12, 11, 0), (30, 34, 13, 10, 1), (49, 14, 9, 12, 2)): mend(k, a, b, w, h, old[q_])
        k.band(48, 3, tr); [k.pic(pic, 5 + i * 32, 38, c1, c2) for i in range(2)]; [c.torn('#14100e', 57) for c in (k, t)]; [seam(c, (22, 41), '#b89a68') for c in (t, f)]; l.shade(0, 0, 0)
    elif s == 'pd':
        seam(f, (14, 49), tr); front(f, tr, 'd', '#c8a860'); f.pic(pic, 40, 40, c1, '#7ab04a', 1); [seam(c, (20, 43), '#4a4238') for c in (t, k)]; k.torn('#100e0c', 58); [k.pic('beaker', 4 + i * 16, 26, c1, '#7ab04a') for i in (1, 3)]
    if s in ('sp', 'su', 'au', 'wi', 'ne', 'en', 'hl', 'cv'):  # (Cecil's: one long piece of it, from his collar to the floor)
        [c.pic(pic, a, b, c1, c2) for c in q for a, b in ((6, 8), (40, 4), (24, 24), (50, 30), (8, 44), (38, 50))]; s in ('ne', 'cv') and f.cracks(c1, c2, 7, 26); s in ('en', 'hl') and [c.stars(40, (c2, c1)) for c in q]; s == 'wi' and f.stars(40); l.band(24, 8, c1, c2, 'dot')
    if who == 'cecil' and s not in ('sp', 'su', 'au', 'wi', 'ne', 'en', 'hl', 'cv'): l.band(26, 8, c1, c2, 'dot')
    l.shade(0, 0, 0); s in ('ws', 'ex') and seam(l, range(2, 64, 9), '#e8c888'); s == 'wi' and (l := fur('#f4f8fc', id + 'w')); s in ('hw',) and who == 'pearlq' and l.scallop(40, c1)
    r = dict(t=t, f=f, s=k, l=l, x=x, e=e)
    if s in retro_art.NEW: retro_art.sew(s, who, r, pal(s, who), Cloth)
    if who == 'leo': r['p'] = T(below, 'twill', 2, 'p'); r['b'] = T(tr if s in ('ws', 'ex') else below, 'twill', 1, 'b'); r['b'].band(34, 3, c1); r['c'] = T(c0, 'twill', 4, 'c'); r['c'].pic(pic, 21, 14, c1, c2, 3); r['c'].band(56, 6, tr, c1, 'zig'); s in ('dr', 'bl', 'sc') and r['c'].torn('#0a060e', 50); s in ('dr', 'bl') and r['c'].cracks(c1, c2, 8, 30)
    return r


# sleeves, below, neck, the rest (as fits_art.FITS)
CUT = {'bk': dict(_=('long', 'skirt', 'collar', ('belt',)), celi=('long', 'shorts', 'roll', ('belt',)), leo=('long', 'tunic', 'roll', ('belt', 'cape'))),
       'lu': dict(_=('puff', 'skirt', 'collar', ('sash', 'petti')), celi=('long', 'shorts', 'collar', ('belt',)), ava=('long', 'skirt', 'collar', ('belt',)), pearlq=('puff', 'skirt', 'round', ('sash', 'petti')), leo=('long', 'suit', 'collar0', ())),
       'bl': dict(_=('long', 'skirt', 'collar', ('belt',)), pearlq=('puff', 'skirt', 'open', ('sash',)), leo=('long', 'tunic', 'roll', ('belt', 'cape'))), 'do': dict(_=('long', 'skirt', 'round', ('belt',)), celi=('long', 'shorts', 'round', ('belt',)), pearlq=('puff', 'skirt', 'round', ('sash',)), leo=('long', 'tunic', 'roll', ('belt',))),
       'vo': dict(_=('long', 'skirt', 'roll', ('belt',)), celi=('long', 'shorts', 'roll', ('belt',)), leo=('long', 'tunic', 'roll', ('belt', 'cape'))), 'dr': dict(_=('long', 'skirt', 'collar', ('belt',)), leo=('long', 'tunic', 'roll', ('belt', 'cape'))),
       'hy': dict(_=('long', 'skirt', 'round', ('sash', 'petti')), pearlq=('puff', 'skirt', 'round', ('sash', 'petti')), leo=('long', 'tunic', 'roll', ('belt', 'cape'))), 'ws': dict(_=('long', 'skirt', 'collar', ('belt',)), celi=('long', 'shorts', 'collar', ('belt',)), leo=('long', 'suit', 'collar0', ())),
       'hw': dict(_=('puff', 'skirt', 'collar', ('sash', 'petti')), celi=('long', 'skirt', 'collar', ('belt',)), ava=('long', 'skirt', 'collar', ('petti',)), leo=('long', 'tunic', 'roll', ('belt', 'cape'))), 'sc': dict(_=('long', 'skirt', 'roll', ('belt',)), pearlq=('puff', 'skirt', 'roll', ('belt',)), leo=('long', 'tunic', 'roll', ('belt', 'cape'))),
       'xm': dict(_=('long', 'skirt', 'round', ('belt', 'petti')), celi=('long', 'shorts', 'collar', ('belt',)), ava=('long', 'skirt', 'fur', ('belt',)), leo=('long', 'suit', 'roll', ())), 'ea': dict(_=('puff', 'skirt', 'collar', ('sash', 'petti')), celi=('short', 'shorts', 'round', ()), leo=('long', 'suit', 'collar0', ())),
       'tg': dict(_=('long', 'skirt', 'collar', ('belt', 'petti')), celi=('long', 'shorts', 'collar', ('belt',)), leo=('long', 'suit', 'collar0', ())), 'va': dict(_=('puff', 'skirt', 'collar', ('sash', 'petti')), celi=('long', 'skirt', 'collar', ('belt',)), leo=('long', 'suit', 'collar0', ())), 'ha': dict(_=('short', 'skirt', 'round', ()), celi=('long', 'skirt', 'open', ('belt',)), ava=('long', 'skirt', 'open', ('belt',)), pearlq=('long', 'skirt', 'open', ('belt',)), leo=('long', 'suit', 'round', ())),
       'co': dict(_=('long', 'skirt', 'collar', ('belt',)), celi=('long', 'shorts', 'collar', ('belt',)), ava=('short', 'shorts', 'collar', ()), pearlq=('short', 'skirt', 'collar', ('belt',)), leo=('long', 'suit', 'collar0', ())), 'at': dict(_=('short', 'shorts', 'round', ()), leo=('short', 'suit', 'round', ())), 'mu': dict(_=('puff', 'skirt', 'round', ('sash', 'petti')), celi=('long', 'shorts', 'collar', ('belt',)), leo=('long', 'suit', 'collar0', ())), 'sp': dict(leo=('long', 'suit', 'collar0', ())), 'su': dict(leo=('short', 'suit', 'collar0', ())), 'au': dict(leo=('long', 'suit', 'collar0', ())), 'wi': dict(leo=('long', 'suit', 'roll', ())),
       'st': dict(_=('long', 'skirt', 'collar', ('belt',)), celi=('long', 'shorts', 'collar', ('belt',)), pearlq=('puff', 'skirt', 'collar', ('belt',)), leo=('long', 'suit', 'collar0', ())), 'pi': dict(_=('puff', 'skirt', 'open', ('belt',)), celi=('long', 'shorts', 'open', ('belt',)), ava=('long', 'skirt', 'collar', ('belt', 'petti')), leo=('long', 'suit', 'collar0', ())),
       'ar': dict(_=('long', 'skirt', 'fur', ('belt', 'petti')), celi=('long', 'skirt', 'collar', ('belt', 'petti')), leo=('long', 'tunic', 'roll', ('belt', 'cape'))), 'ex': dict(_=('short', 'shorts', 'collar', ('belt',)), ava=('long', 'skirt', 'collar', ('belt',)), pearlq=('short', 'skirt', 'collar', ('belt',)), leo=('long', 'suit', 'collar0', ())), 'qu': dict(emma=('puff', 'skirt', 'open', ('sash', 'petti')))}


def extras(s, who, w):
    """what's sewn on over the front, the back and the neck"""
    x0, x1, z0, z1 = w['t']; top, waist = w['top'], w['waist']; m = 8; o = []; both = lambda a, b, c, rot=None: [box(a, b, c, rot), box((16 - b[0], a[1], a[2]), (16 - a[0], b[1], b[2]), c, rot and (rot[0], -rot[1] if rot[0] != 'x' else rot[1], (16 - rot[2][0],) + tuple(rot[2][1:])))]
    if s in retro_art.NEW: return retro_art.extras(s, who, w, box, both)
    if s == 'lu': o += both((x0 - .12, waist + .4, z0 - .22), (x0 + 1.9, top - .5, z0 + .1), 'x') + [box((m - 1.5, top - 1.6, z0 - .5), (m - .2, top - .5, z0 - .2), 'l'), box((m + .2, top - 1.6, z0 - .5), (m + 1.5, top - .5, z0 - .2), 'l'), box((m - .35, top - 1.5, z0 - .6), (m + .35, top - .6, z0 - .15), 'g')]
    elif s == 'bl': o += [box((x0 - .3, top - 1.2, z1 - .2), (x1 + .3, top + .9, z1 + .7), 's'), box((x0 + .5, waist - 1.5, z1 + .25), (x1 - .5, top - .4, z1 + .6), 's', None, (2, 14))] + both((x0 - .3, top - 1.0, z0 - .1), (x0 + .8, top + .6, z1 + .4), 's') + [box((m - .6, top - 1.5, z0 - .6), (m + .6, top - .4, z0 - .2), 'e')]
    elif s == 'do': o += both((x0 + .1, top - .5, z0 + .2), (x0 + 1.9, top + .35, z1 - .2), 'l') + [box((m - 1.1, top - 3.4, z0 - .35), (m + 1.1, top - 1.4, z0 - .05), 'l'), box((m - .65, top - 2.95, z0 - .5), (m + .65, top - 1.85, z0 - .3), 'e'), box((x0 + 1, waist + 1.4, z1 + .02), (x1 - 1, top - .8, z1 + .3), 'x')]
    elif s == 'vo': o += both((x0 - .3, top - 1.6, z0 - .25), (m - .5, top - .3, z0 + .15), 'x', ('z', -10, (m, top, z0))) + [box((m - .85, top - 3.6, z0 - .42), (m + .85, top - 1.9, z0 - .05), 'x'), box((m - .5, top - 3.25, z0 - .56), (m + .5, top - 2.25, z0 - .35), 'e')] + [box((m - .6 + .06 * i, waist + 1 + i * 1.5, z1 + .05), (m + .6 - .06 * i, waist + 2 + i * 1.5, z1 + .62), 'x') for i in range(int((top - waist - 1) / 1.5))]
    elif s == 'dr': o += both((x0 - .1, top - .3, z0 + 1), (x0 + 1.4, top + 1.5, z0 + 2.2), 'x', ('z', 24, (x0 + .8, top, 7))) + both((x0 + .3, top - .3, z0 + 2.6), (x0 + 1.3, top + 1.1, z0 + 3.5), 'l', ('z', 24, (x0 + .8, top, 8))) + [box((m - .7, top - 1.9, z0 - .55), (m + .7, top - .5, z0 - .15), 'e'), box((x0 + .2, waist - 1, z1 + .15), (x1 - .2, top - .6, z1 + .5), 's', None, (2, 15))]
    elif s == 'hy': o += [box((x0 - .35, top - 1.3, z0 - .35), (x1 + .35, top + .2, z1 + .35), 't'), box((x0 - .42, top - 1.55, z0 - .42), (x1 + .42, top - 1.2, z1 + .42), 'l'), box((m - 1.0, waist - 2.2, z0 - .55), (m + 1.0, top - 1.0, z0 - .2), 'l', None, (0, 15)), box((m - .5, top - 1.2, z0 - .7), (m + .5, top - .2, z0 - .4), 'g')]
    elif s == 'ws': o += both((x0 - .14, waist + .3, z0 - .2), (x0 + 2.0, top - .6, z1 + .2), 'x') + [box((m - 1.9, top - 1.4, z0 - .55), (m + 1.9, top - .1, z0 + .1), 'c' if False else 'l'), box((m - 1.1, top - 2.3, z0 - .5), (m + 1.1, top - 1.3, z0 - .1), 'l'), box((x1 + .02, waist - 2.6, 6.6), (x1 + .75, waist + .2, 9.2), 'l')]
    elif s == 'hw': o += both((m - 2.6, top - 1.5, z0 - .4), (m - .15, top + .1, z0 + .1), 'x', ('z', 14, (m, top, z0))) + [box((m - .5, top - 1.2, z0 - .65), (m + .5, top - .3, z0 - .3), 'g'), box((x0 + .1, waist - .8, z1 + .1), (x1 - .1, top - .3, z1 + .4), 'x', None, (0, 15))]
    elif s == 'sc': o += both((x0 + .2, top - .2, 6.4), (x0 + .75, top + 2.6, 6.95), 'e', ('z', 18, (x0 + .5, top, 7))) + both((x0 + .9, top - .2, 8.6), (x0 + 1.4, top + 1.9, 9.1), 'e', ('z', 14, (x0 + 1, top, 9))) + [box((m - 1.2, top - 3.4, z0 - .3), (m + 1.2, top - 1.2, z0 + .05), 'x'), box((m - .6, top - 2.8, z0 - .5), (m + .6, top - 1.8, z0 - .2), 'e')]
    elif s == 'ar': o += [box((x0 + .3, waist - 2.2, z1 + .15), (x1 - .3, top - .5, z1 + .42), 's', None, (3, 15)), box((m - .6, top - 1.7, z0 - .6), (m + .6, top - .6, z0 - .2), 'e')] + both((x0 - .1, top - .8, z0 - .2), (x0 + 1.4, top + .25, z1 + .2), 'l')
    elif s == 'ex': o += [box((m - .5, waist, z0 - .3), (m + .5, top + 1.1, z0 - .02), 'l', ('z', 36, (m, (top + waist) / 2, z0))), box((m - .5, waist, z1 + .02), (m + .5, top + 1.1, z1 + .3), 'l', ('z', -36, (m, (top + waist) / 2, z1))), box((x0 - .55, waist - 1.7, z0 + .8), (x0 + .4, waist + .5, z0 + 3.2), 'l')] + both((x0 + .3, waist + .6, z0 - .3), (x0 + 1.9, waist + 2.2, z0), 'x')
    elif s == 'st': o += both((x0 + 1.1, waist, z0 - .26), (x0 + 1.9, top + .2, z0), 'x') + both((x0 + 1.1, waist, z1), (x0 + 1.9, top + .2, z1 + .26), 'x') + [box((x0 + .1, waist + .5, z1 + .1), (x1 - .1, top - 1.4, z1 + 1.6), 'x'), box((x0 + .8, waist + 1.4, z1 + 1.6), (x0 + 2.4, waist + 3.0, z1 + 1.9), 'l'), box((x0 + 1.1, waist + 1.7, z1 + 1.8), (x0 + 2.1, waist + 2.7, z1 + 2.0), 'e'), box((x1 - 1.9, waist + 1, z1 + 1.5), (x1 - .9, top + .6, z1 + 2.4), 'l'), box((x1 - 2.7, top - 3.5, z0 - .45), (x1 - 1.1, top - 1.9, z0 - .1), 'l'), box((x1 - 2.4, top - 3.2, z0 - .55), (x1 - 1.4, top - 2.2, z0 - .4), 'e')]
    elif s == 'xm':
        o += [box((m - .9, top - 1.5, z0 - .5), (m + .9, top - .2, z0 - .15), 'g')]
        if who == 'celi': o += [box((m - 1.3, top - .3, z0 - .45), (m + 1.3, top + .9, z1 + .4), 'l'), box((m - .8, top - 1.9, z0 - .75), (m + .8, top - .5, z0 - .3), 'g')]
    elif s == 'ea': o += both((m - 2.4, top - 1.5, z0 - .5), (m - .2, top + .1, z0 - .1), 'l', ('z', 14, (m, top, z0))) + [box((m - .5, top - 1.3, z0 - .65), (m + .5, top - .2, z0 - .3), 'g')] + ([box((m - 1.5, waist - 1.4, z1 + .3), (m + 1.5, waist + 1.4, z1 + 2.6), 'l')] if who in ('emma', 'celi', 'leo') else [])
    elif s == 'tg':
        o += both((m - 2.2, top - 1.4, z0 - .5), (m - .2, top + .1, z0 - .1), 'l', ('z', 12, (m, top, z0)))
        if who == 'emma': o += [box((m + dx - .9, waist + .5, z1 + .3), (m + dx + .9, top + 2.4 - abs(dx) * .3, z1 + .7), c, ('z', -dx * 9, (m, waist, z1))) for dx, c in ((-4.4, 'x'), (-2.2, 'l'), (0, 'x'), (2.2, 'l'), (4.4, 'x'))]
    elif s == 'va':
        o += [box((m - 1.3, top - 1.7, z0 - .55), (m - .05, top - .5, z0 - .2), 'g', ('z', 20, (m, top - 1, z0))), box((m + .05, top - 1.7, z0 - .55), (m + 1.3, top - .5, z0 - .2), 'g', ('z', -20, (m, top - 1, z0)))]
        if who == 'leo': o += both((x0 - .14, waist + .2, z0 - .22), (x0 + 1.8, top - .3, z1 + .2), 'x') + [box((m + 1.6, top - 2.6, z0 - .6), (m + 2.8, top - 1.4, z0 - .2), 'l')]
        if who == 'celi': o += [box((m - .3, waist - 4, z1 + .3), (m + .3, waist, z1 + .9), 'x', ('x', -24, (m, waist, z1)))]
    elif s == 'ha':
        if who == 'celi': o += [box((x0 - .5, top - .6, z1 - 1.4), (x1 + .5, top + 2.9, z1 + .4), 's'), box((x0 - .3, 1.2, z1 + .4), (x1 + .3, top - .4, z1 + .75), 'x', None, (0, 16))] + both((x0 - .5, top - .6, z0 + .6), (x0 + .3, top + 2.4, z1), 's') + [box((m - .6, top - 1.8, z0 - .55), (m + .6, top - .6, z0 - .2), 'e')]
        elif who == 'ava': o += [box((x0 - .4, top - 1.0, z0 - .35), (x1 + .4, top + .3, z1 + .4), 's'), box((x0 + .1, waist - .6, z1 + .2), (x1 - .1, top - .5, z1 + .5), 'x', None, (0, 15)), box((m - .5, top - 1.4, z0 - .6), (m + .5, top - .4, z0 - .3), 'e')]
        elif who == 'pearlq': o += both((x0 - .16, waist - .5, z0 - .24), (x0 + 1.8, top + .1, z1 + .24), 'x') + both((x0 + .6, top + .2, 6.6), (x0 + 1.5, top + .8, 7.6), 'l')
    elif s == 'co' and who not in ('ava', 'pearlq'): o += both((x0 - .3, waist - .4, z0 - .34), (x0 + 1.9, top + .15, z1 + .34), 'x') + [box((x0 - .3, waist - .4, z1 + .02), (x1 + .3, top + .15, z1 + .36), 'x'), box((x0 - .4, top - .2, z1 - 1.2), (x1 + .4, top + 1.5, z1 + .5), 'x')] + both((x0 + 1.3, top - 1.9, z0 - .5), (x0 + 2.7, top + .1, z0 - .2), 'x', ('z', 18, (x0 + 2, top, z0))) + both((x0 + .3, waist + 1, z0 - .45), (x0 + .8, waist + 1.5, z0 - .3), 'g')
    elif s == 'mu': o += [box((m - .6, top - 1.6, z0 - .5), (m + .6, top - .4, z0 - .15), 'g')] + both((x0 - .3, top - .9, z0 - .3), (x0 + 1.6, top + .3, z1 + .3), 'l')
    elif s == 'sp': o += both((x0 - .14, waist + .2, z0 - .22), (x0 + 1.6, top - .4, z1 + .2), 'x')
    elif s == 'su': o += both((x0 + .9, waist, z0 - .26), (x0 + 1.7, top + .2, z0), 'l') + both((x0 + .9, waist, z1), (x0 + 1.7, top + .2, z1 + .26), 'l')
    elif s == 'au': o += both((x0 - .2, waist - .6, z0 - .3), (x0 + 1.8, top - .2, z1 + .3), 'x') + [box((x0 - .2, top - .5, z0 - .35), (x1 + .2, top + .7, z1 + .35), 'l'), box((x0 + 1, waist + 1.4, z0 - .55), (x0 + 2.4, top - .3, z0 - .2), 'l')]
    elif s == 'wi': o += [box((x0 - .35, top - 1.0, z0 - .45), (x1 + .35, top + .9, z1 + .45), 'l'), box((x1 - 2.4, waist + .8, z0 - .7), (x1 - .8, top - .6, z0 - .3), 'l')]
    elif s == 'pi': o += both((x0 - .16, waist - .5, z0 - .24), (x0 + 1.7, top + .1, z1 + .24), 'l' if who not in ('ava',) else 'x') + both((x0 + 1.6, top - 3.4, z0 - .34), (x0 + 2.2, top + .1, z0 - .1), 'g') + [box((x0 - .3, waist - 1.2, z0 - .35), (x1 + .3, waist + .6, z1 + .35), 's' if who in ('_', 'emma', 'pearlq') else 'x'), box((x1 - 1.0, waist - 4.2, z0 - .5), (x1 + .2, waist - .8, z0 - .1), 's', ('z', 8, (x1, waist, z0))), box((x0 + .6, top - .4, z0 - .3), (x1 - .6, top + .5, z1 + .3), 's')]
    elif s == 'bk':                                              # (a strap across it, a rag at the neck, a hood down the back, and pockets with other people's things in them)
        o += [box((m - .5, waist - .4, z0 - .42), (m + .5, top + .5, z0 - .08), 'l', ('z', 36 if who != 'celi' else -36, (m, (top + waist) / 2, z0))), box((x0 - .3, waist - 1.2, z0 - .35), (x1 + .3, waist + .4, z1 + .35), 'l'), box((m - .8, waist - 1.3, z0 - .55), (m + .8, waist + .5, z0 - .25), 'g')]
        o += [box((x0 + .1, waist - 2.7, z0 - .95), (x0 + 2.0, waist - .5, z0 - .1), 'x'), box((x0, waist - 1.2, z0 - 1.05), (x0 + 2.1, waist - .4, z0 - .1), 'l'), box((x1 - 1.6, waist - 2.3, z0 - .8), (x1 - .2, waist - .5, z0 - .1), 'l')]
        o += [box((x0 + .7, top - 1.2, z0 - .5), (x1 - .7, top + .4, z1 + .4), 's'), box((m - 1.3, top - 2.3, z0 - .6), (m + 1.3, top - 1.1, z0 - .2), 's')]
        if who in ('emma', 'ava', 'celi'): o += [box((m - 2.4, top - 3.0, z1 + .3), (m + 2.4, top + .5, z1 + 1.3), 'x')]
        if who in ('leo', 'pearlq'): o += both((x0 - .35, top - 1.3, z0 - .2), (x0 + 1.6, top + .3, z1 + .3), 'l')
        for i in range(3): a = m - 2.1 + i * 1.7; o.append(box((a, waist + .9 + (2 - i if who != 'celi' else i) * 1.2, z0 - .75), (a + .55, waist + 2.2 + (2 - i if who != 'celi' else i) * 1.2, z0 - .35), 'g'))
    elif s == 'qu': o += [box((x0 - .45, waist - 2.4, z0 - .45), (x1 + .45, waist + .6, z1 + .45), 'f'), box((x0 - .55, waist - 2.6, z0 - .55), (x1 + .55, waist - 1.9, z1 + .55), 'g'), box((x0 - .3, top - 1.1, z0 - .3), (x1 + .3, top + .1, z1 + .3), 'l'), box((m - .75, top - 1.9, z0 - .6), (m + .75, top - .5, z0 - .25), 'g'), box((x0 + .2, 2.2, z1 + .5), (x1 - .2, top - .6, z1 + .85), 's', None, (1, 15)), box((x0 - .4, 1.7, z1 + .45), (x1 + .4, 2.5, z1 + .95), 'g')]
    return o


def pads(s, els):
    """on the shoulder, and going with the arm"""
    if s not in ('vo', 'dr', 'do', 'hy', 'qu', 'st'): return []
    big = max(els, key=lambda e: math.prod(e['to'][i] - e['from'][i] for i in range(3))); (a0, b0, c0), (a1, b1, c1) = big['from'], big['to']; g = {'vo': .55, 'dr': .5, 'do': .3, 'hy': .3, 'qu': .5, 'st': .35}[s]; h = {'vo': 2.0, 'dr': 1.7, 'do': 1.1, 'hy': 1.0, 'qu': 1.3, 'st': 1.2}[s]
    if c1 - c0 > (b1 - b0) * 1.3:                               # (Ava's and Queen Pearl's lie along the other way: the shoulder's the near end)
        h = (c1 - c0) * .34; o = [box((a0 - g, b0 - g, c0 - .3), (a1 + g, b1 + g, c0 + h), 'x' if s in ('vo', 'dr') else 'l')] + ([box((a0 - g - .1, b0 - g - .1, c0 + h - .3), (a1 + g + .1, b1 + g + .1, c0 + h + .1), 'e')] if s in ('vo', 'dr') else [])
        for e in o: 'rotation' in big and e.update(rotation=copy.deepcopy(big['rotation']))
        return o
    h = min(h, (b1 - b0) * .42); o = [box((a0 - g, b1 - h, c0 - g), (a1 + g, b1 + .3, c1 + g), 'x' if s in ('vo', 'dr') else 'l')]
    if s in ('vo', 'dr'): o.append(box((a0 - g - .12, b1 - h - .1, c0 - g - .12), (a1 + g + .12, b1 - h + .3, c1 + g + .12), 'e'))
    for e in o: 'rotation' in big and e.update(rotation=copy.deepcopy(big['rotation']))
    return o
def lit(els):
    for e in els:
        if any(f['texture'] == '#e' for f in e['faces'].values()): e['light_emission'] = 13
    return els


def apply(root, only=None):
    A = root + '/assets/bm/'; n = 0
    def rd(q): return json.load(open(A + f'models/item/{q}.json'))
    rd.all = lambda q: sorted(os.path.basename(f)[:-5] for f in glob.glob(A + f'models/item/{q}*.json')); have = lambda q: os.path.exists(A + f'models/item/{q}.json')
    def save(name, m, els, tx):
        nonlocal n
        lit(els); used = {f['texture'][1:] for e in els for f in e['faces'].values()}; t = {k: v for k, v in {**m['textures'], **tx}.items() if k in used}; t['particle'] = tx['t']
        json.dump({**{k: v for k, v in m.items() if k not in ('elements', 'textures', 'credit')}, 'textures': t, 'elements': els}, open(A + f'models/item/{name}.json', 'w'), separators=(',', ':')); json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}, open(A + f'items/{name}.json', 'w'), separators=(',', ':')); n += 1
    def paint(s, who):
        tx = {}
        for k, c in cloths(s, who).items(): c.img().save(A + f'textures/block/fit_{who}_{s}_{k}.png'); tx[k] = f'bm:block/fit_{who}_{s}_{k}'
        tx['g'] = 'bm:block/av_gold'; return tx
    for s, by in CUT.items():
        if only and s not in only: continue
        for who in (('emma',) if s == 'qu' else tuple(q for q in ('emma', 'celi', 'ava', 'pearlq', 'leo') if q in PAL[s]) if s in retro_art.NEW else ('leo',) if s in ('sp', 'su', 'au', 'wi') else ('emma', 'celi', 'ava', 'pearlq', 'leo')):
            fit = by.get(who) or by['_']; w = dict(F.WHO[who]); pre = w['pre']
            if s == 'qu': w.update(hem=1.6, w=6.6, d=5.8)
            tx = {'sk': makeup(A, who, f"bm:block/{w['skin']}") if s == 'ha' else f"bm:block/{w['skin']}", **paint(s, who)}; m = rd(w['base'] + '_body'); keep = [copy.deepcopy(e) for e in m['elements'] if all(re.match(w['keep'], t) for t in P.tex(m, e))]
            if 'straps' not in fit[3]: keep = [e for e in keep if not (w['skin'] in P.tex(m, e) and e['to'][1] <= w['top'] + .4)]
            if s in ('do', 'vo', 'sc', 'dr', 'hy', 'qu', 'bl', 'ar', 'at'): keep = [e for e in keep if not any(q in t for t in P.tex(m, e) for q in ('brooch', 'gem', 'violet', 'moon', 'gold', 'pearl'))]      # (their own brooch: there's something else there)
            w['bare'] = s in ('ws', 'lu', 'ex', 'st', 'pi', 'bk', 'mu', 'at', 'co', 'xm', 'ea', 'tg', 'va', 'ha', 'sp', 'su', 'au', 'wi', 'rt', 'rp', 'gz')
            save(f'fit_{s}_{pre}_body', m, F.body(w, fit) + tuck(extras(s, who, w)) + keep, tx)
            if who == 'leo': leo(s, fit, w, tx, rd, save, A)
            if s == 'co' and who in ('emma', 'celi', 'leo'): tx = dict(tx, t=tx['x'])                # (a leather jacket: its sleeves)
            for part in w['arms']:
                for sd in 'rl':
                    q = part + sd; m = rd(f"{w['base']}_{q}"); w['m'] = m; els = F.arm(w, q, m['elements'], fit); save(f'fit_{s}_{pre}_{q}', m, els + (tuck(pads('vo' if s == 'rt' and who == 'celi' or s == 'rp' and who == 'leo' else s, els)) if part == 'arm' else []), tx)
            for q in ('skirt', 'cape', 'pool'):
                if not have(f'{pre}_{q}'): continue
                m = rd(f'{pre}_{q}'); els = []
                if q == 'pool' and fit[1] == 'skirt': y = P.span(m['elements'])[1]; els = [box((3.2 - .8 * i, y + .5 * (1 - i), 3.6 - .8 * i), (12.8 + .8 * i, y + .5 * (2 - i), 12.6 + .8 * i), 's', None, (6, 9)) for i in (0, 1)]
                save(f'fit_{s}_{pre}_{q}', m, els, tx)
            if fit[1] == 'shorts':
                for sd in 'rl':
                    m = rd(f"{w['leg']}_leg{sd}"); th = max((e for e in m['elements'] if e['to'][1] - e['from'][1] > 2), key=lambda e: e['to'][1]); c = th['from'] + th['to']; g = .3; y1 = c[4]; y0 = y1 - (3.6 if pre != 'av' else 2.4)
                    save(f'fitl_{s}_{pre}_leg{sd}', m, [box((c[0] - g, y0, c[2] - g), (c[3] + g, y1 + .5, c[5] + g), 's', None, (6, 14)), box((c[0] - g - .1, y0 - .1, c[2] - g - .1), (c[3] + g + .1, y0 + .6, c[5] + g + .1), 'l')], tx)
            if s == 'ha' and who in ('emma', 'pearlq'):         # (made up to the ankle)
                # (the owner: "followers can still change shoes and socks or go barefoot in all their outfit variants": so whatever of her feet can be seen in anything she puts on is made up as well)   # [feet]
                for f in sorted(glob.glob(A + f'items/*_{pre}_leg[rl].json')):
                    q = os.path.basename(f)[:-5]
                    if q.startswith(('fit', 'pj')): continue
                    t = open(f).read(); refs = set(re.findall(r'bm:item/(\w+)', t)); did = False
                    for ref in refs:
                        if not have(ref): continue
                        m0 = rd(ref)
                        if any('skin' in v for v in m0.get('textures', {}).values()):
                            did = True; m0['textures'] = {k: makeup(A, who, v) for k, v in m0['textures'].items()}; json.dump(m0, open(A + f'models/item/ha_{ref}.json', 'w'), separators=(',', ':')); t = t.replace(f'"bm:item/{ref}"', f'"bm:item/ha_{ref}"'); n += 1
                    if did: open(A + f'items/fit_ha_{q}.json', 'w').write(t)
                # (the owner: "Zombie Emma should be missing a shoe/socks on one foot", "Emma's barefoot in zombie costume should still show anklets and polish if she has them": it IS her bare foot, painted or not by its fourth flag: Barefoot.lone)   # [feet]
                if who == 'emma' and all(os.path.exists(A + f'items/fit_ha_{x}_em_legl.json') for x in ('polish', 'unshod')):  # [feet]
                    pol, un = (json.load(open(A + f'items/fit_ha_{x}_em_legl.json'))['model'] for x in ('polish', 'unshod')); json.dump({'model': {'type': 'minecraft:condition', 'property': 'minecraft:custom_model_data', 'index': 3, 'on_true': pol, 'on_false': un}}, open(A + 'items/fit_ha_em_legl.json', 'w'), separators=(',', ':'))  # [feet]
                for sd in 'r' if who == 'emma' else 'rl':
                    m = rd(f"{w['leg']}_leg{sd}"); th = max((e for e in m['elements'] if e['to'][1] - e['from'][1] > 2), key=lambda e: e['to'][1]); c = th['from'] + th['to']; lo = min(e['from'][1] for e in m['elements'] if e['to'][1] - e['from'][1] > 2 and abs((e['from'][0] + e['to'][0]) / 2 - (c[0] + c[3]) / 2) < 1); save(f'fitl_{s}_{pre}_leg{sd}', m, [box((c[0] - .12, lo, c[2] - .12), (c[3] + .12, c[4] - .1, c[5] + .12), 'sk', None, (0, 16))], tx)
            if s == 'qu':                                       # (a crown of her own, small, whatever face she's pulling)
                for f in glob.glob(A + 'models/item/em_head*.json'):
                    m = json.load(open(f)); c = [box((3.9, 16.6, 3.6), (12.1, 17.5, 4.3), 'g'), box((3.7, 16.6, 3.7), (4.2, 17.5, 8.4), 'g'), box((11.8, 16.6, 3.7), (12.3, 17.5, 8.4), 'g')] + [box((x - .4, 17.4, 3.65), (x + .4, h, 4.2), 'g') for x, h in ((4.7, 18.2), (6.3, 18.9), (8, 20.0), (9.7, 18.9), (11.3, 18.2))] + [box((7.5, 17.6, 3.4), (8.5, 18.7, 3.8), 'e'), box((5.9, 17.5, 3.5), (6.7, 18.2, 3.85), 'e'), box((9.3, 17.5, 3.5), (10.1, 18.2, 3.85), 'e')]
                    save('fit_qu_' + os.path.basename(f)[:-5], m, tuck(c) + m['elements'], tx)
    hats(rd, save, A, only)
    for s in [k for k in PAL if 'cecil' in PAL[k] or '_' in PAL[k] and k in NEW and k not in ('qu', 'pd') and (not only or k in only)]: cecil(s, paint(s, 'cecil'), rd, save)
    if only: return n
    demo(paint, rd, save, A); retro_art.four(A)
    # Emma's KillerWatt look, as one she can change into in a storm (Outfits: kw): the pack's own models under another name, a face for each of hers
    I = A + 'items/'
    for q in rd.all('em_'):
        b = re.match(r'em_(body|head|armr_free|armr|arml|legr|legl)(_|$)', q); x = re.search(r'_x[a-z]+', q); t = b and 'emkw_' + b[1] + (x[0] if x and b[1] == 'head' else '')
        if b and not os.path.exists(I + t + '.json'): t = 'emkw_' + b[1]
        if b and os.path.exists(I + t + '.json'):
            j = json.load(open(I + t + '.json')); n += 1
            if b[1] == 'head':                                  # (her bow stays on)
                h = rd('em_head'); bow = [copy.deepcopy(e) for e in h['elements'] if any('pink' in x_ for x_ in P.tex(h, e)) and e['to'][1] > 16.2]; json.dump(dict(h, elements=bow), open(A + 'models/item/em_bow_only.json', 'w'), separators=(',', ':')); j = {'model': {'type': 'minecraft:composite', 'models': [j['model'], {'type': 'minecraft:model', 'model': 'bm:item/em_bow_only'}]}}
            json.dump(j, open(I + f'fit_kw_{q}.json', 'w'), separators=(',', ':'))
    print('fits2_art:', n, 'parts')


# the owner: "Cowboy hats for western outfits pls?": the felt; how wide, where the brim is, where the top of the hair is, front and back
HAT = dict(emma=('#a8744a', 5.15, 15.4, 17.6, 3.2, 12.7), celi=('#5a3a24', 5.2, 15.6, 18.4, 2.9, 12.8), ava=('#3a2418', 5.2, 15.3, 17.0, 3.2, 12.7), pearlq=('#f4ead8', 5.2, 15.4, 17.3, 3.1, 12.8), leo=('#4a3626', 3.75, 14.5, 16.2, 4.0, 11.8), cecil=('#6a4226', 4.5, 18.1, 18.9, 2.2, 8.4))
def cowboy(who):
    """a brim turned up at the sides, a band, and a crown with a crease down it"""
    _, h, y, top, z0, z1 = HAT[who]; m = 8; k = h / 5.2; o = [box((m - h - .5, y, z0 - 2.0 * k), (m + h + .5, y + .5, z1 + 2.0 * k), 'h')]
    for q in (-1, 1): a, b = sorted((m + q * (h + .3), m + q * (h + 3.1 * k))); o.append(box((a, y, z0 - 1.2 * k), (b, y + .5, z1 + 1.2 * k), 'h', ('z', 28 * q, (m + q * (h + .3), y + .2, 8)))); a, b = sorted((m + q * (h + 2.7 * k), m + q * (h + 3.25 * k))); o.append(box((a, y - .05, z0 - 1.25 * k), (b, y + .6, z1 + 1.25 * k), 'l', ('z', 28 * q, (m + q * (h + .3), y + .2, 8))))
    o += [box((m - h, y + .3, z0), (m + h, top + .7, z1), 'h'), box((m - h - .14, y + .45, z0 - .14), (m + h + .14, y + 1.35, z1 + .14), 'l'), box((m - .6, y + .3, z0 - .4), (m + .6, y + 1.5, z0 - .1), 'g')]
    for q in (-1, 1): a, b = sorted((m + q * .9 * k, m + q * (h - .35))); o.append(box((a, top + .6, z0 + .9 * k), (b, top + 2.0 * k, z1 - .5 * k), 'h', ('z', -7 * q, (m, top, 8))))
    return tuck(o + [box((m - 1.0 * k, top + .5, z0 + 2.2 * k), (m + 1.0 * k, top + 1.1 * k, z1 - .6 * k), 'h')])
def tricorn(who):
    """a low crown, and a brim turned up on three sides, to a point in front"""
    _, h, y, top, z0, z1 = HAT[who]; m = 8; k = h / 5.2; f, e, b, w = z0 - 3.4 * k, z0 + .3 * k, z1 + 1.5 * k, h + 1.9 * k; H = top - y + 1.0 * k; o = [box((m - w + .2, y, e - .2), (m + w - .2, y + .5, b - .1), 'h'), box((m - h * .55, y, f + 1.6 * k), (m + h * .55, y + .5, e), 'h'), box((m - h, y + .3, z0 + .1), (m + h, top + .3, z1), 'h'), box((m - h * .72, top, z0 + 1.6 * k), (m + h * .72, top + 2.0 * k, z1 - 1.4 * k), 'h')]
    a = math.degrees(math.atan2(w, e - f)); L = math.hypot(w, e - f) / 2 + .15
    for t0, t1, c, g in ((y + .1, y + H, 'h', 0), (y + H - .2, y + H + .4, 'l', .13)):
        o.append(box((m - w, t0, b - .5 - g), (m + w, t1 + .5 * k, b + g), c))
        for q in (-1, 1):
            cx, cz = m + q * w / 2, (f + e) / 2; o.append(box((cx - .25 - g, t0, cz - L), (cx + .25 + g, t1, cz + L), c, ('y', q * a, (cx, y, cz))))
            x0, x1 = sorted((m + q * (w - .5 - g), m + q * (w + g))); o.append(box((x0, t0, e - .1), (x1, t1, b), c))
    return tuck(o + [box((m - .8 * k, y + .8, f - .2), (m + .8 * k, y + 2.4 * k, f + .5), 'g')] + ([box((m + w - 1.4 * k, y + 1.2, b - 4.6 * k), (m + w - 1.0 * k, y + 6.6 * k, b - 2.8 * k), 'q', ('x', 24, (m, y + 1, b - 4)))] if who in ('emma', 'ava', 'pearlq') else []))
def goggles(who):
    """a top hat, with goggles pushed up on it"""
    _, h, y, top, z0, z1 = HAT[who]; m = 8; k = h / 5.2; h2 = h - .15; T = top + 3.6 * k; o = [box((m - h - 1.7 * k, y, z0 - 1.6 * k), (m + h + 1.7 * k, y + .5, z1 + 1.6 * k), 'h'), box((m - h - 1.9 * k, y + .1, z0 - .4), (m + h + 1.9 * k, y + .75, z1 + .4), 'h'), box((m - h2, y + .3, z0 + .1), (m + h2, T, z1 - .1), 'h'), box((m - h2 - .2, T - .5, z0 - .1), (m + h2 + .2, T + .3, z1 + .1), 'h'), box((m - h2 - .14, y + .45, z0 - .05), (m + h2 + .14, y + 1.9 * k, z1 + .05), 'l')]
    for q in (-1, 1): cx = m + q * 1.9 * k; o += [box((cx - 1.6 * k, y + .5, z0 - .9), (cx + 1.6 * k, y + 3.4 * k, z0 + .1), 'g'), box((cx - 1.05 * k, y + 1.05 * k, z0 - 1.1), (cx + 1.05 * k, y + 2.85 * k, z0 - .8), 'q')]
    return tuck(o)
def shroom(who):
    """a mushroom's cap, spots and all"""
    _, h, y, top, z0, z1 = HAT[who]; m = 8; k = h / 5.2; zc = (z0 + z1) / 2; d = (z1 - z0) / 2; y -= .3; L = [(h + 3.0 * k, d + 3.0 * k, y, y + 1.9 * k), (h + 2.1 * k, d + 2.1 * k, y + 1.7 * k, y + 3.6 * k), (h + .4 * k, d + .4 * k, y + 3.4 * k, y + 5.0 * k), (h - 1.9 * k, d - 1.9 * k, y + 4.9 * k, y + 5.9 * k)]
    o = [box((m - a, p, zc - b), (m + a, q, zc + b), 'h') for a, b, p, q in L] + [box((m - h - 2.2 * k, y - .35, zc - d - 2.2 * k), (m + h + 2.2 * k, y + .05, zc + d + 2.2 * k), 'q')]
    a, b, p, q = L[1]; dots = [((m - 3.4 * k, p + .1, zc - b - .15), (m - 1.0 * k, q - .1, zc - b + .3)), ((m + 2.2 * k, p - .9 * k, zc - b - .9 * k - .15), (m + 4.4 * k, p + .3 * k, zc - b)), ((m - a - .15, p + .1, zc - 1.2 * k), (m - a + .3, q - .1, zc + 1.4 * k)), ((m + a - .3, p + .2, zc + .8 * k), (m + a + .15, q - .1, zc + 3 * k)), ((m - .4 * k, q - .3, zc - b + .4), (m + 1.9 * k, L[2][3] - .4, zc - b + 1.9 * k)), ((m - 1.4 * k, L[3][3] - .3, zc - 1.2 * k), (m + 1.2 * k, L[3][3] + .15, zc + 1.2 * k)), ((m - 2.6 * k, p + .1, zc + b - .3), (m + .2 * k, q - .1, zc + b + .15))]
    return tuck(o + [box(u, v, 'q') for u, v in dots])
def sweatband(who):
    _, h, y, top, z0, z1 = HAT[who]; k = h / 5.2; return tuck([box((8 - h - .1, y - 1.9 * k, z0 - .25), (8 + h + .1, y - .2 * k, z1 + .1), 'h'), box((8 - h - .16, y - 1.35 * k, z0 - .31), (8 + h + .16, y - .75 * k, z1 + .16), 'l')])
def fedora(who):
    _, h, y, top, z0, z1 = HAT[who]; k = h / 5.2; z = (z0 + z1) / 2; d = (z1 - z0) / 2; return tuck([box((8 - h - 2.1 * k, y, z0 - 2.2 * k), (8 + h + 2.1 * k, y + .45, z1 + 2 * k), 'h'), box((8 - h - 1.6 * k, y - .35, z0 - 2.4 * k), (8 + h + 1.6 * k, y + .1, z0 - 1.2 * k), 'h'), box((8 - h, y + .3, z0), (8 + h, top + 1.6, z1), 'h'), box((8 - h - .14, y + .4, z0 - .14), (8 + h + .14, y + 1.6, z1 + .14), 'l'), box((8 - h * .8, top + 1.5, z - d * .7), (8 - .9, top + 2.7, z + d * .85), 'h'), box((8 + .9, top + 1.5, z - d * .7), (8 + h * .8, top + 2.7, z + d * .85), 'h'), box((8 + h + .05, y + .6, z - 1.4), (8 + h + .4, y + 2.6, z - .2), 'q')])
def none(who): return []
def santa(who):
    _, h, y, top, z0, z1 = HAT[who]; k = h / 5.2; z = (z0 + z1) / 2; d = (z1 - z0) / 2; w = lambda a, p, q, c, dx=0: box((8 + dx - a * h, p, z - a * d), (8 + dx + a * h, q, z + a * d), c); return tuck([w(1.07, y - .4, y + 1.7 * k, 'q'), w(1.0, y + 1.5 * k, top + .9, 'h'), w(.78, top + .8, top + 2.4 * k, 'h', .4 * k), w(.52, top + 2.3 * k, top + 3.9 * k, 'h', 1.6 * k), box((8 + 2.6 * k, top + 2.4 * k, z - 1.1 * k), (8 + 5.4 * k, top + 4.0 * k, z + 1.1 * k), 'h'), box((8 + 4.8 * k, top + .9 * k, z - 1.2 * k), (8 + 7.0 * k, top + 3.1 * k, z + 1.2 * k), 'q')])
def elf(who):
    _, h, y, top, z0, z1 = HAT[who]; k = h / 5.2; z = (z0 + z1) / 2; d = (z1 - z0) / 2; w = lambda a, p, q, c: box((8 - a * h, p, z - a * d), (8 + a * h, q, z + a * d), c); return tuck([w(1.05, y - .3, y + 1.2, 'l'), w(1.0, y + 1, top + .9, 'h'), w(.72, top + .8, top + 3 * k, 'h'), w(.44, top + 2.9 * k, top + 5 * k, 'h'), w(.22, top + 4.9 * k, top + 6.8 * k, 'h'), box((7, top + 6.6 * k, z - 1), (9, top + 8.4 * k, z + 1), 'g')] + [box((8 + a * h * 1.05 - (.2 if a > 0 else 1.1), y - 4.6, z - .8), (8 + a * h * 1.05 + (1.1 if a > 0 else .2), y - 2.4, z + .8), 'h', ('z', -a * 30, (8 + a * h, y - 3, z))) for a in (-1, 1)])
def antlers(who):
    _, h, y, top, z0, z1 = HAT[who]; z = (z0 + z1) / 2; o = [box((8 - h - .1, y - .2, z - .5), (8 + h + .1, y + .6, z + .5), 'l'), box((8 - h - .1, y, z - .45), (8 - h + .4, top + .5, z + .45), 'l'), box((8 + h - .4, y, z - .45), (8 + h + .1, top + .5, z + .45), 'l'), box((8 - h, top + .1, z - .45), (8 + h, top + .7, z + .45), 'l')]
    for a in (-1, 1):
        b = lambda x0, y0, x1, y1: box((8 + min(a * x0, a * x1), top + y0, z - .45), (8 + max(a * x0, a * x1), top + y1, z + .45), 'h'); o += [b(2.4, .5, 3.3, 6.2), b(3.2, 3.2, 5.6, 4.1), b(4.8, 4, 5.6, 6.4), b(1.2, 5, 2.6, 5.8), b(1.2, 5.7, 1.9, 7.4)]
    return tuck(o)
def ears(who):
    _, h, y, top, z0, z1 = HAT[who]; z = (z0 + z1) / 2; k = h / 5.2; o = [box((8 - h - .05, top + .05, z - .5), (8 + h + .05, top + .65, z + .5), 'h'), box((8 - h - .1, y, z - .5), (8 - h + .4, top + .5, z + .5), 'h'), box((8 + h - .4, y, z - .5), (8 + h + .1, top + .5, z + .5), 'h')]
    for a, bend in ((-1, 0), (1, 34)): x = 8 + a * 2.7 * k; rot = ('z', -a * 9, (x, top, z)); o += [box((x - 1.25 * k, top + .4, z - .6), (x + 1.25 * k, top + 5.4 * k, z + .6), 'h', rot), box((x - .7 * k, top + .9, z - .75), (x + .7 * k, top + 5 * k, z - .5), 'l', rot), box((x - 1.0 * k + (a * .9 if bend else 0), top + 5.2 * k, z - .6), (x + 1.0 * k + (a * .9 if bend else 0), top + (7.4 if bend else 8.6) * k, z + .6), 'h', ('z', -a * (9 + bend), (x, top + 5 * k, z)))]
    return tuck(o)
def bonnet(who):
    _, h, y, top, z0, z1 = HAT[who]; k = h / 5.2; z = (z0 + z1) / 2; return tuck(boater(who) + [box((8 + a - 1.0, y + .7, z0 - 1.5 * k), (8 + a + 1.0, y + 2.3, z0 - .1), c) for a, c in ((-3.2, 'l'), (-1.0, 'q'), (1.2, 'l'), (3.4, 'q'))] + [box((8 + a - .45, y + 1.1, z0 - 1.75 * k), (8 + a + .45, y + 1.9, z0 - 1.4 * k), 'g') for a in (-3.2, -1.0, 1.2, 3.4)])
def leaves(who):
    _, h, y, top, z0, z1 = HAT[who]; k = h / 5.2; rr = random.Random(7); o = [box((8 - h - .1, y - .3, z0 - .2), (8 + h + .1, y + .4, z1 + .1), 'n')]
    for i in range(26): a = i / 26 * math.tau; x, z = 8 + (h + .2) * max(-1, min(1, 1.35 * math.cos(a))), (z0 + z1) / 2 + ((z1 - z0) / 2 + .3) * max(-1, min(1, 1.35 * math.sin(a))); o.append(box((x - .95, y - .5, z - .5), (x + .95, y + 1.1 + rr.random() * .8, z + .5), rr.choice('hlqh'), (rr.choice('xz'), rr.uniform(-32, 32), (x, y, z))))
    return tuck(o)
def buckle(who):
    _, h, y, top, z0, z1 = HAT[who]; k = h / 5.2; z = (z0 + z1) / 2; d = (z1 - z0) / 2; return tuck([box((8 - h - 2 * k, y, z0 - 1.9 * k), (8 + h + 2 * k, y + .5, z1 + 1.9 * k), 'h'), box((8 - h, y + .3, z0), (8 + h, top + 1, z1), 'h'), box((8 - h * .84, top + .9, z - d * .84), (8 + h * .84, top + 3.4 * k, z + d * .84), 'h'), box((8 - h - .14, y + .45, z0 - .14), (8 + h + .14, y + 1.7, z1 + .14), 'l'), box((6.9, y + .3, z0 - .4), (9.1, y + 1.9, z0 - .05), 'g')])
def turkey(who):
    _, h, y, top, z0, z1 = HAT[who]; k = h / 5.2; z = (z0 + z1) / 2; o = [box((8 - h * .9, y, z - 3.4 * k), (8 + h * .9, y + 3.6 * k, z + 3 * k), 'h'), box((6.6, y + 3 * k, z - 4.6 * k), (9.4, y + 6.6 * k, z - 2.2 * k), 'h'), box((7.3, y + 4.4 * k, z - 6 * k), (8.7, y + 5.4 * k, z - 4.4 * k), 'g'), box((7.5, y + 2.8 * k, z - 5 * k), (8.5, y + 4.4 * k, z - 4.5 * k), 'l'), box((6.5, y + 5.2 * k, z - 4.7 * k), (7.2, y + 5.9 * k, z - 4 * k), 'd'), box((8.8, y + 5.2 * k, z - 4.7 * k), (9.5, y + 5.9 * k, z - 4 * k), 'd')]
    return tuck(o + [box((8 - 1.2, y + 1, z + 2.6 * k), (8 + 1.2, y + 8.4 * k, z + 3.1 * k), c, ('z', a, (8, y + 1, z + 3 * k))) for a, c in ((-66, 'l'), (-44, 'q'), (-22, 'l'), (0, 'q'), (22, 'l'), (44, 'q'), (66, 'l'))])
def hearts(who):
    _, h, y, top, z0, z1 = HAT[who]; z = (z0 + z1) / 2; o = [box((8 - h - .05, top + .05, z - .45), (8 + h + .05, top + .6, z + .45), 'l'), box((8 - h - .1, y, z - .45), (8 - h + .4, top + .5, z + .45), 'l'), box((8 + h - .4, y, z - .45), (8 + h + .1, top + .5, z + .45), 'l')]
    for a in (-1, 1): x = 8 + a * 3; rot = ('z', -a * 14, (x, top, z)); o += [box((x - .15, top + .5, z - .15), (x + .15, top + 3.4, z + .15), 'l', rot), box((x - 1.5, top + 4.4, z - .5), (x - .1, top + 5.8, z + .5), 'h', rot), box((x + .1, top + 4.4, z - .5), (x + 1.5, top + 5.8, z + .5), 'h', rot), box((x - 1.5, top + 3.6, z - .5), (x + 1.5, top + 4.8, z + .5), 'h', rot), box((x - .7, top + 2.9, z - .5), (x + .7, top + 3.8, z + .5), 'h', rot)]
    return tuck(o)
def horns(who):
    _, h, y, top, z0, z1 = HAT[who]; z = z0 + 2.4; return tuck([v for a in (-1, 1) for v in (box((8 + a * 3.2 - .9, top - .4, z - .9), (8 + a * 3.2 + .9, top + 1.4, z + .9), 'h', ('z', -a * 18, (8 + a * 3.2, top, z))), box((8 + a * 3.7 - .55, top + 1.2, z - .55), (8 + a * 3.7 + .55, top + 3.0, z + .55), 'h', ('z', a * 8, (8 + a * 3.7, top + 1, z))))])
def halo(who):
    _, h, y, top, z0, z1 = HAT[who]; z = (z0 + z1) / 2; Y = top + 2.4; o = [box((4.6, Y, z - 3.4), (11.4, Y + .7, z - 2.7), 'g'), box((4.6, Y, z + 2.7), (11.4, Y + .7, z + 3.4), 'g'), box((4.6, Y, z - 2.8), (5.3, Y + .7, z + 2.8), 'g'), box((10.7, Y, z - 2.8), (11.4, Y + .7, z + 2.8), 'g'), box((7.8, top - .5, z + 2.9), (8.2, Y, z + 3.2), 'l')]
    for e in o[:4]: e['light_emission'] = 12
    return tuck(o)
def witch(who):
    _, h, y, top, z0, z1 = HAT[who]; k = h / 5.2; z = (z0 + z1) / 2; d = (z1 - z0) / 2; w = lambda a, p, q, c, dx=0: box((8 + dx - a * h, p, z - a * d), (8 + dx + a * h, q, z + a * d), c); return tuck([box((8 - h - 3.2 * k, y, z0 - 3 * k), (8 + h + 3.2 * k, y + .5, z1 + 3 * k), 'h'), w(1.0, y + .3, top + .8, 'h'), w(1.03, y + .5, y + 1.8, 'l'), box((6.9, y + .3, z0 - .4), (9.1, y + 2, z0 - .05), 'g'), w(.76, top + .7, top + 3.2 * k, 'h'), w(.5, top + 3.1 * k, top + 5.4 * k, 'h', .7), w(.28, top + 5.3 * k, top + 7.2 * k, 'h', 1.9)])
def stem(who):
    _, h, y, top, z0, z1 = HAT[who]; return tuck([box((6.6, top - .6, 4), (9.4, top + 2.4, 6.8), 'l'), box((7.2, top + 2.2, 4.4), (10.2, top + 4, 6.4), 'l', ('z', -18, (8, top + 2, 5))), box((9, top - .3, 2.6), (12.4, top + .3, 6), 'l', ('y', 20, (9, top, 4))), box((3.8, top - .3, 5), (7, top + .3, 8), 'l', ('y', -24, (7, top, 6)))])
# (each has its own at a holiday)
def each(by): return lambda who: by.get(who, by['_'])(who)
def boater(who):
    _, h, y, top, z0, z1 = HAT[who]; k = h / 5.2; return tuck([box((8 - h - 2.4 * k, y, z0 - 2.3 * k), (8 + h + 2.4 * k, y + .5, z1 + 2.3 * k), 'h'), box((8 - h, y + .3, z0), (8 + h, top + .7, z1), 'h'), box((8 - h - .14, y + .45, z0 - .14), (8 + h + .14, y + 1.5, z1 + .14), 'l')])
def flat(who):
    _, h, y, top, z0, z1 = HAT[who]; k = h / 5.2; return tuck([box((8 - h - .2, y - .1, z0 - .1), (8 + h + .2, y + 1.1, z1 + .2), 'h'), box((8 - h - .8 * k, y + .9, z0 - .9 * k), (8 + h + .8 * k, top + .5, z1 + .5 * k), 'h'), box((8 - h + .3, y - .1, z0 - 2.2 * k), (8 + h - .3, y + .5, z0 + .4), 'h'), box((7.4, top + .4, (z0 + z1) / 2 - .6), (8.6, top + .9, (z0 + z1) / 2 + .6), 'l')])
def beanie(who):
    _, h, y, top, z0, z1 = HAT[who]; k = h / 5.2; z = (z0 + z1) / 2; return tuck([box((8 - h - .2, y - .7, z0 - .3), (8 + h + .2, y + .9, z1 + .3), 'l'), box((8 - h, y + .7, z0 - .05), (8 + h, top + .6, z1 + .05), 'h'), box((8 - h + 1, top + .5, z0 + 1), (8 + h - 1, top + 1.4, z1 - 1), 'h'), box((7, top + 1.3, z - 1), (9, top + 3.1, z + 1), 'l')])
HATS = {'bk': (each(dict(_=flat, celi=beanie, ava=fedora, cecil=none)), dict(emma='#5a4a3a', celi='#33463c', ava='#2e2430', pearlq='#3a4a58', leo='#4a4236', cecil='#443a50')),
        'ws': (cowboy, {}), 'pi': (tricorn, dict(emma='#5a2a3a', celi='#1e2a44', ava='#2a1c2e', pearlq='#1e4a50', leo='#26211e', cecil='#2c1a3e')), 'st': (goggles, dict(emma='#6a4a34', celi='#3c3a40', ava='#3a2234', pearlq='#8a6a4a', leo='#2e2a28', cecil='#3a2a44')),
        'mu': (shroom, dict(emma='#c8343a', celi='#8a5e3c', ava='#a83a30', pearlq='#d85a8a', leo='#7a5438', cecil='#a82e34')), 'at': (sweatband, dict(emma='#ffffff', celi='#ff8a2a', ava='#f0c040', pearlq='#40c0c8', leo='#f0f0f0', cecil='#ffe066')), 'xm': (each(dict(_=santa, emma=elf, celi=antlers, pearlq=hearts and none)), dict(emma='#2f7a42', celi='#8a5a34', ava='#c02c38', pearlq='#f0c040', leo='#a82a34', cecil='#c02c38')), 'ea': (each(dict(_=ears, ava=bonnet, pearlq=bonnet)), dict(emma='#ffffff', celi='#c8c8d0', ava='#fff4d8', pearlq='#f4e8ff', leo='#c8b090', cecil='#ffffff')),
        'tg': (each(dict(_=leaves, leo=buckle, cecil=turkey)), dict(emma='#d8622a', celi='#a85a24', ava='#c83a2a', pearlq='#e8a830', leo='#2e2620', cecil='#8a4a28')), 'va': (each(dict(_=hearts, celi=horns, leo=none, cecil=halo)), dict(emma='#ff4a7a', celi='#c81e30', ava='#d83a52', pearlq='#ff5a8a', leo='#d02a44', cecil='#ff9ac0')),
        'ha': (each(dict(_=none, ava=witch, pearlq=tricorn, cecil=stem)), dict(emma='#55505e', celi='#1a1218', ava='#241634', pearlq='#2c5a5c', leo='#141418', cecil='#4a7a34')), 'co': (fedora, dict(leo='#26262c')), 'su': (boater, dict(leo='#e8cc88')), 'au': (flat, dict(leo='#5a3a28')), 'wi': (beanie, dict(leo='#3a5470'))}
# who's what at Halloween: the skin, the eyes ('' : their own), and what's painted on besides
MAKEUP = dict(emma=('#8fae84', '#f6fbf2'), celi=('#ccd0e2', '#e8203a'), ava=('', '#a84cf0'), pearlq=('#a6e2d6', '#e8fffa'), leo=('#efeade', '#1a1a1e'))
SKIN = dict(emma='#f7d7bf', celi='#8ec6e8', ava='#f6d2b8', pearlq='#f2cbb0', leo='#9a6c50'); PAINTED = {}
def makeup(A, who, tex):
    """a texture of somebody's, made up: the skin another color, shade by shade, and the eyes; and on a face, what's drawn on it"""
    q = tex.split('/')[-1]
    if who not in MAKEUP or not ('face' in q or 'skin' in q): return tex
    if tex in PAINTED: return PAINTED[tex]
    im = Image.open(A + f'textures/block/{q}.png').convert('RGBA'); s0 = rgb(SKIN[who]); to, eye = MAKEUP[who]; to = rgb(to) if to else s0; px = im.load(); iris = []
    for y in range(im.height):
        for x in range(im.width):
            a = px[x, y]; d = sum(abs(a[i] - s0[i]) for i in range(3)); L = sum(a[:3]) / sum(s0); blue = a[2] > a[0] + 24 and d > 90; gold = a[0] > 200 and a[1] > 130 and a[2] < 110; green = a[1] > a[0] + 28 and a[1] > a[2] + 20
            if 'face' in q and y < 40 and x < 40 and ((blue and who in ('emma', 'ava', 'pearlq') and y > 8 and not (who == 'pearlq' and a[1] > a[2])) or who == 'celi' and gold and y > 16 or who == 'leo' and green): iris.append((x, y)); e = rgb(eye); k = .55 + .75 * sum(a[:3]) / 600 if who not in ('emma', 'leo') else 1 if who == 'leo' else .60 if sum(a[:3]) < 130 else .74 if sum(a[:3]) < 260 else .86 if sum(a[:3]) < 400 else .97; px[x, y] = tuple(min(255, int(v * k)) for v in e) + (a[3],); continue
            hue = max(a[:3]) - min(a[:3]); like = d < 74 or (a[0] > a[1] > a[2] and L > .52 and L < 1.12 and d < 150 and who != 'celi') or (who == 'celi' and a[2] > a[1] > a[0] and L > .5)
            if like and to != s0: k = max(.45, min(1.12, L)); px[x, y] = tuple(max(0, min(255, int(v * k))) for v in to) + (a[3],)
    if 'face' in q:
        P2 = lambda x, y, c: 0 <= x < im.width and 0 <= y < im.height and px.__setitem__((x, y), rgb(c) + (255,)); dark = '#2a2a26'
        if who == 'emma': [P2(x, 27 + (x % 2), '#3a2a2a') for x in range(3, 10)]; [P2(x, y, '#6a4a44') for x in (4, 6, 8) for y in (26, 29)]; [P2(x, 25, '#6a8a62') for x in list(range(5, 12)) + list(range(21, 30))]; [P2(x, 31, dark) for x in range(15, 20)]; P2(16, 32, '#f0eedc'); P2(18, 32, '#f0eedc')
        if who == 'celi': [P2(x, 27 + j, '#ffffff') for x in (15, 19) for j in (0, 1)]; P2(15, 30, '#c81e30'); P2(15, 31, '#c81e30')
        if who == 'ava': [P2(4 + i, 26 + abs(i - 3), '#3a1a5a') for i in range(7)]; [P2(7, y, '#3a1a5a') for y in range(24, 32)]; [P2(x, 28, '#7a2ab0') for x in range(16, 21)]; [P2(x, 12, '#5a2a8a') for x in list(range(5, 14)) + list(range(23, 32))]
        if who == 'pearlq': [P2(x, y, '#5aa8a0') for x, y in ((3, 27), (4, 28), (4, 27), (5, 29), (30, 27), (31, 28), (31, 27), (29, 29))]; [P2(x, 26, '#4a9088') for x in range(24, 31)]
        if who == 'leo':
            for cx in (9, 23): [P2(cx + i, 16 + j, '#141418') for i in range(-5, 6) for j in range(-4, 5) if (i / 5) ** 2 + (j / 4.4) ** 2 <= 1.05]; [P2(cx + i, 16 + j, '#e8e4d8') for i in (0, 1) for j in (0, 1)]
            [P2(16 + i, 22 + j, '#141418') for i in (-1, 0, 1, 2) for j in (0, 1) if not (j == 0 and i in (-1, 2))]; [P2(x, 27, '#141418') for x in range(7, 27)]; [P2(x, y, '#141418') for x in range(8, 27, 3) for y in (25, 26, 28, 29)]
    n = f'fit_{who}_ha_{q}'; im.save(A + f'textures/block/{n}.png'); PAINTED[tex] = 'bm:block/' + n; return PAINTED[tex]
def lantern(A):
    """Cecil's: cut out of a pumpkin, and lit"""
    im = Image.open(A + 'textures/block/cec2_face.png').convert('RGBA'); px = im.load()
    for y in range(im.height):
        for x in range(im.width): v = sum(px[x, y][:3]) / 3; px[x, y] = (rgb('#ffcf4a') if v > 84 else rgb('#f09a2a') if v > 58 else tuple(int(c * (.5 + v / 90)) for c in rgb('#3a1c0a'))) + (255,)
    im.save(A + 'textures/block/fit_cecil_ha_face.png')
def hats(rd, save, A, only=None):
    PAINTED.clear(); lantern(A)
    for s, (cut, cols) in HATS.items():
        if only and s not in only: continue
        for who, pre in (('emma', 'em'), ('celi', 'ce'), ('ava', 'av'), ('pearlq', 'pq'), ('leo', 'le'), ('cecil', 'cec2')):
            if s == 'wi' or s in ('su', 'au', 'co') and who != 'leo' or s in retro_art.NEW and who not in PAL[s]: continue
            c = Cloth(cols.get(who, HAT[who][0]), 'cowboy' + who + (s if s != 'ws' else ''), 'twill', 1); c.down('#000000', .8, .25); c.img().save(A + f'textures/block/fit_{who}_{s}_h.png'); q = Cloth({'st': '#7af0d8', 'ea': '#ff9ac8', 'tg': '#f0b040', 'rtceli': '#4aff8a', 'rpleo': '#d83a3a', 'rpava': '#e8404a', 'gzleo': '#f8f4e8'}.get(s + who if s + who in ('rtceli', 'rpleo', 'rpava', 'gzleo') else s, '#f4efe2'), 'q' + s + who, 'none', 0); [q.shade(a, b, 34 if (a + b) % 16 < 4 else 0) for a in range(64) for b in range(64)]; q.img().save(A + f'textures/block/fit_{who}_{s}_q.png'); tx = {k: f'bm:block/fit_{who}_{s}_{k}' for k in 'tlhq'}; tx['g'] = 'bm:block/av_gold'; tx['n'] = tx['h']; tx['d'] = 'bm:block/fit_leo_dr_t'
            if who == 'cecil': continue                        # (his goes on over his hood: cecil())
            for f in rd.all(pre + '_head'):
                if re.search(r'_g(_|$)|_r$', f): continue
                m = rd('relax_' + f if os.path.exists(A + f'models/item/relax_{f}.json') else f) if who == 'leo' else rd(f)
                if who == 'leo' and not any('relax' in v for v in m['textures'].values()): m = rd('relax_le_head')
                off = bool(cut(who)) and (s not in ('va', 'ea', 'xm') or cut(who)[0]['from'][1] < HAT[who][2] - 1 or s == 'xm' and who in ('leo', 'ava') or s == 'ea' and who in ('ava', 'pearlq'))
                keep = m['elements'] if who != 'leo' and not off else [e for e in m['elements'] if not (any(re.search('gold|blue|green|violet|navy|gem|crown' + ('' if s == 'at' else '|pink'), t) for t in P.tex(m, e)) and e['to'][1] > 16.2 or s != 'at' and who == 'ava' and e['from'][1] >= 16.3 or s != 'at' and who == 'leo' and e['from'][1] >= 14.9 or s != 'at' and who in ('celi', 'pearlq') and e['from'][1] >= 16.1)]      # (the crown's off, and her hair's tucked up)
                keep = copy.deepcopy(keep)
                if s == 'ha': m = dict(m, textures={k: makeup(A, who, v) for k, v in m['textures'].items()})
                hat = cut(who)
                if who == 'emma' and hat:                      # (5.5, the owner: "Emma shouldn't remove her bow for any outfits (except maybe her PJs)": on whatever hat it is, in front, off to one side)
                    bow = [copy.deepcopy(e) for e in m['elements'] if any('pink' in t for t in P.tex(m, e)) and e['to'][1] > 16.2 and 'rotation' not in e]
                    keep = [e for e in keep if not (any('pink' in t for t in P.tex(m, e)) and e['to'][1] > 16.2)]
                    if bow:
                        bx = sum(e['from'][0] + e['to'][0] for e in bow) / 2 / len(bow); by = sum(e['from'][1] + e['to'][1] for e in bow) / 2 / len(bow); bz = min(e['from'][2] for e in bow); X, Y = 10.6 if s in ('rt', 'rp', 'pi', 'st') else 5.4, {'rt': 18.0, 'st': 20.2, 'mu': 18.6, 'rp': 18.4, 'at': 18.6, 'xm': 18.0, 'pi': 18.2, 'gz': 19.4}.get(s, 17.4)
                        zf = min([e['from'][2] for e in hat if e['from'][0] <= X <= e['to'][0] and e['from'][1] <= Y <= e['to'][1]] or [4.0])
                        if s in ('ea', 'at', 'va', 'gz', 'rt') or zf > 6.5: X, Y, zf = (bx, max(by, max([e['to'][1] for e in hat if e['from'][0] <= bx <= e['to'][0] and e['from'][2] <= bz + .3 <= e['to'][2] and 'rotation' not in e] or [0]) + .7), bz + .6)
                        for e in bow:
                            for v in (e['from'], e['to']): v[0] += X - bx; v[1] += Y - by; v[2] += zf - .55 - bz
                    hat = bow + hat
                save(f'fit_{s}_{f}', m, keep + hat, tx)


def leo(s, fit, w, tx, rd, save, A):
    j = json.load(open(A + f'models/item/fit_{s}_le_body.json')); src = rd('le_body')
    if 'cape' in fit[3]:
        j['textures']['c'] = tx['c']; j['textures'].setdefault('l', tx['l'])
        for e in src['elements']:
            nm = next(iter(P.tex(src, e)), ''); z = e['from'][2]
            if nm == 'le_cape' or nm == 'le_rim' and z > 10 and 'rotation' in e: q = copy.deepcopy(e); q['faces'] = box(e['from'], e['to'], 'c' if nm == 'le_cape' else 'l')['faces']; j['elements'].append(q)
    j['textures'].setdefault('p', tx['p']); json.dump(j, open(A + f'models/item/fit_{s}_le_body.json', 'w'), separators=(',', ':'))
    m = rd('relax_le_arml_salute'); w['m'] = m; save(f'fit_{s}_le_arml_salute', m, F.arm(w, 'arml', m['elements'], fit), tx)
    for sd in 'rl':
        m = rd('relax_le_leg' + sd); q = max(m['elements'], key=lambda e: e['to'][1] - e['from'][1]); (a0, _, c0), (a1, b1, c1) = q['from'], q['to']; o = [box((a0, -4.0, c0), (a1, b1, c1), 'p'), box((a0 - .15, -4.6, c0 - .15), (a1 + .15, -.4, c1 + .15), 'b'), box((a0 - .27, -1.0, c0 - .27), (a1 + .27, -.1, c1 + .27), 'l')]
        save(f'fit_{s}_le_leg{sd}', m, tuck(o + [box((a0 - .15, -6.0, 4.9), (a1 + .15, -4.2, c1 + .2), 'b'), box((a0 + .15, -6.0, 3.7), (a1 - .15, -4.8, 5.0), 'b'), box((a0 - .22, -6.06, 3.6), (a1 + .22, -5.7, c1 + .27), 'b')]), tx)
    if w['bare'] and s != 'wi': return                          # (6.4, the owner: "Leo should still wear some kind of helmet armor in the cold, though I don't mind a festive twist")
    # (Java takes his helmet off with these: Outfits.bareheaded)
    c0, below, c1, c2, tr, _ = pal(s, 'leo'); plate, edge = {'hy': ('#e4e2dc', '#e8b840'), 'do': ('#d4dce2', '#3cc8b8'), 'ar': ('#a8c4dc', '#6affc0'), 'vo': ('#33363e', '#5cff70'), 'hw': ('#4a3a44', '#e8802a'), 'wi': ('#b6c4d4', '#b4303a')}.get(s, (c0, c1)); done = {}
    for f in sorted(glob.glob(A + 'models/item/le_head*.json')):
        j = json.load(open(f)); nm = os.path.basename(f)[:-5]
        for k, v in list(j['textures'].items()):
            q = v.split('/')[-1]
            if not re.match(r'le_(steel|steel_dk|rim|mail)(_|$)', q): continue
            if q not in done:
                im = Image.open(A + f"textures/{v.split(':')[-1]}.png").convert('RGBA'); c = rgb(edge if 'rim' in q else plate); px = [im.getpixel((x, y)) for y in range(im.height) for x in range(im.width)]; mean = sum(sum(p[:3]) / 3 for p in px) / len(px); d = .72 if '_dk' in q else 1; r = random.Random(len(done))
                for i, p in enumerate(px): v0 = (sum(p[:3]) / 3 - mean) * .62; im.putpixel((i % im.width, i // im.width), tuple(max(0, min(255, int(a * d + v0 + r.randint(-3, 3)))) for a in c) + (p[3],))
                if 'rim' not in q and s in GLOWS:
                    for _ in range(max(2, im.width // 12)): im.putpixel((r.randrange(im.width), r.randrange(im.height)), rgb(c1) + (255,))
                im.save(A + f'textures/block/fit_leo_{s}_{q}.png'); done[q] = f'bm:block/fit_leo_{s}_{q}'
            j['textures'][k] = done[q]
        if s == 'wi':                                          # (fleece round the brow and under the ears, holly at one side, and a bobble where the plume goes)
            for k, c in (('snow', '#f4f8fc'), ('holly', '#2f7a3c'), ('berry', '#d42a34')): Cloth(c, 'leo' + k, 'twill', 1).img().save(A + f'textures/block/fit_leo_wi_{k}.png'); j['textures'][k] = f'bm:block/fit_leo_wi_{k}'
            j['elements'] = [e for e in j['elements'] if e['from'][1] < 16.3] + [box((4.45, 12.15, 3.95), (11.55, 13.25, 12.0), 'snow'), box((4.4, 7.5, 7.0), (5.4, 9.5, 12.0), 'snow'), box((10.6, 7.5, 7.0), (11.6, 9.5, 12.0), 'snow'), box((7.2, 16.4, 7.2), (8.8, 18.0, 8.8), 'snow'),
                                                                           box((9.3, 13.2, 3.7), (11.3, 14.2, 4.3), 'holly'), box((8.5, 13.7, 3.75), (9.9, 14.9, 4.25), 'holly'), box((9.4, 13.3, 3.45), (10.0, 13.9, 3.9), 'berry'), box((9.9, 13.8, 3.5), (10.45, 14.35, 3.95), 'berry')]
        json.dump(j, open(A + f'models/item/fit_{s}_{nm}.json', 'w'), separators=(',', ':')); json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/fit_{s}_{nm}'}}, open(A + f'items/fit_{s}_{nm}.json', 'w'), separators=(',', ':'))


def cecil(s, tx, rd, save):
    """his robe, in that; his hood up, always"""
    kind = {'r': 'f', 'd': 'l' if s in ('hy', 'ro', 'wi', 'lu') else 's', 'b': 'g'}
    for name in ['cec2_body', 'cec2_head', 'cec2_larm', 'cec2_arm'] + rd.all('cec2_arm_'):      # (the staff, a gem in it: it keeps its own crystal and its own gold)
        part = name.split('_')[1]; m = rd(name); m['textures'] = {'c_' + k: v for k, v in m['textures'].items()}; els = []
        for e in m['elements']:
            q = copy.deepcopy(e); k0 = next(iter(e['faces'].values()))['texture'][1:]
            for v in q['faces'].values(): v['texture'] = '#c_' + v['texture'][1:]
            if k0 in kind:
                k = kind[k0]; k = 't' if k == 'f' and part != 'body' else k; d = [e['to'][i] - e['from'][i] for i in range(3)]; q['faces'] = box(e['from'], e['to'], k, None, (round(max(0, 16 - e['to'][1]), 2), round(min(16, 16.2 - e['from'][1]), 2)) if part == 'body' and d[1] > 2 else None)['faces']
            els.append(q)
        if part == 'body':                                     # (a stole, a collar, a hem, a sash: whatever goes with it)
            o = [box((5.6, 1.6, 3.85), (7.2, 13.4, 4.2), 'l'), box((8.8, 1.6, 3.85), (10.4, 13.4, 4.2), 'l'), box((3.0, 1.2, 3.6), (13.0, 2.0, 13.4), 'l')] if s in ('hy', 'ro', 'hl', 'en', 'bl', 'dr', 'ar', 'wi', 'sp', 'su') else [box((3.6, 7.2, 4.2), (12.4, 8.5, 12.7), 'l'), box((7.0, 7.0, 3.9), (9.0, 8.7, 4.3), 'g'), box((3.0, 1.2, 3.6), (13.0, 2.0, 13.4), 'l')]
            if s in ('ro',): o += [box((3.9, 13.4, 3.6), (12.1, 15.0, 11.4), 'l'), box((6.9, 12.2, 3.4), (9.1, 14.2, 3.9), 'g'), box((7.4, 12.7, 3.2), (8.6, 13.7, 3.5), 'e')]
            elif s in ('vo', 'dr', 'sc', 'do', 'ne', 'cv', 'ar', 'bl', 'hl', 'en'): o += [box((7.2, 11.6, 3.7), (8.8, 13.2, 4.1), 'x'), box((7.5, 11.9, 3.55), (8.5, 12.9, 3.8), 'e')]
            elif s in ('ws', 'ex', 'lu', 'st', 'pi', 'bk', 'mu', 'at', 'co', 'rt'): o += [box((12.3, 5.4, 6.8), (13.2, 7.6, 9.4), 'l')]
            els += tuck(o)
        if part == 'head' and s == 'ro': els += tuck([box((3.2, 17.0, 2.5), (12.8, 18.2, 3.0), 'g'), box((7.2, 17.6, 2.2), (8.8, 19.4, 2.8), 'g'), box((7.6, 18.0, 2.05), (8.4, 18.8, 2.4), 'e'), box((3.1, 17.0, 2.6), (3.6, 18.2, 12.8), 'g'), box((12.4, 17.0, 2.6), (12.9, 18.2, 12.8), 'g')])
        if s == 'ha' and part == 'head': m['textures']['c_f'] = 'bm:block/fit_cecil_ha_face'
        if part == 'head' and s in ('ws', 'pi', 'st', 'mu', 'at', 'xm', 'ea', 'tg', 'va', 'ha', 'rp', 'gz'): tx['h'], tx['q'], tx['n'], tx['d'] = f'bm:block/fit_cecil_{s}_h', f'bm:block/fit_cecil_{s}_q', f'bm:block/fit_cecil_{s}_h', 'bm:block/cec_black'; els += HATS[s][0]('cecil')
        if part == 'head' and s in ('vo', 'dr', 'sc'): els += tuck([box((3.2, 15.4, 2.4), (12.8, 15.9, 2.8), 'e')])
        save(f'fit_{s}_{name}', m, els, tx)


def demo(paint, rd, save, A):
    """Democratus, twice: what he wore as a king's second son, and what he'd wear to a plague"""
    for s in ('ro', 'pd'):
        tx = paint(s, 'demo'); kind = {'dm_shirt': 't', 'dm_chest': 'f', 'dm_plate': 'f' if s == 'pd' else 't', 'dm_plate_dk': 's', 'dm_rim': 'l', 'dm_belt': 'l', 'dm_buckle': 'g', 'dm_hood': 's', 'dm_hood_dk': 's', 'dm_pants': 's', 'dm_boot': 'x', 'dm_cuff': 'l', 'dm_glove': 'x' if s == 'pd' else 'w', 'dm_cape': 's' if s == 'pd' else 'c', 'dm_gold': 'g'}
        mk = Cloth('#d8c8a0', 'plague', 'twill', 2); [mk.put(x, y, '#6a5030', 0, .8) for x in (8, 24, 40, 56) for y in range(0, 64, 3)]; mk.img().save(A + 'textures/block/fit_demo_pd_m.png'); tx['m'] = 'bm:block/fit_demo_pd_m'; tx['w'] = 'bm:block/pq_glove' if os.path.exists(A + 'textures/block/pq_glove.png') else tx['l']
        c = Cloth('#7a1f3a', 'demoroyal', 'satin', 4); c.pic('wheat', 21, 14, '#f0c040', '#fff2b0', 3); c.band(56, 7, '#f4eee0', '#2a2430', 'dot'); c.img().save(A + 'textures/block/fit_demo_ro_c.png'); tx['c'] = 'bm:block/fit_demo_ro_c'
        for part in ['body', 'cape'] + [q for h in ('armr', 'arml', 'legr', 'legl') for q in [n[3:] for n in rd.all('dm_' + h)] if not re.search(r'_c(\d|f)', q)]:
            m = rd('dm_' + part); els = []
            for e in m['elements']:
                nm = next(iter(P.tex(m, e)), '').split('/')[-1]; q = copy.deepcopy(e); y = e['from'][1]
                if part == 'body' and nm in ('dm_hood', 'dm_hood_dk', 'dm_gem', 'dm_gold') : continue       # (the hood's lying about his neck: he hasn't one on)
                if part.startswith('arm') and nm == 'dm_skin': q['faces'] = box(e['from'], e['to'], 't')['faces']
                if nm in kind: q['faces'] = box(e['from'], e['to'], kind[nm])['faces']
                els.append(q)
            if part == 'body':
                x0, x1, z0, z1 = 2.1, 13.9, 4.8, 11.1; els.append(box((3.4, 10.8, 5.0), (12.6, 14.6, 10.9), 'f'))
                if s == 'ro': els += tuck([box((2.0, 13.6, 4.2), (14.0, 18.8, 11.4), 'f'), box((5.9, 16.6, 4.0), (10.1, 19.0, 4.5), 'w'), box((7.3, 16.4, 3.7), (8.7, 17.8, 4.2), 'g'), box((1.8, 17.6, 4.4), (14.2, 19.2, 11.4), 'w'), box((3.0, 7.9, 4.6), (13.0, 9.2, 11.2), 'l'), box((8.8, 9.0, 4.0), (10.4, 18.0, 4.35), 'l', ('z', 30, (9.4, 13.6, 4.2)))])
                else: els += tuck([box((2.0, 13.6, 4.2), (14.0, 18.6, 11.4), 'f'), box((3.0, 1.4, 4.7), (13.0, 11.0, 11.2), 's', None, (2, 16)), box((2.6, 17.4, 4.0), (13.4, 19.4, 11.6), 's'), box((3.0, 7.9, 4.5), (13.0, 9.1, 11.4), 'l'), box((7.0, 7.7, 4.2), (9.0, 9.3, 4.7), 'g'), box((11.4, 5.4, 4.0), (12.8, 8.2, 5.0), 'l'), box((11.7, 5.0, 4.1), (12.5, 5.6, 4.9), 'e')])
            save(f'fit_{s}_dm_{part}', m, els, tx)
        if s == 'pd':                                          # (a mask, with glass for eyes and a beak full of herbs, and a hat with a brim)
            m = rd('dm_head'); h = [box((4.4, 7.4, 4.4), (11.6, 15.0, 11.6), 's'), box((4.3, 8.0, 4.1), (11.7, 14.2, 4.7), 'm'), box((6.5, 9.0, .4), (9.5, 11.9, 4.4), 'm', ('x', -8, (8, 10.4, 4.4))), box((6.9, 8.6, -2.6), (9.1, 10.9, .8), 'm', ('x', -18, (8, 10, .6))), box((7.3, 8.3, -4.8), (8.7, 9.7, -2.2), 'm', ('x', -28, (8, 9.4, -2.4)))]
            for x in (5.5, 10.5): h += [box((x - 1.15, 11.2, 3.75), (x + 1.15, 13.4, 4.2), 'g'), box((x - .75, 11.6, 3.6), (x + .75, 13.0, 4.0), 'e')]
            h += [box((6.7, 9.8, 1.6), (9.3, 10.1, 4.2), 'g', ('x', -8, (8, 10.4, 4.4))), box((2.0, 14.6, 1.8), (14.0, 15.3, 14.2), 'x'), box((4.6, 15.2, 4.6), (11.4, 19.4, 11.4), 'x'), box((4.5, 15.3, 4.5), (11.5, 16.3, 11.5), 'l'), box((4.2, 6.4, 5.0), (11.8, 8.4, 11.8), 's')]; save('fit_pd_dm_head', m, tuck(h), tx)
        else:                                                  # (bareheaded, and a prince's circlet: his own face, whatever it's doing)
            for f in glob.glob(A + 'models/item/dm_head*.json'):
                m = json.load(open(f)); keep = [copy.deepcopy(e) for e in m['elements'] if not any('hood' in t for t in P.tex(m, e))]; hair = next((k for k, v in m['textures'].items() if v.endswith('dm_hair') or '_hair' in v), None); B = lambda a, b: (lambda e: ([v.update(texture='#' + hair) for v in e['faces'].values()], e)[1])(box(a, b, 'l')) if hair else box(a, b, 'x')
                h = [B((4.3, 13.6, 4.4), (11.7, 15.6, 11.7)), B((4.2, 9.4, 6.0), (4.7, 14.2, 11.7)), B((11.3, 9.4, 6.0), (11.8, 14.2, 11.7)), B((4.4, 8.4, 11.2), (11.6, 14.4, 11.9)), B((4.8, 15.4, 5.0), (11.2, 16.2, 11.2)), box((4.0, 14.0, 4.1), (12.0, 14.8, 12.0), 'g'), box((7.2, 14.2, 3.8), (8.8, 16.0, 4.3), 'g'), box((7.6, 14.7, 3.6), (8.4, 15.5, 3.95), 'e')]
                save('fit_ro_' + os.path.basename(f)[:-5], m, keep + tuck(h), tx)


import sys as _sys; retro_art.join(_sys.modules[__name__])
if __name__ == '__main__':
    root = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'out_p2/BlackMarket_RP'); apply(root)
    if os.path.exists(root + '.done'): open(root + '.done', 'w').write(str(sum(len(fs) for _b, _d, fs in os.walk(root))))
