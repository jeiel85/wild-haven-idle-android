"""스토어 그림을 만든다.
1. 장면을 찍는다: bash store-graphics/scenes.sh
2. CI의 ScreenGalleryTest가 그 장면 위에 실제 앱 화면을 얹어 그린다(산출물 screens의 store_ko_1.png …).
   gh run download <실행 번호> -n screens -D build/screens
3. python store-graphics/screenshots.py"""
import glob, os
from PIL import Image, ImageDraw, ImageFont
OUT = 'store-graphics/play-console-current'; FONT = 'app/src/main/res/font'
NAMES = ['valley', 'beside', 'return', 'restore', 'guide', 'night', 'wetland']
for tongue in ('ko', 'en'):
    os.makedirs(f'{OUT}/phone-screenshots/{tongue}', exist_ok=True)
    for f in glob.glob(f'build/screens/store_{tongue}_?.png'):
        k = int(f[-5]); Image.open(f).convert('RGB').resize((1080, 1920), Image.LANCZOS).save(f'{OUT}/phone-screenshots/{tongue}/{k:02d}-{NAMES[k - 1]}.png', optimize=True)
if os.path.exists('build/desk/feature.png'):
    base = Image.open('build/desk/feature.png').convert('RGB')
    for tongue, title, line in (('ko', '와일드 헤이븐', '물이 돌아오는 골짜기'), ('en', 'Wild Haven', 'Where the water comes back')):
        w, h = base.size; shade = Image.new('L', (w, h)); px = shade.load()
        for y in range(0, h, 4):
            for x in range(0, w, 4):
                a = max(0, 1 - ((x / w / 1.06) ** 2 + ((h - y) / h / .86) ** 2) ** .5); v = int(255 * min(.88, a * 1.8))
                for dy in range(4):
                    for dx in range(4):
                        if x + dx < w and y + dy < h: px[x + dx, y + dy] = v
        i = Image.composite(Image.new('RGB', (w, h), (10, 23, 17)), base, shade); d = ImageDraw.Draw(i)
        d.text((112, 800), title, font=ImageFont.truetype(f'{FONT}/title.ttf', 218), fill=(242, 247, 233), anchor='ls'); d.text((120, 890), line, font=ImageFont.truetype(f'{FONT}/text_bold.ttf', 58), fill=(255, 211, 107), anchor='ls')
        i.resize((1024, 500), Image.LANCZOS).save(f'{OUT}/feature-graphic-{tongue}-1024x500.png', optimize=True)
