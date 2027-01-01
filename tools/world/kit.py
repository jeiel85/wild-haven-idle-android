"""형태를 거리 함수로 빚어 그물(mesh)로 뽑는 도구. 앱이 읽는 이진 파일까지 여기서 쓴다.
좌표: 앞 +z, 위 +y, 왼쪽 +x, 단위는 미터."""
import numpy as np, struct
F=np.float32
v=lambda *a:np.array(a,dtype=np.float64)

def rot(ax,ay,az):
    cx,sx,cy,sy,cz,sz=np.cos(ax),np.sin(ax),np.cos(ay),np.sin(ay),np.cos(az),np.sin(az)
    X=np.array([[1,0,0],[0,cx,-sx],[0,sx,cx]]);Y=np.array([[cy,0,sy],[0,1,0],[-sy,0,cy]]);Z=np.array([[cz,-sz,0],[sz,cz,0],[0,0,1]])
    return Y@X@Z

class Cone:
    """양 끝 반지름이 다른 캡슐. flat은 (옆, 위) 눌림."""
    def __init__(s,a,b,r1,r2,bone,k=.03,flat=None,cut=False): s.a,s.b=np.array(a,float),np.array(b,float);s.r1,s.r2,s.bone,s.k,s.cut=r1,r2,bone,k,cut;s.flat=flat
    def d(s,p):
        a,b=s.a,s.b
        if s.flat is not None:
            f=np.array(s.flat,float); p=p/f; a=a/f; b=b/f
        ba=b-a; l2=ba@ba; rr=s.r1-s.r2; a2=l2-rr*rr; il2=1/max(l2,1e-9)
        pa=p-a; y=pa@ba; z=y-l2; x2=((pa*l2-y[...,None]*ba)**2).sum(-1); y2=y*y*l2; z2=z*z*l2
        k=np.sign(rr)*rr*rr*x2
        out=(np.sqrt(np.maximum(x2*a2*il2,0))+y*rr)*il2-s.r1
        m1=np.sign(z)*a2*z2>k; m2=np.sign(y)*a2*y2<k
        out=np.where(m2,np.sqrt(x2+y2)*il2-s.r1,out); out=np.where(m1,np.sqrt(x2+z2)*il2-s.r2,out)
        return out*(min(s.flat) if s.flat is not None else 1)
    def box(s):
        r=max(s.r1,s.r2)*(max(s.flat) if s.flat is not None else 1); return np.minimum(s.a,s.b)-r,np.maximum(s.a,s.b)+r

class Ball:
    """돌린 타원체."""
    def __init__(s,c,r,bone,k=.03,turn=(0,0,0),cut=False): s.c=np.array(c,float); s.r=np.array(r if np.ndim(r) else (r,)*3,float); s.bone,s.k,s.cut=bone,k,cut; s.R=rot(*turn)
    def d(s,p):
        q=(p-s.c)@s.R; k0=np.sqrt(((q/s.r)**2).sum(-1)); k1=np.sqrt(((q/s.r**2)**2).sum(-1))
        return np.where(k1>1e-9,k0*(k0-1)/np.maximum(k1,1e-9),-s.r.min())
    def box(s): r=s.r.max(); return s.c-r,s.c+r

def smin(a,b,k):
    h=np.maximum(k-np.abs(a-b),0)/k; return np.minimum(a,b)-h*h*h*k/6

def field(prims,p):
    d=None
    for s in prims:
        e=s.d(p)
        if d is None: d=e
        elif s.cut: d=-smin(-d,e,s.k)
        else: d=smin(d,e,s.k)
    return d

def normal(prims,p,h=.002):
    n=np.stack([field(prims,p+np.eye(3)[i]*h)-field(prims,p-np.eye(3)[i]*h) for i in range(3)],-1)
    return n/np.maximum(np.linalg.norm(n,axis=-1,keepdims=True),1e-9)

def nets(prims,h,pad=.03):
    """표면 그물(surface nets). 꼭짓점은 칸마다 하나라 삼각형이 고르다."""
    lo=np.min([s.box()[0] for s in prims if not s.cut],0)-pad; hi=np.max([s.box()[1] for s in prims if not s.cut],0)+pad
    n=np.ceil((hi-lo)/h).astype(int)+1
    ax=[lo[i]+np.arange(n[i])*h for i in range(3)]
    g=np.empty(n,np.float32)
    for i in range(0,n[0],24):
        P=np.stack(np.meshgrid(ax[0][i:i+24],ax[1],ax[2],indexing='ij'),-1); g[i:i+24]=field(prims,P)
    return surface(g,lo,h)

def surface(g,lo,h):
    n=g.shape; s=g<0; idx=-np.ones([m-1 for m in n],np.int64)
    c=[s[a:n[0]-1+a,b:n[1]-1+b,d:n[2]-1+d] for a in(0,1) for b in(0,1) for d in(0,1)]
    cnt=sum(x.astype(int) for x in c); act=(cnt>0)&(cnt<8); cell=np.argwhere(act); idx[act]=np.arange(len(cell))
    acc=np.zeros((len(cell),3)); num=np.zeros(len(cell)); cor=[(a,b,d) for a in(0,1) for b in(0,1) for d in(0,1)]
    for i,A in enumerate(cor):
        for B in cor[i+1:]:
            if sum(abs(x-y) for x,y in zip(A,B))!=1: continue
            ga=g[tuple((cell+A).T)]; gb=g[tuple((cell+B).T)]; m=(ga<0)!=(gb<0); t=np.where(m,ga/np.where(m,ga-gb,1),0)
            acc+=np.where(m[:,None],np.array(A)+t[:,None]*(np.array(B)-np.array(A)),0); num+=m
    V=lo+(cell+acc/num[:,None])*h; tri=[]
    for ax in range(3):
        u,w=(ax+1)%3,(ax+2)%3; sl=[slice(None)]*3
        a=[slice(1,n[i]-1) for i in range(3)]; a[ax]=slice(0,n[ax]-1); b=list(a); b[ax]=slice(1,n[ax])
        A=s[tuple(a)]; B=s[tuple(b)]; e=np.argwhere(A!=B); off=np.array([1,1,1]); off[ax]=0; e0=e+off
        du=np.zeros(3,int); du[u]=1; dw=np.zeros(3,int); dw[w]=1
        q=[idx[tuple((e0-x).T)] for x in(du+dw,dw,0*du,du)]
        fl=A[tuple(e.T)]; q=np.stack(q,1); q=np.where(fl[:,None],q,q[:,::-1])
        tri+=[q[:,[0,1,2]],q[:,[0,2,3]]]
    T=np.concatenate(tri); T=T[(T>=0).all(1)]
    return V,T

def weights(prims,bones,p,soft=.018):
    """가장 가까운 뼈 넷과 그 무게."""
    W=np.zeros((len(p),len(bones)))
    for s in prims:
        if s.cut or s.bone is None: continue
        d=np.maximum(s.d(p),0); W[:,bones.index(s.bone)]=np.maximum(W[:,bones.index(s.bone)],np.exp(-d/soft))
    top=np.argsort(-W,1)[:,:4]; w=np.take_along_axis(W,top,1); w/=np.maximum(w.sum(1,keepdims=True),1e-9)
    b=np.round(w*255).astype(int); b[:,0]+=255-b.sum(1); return top.astype(np.uint8),b.astype(np.uint8)

def shade(prims,cols,eye,at,size=(360,300),fov=.5,light=(.5,.9,.45),steps=70,eyes=()):
    """그물을 뽑기 전에 모양을 눈으로 보는 작은 광선 추적."""
    w,h=size; eye=np.array(eye,float); at=np.array(at,float); f=at-eye; dist=np.linalg.norm(f); f/=dist; r=np.cross(f,[0,1,0]); r/=np.linalg.norm(r); u=np.cross(r,f)
    X,Y=np.meshgrid((np.arange(w)-w/2)/h,-(np.arange(h)-h/2)/h); D=f+(X[...,None]*r+Y[...,None]*u)*fov*2; D/=np.linalg.norm(D,axis=-1,keepdims=True)
    lo=np.min([s.box()[0] for s in prims if not s.cut],0)-.02; hi=np.max([s.box()[1] for s in prims if not s.cut],0)+.02
    with np.errstate(divide='ignore',invalid='ignore'):
        t0=(lo-eye)/D; t1=(hi-eye)/D
    tn=np.minimum(t0,t1).max(-1); tf=np.maximum(t0,t1).min(-1); act=(tn<tf)&(tf>0); t=np.maximum(tn,0); hit=np.zeros_like(act)
    img=np.ones((h,w,3))*np.array([.80,.84,.80]); I=np.argwhere(act); tt=t[act]; d=D[act]; live=np.ones(len(I),bool); ok=np.zeros(len(I),bool); fe=tf[act]
    for _ in range(steps):
        k=np.where(live)[0]
        if not len(k): break
        e=field(prims,eye+d[k]*tt[k,None]); tt[k]+=e*.85; done=e<.0008; ok[k[done]]=True; live[k[done]]=False; live[k[tt[k]>fe[k]]]=False
    k=np.where(ok)[0]; p=eye+d[k]*tt[k,None]; n=normal(prims,p); c=cols(p,n); L=np.array(light)/np.linalg.norm(light)
    ao=np.clip(field(prims,p+n*.06)/.06,0,1)*.5+.5
    s=(np.clip(n@L,0,1)*.85)[:,None]*np.array([1,.95,.85])+((n[:,1:2]*.5+.5)*.42+.12)*np.array([.8,.9,1.])
    c=c*s*ao[:,None]
    for (ec,er) in eyes:
        oc=eye-np.array(ec); b=(d[k]*oc).sum(-1); cc=oc@oc-er*er; q=b*b-cc; te=-b-np.sqrt(np.maximum(q,0)); m=(q>0)&(te<tt[k]+.0005); en=(eye+d[k]*te[:,None]-ec)/er
        hv=L-d[k]; hv/=np.linalg.norm(hv,axis=-1,keepdims=True); sp=np.clip((en*hv).sum(-1),0,1)**60
        c=np.where(m[:,None],np.array([.03,.022,.018])+sp[:,None]*.9,c)
    img[I[k,0],I[k,1]]=np.clip(c,0,1)**(1/1.9); return (np.clip(img,0,1)*255).astype(np.uint8)
