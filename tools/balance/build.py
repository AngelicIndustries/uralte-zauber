"""Assemble the single-file viewer from the server snapshot and the mod's resources."""
from base64 import b64encode
import json
from pathlib import Path

source = Path(__file__).resolve().parent
root = source.parents[1]
assets = root / 'src/main/resources/assets/uraltezauber'
out = root / 'build/balance'
data = json.loads((out / 'snapshot.json').read_text())
lang = dict(line.split('=', 1) for line in (assets / 'lang/en_US.lang').read_text().splitlines() if '=' in line)


def icon(path):
    return b64encode((assets / 'textures' / (path + '.png')).read_bytes()).decode()


data['book'] = icon('items/spell_book')
data['starter'] = icon('items/wand_novice')
data['parts'] = {'crystal': 'Mana Crystal', 'shard': 'Mana Crystal Shard', 'blaze': 'Blaze Rod'}
for wand in data['wands']:
    for slot in ('crystal', 'rod', 'pommel'):
        part = wand[slot]
        if part not in data['parts']:
            data['parts'][part] = lang[f'item.uraltezauber.wand_part_{part}.name']
for spell in data['spells']:
    key = spell['id']
    info = json.loads((assets / f'spells/{key}.json').read_text())
    spell['optional'] = 'dimdoors' in info.get('requires', [])
    spell['name'] = lang['spell.uraltezauber.' + key]
    spell['desc'] = lang.get('spell.uraltezauber.' + key + '.desc', '')
    spell['icon'] = icon('spells/' + key) if (assets / f'textures/spells/{key}.png').exists() else data['book']
    for prop in spell['props']:
        prefix = 'uraltezauber.channel.' + prop['key']
        prop['name'] = lang.get(prefix + '.name', prop['key'].replace('_', ' ').capitalize())
        fmt = lang.get(prefix + '.short', '%s')
        prop['values'] = [fmt.replace('%s', v).replace('%%', '%') for v in prop['values']]
data['spells'].sort(key=lambda s: s['name'].casefold())
payload = json.dumps(data, ensure_ascii=False, separators=(',', ':')).replace('<', r'\u003c')
page = (source / 'viewer.html').read_text()
for name in ('style.css', 'model.js', 'viewer.js'):
    page = page.replace('/*' + name + '*/', (source / name).read_text())
page = page.replace('/*snapshot*/', payload)
dest = out / 'index.html'
dest.write_text(page)
print(f"{dest} — {len(data['spells'])} spells, {len(data['wands'])} wands")
