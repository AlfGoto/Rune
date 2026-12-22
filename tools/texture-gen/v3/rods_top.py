"""Rune fishing rods, part 3 (16x16): Legendary + Relic. Same format as rods.py.
Leviathan is animated: frames(name) = 6 frames, frame 0 = the still."""
from PIL import Image
import os
from rods_other import _img
LINE='''
................
................
................
................
..............1.
..............1.
..............2.
..............2.
..............3.
..............2.
..............A.
...........h..l.
...........lm.m.
...........l..d.
............md..
................'''
LEVLINE='''
................
................
................
................
................
...............3
...............2
...............1
...............2
...............3
...............2
...............1
.............T.t
.............t.T
..............tb
................'''
HOOK=dict(h='fffbd0',l='fee048',m='e0a91f',d='b9931c',A='4aedd9')   # golden_hook ramp
GOLD=dict(g='9a5a10',G='fad64a')
RODS={
'tidecaller':('''
.........kkkk...
........kWWCCkk.
.......kWCkkCcbk
.......kWk..kcbk
.......kk..kCcbk
..........kCGbk.
.........kPcgk..
........kGpbk...
.......kPgbk....
......kPpbk.....
.....kGpGGG.....
....kPgGhWcg....
...kPpbGWctg....
..kGpbkgctbg....
.kAGbk..ggg.....
..kgk...........''',LINE,dict(GOLD,k='0b1b45',b='1f3f8f',c='2f86c8',C='74dcf0',W='f2ffff',p='3f8f86',P='8fd8c4',h='a6f4ff',t='2a62c0',A='4aedd9'),
  dict(HOOK,**{'1':'2c4a9c','2':'3f8fd0','3':'a6f4ff'})),
'worldfisher':('''
...........k....
..........kOk.gG
.........kOYkkGg
.........kROYORk
..........kROYk.
.........kROOk..
........gGGYk...
.......kgAGgk...
......kCGGgk....
.....kCcbkk.....
....kGcGGG......
...kCcGWcGg.....
..kGcbGcGOg.....
.kCcbkgGORg.....
.GAgk..ggg......
..gg............''',LINE,dict(GOLD,k='1a1420',R='c03a08',O='f48522',Y='ffd35a',W='e6fbff',C='6fcdf2',c='2f86d0',b='1f52a8',B='173a7c',A='4aedd9'),
  dict(HOOK,**{'1':'c03a08','2':'fad64a','3':'3f9fe0'})),
'leviathan':('''
.........kkkkk..
......k.kFCCCck.
.....kFkCeEcCCCk
......kCcEeccccb
.....kcCcckTkTkT
....kFcCbkr.T.T.
.....kCcbkrr....
.....kCcbbkrT...
...k.kCcbbbkTk..
...kFkcCcbcccck.
....kCcbkkkkkk..
...kcCbkkcCck...
.kFkCcbkcCkFck..
..kCcbk.kcFck...
.kTtk....kkk....
..kk............''',LEVLINE,dict(k='061c20',b='0f3f42',c='1b6464',C='3a9c90',F='58c8a8',B='0f3f42',e='b8ff3a',E='f4ffb0',W='f4ffb0',T='f3f1df',t='9d9a80',r='7a1f3a'),
  {'1':'1b6464','2':'3a9c90','3':'8ff0c8','T':'f3f1df','t':'cfccb2','b':'9d9a80'}),
}
def draw(f):
    cast=f.endswith('_cast'); rod,line,pal,lp=RODS[f[:-5] if cast else f]
    im=_img(rod,pal,Image.new('RGBA',(16,16),(0,0,0,0)))
    return im if cast else _img(line,lp,im)
def frames(f):
    cast=f.endswith('_cast'); rod,line,pal,lp=RODS['leviathan']; rows=rod.strip().split('\n'); out=[]
    EYE=[('b8ff3a','f4ffb0'),('9be02f','d8f98a'),('6fae28','a4d84a'),('4a7a24','6fae28'),('6fae28','a4d84a'),('9be02f','d8f98a')]
    RUN=[(),(13,12),(11,10),(9,8),(7,6),(5,4)]        # rows lit in each frame: tail to head
    for i in range(6):
        im=draw(f)
        for y,r in enumerate(rows):
            for x,c in enumerate(r):
                h={'e':EYE[i][0],'E':EYE[i][1]}.get(c)
                if y in RUN[i] and x<=8 and c in 'CF': h='c8ffe6' if c=='C' else '8ff0c8'
                if h: im.putpixel((x,y),tuple(int(h[j:j+2],16) for j in(0,2,4))+(255,))
        out.append(im)
    return out
def strip(f):
    s=Image.new('RGBA',(16,96),(0,0,0,0))
    for i,im in enumerate(frames(f)): s.paste(im,(0,16*i))
    return s
MCMETA='{"animation": {"frametime": 5, "interpolate": false}}'   # 30-tick loop, like every Relic
ORDER=[n+s for n in RODS for s in('','_cast')]
if __name__=='__main__':
    os.makedirs('png',exist_ok=True)
    for f in ORDER: draw(f).save(f'png/{f}.png')
    for f in('leviathan','leviathan_cast'):
        for i,im in enumerate(frames(f)): im.save(f'png/{f}_f{i+1}.png')
        strip(f).save(f'png/{f}_strip.png')
