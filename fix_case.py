import os, re
root = 'app/src/main/cpp'
files = []
for d, _, fs in os.walk(root):
    for f in fs:
        files.append(os.path.join(d, f))
m = {}
for p in files:
    rel = os.path.relpath(p, root).replace(os.sep, '/')
    parts = rel.split('/')
    for i in range(len(parts)):
        m.setdefault('/'.join(parts[i:]).lower(), '/'.join(parts[i:]))
for p in files:
    if not p.lower().endswith(('.cpp', '.h', '.hpp', '.c', '.cc')):
        continue
    s = open(p, errors='ignore').read()
    def r(x):
        q, inc, e = x.groups()
        key = inc.replace('\\', '/').lower()
        return '#include ' + q + m.get(key, inc) + e
    n = re.sub(r'#include\s*([<"])([^>"]+)([>"])', r, s)
    if n != s:
        open(p, 'w').write(n)
        print('fixed', p)
for p in files:
    d, b = os.path.split(p)
    l = b.lower()
    if b != l and not os.path.exists(os.path.join(d, l)):
        os.symlink(b, os.path.join(d, l))
        print('link', d, l)
for p in files:
    if not p.lower().endswith(('.cpp', '.h', '.hpp', '.c', '.cc')): continue
    s = open(p, errors='ignore').read()
    def r2(x):
        q, inc, e = x.groups()
        core = inc.replace('\\', '/')
        pre = ''
        while core.startswith('../') or core.startswith('./'):
            if core.startswith('../'): pre += '../'; core = core[3:]
            else: pre += './'; core = core[2:]
        return '#include ' + q + pre + m.get(core.lower(), core) + e
    n = re.sub(r'#include\s*([<"])([^">]+)([">])', r2, s)
    if n != s:
        open(p, 'w').write(n)
        print('fixed2', p)
