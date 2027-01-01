"""desk.sh run faces 640 으로 찍은 얼굴을 앱과 소개 페이지에 넣는다."""
import glob, os
from PIL import Image
for f in sorted(glob.glob('build/desk/face/*.png')):
    n = os.path.basename(f)[:-4]; i = Image.open(f).convert('RGB').resize((320, 320), Image.LANCZOS)
    i.save(f'app/src/main/res/drawable-nodpi/face_{n}.webp', quality=86, method=6); i.save(f'docs/site/face_{n}.webp', quality=82, method=6)
