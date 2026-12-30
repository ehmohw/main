"""Package dist/ zips deterministically (fixed timestamps), so an unchanged resource pack keeps the same SHA1.

    python3 package.py          the packs that changed since their zip, then the mod's jar, then the one zip to send
    python3 package.py --all    zip both packs again, whatever their age
(3.5t: made quick - the owner: "Gemini was still much faster in packaging and sending". An unchanged pack's zip is kept, the source
zip nobody was sent is gone (git has it), Gradle works offline, and a build that fails says so at once instead of three times.)"""
import os, sys, zipfile, hashlib, shutil
root = os.path.dirname(os.path.abspath(__file__)); dist = root + '/dist'     # (3.3a: its own tree - not always /home/claude/bm_build)


def add(z, path, arc):
    zi = zipfile.ZipInfo(arc, date_time=(2026, 1, 1, 0, 0, 0))
    zi.compress_type = zipfile.ZIP_DEFLATED
    zi.external_attr = 0o644 << 16
    z.writestr(zi, open(path, 'rb').read())


# (3.7b) the functions aren't in the datapack: the mod keeps them (modstore.py, body/Store)
OURS = 'data/bm/function'
def kept(b, src): r = os.path.relpath(b, src).replace(os.sep, '/'); return r == OURS or r.startswith(OURS + '/')


def zipdir(src, dst, extra=(), fit=({}, {})):
    moved, text = fit                                     # (5.6: atlas_fit's plan)
    with zipfile.ZipFile(dst, 'w') as z:
        for base, dirs, files in sorted(os.walk(src)):
            if kept(base, src): continue
            dirs.sort()
            for f in sorted(files):
                p = os.path.join(base, f); arc = os.path.relpath(p, src)
                if arc in text: zi = zipfile.ZipInfo(arc, date_time=(2026, 1, 1, 0, 0, 0)); zi.compress_type = zipfile.ZIP_DEFLATED; zi.external_attr = 0o644 << 16; z.writestr(zi, text[arc]); continue
                if moved.get(arc, arc) is not None: add(z, p, moved.get(arc, arc))
        for p, arc in extra: add(z, p, arc)


sha = lambda p: hashlib.sha1(open(p, 'rb').read()).hexdigest()
# 2.94b: only a finished build is packaged - each generator stamps its pack with the file count once it is whole
for _pk in ('BlackMarket_DP', 'BlackMarket_RP'):
    _st = f'{root}/out_p2/{_pk}.done'
    _n = sum(len(fs) for _b, _d, fs in os.walk(f'{root}/out_p2/{_pk}'))
    assert os.path.exists(_st), f'{_pk}: no finished build (a generator is running, or failed) - rebuild before packaging'
    assert int(open(_st).read()) == _n, f'{_pk}: {_n} files, but the build finished with {open(_st).read()} - rebuild'
# 2.21: one pack - the full build (dungeons included) is the release
os.makedirs(dist, exist_ok=True)
def fresh(pk):
    """is dist's zip of this pack newer than everything in the pack?"""
    z = f'{dist}/{pk}.zip'
    if '--all' in sys.argv or not os.path.exists(z): return False
    t = os.path.getmtime(z)
    return not any(os.path.getmtime(os.path.join(b, f)) > t for b, _d, fs in os.walk(f'{root}/out_p2/{pk}') for f in fs)


# (3.6z) A PACK THAT CHANGED CARRIES THIS VERSION. The jar puts its pack in a world only over an older one (PackInstaller), and only a full build wrote the number: a small fix made in the built pack
# went out still called v3.6c, and every world kept the pack it had.
if not fresh('BlackMarket_DP'):
    import re as _r0
    _v0 = _r0.search(r"VERSION2 = '(v[^']+)'", open(root + '/gen_dp.py').read()).group(1)
    for _f in ('pack.mcmeta', 'data/bm/function/load.mcfunction'):
        _q = f'{root}/out_p2/BlackMarket_DP/{_f}'; _s0 = open(_q, encoding='utf-8').read()
        _s1 = _r0.sub(r'\bv\d\.\d+[a-z]*(?= \(Java)', _v0, _s0) if _f == 'pack.mcmeta' else _s0.replace(_old, _v0)
        if _f == 'pack.mcmeta': _old = _r0.search(r'v\d\.\d+[a-z]*(?= \(Java)', _s0).group(0); assert _v0 in _s1
        if _s1 != _s0: open(_q, 'w', encoding='utf-8').write(_s1)
    print('the pack says', _v0)


_keep = [f'{pk}.zip' for pk in ('BlackMarket_DP', 'BlackMarket_RP') if fresh(pk)]
for f in os.listdir(dist):
    _p = os.path.join(dist, f)
    if not os.path.isdir(_p):
        if f not in _keep: os.remove(_p)
    elif f.startswith('BlackMarket_'): shutil.rmtree(_p)          # (an earlier send's bundle folder; other folders - music - stay)
if _keep: print('unchanged, kept:', ', '.join(_keep))
if 'BlackMarket_DP.zip' not in _keep: zipdir(root + '/out_p2/BlackMarket_DP', dist + '/BlackMarket_DP.zip', [(root + '/README.md', 'README.md'), (root + '/README_PHASE2.md', 'README_DUNGEONS.md')])
if 'BlackMarket_RP.zip' not in _keep: zipdir(root + '/out_p2/BlackMarket_RP', dist + '/BlackMarket_RP.zip', fit=__import__('atlas_fit').plan(root + '/out_p2/BlackMarket_RP'))
open(dist + '/SHA1.txt', 'w').write(f"BlackMarket_RP.zip  {sha(dist + '/BlackMarket_RP.zip')}\n")
for f in ('README.md', 'README_PHASE2.md'): shutil.copy(f'{root}/{f}', f'{dist}/{f}')
for _pk in ('BlackMarket_DP', 'BlackMarket_RP'):               # (and the zips hold every file of it)
    _n = sum(len(fs) for _b, _d, fs in os.walk(f'{root}/out_p2/{_pk}') if not kept(_b, f'{root}/out_p2/{_pk}'))
    _z = len([i for i in zipfile.ZipFile(f'{dist}/{_pk}.zip').infolist() if not i.filename.startswith('README')])
    if _pk == 'BlackMarket_RP': _n -= sum(1 for k, v in __import__('atlas_fit').plan(root + '/out_p2/BlackMarket_RP', True)[0].items() if v is None and os.path.exists(f'{root}/out_p2/{_pk}/{k}'))
    assert _z == _n, f'{_pk}.zip holds {_z} files, the build {_n}'
# (3.2h) THE COMPANION MOD: one jar carrying the two zips just written (mod/build.gradle reads them from dist), named for the version
import re as _re, subprocess as _sp
_ver = _re.search(r"VERSION2 = 'v([^']+)'", open(root + '/gen_dp.py').read()).group(1)
if os.environ.get('BM_NO_MOD') != '1':
    print('functions.bin: %d functions, %d bytes' % __import__('modstore').write(root + '/out_p2/BlackMarket_DP', root + '/mod/gen_main/functions.bin'))      # (3.7b)
    _sp.run([__import__('sys').executable, root + '/mod/menu_data.py'], check=True)    # (3.2i: the mod's menus read the build's data - fresh, before the jar)
    _sp.run([__import__("sys").executable, root + "/mod/shape_data.py"], check=True)    # (3.2j: the custom mobs' body shapes, for their hitboxes)
    _sp.run([__import__("sys").executable, root + "/mod/cabinet_json.py"], check=True)    # (5.7: what Fishy collects, for life/Museum)
    _sp.run([__import__("sys").executable, root + "/mod/buddies_data.py"], check=True)    # (5.4b: the Gem's Buddies, for life/Buddies)
    _sp.run([__import__("sys").executable, root + "/mod/looks_data.py"], check=True)    # (4.4c: what each has in its wardrobe)
    _sp.run([__import__("sys").executable, root + "/mod/dex_data.py"], check=True)    # (3.5x: the Follower Dex's models and words)
    _sp.run([__import__("sys").executable, root + "/mod/wear_data.py"], check=True)    # (3.2j: the 3D wings and tendrils the mod draws on players)
    _sp.run([__import__("sys").executable, root + "/mod/fit_data.py"], check=True)    # (3.2j: how the mod fits the structures to their ground)
    _j25 = '/usr/lib/jvm/java-25-openjdk-amd64'                # (the Fabric toolchain needs Java 25; the container's default is 21)
    _env = dict(os.environ, JAVA_HOME=_j25 if os.path.isdir(_j25) else os.environ.get('JAVA_HOME', ''))
    _g = ['./gradlew', '-q', 'build']
    _r = _sp.run(_g + ['--offline'], cwd=root + '/mod', env=_env, capture_output=True, text=True)
    if _r.returncode and 'offline' in _r.stdout + _r.stderr: _r = _sp.run(_g, cwd=root + '/mod', env=_env, capture_output=True, text=True)   # (a fresh container: fetch once)
    assert _r.returncode == 0, 'the companion mod did not build:\n' + _r.stdout[-3000:] + _r.stderr[-3000:]
    shutil.copy(f'{root}/mod/build/libs/bmcompanion-{_ver}.jar', f'{dist}/BlackMarket_Companion-{_ver}.jar')
    print(f'BlackMarket_Companion-{_ver}.jar  {os.path.getsize(dist + f"/BlackMarket_Companion-{_ver}.jar") // 1048576} MB')
    # (the owner, 3.5u: "if the datapack and RP are inside the mod .jar now, is there any reason to spend time packaging those as separate
    #  files?" - none: ONE zip with the jar in it, which installs the datapack and carries the resource pack. dist keeps the two zips.)
    with zipfile.ZipFile(f'{dist}/BlackMarket_{_ver}.zip', 'w', zipfile.ZIP_STORED) as _z:
        _z.write(f'{dist}/BlackMarket_Companion-{_ver}.jar', f'BlackMarket_{_ver}/BlackMarket_Companion-{_ver}.jar')
    print(f'BlackMarket_{_ver}.zip  {os.path.getsize(f"{dist}/BlackMarket_{_ver}.zip") // 1048576} MB (send this one)')
print(open(dist + '/SHA1.txt').read())
