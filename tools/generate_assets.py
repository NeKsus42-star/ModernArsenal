"""Reproduce the original pixel sprites and synthesized mono sound effects.
Requires Python 3 and FFmpeg with libvorbis."""
import json, math, random, struct, subprocess, tempfile, wave, zlib
from pathlib import Path

root = Path(__file__).resolve().parents[1] / 'src/main/resources'
assets = root / 'assets/modernarsenal'
def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    if isinstance(data, bytes):
        path.write_bytes(data)
    else:
        path.write_text(data, encoding='utf-8')
def js(path, value):
    write(path, json.dumps(value, indent=2, ensure_ascii=False) + '\n')

def png(rects, accent):
    w = h = 16
    pixels = [[(0,0,0,0)] * w for _ in range(h)]
    palette = dict(o=(24,26,38,255), m=(73,88,103,255), h=(154,176,183,255),
                   d=(44,52,68,255), a=(*accent,255), l=(225,252,238,255))
    for k, x, y, x1, y1 in rects:
        for i in range(y, y1+1):
            for j in range(x, x1+1):
                pixels[i][j] = palette[k]
    def chunk(t, data):
        return struct.pack('!I', len(data)) + t + data + struct.pack('!I', zlib.crc32(t+data))
    raw = b''.join(b'\0' + bytes(n for pixel in row for n in pixel) for row in pixels)
    return bytes.fromhex('89504e470d0a1a0a') + chunk(b'IHDR', struct.pack('!IIBBBBB', w,h,8,6,0,0,0)) + chunk(b'IDAT', zlib.compress(raw)) + chunk(b'IEND',b'')

items = {
  'spark_sidearm': ('Spark Sidearm', 'Пистолет «Искра»', (70,211,240), [
    ('o',2,5,14,9),('o',3,8,7,13),('m',3,6,12,8),('h',4,6,11,6),('a',9,7,11,7),
    ('d',4,9,6,12),('h',4,10,4,11),('d',13,6,13,8),('l',11,7,11,7)],
    ['IIR',' S '],1),
  'lumen_carbine': ('Lumen Carbine','Карабин «Люмен»',(126,239,125),[
    ('o',1,5,14,9),('o',1,8,4,11),('o',6,8,9,13),('o',5,4,8,5),
    ('h',5,5,8,5),('m',2,6,12,8),('d',2,9,3,10),('d',7,9,8,12),('h',5,6,11,6),
    ('a',6,7,10,7),('l',10,7,10,7),('h',13,7,13,7)], ['GIG','RDI',' S '],1),
  'storm_scatter': ('Storm Scatter','Рассеиватель «Шторм»',(245,163,66),[
    ('o',1,5,15,9),('o',2,8,5,12),('o',7,9,11,10),('d',3,8,4,11),
    ('m',2,6,14,8),('h',4,6,14,6),('a',5,7,8,8),('l',8,7,8,7),
    ('d',9,7,14,7),('h',9,8,14,8),('a',8,9,10,9)], ['GIG','RRI','S S'],1),
  'light_cell': ('Light Cell','Лёгкий заряд',(70,211,240),[
    ('o',2,7,12,10),('o',4,5,11,11),('m',5,6,10,10),('a',6,7,9,9),('l',6,7,7,7),('h',3,8,4,9)],
    ['IR'],8),
  'pulse_cell': ('Pulse Cell','Импульсный заряд',(126,239,125),[
    ('o',3,4,12,11),('o',5,3,10,12),('m',4,5,11,10),('h',6,4,9,4),('h',6,11,9,11),
    ('a',6,5,9,10),('l',7,6,8,7),('d',4,7,5,8),('d',10,7,11,8)], ['GRG'],6),
}
keys = dict(I='iron_ingot', R='redstone', S='stick', G='gold_ingot', D='diamond')
langs = [
 ('en_us','Reload Arsenal weapon','Modern Arsenal','Reloading…','No compatible cells'),
 ('ru_ru','Перезарядить оружие','Modern Arsenal','Перезарядка…','Нет подходящих зарядов'),
]
for index, (locale, reload, category, label, empty) in enumerate(langs):
    lines = [f'modernarsenal.key.reload={reload}', f'modernarsenal.keys={category}',
             f'modernarsenal.reloading={label}', f'modernarsenal.no_ammo={empty}']
    lines += [f'item.modernarsenal.{key}.name={data[index]}' for key,data in items.items()]
    lines.append('item.modernarsenal.pink_apple.name=' + ('Pink Apple', 'Розовое яблоко')[index])
    write(assets / f'lang/{locale}.lang', '\n'.join(lines)+'\n')
for name, (_, _, color, art, pattern, count) in items.items():
    write(assets / f'textures/items/{name}.png', png(art,color))
    js(assets / f'models/item/{name}.json', {'parent':'item/handheld' if count == 1 else 'item/generated',
                                            'textures':{'layer0':f'modernarsenal:items/{name}'}})
    used = sorted(set(''.join(pattern)) - {' '})
    js(assets / f'recipes/{name}.json', {'type':'minecraft:crafting_shaped', 'pattern':pattern,
       'key':{k:{'item':'minecraft:'+keys[k]} for k in used},'result':{'item':'modernarsenal:'+name,'count':count}})
js(root / 'mcmod.info', [{'modid':'modernarsenal','name':'Modern Arsenal','version':'1.1.0',
    'mcversion':'1.12.2','description':'Original energy blasters, craftable cells and tactical reloads.'}])
js(root / 'pack.mcmeta', {'pack':{'pack_format':3,'description':'Modern Arsenal resources'}})
bank = dict(spark=(.18,600,26,.35), lumen=(.22,420,22,.55), storm=(.32,180,16,.72),
            reload=(.52,1100,28,.32), dry=(.085,1350,64,.25))
js(assets / 'sounds.json', {k:{'sounds':['modernarsenal:'+k]} for k in bank})
for index,(name,(duration,f,decay,mix)) in enumerate(bank.items()):
    rng = random.Random(788 + index)
    rate = 22050
    frames = bytearray()
    for i in range(int(duration*rate)):
        t = i/rate
        u = t if name != 'reload' or t < .26 else t-.26
        env = min(1,u*950) * math.exp(-u*decay) * min(1, max(0,(duration-t)*97))
        phase = 2*math.pi*f*(1-math.exp(-9*u))/9
        form = (1-mix)*(math.sin(phase)+.22*math.sin(phase*1.6)) + mix*rng.uniform(-1,1)
        frames += struct.pack('<h', int(18000*env*form))
    output = assets / f'sounds/{name}.ogg'
    output.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp:
        path = str(Path(tmp)/'sound.wav')
        with wave.open(path,'wb') as out:
            out.setparams((1,2,rate,0,'NONE','not compressed')); out.writeframes(frames)
        subprocess.run(['ffmpeg','-hide_banner','-loglevel','error','-y','-i',path,
                        '-c:a','libvorbis','-q:a','3',str(output)],check=True)
