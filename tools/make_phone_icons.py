"""Phone app icons and the Soppo home logo, from the user's sources in ../resource.
Icons: the framed square of each *_bg.png (white page) is cut out, the white outside its notched frame made
transparent, and saved at 128x128 (drawn about 60-90 screen pixels tall with linear filtering, so it stays sharp).
Logo: ../resource/ARteam.png tinted toward the Soppo page colours for the home watermark.
Run from MinecraftEFT: python tools/make_phone_icons.py"""
from PIL import Image, ImageDraw
SRC='../resource/Icons/Phone/'
OUT='src/main/resources/assets/minecrafteft/textures/gui/phone/'
SIZE=128
def icon(src,out):
    im=Image.open(SRC+src).convert('RGBA')
    g=im.convert('L').point(lambda v:255 if v<235 else 0)
    im=im.crop(g.getbbox())
    # Flood the white page from the corners (the frame's notched corners) to transparent.
    for corner in [(0,0),(im.width-1,0),(0,im.height-1),(im.width-1,im.height-1)]:
        ImageDraw.floodfill(im,corner,(0,0,0,0),thresh=40)
    im=im.resize((SIZE,SIZE),Image.LANCZOS)
    px=im.load()
    for y in range(SIZE):
        for x in range(SIZE):
            r,g_,b,a=px[x,y];px[x,y]=(r,g_,b,0 if a<100 else 255)
    im.save(OUT+out);print('wrote',out)
for name in ['message','squad','contact']:
    cap=name.capitalize()
    icon(cap+'_bg.png',name+'.png')
    icon(cap+'_Soppo_bg.png',name+'_soppo.png')
# Logo: white artwork -> dark rose on the near-black page, keeping its grain.
logo=Image.open('../resource/ARteam.png').convert('RGBA')
logo=logo.crop(logo.getchannel('A').point(lambda a:255 if a>20 else 0).getbbox())
logo=logo.resize((256,round(256*logo.height/logo.width)),Image.LANCZOS)
dark,light=(0x14,0x0C,0x10),(0x6A,0x24,0x36)
px=logo.load()
for y in range(logo.height):
    for x in range(logo.width):
        r,g,b,a=px[x,y]
        t=(r+g+b)/765
        px[x,y]=tuple(round(dark[i]+(light[i]-dark[i])*t) for i in range(3))+(round(a*.9),)
logo.save(OUT+'arteam_soppo.png');print('wrote arteam_soppo.png',logo.size)
