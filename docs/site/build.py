"""소개 페이지가 쓰는 글꼴을 쓰인 글자만 남겨 줄이고, desk가 찍은 장면을 웹용으로 바꾼다.  python docs/site/build.py
장면을 찍는 명령은 아래 SHOTS에 있다(bash tools/desk/desk.sh run …)."""
import glob, os, subprocess, sys
from PIL import Image
SHOTS = '''scene growN 1600x900 9.2 {0.001 .28 .52 .76 1} .5,2.3,8.2 .2,1.1,-4 .78 30 ,
scene hourN 1600x900 {5 7 12 17.5 19.2 22} 1 20.2,1.5,5.2 20.8,.9,-4 .82 26 crane:18.3:-1.2:1.1:STAND,heron:22.9:-3.2:-1.2:STAND
scene wide 1280x720 6.9 1 .2,1.05,5.4 .2,.6,-3 .72 20 fox:1.7:1.9:-.7:SIT:-.45,deer:.1:-1.4:1.2:STAND:.35,rabbit:3.1:.4:-.8:STAND 9
scene tall 720x1280 6.9 1 .9,1.25,5.9 .8,.15,-3 .95 20 fox:1.35:2.1:-.6:SIT:-.35,deer:-.1:-1.4:1.2:STAND:.35 9
film fwide RELEASE deer_001 1 6 1280x720 30
film ftall RELEASE deer_001 1 6 720x1280 30'''
HERE = os.path.dirname(os.path.abspath(__file__)); DESK = os.path.join(HERE, '../../build/desk'); FONT = os.path.join(HERE, '../../app/src/main/res/font')
text = open(os.path.join(HERE, '../index.html'), encoding='utf8').read() + open(os.path.join(HERE, '../privacy.html'), encoding='utf8').read()
for name, src in (('title', 'title.ttf'), ('text', 'text.ttf')):
    subprocess.run([sys.executable, '-m', 'fontTools.subset', os.path.join(FONT, src), '--text=' + ''.join(sorted(set(text))), '--flavor=woff2', '--layout-features=*', f'--output-file={HERE}/{name}.woff2'], check=True)
for f in glob.glob(DESK + '/grow?.png') + glob.glob(DESK + '/hour?.png'): Image.open(f).convert('RGB').save(f'{HERE}/{os.path.basename(f)[:-4]}.jpg', quality=82, optimize=True, progressive=True)
def film(src, dst, loop, crf):
    """loop이면 끝과 처음 1초를 섞어 이음매를 없앤다."""
    n = len(glob.glob(f'{DESK}/{src}/*.jpg')); cut = (n - 30) / 30
    mix = f'[0]split[a][b];[a]trim=0:1,setpts=PTS-STARTPTS[h];[b]trim=1,setpts=PTS-STARTPTS[t];[t][h]xfade=transition=fade:duration=1:offset={cut - 1:.3f}[v]' if loop else '[0]null[v]'
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-framerate', '30', '-i', f'{DESK}/{src}/%04d.jpg', '-filter_complex', mix, '-map', '[v]', '-c:v', 'libx264', '-preset', 'slow', '-crf', str(crf), '-pix_fmt', 'yuv420p', '-movflags', '+faststart', '-an', f'{HERE}/{dst}.mp4'], check=True)
film('wide', 'valley-wide', True, 29); film('tall', 'valley-tall', True, 30); film('fwide', 'return-wide', False, 35); film('ftall', 'return-tall', False, 36)
