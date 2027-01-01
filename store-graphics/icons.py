"""앱 아이콘을 만든다. 먼저 게임의 그리기 코드로 여우를 찍는다:
    bash tools/desk/desk.sh run head icon 2048 fox_001 .75 .33 .9 1.5 8.2 .1 3 2.6
그 그림을 잘라 런처, 스토어, 소개 페이지에 넣는다."""
from PIL import Image, ImageDraw
S = Image.open('build/desk/icon.png').convert('RGB'); n = S.width; CX, CY, WIDE = .525, .475, .72  # 108dp 전체가 차지하는 자리
full = S.crop([round(n * q) for q in (CX - WIDE / 2, CY - WIDE / 2, CX + WIDE / 2, CY + WIDE / 2)]); m = full.width
seen = full.crop((m // 6, m // 6, m - m // 6, m - m // 6))  # 런처가 보여 주는 가운데 72dp
full.resize((432, 432), Image.LANCZOS).save('app/src/main/res/drawable-nodpi/ic_launcher_art.webp', quality=92, method=6)
def cut(size, round_):
    k = 4; a = Image.new('L', (size * k, size * k), 0); d = ImageDraw.Draw(a); e = size * k
    d.ellipse((0, 0, e - 1, e - 1), fill=255) if round_ else d.rounded_rectangle((0, 0, e - 1, e - 1), e * .22, fill=255)
    i = seen.resize((size, size), Image.LANCZOS).convert('RGBA'); i.putalpha(a.resize((size, size), Image.LANCZOS)); return i
for name, size in dict(mdpi=48, hdpi=72, xhdpi=96, xxhdpi=144, xxxhdpi=192).items():
    cut(size, False).save(f'app/src/main/res/mipmap-{name}/ic_launcher.png', optimize=True); cut(size, True).save(f'app/src/main/res/mipmap-{name}/ic_launcher_round.png', optimize=True)
store = seen.resize((512, 512), Image.LANCZOS)  # 스토어가 모서리를 깎으므로 꽉 찬 정사각형
for p in ('store-graphics/icon-512.png', 'store-graphics/play-console-current/icon-512.png'): store.save(p, optimize=True)
seen.resize((1024, 1024), Image.LANCZOS).save('art/icon-1024.png', optimize=True); store.save('art/icon-512.png', optimize=True)
seen.resize((640, 640), Image.LANCZOS).save('docs/assets/wild-haven-icon-source.png', optimize=True)
cut(192, False).save('docs/favicon.png', optimize=True)
