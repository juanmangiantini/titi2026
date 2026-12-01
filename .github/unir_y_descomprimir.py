# Junta las partes "regalos-XXXX-parteNN-deMM.zip" (y zips sueltos), los descomprime en docs/ y los borra.
# Si todavía faltan partes de una tanda, la deja para cuando se suban las que faltan.
import glob, os, re, subprocess, zipfile, io, collections
DRY = os.environ.get('DRY') == '1'
def git(*a):
    if not DRY: subprocess.run(['git', *a], check=True)
partes = collections.defaultdict(dict); sueltos = []
for f in glob.glob('**/*.zip', recursive=True):
    m = re.search(r'(.*)-parte(\d+)-de(\d+)\.zip$', os.path.basename(f))
    if m: partes[(m.group(1), int(m.group(3)))][int(m.group(2))] = f
    else: sueltos.append(f)
listos = []
for (pref, total), ps in sorted(partes.items()):
    if len(ps) != total:
        print(f'{pref}: hay {len(ps)} de {total} partes, espero las que faltan'); continue
    data = b''.join(open(ps[i], 'rb').read() for i in range(1, total + 1))
    listos.append((pref, zipfile.ZipFile(io.BytesIO(data)), list(ps.values())))
for f in sueltos: listos.append((f, zipfile.ZipFile(f), [f]))
if not listos: print('No hay regalos nuevos para publicar'); raise SystemExit(0)
for nombre, z, archivos in sorted(listos, key=lambda x: x[0]):
    print('Descomprimiendo', nombre, len(z.namelist()), 'archivos')
    for n in z.namelist():
        if n.startswith('/') or '..' in n.split('/') or not n.startswith('data/'): continue
        z.extract(n, 'docs')
    git('rm', '-q', *archivos)
git('config', 'user.name', 'regalos-bot'); git('config', 'user.email', 'regalos-bot@users.noreply.github.com')
git('add', 'docs'); git('commit', '-m', 'Publicar regalos'); git('push')
