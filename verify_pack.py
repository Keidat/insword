import json
from pathlib import Path
root=Path('pack/assets')
entry=json.loads((root/'minecraft/items/iron_sword.json').read_text())['model']
assert entry['fallback']['model']=='minecraft:item/iron_sword'
selection=entry['cases'][0]['model']
assert selection['property']=='minecraft:display_context'
for path in [selection['fallback'],selection['cases'][0]['model']]:
    model=json.loads((root/'saint/models'/(path['model'].split(':')[1]+'.json')).read_text())
    for part in model['elements']:
        assert all(-16<=a<b<=32 for a,b in zip(part['from'],part['to']))
        for face in part['faces'].values():
            tex=model['textures'][face['texture'][1:]]
            if tex.startswith('saint:'):
                assert (root/'saint/textures'/(tex.split(':')[1]+'.png')).exists()
    print(path['model'],len(model['elements']),'elements OK')
