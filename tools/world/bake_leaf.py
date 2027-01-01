"""잎가지 무늬: R 잎의 윤곽, G 밝기(잎마다 다르고 가운데 잎맥이 밝다), B 잎 가장자리까지의 거리."""
import numpy as np,os
N=128; S=4; g=np.random.default_rng(3); y,x=np.mgrid[:N*S,:N*S]/(N*S)*2-1; y=-y
A=np.zeros((N*S,N*S)); G=np.zeros_like(A)
def leaf(px,py,a,L,W,t):
    global A,G
    c,s=np.cos(a),np.sin(a); u=((x-px)*c+(y-py)*s)/L; v=(-(x-px)*s+(y-py)*c)/W; w=np.clip(u*(1-u)*4,0,1)**.62*(1-.22*u); m=(u>0)&(u<1)&(np.abs(v)<w*.5)
    vein=np.exp(-(v*18)**2)*.16+np.maximum(0,np.cos((u*7-np.abs(v)*3.2)*6.28))**6*.05; G=np.where(m,t*(.80+.28*u)+vein-np.abs(v)*.16,G); A=np.where(m,1,A)
stem=(np.abs(x+.05*np.sin(y*3))<.016)&(y<.35)&(y>-1); A[stem]=1; G[stem]=.42
for i in range(26):
    t=i/25; yy=-.92+1.35*g.random(); sd=1 if i%2 else -1; leaf(.0,yy*.75-.05,np.pi/2-sd*(.55+.75*g.random()),.62+.34*g.random(),.25+.07*g.random(),.50+.50*g.random())
for a in(-.35,.0,.38): leaf(0,.18,np.pi/2+a,.78,.29,.82+.18*g.random())
f=lambda a:a.reshape(N,S,N,S).mean((1,3)); a=f(A); gg=f(G)/np.maximum(a,.02)
m=a<.05; gg[m]=.7
o=np.stack([a,gg,a,np.ones_like(a)],-1); o=(np.clip(o,0,1)*255).round().astype(np.uint8); print('잎이 덮는 넓이',a.mean()); o.tofile(os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../app/src/main/assets/world/leaf.bin'))
from PIL import Image; Image.fromarray(o[...,:3]).resize((384,384)).save('D:/Users/jeiel/Temp/claude/s/880947798037/scratchpad/leaf.png')
