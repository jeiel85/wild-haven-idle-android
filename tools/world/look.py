"""모양 보기: python look.py fox [out.png]  — 옆, 비스듬히, 앞, 얼굴."""
import sys,time; from PIL import Image; import numpy as np
from kit import *; import beasts
ALL=dict(beasts.ALL)
try:
    import birds; ALL.update(birds.ALL)
except ImportError: pass
def extra(im,b,eye,at,fov,size):
    # 깃과 뿔은 점으로만 찍어 자리를 본다. 펼친 날개는 뺀다.
    w,h=size; f=at-eye; f/=np.linalg.norm(f); r=np.cross(f,[0,1,0]); r/=np.linalg.norm(r); u=np.cross(r,f)
    for m in getattr(b,'more',[]):
        if b.bones[m['j'][0,0]][:2] in('wL','wR'): continue
        t=m['v'][m['t']]; c=m['c'][m['t'][:,0]]; n=np.cross(t[:,1]-t[:,0],t[:,2]-t[:,0]); s_=.55+.45*np.abs(n@np.array([.4,.8,.4]))/np.maximum(np.linalg.norm(n,axis=1),1e-9)
        for a in np.linspace(.05,.95,9):
            for e in np.linspace(.05,.95,9):
                if a+e>1: continue
                p=t[:,0]*(1-a-e)+t[:,1]*a+t[:,2]*e; q=p-eye; z=q@f; X=((q@r)/z/(fov*2)*h+w/2).astype(int); Y=(h/2-(q@u)/z/(fov*2)*h).astype(int); k=(X>=0)&(X<w)&(Y>=0)&(Y<h); im[Y[k],X[k]]=(np.clip(c[k]*s_[k,None],0,1)**(1/1.9)*255)
    return im
def view(n):
    b=ALL[n](); lo=np.min([s.box()[0] for s in b.prims if not s.cut],0); hi=np.max([s.box()[1] for s in b.prims if not s.cut],0); c=(lo+hi)/2; r=np.linalg.norm(hi-lo)*.5
    S=b.muz[2] if hasattr(b,'muz') else c; fr=r*.36
    V=[((1,.12,.0),c,r),((.72,.35,.62),c,r),((.75,.18,.7),S,fr)]
    o=[]
    for d,cc,rr in V: e=cc+np.array(d)/np.linalg.norm(d)*rr*2.9; o.append(extra(shade(b.prims,b.col,e,cc,(300,240),fov=.33,eyes=b.eyes),b,e,np.array(cc,float),.33,(300,240)))
    return np.concatenate(o,1)
if __name__=='__main__':
    t=time.time(); ns=sys.argv[1].split(','); im=np.concatenate([view(n) for n in ns],0); o=sys.argv[2] if len(sys.argv)>2 else 'D:/Users/jeiel/Temp/claude/s/880947798037/scratchpad/look.png'; Image.fromarray(im).save(o); print('%.1f초'%(time.time()-t),im.shape)
