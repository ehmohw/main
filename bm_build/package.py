"""Package dist/ zips deterministically (fixed timestamps), so an unchanged resource pack keeps the same SHA1."""
import os, zipfile, hashlib, shutil
root = os.path.dirname(os.path.abspath(__file__)); dist = root + '/dist'     # (3.3a: its own tree - not always /home/claude/bm_build)


def add(z, path, arc):
    zi = zipfile.ZipInfo(arc, date_time=(2026, 1, 1, 0, 0, 0))
    zi.compress_type = zipfile.ZIP_DEFLATED
    zi.external_attr = 0o644 << 16
    z.writestr(zi, open(path, 'rb').read())


def zipdir(src, dst, extra=()):
    with zipfile.ZipFile(dst, 'w') as z:
        for base, dirs, files in sorted(os.walk(src)):
            dirs.sort()
            for f in sorted(files):
                p = os.path.join(base, f); add(z, p, os.path.relpath(p, src))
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
for f in os.listdir(dist):
    _p = os.path.join(dist, f)
    if not os.path.isdir(_p): os.remove(_p)
    elif f.startswith('BlackMarket_'): shutil.rmtree(_p)          # (an earlier send's bundle folder; other folders - music - stay)
zipdir(root + '/out_p2/BlackMarket_DP', dist + '/BlackMarket_DP.zip', [(root + '/README.md', 'README.md'), (root + '/README_PHASE2.md', 'README_DUNGEONS.md')])
zipdir(root + '/out_p2/BlackMarket_RP', dist + '/BlackMarket_RP.zip')
with zipfile.ZipFile(dist + '/BlackMarket_source.zip', 'w') as z:
    for base, dirs, files in os.walk(root):
        dirs[:] = sorted(d for d in dirs if d not in ('out', 'out_p2', 'dist', '__pycache__', 'build', 'run', '.gradle', 'node_modules'))     # (3.2h: the mod's build, test server and Gradle cache too)
        for f in sorted(files):
            p = os.path.join(base, f); add(z, p, 'bm_build/' + os.path.relpath(p, root))
open(dist + '/SHA1.txt', 'w').write(f"BlackMarket_RP.zip  {sha(dist + '/BlackMarket_RP.zip')}\n")
for f in ('README.md', 'README_PHASE2.md'): shutil.copy(f'{root}/{f}', f'{dist}/{f}')
for _pk in ('BlackMarket_DP', 'BlackMarket_RP'):               # (and the zips hold every file of it)
    _n = sum(len(fs) for _b, _d, fs in os.walk(f'{root}/out_p2/{_pk}'))
    _z = len([i for i in zipfile.ZipFile(f'{dist}/{_pk}.zip').infolist() if not i.filename.startswith('README')])
    assert _z == _n, f'{_pk}.zip holds {_z} files, the build {_n}'
# (3.2h) THE COMPANION MOD: one jar carrying the two zips just written (mod/build.gradle reads them from dist), named for the version
import re as _re, subprocess as _sp
_ver = _re.search(r"VERSION2 = 'v([^']+)'", open(root + '/gen_dp.py').read()).group(1)
if os.environ.get('BM_NO_MOD') != '1':
    _sp.run([__import__('sys').executable, root + '/mod/menu_data.py'], check=True)    # (3.2i: the mod's menus read the build's data - fresh, before the jar)
    _sp.run([__import__("sys").executable, root + "/mod/shape_data.py"], check=True)    # (3.2j: the custom mobs' body shapes, for their hitboxes)
    _sp.run([__import__("sys").executable, root + "/mod/wear_data.py"], check=True)    # (3.2j: the 3D wings and tendrils the mod draws on players)
    _sp.run([__import__("sys").executable, root + "/mod/fit_data.py"], check=True)    # (3.2j: how the mod fits the structures to their ground)
    _j25 = '/usr/lib/jvm/java-25-openjdk-amd64'                # (the Fabric toolchain needs Java 25; the container's default is 21)
    _env = dict(os.environ, JAVA_HOME=_j25 if os.path.isdir(_j25) else os.environ.get('JAVA_HOME', ''))
    for _try in range(3):                                  # (Maven Central rate-limits this container's proxy now and then: try again)
        _r = _sp.run(['./gradlew', '--no-daemon', '--max-workers=1', '-q', 'build'], cwd=root + '/mod', env=_env, capture_output=True, text=True)
        if _r.returncode == 0: break
        __import__('time').sleep(60)
    assert _r.returncode == 0, 'the companion mod did not build:\n' + _r.stdout[-3000:] + _r.stderr[-3000:]
    shutil.copy(f'{root}/mod/build/libs/bmcompanion-{_ver}.jar', f'{dist}/BlackMarket_Companion-{_ver}.jar')
    print(f'BlackMarket_Companion-{_ver}.jar  {os.path.getsize(dist + f"/BlackMarket_Companion-{_ver}.jar") // 1048576} MB')
    # (the owner's rule: ONE zipped folder - the DP zip, the RP zip and the Companion jar - never the bare jar)
    _b = f'{dist}/BlackMarket_{_ver}'
    os.makedirs(_b, exist_ok=True)
    for _f in ('BlackMarket_DP.zip', 'BlackMarket_RP.zip', f'BlackMarket_Companion-{_ver}.jar'): shutil.copy(f'{dist}/{_f}', f'{_b}/{_f}')
    with zipfile.ZipFile(_b + '.zip', 'w', zipfile.ZIP_STORED) as _z:
        for _f in sorted(os.listdir(_b)): _z.write(f'{_b}/{_f}', f'BlackMarket_{_ver}/{_f}')
    print(f'BlackMarket_{_ver}.zip  {os.path.getsize(_b + ".zip") // 1048576} MB (send this one)')
print(open(dist + '/SHA1.txt').read())
