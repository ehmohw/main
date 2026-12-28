"""4.2b: Bake pure-Python 3D models & textures for:
- Home headgear/hood/staff removal:
    relax_dm_head + suit_dm_hood (Democratus)
    relax_dw_head + suit_dw_helm (Dennis)
    relax_nb_head + suit_nb_beret (Neighbor)
    suit_cecil_staff (Cecil - paired with existing bare_cec2_arm, home-only!)
- Closed-toe male shoes (loafer, slipper, rain, snow + *off_ rack props) and
  strictly 3 male sock textures/models (black, white, gray) for:
    leo (le_), demo (dm_), dennis (dw_), chef (cf_), neighbor (nb_),
    tul (tu_), capshun (mz_), lightbringer male (lb_*_m)
- Lightbringer female (lb_legr / lb_legl) & Ashur (as_legr / as_legl) female
  barefoot/sandal/flip/slipper/rain/snow/sock base models.
"""
import json, os, struct, zlib, zipfile

JAR = r'C:\Users\micah\.gemini\antigravity\scratch\ehmohw-main\bm_build\dist\BlackMarket_Companion-4.2a.jar'
OUT = r'C:\Users\micah\.gemini\antigravity\scratch\ehmohw-main\bm_build\overlay_v42b'
RP = os.path.join(OUT, 'resourcepacks', 'blackmarket', 'assets', 'bm')

def save_png(rel, w, h, fn):
    path = os.path.join(RP, 'textures', 'block', rel + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        for x in range(w):
            r, g, b, a = fn(x, y)
            raw.extend((max(0, min(255, int(r))), max(0, min(255, int(g))), max(0, min(255, int(b))), max(0, min(255, int(a)))))
    def ch(t, d): return struct.pack('>I4s', len(d), t) + d + struct.pack('>I', zlib.crc32(t + d) & 0xffffffff)
    data = b'\x89PNG\r\n\x1a\n' + ch(b'IHDR', struct.pack('>IIBBBBB', w, h, 8, 6, 0, 0, 0)) + ch(b'IDAT', zlib.compress(bytes(raw), 9)) + ch(b'IEND', b'')
    with open(path, 'wb') as f: f.write(data)

def save_model(name, model_dict):
    mp = os.path.join(RP, 'models', 'item', name + '.json')
    ip = os.path.join(RP, 'items', name + '.json')
    os.makedirs(os.path.dirname(mp), exist_ok=True)
    os.makedirs(os.path.dirname(ip), exist_ok=True)
    with open(mp, 'w', encoding='utf-8') as f: json.dump(model_dict, f, separators=(',', ':'))
    with open(ip, 'w', encoding='utf-8') as f: json.dump({'model': {'type': 'minecraft:model', 'model': f'bm:item/{name}'}}, f, separators=(',', ':'))

def knit_tex(base, rib, cuff):
    def fn(x, y):
        c = cuff if y < 3 else (rib if (x + (y & 1) * 0) % 2 == 0 else base)
        sh = 1.0 - (0.08 if y % 4 == 3 else 0.0)
        return (c[0]*sh, c[1]*sh, c[2]*sh, 255)
    return fn

def leather_tex(base, stitch, sole, cuff=None):
    def fn(x, y):
        if y >= 13: return (sole[0], sole[1], sole[2], 255)
        if cuff and y < 3: return (cuff[0], cuff[1], cuff[2], 255)
        if y == 11 and x % 2 == 0: return (stitch[0], stitch[1], stitch[2], 255)
        n = ((x * 37 + y * 17) % 11) - 5
        sh = 1.0 + n * 0.015 + (0.08 if y < 6 else 0.0)
        return (base[0]*sh, base[1]*sh, base[2]*sh, 255)
    return fn

def el_texs(e):
    return {f['texture'].lstrip('#') for f in e.get('faces', {}).values()}

def make_box(frm, to, tex_map):
    return {
        'from': [round(v, 3) for v in frm],
        'to': [round(v, 3) for v in to],
        'faces': {d: {'uv': [0, 0, 16, 16], 'texture': '#' + tex_map.get(d, tex_map['*'])} for d in ('north','south','east','west','up','down')}
    }

def build():
    os.makedirs(OUT, exist_ok=True)
    counts = {'tex': 0, 'models': 0}

    # 1. Generate 3 crisp knit male sock textures (black, white, gray)
    SOCK_PAL = {
        'black': ((34, 34, 40), (24, 24, 28), (52, 52, 60)),
        'white': ((238, 238, 242), (218, 220, 228), (248, 248, 252)),
        'gray':  ((132, 136, 146), (112, 116, 126), (156, 160, 170)),
    }
    for k, (b, r, c) in SOCK_PAL.items():
        save_png(f'msock_{k}', 16, 16, knit_tex(b, r, c)); counts['tex'] += 1

    # 2. Generate closed-toe male shoe textures matching each character's palette
    PAL = {
        'le': ((56, 42, 34), (96, 72, 52), (28, 22, 18), (64, 88, 132)),       # Leo: polished brown leather + slate trim
        'dm': ((78, 52, 36), (124, 92, 62), (34, 24, 18), (96, 44, 44)),       # Demo: rustic brown leather + crimson cuff
        'dw': ((94, 68, 42), (144, 112, 74), (40, 32, 26), (128, 108, 72)),    # Dennis: sturdy tan work loafer
        'cf': ((38, 38, 42), (72, 72, 78), (20, 20, 22), (218, 218, 224)),     # Chef: crisp black kitchen clog/loafer
        'nb': ((92, 46, 46), (140, 86, 72), (32, 24, 22), (186, 152, 112)),    # Neighbor: warm burgundy loafer
        'tu': ((42, 62, 64), (78, 110, 108), (22, 32, 34), (62, 92, 88)),      # Tullius: dark sea-worn teal leather
        'mz': ((32, 34, 44), (82, 86, 104), (16, 18, 24), (220, 220, 232)),    # Capshun: dapper ink oxford
        'lb': ((232, 226, 212), (218, 178, 78), (118, 98, 64), (72, 108, 188)),# Lightbringer (M): ivory/gold royal loafer
    }
    for wk, (b, st, so, cu) in PAL.items():
        save_png(f'mshoe_loafer_{wk}', 16, 16, leather_tex(b, st, so)); counts['tex'] += 1
        save_png(f'mshoe_slipper_{wk}', 16, 16, leather_tex((min(255,b[0]+22), min(255,b[1]+20), min(255,b[2]+18)), st, so, cuff=cu)); counts['tex'] += 1
    save_png('mshoe_rain', 16, 16, leather_tex((42, 68, 92), (72, 106, 134), (22, 30, 38), cuff=(218, 196, 86))); counts['tex'] += 1
    save_png('mshoe_snow', 16, 16, leather_tex((68, 56, 48), (110, 92, 76), (30, 26, 24), cuff=(234, 232, 226))); counts['tex'] += 1
    counts['tex'] += 2

    with zipfile.ZipFile(JAR, 'r') as z:
        def load_m(mid):
            return json.loads(z.read(f'resourcepacks/blackmarket/assets/bm/models/item/{mid}.json').decode('utf-8'))

        # 3. Headgear / Hood / Staff removal models (all expression/color variants so blinking never flashes headgear!)
        def split_head(src, remove_tex, relax_name, suit_name):
            m = load_m(src)
            keep = [e for e in m['elements'] if not (el_texs(e) & remove_tex)]
            drop = [e for e in m['elements'] if (el_texs(e) & remove_tex)]
            assert keep and drop, f'Bad split for {src}: keep={len(keep)} drop={len(drop)}'
            m_relax = dict(m); m_relax['elements'] = keep
            save_model(relax_name, m_relax)
            counts['models'] += 1
            if suit_name:
                m_suit = dict(m); m_suit['elements'] = drop
                save_model(suit_name, m_suit)
                counts['models'] += 1
                print(f'  split {src}: {relax_name}({len(keep)}) + {suit_name}({len(drop)})')

        all_models = [n[len('resourcepacks/blackmarket/assets/bm/models/item/'):-5]
                      for n in z.namelist()
                      if n.startswith('resourcepacks/blackmarket/assets/bm/models/item/') and n.endswith('.json')]
        for prefix, remove_tex, suit_name in (
            ('dm_head', {'dm_hood', 'dm_hood_dk'}, 'suit_dm_hood'),
            ('dw_head', {'dw_helm', 'dw_band', 'dw_skull', 'dw_horn', 'dw_horn_dk'}, 'suit_dw_helm'),
            ('nb_head', {'nb_beret', 'nb_button'}, 'suit_nb_beret'),
        ):
            for nm in sorted(all_models):
                if nm == prefix or nm.startswith(prefix + '_'):
                    split_head(nm, remove_tex, 'relax_' + nm, suit_name if nm == prefix else None)

        # Cecil's staff model extracted directly from cec2_arm - bare_cec2_arm
        cm = load_m('cec2_arm')
        staff_els = [e for e in cm['elements'] if el_texs(e) & {'w', 'g', 'p'}]
        assert len(staff_els) == 10, f'Expected 10 staff els, got {len(staff_els)}'
        m_staff = dict(cm); m_staff['elements'] = staff_els
        save_model('suit_cecil_staff', m_staff); counts['models'] += 1
        print(f'  extracted suit_cecil_staff({len(staff_els)} els)')

        # 4. Male closed-toe footwear + 3 sock colors (black, white, gray)
        MALE_LEGS = [
            # (model_base, pal_key, trouser_texs, leg_x_range, foot_y_bottom, foot_y_top, z_back, z_front)
            ('le_legr', 'le', {'le_hose'}, (6.0, 9.8), -6.1, -1.8, 4.0, 10.2),
            ('le_legl', 'le', {'le_hose'}, (6.2, 10.0), -6.1, -1.8, 4.0, 10.2),
            ('dm_legr', 'dm', {'dm_pants'}, (5.8, 10.0), -6.5, -2.0, 3.8, 10.2),
            ('dm_legl', 'dm', {'dm_pants'}, (6.0, 10.2), -6.5, -2.0, 3.8, 10.2),
            ('dw_legr', 'dw', {'dw_denim', 'dw_denim_lt'}, (6.0, 10.0), 0.9, 4.0, 4.0, 9.8),
            ('dw_legl', 'dw', {'dw_denim', 'dw_denim_lt'}, (6.0, 10.0), 0.9, 4.0, 4.0, 9.8),
            ('cf_legr', 'cf', {'cf_check'}, (6.2, 9.8), 1.5, 4.4, 4.6, 9.6),
            ('cf_legl', 'cf', {'cf_check'}, (6.2, 9.8), 1.5, 4.4, 4.6, 9.6),
            ('nb_legr', 'nb', {'nb_white', 'nb_white_dk'}, (6.1, 9.9), 0.6, 3.8, 4.6, 9.8),
            ('nb_legl', 'nb', {'nb_white', 'nb_white_dk'}, (6.1, 9.9), 0.6, 3.8, 4.6, 9.8),
            ('tu_legr', 'tu', {'tu_stock'}, (6.0, 10.0), -7.2, -2.8, 3.6, 10.0),
            ('tu_legl', 'tu', {'tu_stock'}, (6.0, 10.0), -7.2, -2.8, 3.6, 10.0),
            ('mz_shinr', 'mz', {'mz_ink'}, (7.2, 9.6), 4.2, 5.8, 4.2, 7.6),
            ('mz_shinl', 'mz', {'mz_ink'}, (6.4, 8.8), 4.2, 5.8, 4.2, 7.6),
            ('lb_legr_m', 'lb', {'lb_robe'}, (6.8, 9.2), 6.4, 7.8, 4.6, 8.9),
            ('lb_legl_m', 'lb', {'lb_robe'}, (6.8, 9.2), 6.4, 7.8, 4.6, 8.9),
        ]
        for mid, pk, tr_tex, (x0, x1), y0, y1, zb, zf in MALE_LEGS:
            src_m = load_m(mid)
            base_els = [e for e in src_m['elements'] if el_texs(e) & tr_tex]
            if not base_els: base_els = list(src_m['elements'])
            tx_base = dict(src_m.get('textures', {}))
            tx_base['msock_black'] = 'bm:block/msock_black'
            tx_base['msock_white'] = 'bm:block/msock_white'
            tx_base['msock_gray']  = 'bm:block/msock_gray'
            tx_base[f'mshoe_loafer_{pk}']  = f'bm:block/mshoe_loafer_{pk}'
            tx_base[f'mshoe_slipper_{pk}'] = f'bm:block/mshoe_slipper_{pk}'
            tx_base['mshoe_rain'] = 'bm:block/mshoe_rain'
            tx_base['mshoe_snow'] = 'bm:block/mshoe_snow'

            pad = 0.15
            # Sock-only models (3 colors: black, white, gray — NO bare skin ever!)
            for sc in ('black', 'white', 'gray'):
                s_el = [
                    make_box((x0+0.1, y0, zb+0.8), (x1-0.1, y1+0.4, zf-1.0), {'*': f'msock_{sc}'}),
                    make_box((x0+0.15, y0, zb-0.6), (x1-0.15, y0+1.4, zb+0.8), {'*': f'msock_{sc}'}),
                ]
                m_s = {'textures': tx_base, 'elements': base_els + s_el}
                if 'display' in src_m: m_s['display'] = src_m['display']
                save_model(f'msock_{sc}_{mid}', m_s); counts['models'] += 1
                if sc == 'white':
                    save_model(f'sock_{mid}', m_s); counts['models'] += 1

            # Closed-toe shoes (loafer, slipper, rain, snow + *off_ rack props)
            for kind, tname, h_extra in (
                ('loafer',  f'mshoe_loafer_{pk}', 0.0),
                ('slipper', f'mshoe_slipper_{pk}', 0.15),
                ('rain',    'mshoe_rain', 1.4),
                ('snow',    'mshoe_snow', 1.6),
            ):
                # Closed toe box + ankle collar + rounded vamp (all closed-toe, zero exposed toes!)
                span_y = max(0.8, y1 - y0)
                cuff_y = y0 + min(1.6, max(0.85, span_y * 0.62))
                collar_top = max(cuff_y + 0.45, y1 + h_extra)
                vamp_bot = y0 + min(0.9, span_y * 0.35)
                vamp_top = max(vamp_bot + 0.35, cuff_y - 0.05)
                sh_els = [
                    make_box((x0-pad, y0-0.1, zb-0.9), (x1+pad, cuff_y, zf-0.2), {'*': tname}),
                    make_box((x0-pad, cuff_y, zb+0.4), (x1+pad, collar_top, zf-0.2), {'*': tname}),
                    make_box((x0+0.1, vamp_bot, zb-1.2), (x1-0.1, vamp_top, zb-0.8), {'*': tname}),
                ]
                m_full = {'textures': tx_base, 'elements': base_els + sh_els}
                if 'display' in src_m: m_full['display'] = src_m['display']
                save_model(f'{kind}_{mid}', m_full); counts['models'] += 1
                # Off-the-foot rack prop centered on shelf
                dy = 0.0 - (y0 - 0.1)
                off_els = []
                for e in sh_els:
                    ne = dict(e)
                    ne['from'] = [e['from'][0], round(e['from'][1]+dy, 3), e['from'][2]]
                    ne['to']   = [e['to'][0],   round(e['to'][1]+dy, 3),   e['to'][2]]
                    off_els.append(ne)
                save_model(f'{kind}off_{mid}', {'textures': tx_base, 'elements': off_els}); counts['models'] += 1

        # 5. Female Lightbringer (lb_legr/lb_legl) & Ashur (as_legr/as_legl) — barefoot / sandals / flip-flops / slippers / rain / snow
        for mid, skin_tex in (('lb_legr', 'lb_skin'), ('lb_legl', 'lb_skin'), ('as_legr', 'as_skin'), ('as_legl', 'as_skin')):
            src_m = load_m(mid)
            bare_els = [e for e in src_m['elements'] if skin_tex in el_texs(e)]
            if not bare_els: bare_els = list(src_m['elements'])
            mn_x = min(e['from'][0] for e in bare_els); mx_x = max(e['to'][0] for e in bare_els)
            mn_y = min(e['from'][1] for e in bare_els); mx_y = max(e['to'][1] for e in bare_els)
            mn_z = min(e['from'][2] for e in bare_els); mx_z = max(e['to'][2] for e in bare_els)
            tx = dict(src_m.get('textures', {}))
            tx['msock_white'] = 'bm:block/msock_white'
            tx['mshoe_rain'] = 'bm:block/mshoe_rain'
            tx['mshoe_snow'] = 'bm:block/mshoe_snow'
            tx['f_sole'] = 'bm:block/mshoe_loafer_lb' if mid.startswith('lb') else 'bm:block/mshoe_slipper_dm'
            tx['f_strap'] = 'bm:block/mshoe_slipper_lb' if mid.startswith('lb') else 'bm:block/mshoe_loafer_dm'
            # unshod_ (barefoot)
            m_un = {'textures': tx, 'elements': bare_els}
            if 'display' in src_m: m_un['display'] = src_m['display']
            save_model(f'unshod_{mid}', m_un); counts['models'] += 1
            save_model(f'sock_{mid}', {'textures': tx, 'elements': bare_els + [make_box((mn_x-0.05, mn_y, mn_z), (mx_x+0.05, mn_y+1.8, mx_z), {'*': 'msock_white'})]}); counts['models'] += 1
            # sandal, flip, slipper, rain, snow
            for kind, els in (
                ('sandal', [make_box((mn_x-0.1, mn_y-0.2, mn_z-0.6), (mx_x+0.1, mn_y+0.25, mx_z+0.2), {'*': 'f_sole'}),
                            make_box((mn_x-0.12, mn_y+0.6, mn_z+0.3), (mx_x+0.12, mn_y+1.0, mx_z-0.9), {'*': 'f_strap'})]),
                ('flip',   [make_box((mn_x-0.1, mn_y-0.25, mn_z-0.7), (mx_x+0.1, mn_y+0.15, mx_z+0.2), {'*': 'f_sole'}),
                            make_box((mn_x+0.25, mn_y+0.15, mn_z-0.1), (mx_x-0.25, mn_y+0.65, mn_z+0.7), {'*': 'f_strap'})]),
                ('slipper',[make_box((mn_x-0.12, mn_y-0.15, mn_z-0.6), (mx_x+0.12, mn_y+1.1, mx_z+0.2), {'*': 'f_strap'})]),
                ('rain',   [make_box((mn_x-0.15, mn_y-0.15, mn_z-0.6), (mx_x+0.15, mn_y+2.6, mx_z+0.25), {'*': 'mshoe_rain'})]),
                ('snow',   [make_box((mn_x-0.15, mn_y-0.15, mn_z-0.6), (mx_x+0.15, mn_y+2.8, mx_z+0.25), {'*': 'mshoe_snow'})]),
            ):
                m_f = {'textures': tx, 'elements': bare_els + els}
                if 'display' in src_m: m_f['display'] = src_m['display']
                save_model(f'{kind}_{mid}', m_f); counts['models'] += 1
                dy = -(mn_y - 0.25)
                off_els = [dict(e, **{'from':[e['from'][0], round(e['from'][1]+dy,3), e['from'][2]], 'to':[e['to'][0], round(e['to'][1]+dy,3), e['to'][2]]}) for e in els]
                save_model(f'{kind}off_{mid}', {'textures': tx, 'elements': off_els}); counts['models'] += 1

    print(f'Baked {counts["tex"]} textures and {counts["models"]} models into {OUT}')

if __name__ == '__main__':
    build()
