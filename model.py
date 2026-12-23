import json
from PIL import Image, ImageDraw, ImageFont
from pathlib import Path

textures = dict(metal='iron_block', edge='white_concrete', spine='light_gray_concrete',
                ink='black_concrete', wrap='stripped_spruce_log', petal='pink_concrete',
                heart='yellow_concrete', cord='green_concrete', particle='iron_block')
parts = []
def box(color,x,y,w,h,depth):
    parts.append(dict(**{'from':[x,y,8-depth/2]},to=[round(x+w,3),round(y+h,3),8+depth/2],
        faces={side:dict(texture='#'+color,uv=[0,0,8,8]) for side in 'north south west east up down'.split()}))

# Handle and round guard
box('wrap',7.45,-2,1.1,7,1.1)
for i in range(7):
    box('ink',7.4,-1.7+i,1.2,.18,1.2)
for y in [-2,4.4]:
    box('metal',7.3,y,1.4,.55,1.4)
guard = Image.new("RGBA",(128,128))
draw = ImageDraw.Draw(guard)
for inset,color in [(1,"#241e22"),(5,"#dda968"),(8,"#41343b"),(11,"#c5b8a4")]:
    draw.ellipse((inset,inset,127-inset,127-inset),fill=color)
font = ImageFont.truetype("/usr/share/fonts/opentype/noto/NotoSerifCJK-Bold.ttc",26,index=1)
for glyph,x,y in [('李',37,39),('代',37,85),('桃',91,39),('僵',91,85)]:
    draw.text((x,y),glyph,font=font,anchor='mm',fill='#352329')
draw.ellipse((55,42,73,86),fill='#32242a',outline='#edbb76',width=2)
folder=Path('pack/assets/saint/textures/item')
folder.mkdir(parents=True,exist_ok=True)
guard.save(folder/'guard.png')
for width,depth in [(4,1.4),(3.6,2.6),(2.6,3.6),(1.4,4)]:
    box('ink',8-width/2,5,width,.25,depth)
    del parts[-1]['faces']['up'],parts[-1]['faces']['down']
box('metal',6,5,4,.25,4)
parts[-1]['faces']={side:dict(texture='#guard',uv=[0,0,16,16]) for side in ['up','down']}
box('metal',7.2,5.25,1.6,1,.65)
blade_start=len(parts)
# Stepped curve and tapered cutting edge
for x,y,w,h in [(7.3,6.25,1.4,12),(7.4,18.25,1.4,2),(7.6,20.25,1.3,1.5),
                (7.9,21.75,1.1,1),(8.3,22.75,.8,.75),(8.7,23.5,.5,.55)]:
    box('edge',x,y,.22,h,.17)
    box('metal',x+.22,y,w-.36,h,.32)
    box('spine',x+w-.14,y,.14,h,.38)
blade_end=len(parts)
box('ink',7.8,-3,.4,1,.4)
for x,y in [(8,-3),(7.35,-3.5),(8.65,-3.5),(7.6,-4.2),(8.4,-4.2)]:
    box('petal',x-.35,y-.35,.7,.7,.4)
box('heart',7.7,-3.9,.6,.6,.55)
for i in range(3):
    box('cord',7.7+.23*i,-6+.2*i,.16,1.6-.2*i,.16)
display={}
for hand in ['right','left']:
    display['thirdperson_'+hand+'hand']=dict(rotation=[0,90,0],translation=[0,5,1],scale=[.82]*3)
    display['firstperson_'+hand+'hand']=dict(rotation=[0,90,-15],translation=[1,3,0],scale=[.66]*3)
display['gui']=dict(rotation=[0,0,-45],translation=[-1,-1,0],scale=[.67]*3)
model=dict(parent='minecraft:item/handheld',textures={k:'minecraft:block/'+v for k,v in textures.items()},
           elements=parts,display=display)
model['textures']['guard']='saint:item/guard'
models=Path('pack/assets/saint/models/item')
(models/'ingeom.json').write_text(json.dumps(model,indent=2))
del parts[blade_start:blade_end]
for x,y,w,h in [(7,6.25,1.9,12),(7.1,18.25,1.9,2),(7.3,20.25,1.9,1.5),
                (7.6,21.75,1.8,1),(7.9,22.75,1.7,.75),(8.2,23.5,1.5,.85)]:
    box('wrap',x,y,w,h,1)
    box('metal',x,y,.18,h,1.08)
    box('metal',x+w-.18,y,.18,h,1.08)
for x,y in [(6.9,6.25),(6.9,9),(6.9,12),(6.9,16),(7,19),(8,23.9)]:
    box('ink',x,y,2.1,.46,1.2)
    box('metal',x,y+.1,2.1,.24,1.25)
for y in (9,12):
    box('ink',8.95,y,.55,.55,.55)
(models/'sheathed.json').write_text(json.dumps(model,indent=2))
