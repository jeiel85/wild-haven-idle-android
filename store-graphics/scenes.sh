#!/bin/bash
# 스토어와 화면 시험에 쓰는 장면을 게임의 그리기 코드로 찍는다. 먼저 bash tools/desk/desk.sh build
cd "$(dirname "$0")/.."; W=1080x1920
bash tools/desk/desk.sh run scene feature 2048x1000 6.8 1 .4,.95,4.9 .3,1.0,-3 .62 18 fox:1.85:1.6:-.7:SIT:-.4,deer:.35:-1.6:1.2:STAND:.3 \
 and scene st_home $W 6.9 1 .9,1.7,6.9 .8,.35,-3 .98 20 fox:1.35:2.3:-.6:SIT:-.3,deer:-.1:-1.3:1.2:STAND:.35,rabbit:-1.0:2.2:.9:STAND:.5 0 7 \
 and scene st_lynx $W 17.3 1 -24,1.25,6.4 -24,-.2,1.5 .9 16 lynx:-24:2.4:.5:SIT:.2 \
 and scene st_land $W 9.2 .5 .6,2.2,8.2 .5,-.9,-2 .98 30 rabbit:.9:2.0:.6:STAND:.3,hedgehog:-.6:2.8:-.7:STAND 0 4 \
 and scene st_night $W 21.3 1 .9,1.5,6.3 .8,.25,-3 .98 20 raccoondog:1.3:2.3:-.5:STAND:-.2,hedgehog:-.2:3.1:.8:STAND,owl:-.9:.2:.5:STAND:.3 0 6 \
 and scene st_wet $W 17.5 1 20.3,1.6,5.4 20.8,.1,-4 .98 26 crane:19.2:-.9:1.0:STAND:.6,heron:22.2:-3.2:-1.2:STAND 0 5 \
 and film st_ret RELEASE deer_001 1 8 $W
python - <<'P'
from PIL import Image
for n in ('home', 'lynx', 'land', 'night', 'wet'): Image.open(f'build/desk/st_{n}.png').convert('RGB').save(f'app/src/test/resources/valley/store_{n}.jpg', quality=82, optimize=True)
Image.open('build/desk/st_ret.png').convert('RGB').crop((2160, 0, 3240, 1920)).save('app/src/test/resources/valley/store_return.jpg', quality=82, optimize=True)
P
