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
    assert jar.read('com/modernarsenal/PinkApple.class').startswith(bytes.fromhex('cafebabe'))
    for lang in ('en_us', 'ru_ru'):
        assert b'item.modernarsenal.pink_apple.name=' in jar.read(ROOT + 'lang/' + lang + '.lang')
    assert json.loads(jar.read(ROOT + 'models/item/pink_apple.json'))['textures']['layer0'] == 'modernarsenal:items/pink_apple'
    mesh = jar.read(ROOT + 'models/item/pink_apple.obj').decode().splitlines()
    points = [list(map(float, line.split()[1:])) for line in mesh if line.startswith('v ')]
    assert len(points) == 72 and all(0 <= n <= 1 for p in points for n in p)
    assert sum(line.startswith('f ') for line in mesh) == 36
    uvs = [list(map(float, line.split()[1:])) for line in mesh if line.startswith('vt ')]
    assert all(0 <= n <= 1 for uv in uvs for n in uv)
    assert abs(max(p[1] for p in points) - min(p[1] for p in points) - .72) < .001
    materials = jar.read(ROOT + 'models/item/pink_apple.mtl').decode().splitlines()
    for line in materials:
        if line.startswith('map_Kd modernarsenal:'):
            sprite = line.removeprefix('map_Kd modernarsenal:')
            assert jar.read(ROOT + 'textures/' + sprite + '.png').startswith(bytes.fromhex('89504e470d0a1a0a'))
    icon = jar.read(ROOT + 'textures/items/pink_apple.png')
    assert icon[16:24] == bytes.fromhex('0000001000000010')
print('Modern Arsenal: verified JAR metadata and assets.')
