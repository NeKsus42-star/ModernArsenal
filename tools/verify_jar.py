"""Check Forge mod metadata and every shipped item, recipe, sprite and sound."""
import json
import sys
import zipfile

ROOT = 'assets/modernarsenal/'
ITEMS = ('spark_sidearm', 'lumen_carbine', 'storm_scatter', 'light_cell', 'pulse_cell')
SOUNDS = ('spark', 'lumen', 'storm', 'reload', 'dry')

with zipfile.ZipFile(sys.argv[1]) as jar:
    assert jar.testzip() is None
    assert json.loads(jar.read('mcmod.info'))[0]['modid'] == 'modernarsenal'
    assert jar.read('com/modernarsenal/Arsenal.class').startswith(bytes.fromhex('cafebabe'))
    for lang in ('en_us', 'ru_ru'):
        lines = jar.read(ROOT + 'lang/' + lang + '.lang').decode().splitlines()
        for item in ITEMS:
            assert any(line.startswith('item.modernarsenal.' + item + '.name=') for line in lines), item
    for item in ITEMS:
        model = json.loads(jar.read(ROOT + 'models/item/' + item + '.json'))
        assert model['textures']['layer0'] == 'modernarsenal:items/' + item
        recipe = json.loads(jar.read(ROOT + 'recipes/' + item + '.json'))
        assert recipe['result']['item'] == 'modernarsenal:' + item
        assert jar.read(ROOT + 'textures/items/' + item + '.png').startswith(b'\x89PNG\r\n\x1a\n')
    events = json.loads(jar.read(ROOT + 'sounds.json'))
    for sound in SOUNDS:
        assert events[sound]['sounds'] == ['modernarsenal:' + sound]
        assert jar.read(ROOT + 'sounds/' + sound + '.ogg').startswith(b'OggS')
print('Modern Arsenal: verified JAR metadata and assets.')
