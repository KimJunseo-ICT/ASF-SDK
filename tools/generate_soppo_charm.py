"""Soppo phone keyring charm: the user's chibi (resource/Phone/SoppoPhone/Soppo_Chibi.png) as a die-cut acrylic
charm with a white outline and a hanging tab, written to textures/item/soppo_phone_charm.png (176x224, hanging tab at 80% of the width, binary alpha
for entityCutout). Run from MinecraftEFT: python tools/generate_soppo_charm.py"""
from PIL import Image, ImageFilter, ImageDraw
SRC='../resource/Phone/SoppoPhone/Soppo_Chibi.png'
OUT='src/main/resources/assets/minecrafteft/textures/item/soppo_phone_charm.png'
W,H,PAD,TAB=176,224,6,14
src=Image.open(SRC).convert('RGBA')
src=src.crop(src.getchannel('A').point(lambda a:255 if a>128 else 0).getbbox())
scale=min((W-2*PAD)/src.width,(H-TAB-2*PAD)/src.height)
art=src.resize((round(src.width*scale),round(src.height*scale)),Image.LANCZOS)
canvas=Image.new('RGBA',(W,H),(0,0,0,0))
ox,oy=(W-art.width)//2,H-PAD-art.height
canvas.alpha_composite(art,(ox,oy))
mask=canvas.getchannel('A').point(lambda a:255 if a>110 else 0)
# Hanging tab with a hole at TAB_X (matching PhoneShape.HOLE_U), reaching down into the art.
TAB_X=round(W*.80)
tab=Image.new('L',(W,H),0);d=ImageDraw.Draw(tab)
cx=TAB_X
col=mask.crop((cx-6,0,cx+7,H)).getbbox()
reach=(col[1] if col else oy)+6
d.rounded_rectangle((cx-11,1,cx+11,reach),radius=10,fill=255)
cut=mask.copy();cut.paste(255,mask=tab)
outline=cut.filter(ImageFilter.MaxFilter(7))
edge=outline.filter(ImageFilter.MaxFilter(3))
out=Image.new('RGBA',(W,H),(0,0,0,0))
out.paste((150,156,168,255),mask=edge)      # thin grey rim so the white cut reads on light backgrounds
out.paste((246,246,250,255),mask=outline)   # white acrylic border
body=canvas.copy();body.putalpha(mask)
out.alpha_composite(body)
d=ImageDraw.Draw(out);d.ellipse((cx-6,5,cx+6,17),fill=(0,0,0,0),outline=(150,156,168,255))  # hole centre y=11 (PhoneShape.HOLE_V)
px=out.load()
for y in range(H):
    for x in range(W):
        r,g,b,a=px[x,y];px[x,y]=(r,g,b,255 if a>=128 else 0)
out.save(OUT);print('wrote',OUT,out.size)
