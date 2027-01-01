"""풀·꽃·나무·바위·집을 빚고 골짜기에 심는다. 결과: assets/world/flora.bin
자라는 차례(문턱)와 가꾸는 곳(채널)을 포기마다 적어 두어, 앱은 되살아난 정도만큼만 그린다."""
import numpy as np,struct,os,sys; from land import *; from scipy.spatial import cKDTree
r=np.random.default_rng(5); U=r.uniform
SHRUB,TRAIL,CLINIC_,REED,WATERWAY,HIDE,AZALEA,CASCADE,RIDGE,FOREST,WET,MOUNT=range(12); INV=128
c=lambda h:np.array([int(h[i:i+2],16)/255 for i in(0,2,4)])
un=lambda a:a/np.maximum(np.linalg.norm(a,axis=-1,keepdims=True),1e-9)
class M:
    """꼭짓점: 자리, 법선, 흔들림, 색, 재질(0 나무·돌, .25 이끼 낄 돌, .5 잎, .75 꽃잎, 1 창불)."""
    def __init__(s): s.v=[];s.n=[];s.w=[];s.c=[];s.m=[];s.t=[];s.k=0
    def put(s,v,n,w,col,m,t):
        v=np.asarray(v,float); k=len(v); s.v.append(v); s.n.append(np.broadcast_to(n,(k,3))); s.w.append(np.broadcast_to(w,(k,))); s.c.append(np.broadcast_to(col,(k,3))); s.m.append(np.full(k,m)); s.t.append(np.asarray(t,int)+s.k); s.k+=k
    def tube(s,P,R,col,sides=6,m=0.,sway=0.,col2=None,tip=False):
        P=np.array(P,float); n=len(P); R=np.broadcast_to(R,(n,)); d=un(np.gradient(P,axis=0)); a=un(np.cross(d,[.31,.2,.93])); b=np.cross(d,a); th=np.linspace(0,2*np.pi,sides,endpoint=False)
        N=a[:,None]*np.cos(th)[None,:,None]+b[:,None]*np.sin(th)[None,:,None]; V=P[:,None]+N*R[:,None,None]; col2=col if col2 is None else col2; C=mix(np.array(col),np.array(col2),np.linspace(0,1,n)[:,None])[:,None]*(1+.10*np.sin(th*3+1)[None,:,None])
        i=np.arange(n-1)[:,None]*sides; j=np.arange(sides)[None]; k=(j+1)%sides; T=np.stack([i+j,i+k,i+sides+j,i+k,i+sides+k,i+sides+j],-1).reshape(-1,3)
        s.put(V.reshape(-1,3),N.reshape(-1,3),(np.broadcast_to(sway,(n,))[:,None]*np.ones(sides)).ravel(),np.broadcast_to(C,(n,sides,3)).reshape(-1,3),m,T[:,::-1])
    def leaves(s,p,d,n,l,w,col,sway,m=.5,N=None,fold=.25):
        """잎 여러 장: 밑동 p, 뻗는 방향 d, 앞면 n. 마름모를 가운데서 접는다."""
        p=np.asarray(p,float); k=len(p); d=un(np.broadcast_to(d,(k,3))); n=un(n-d*(n*d).sum(-1,keepdims=True)); q=np.cross(d,n); l=np.broadcast_to(l,(k,))[:,None]; w=np.broadcast_to(w,(k,))[:,None]; N=n if N is None else np.broadcast_to(N,(k,3)); col=np.broadcast_to(col,(k,3)); sway=np.broadcast_to(sway,(k,))
        V=np.stack([p,p+d*l*.42+q*w*.5+n*w*fold*.3,p+d*l,p+d*l*.42-q*w*.5+n*w*fold*.3],1); Nn=np.stack([un(N),un(N+q*.35),un(N),un(N-q*.35)],1); Cc=np.stack([col*.80,col,col*1.10,col],1)
        i=np.arange(k)[:,None]*4; T=np.concatenate([i+[0,1,2],i+[0,2,3]]); s.put(V.reshape(-1,3),Nn.reshape(-1,3),np.repeat(sway,4),Cc.reshape(-1,3),m,T)
    def cards(s,p,d,n,l,w,col,sway,N):
        """잎가지 무늬를 입힌 네모. 꼭짓점 번호의 끝 두 비트가 무늬의 네 귀퉁이가 된다."""
        while s.k%4: s.put(np.zeros((1,3)),(0,1,0),0,(0,0,0),.6,np.zeros((0,3),int))
        p=np.asarray(p,float); k=len(p); d=un(np.broadcast_to(d,(k,3))); n=un(n-d*(n*d).sum(-1,keepdims=True)); q=np.cross(d,n)*np.broadcast_to(w,(k,))[:,None]*.5; e=d*np.broadcast_to(l,(k,))[:,None]
        V=np.stack([p-q,p+q,p-q*1.05+e,p+q*1.05+e],1); i=np.arange(k)[:,None]*4; s.put(V.reshape(-1,3),np.repeat(N,4,0),np.repeat(np.broadcast_to(sway,(k,)),4),np.repeat(np.broadcast_to(col,(k,3)),4,0),.6,np.concatenate([i+[0,1,3],i+[0,3,2]]))
    def box(s,ct,sz,col,yaw=0,pitch=0,roll=0,m=0.,jit=.06):
        q=np.array([[x,y,z] for x in(-1,1) for y in(-1,1) for z in(-1,1)])*np.array(sz)/2; Rr=rot3(pitch,yaw,roll); F=[((0,1,3,2),(-1,0,0)),((4,6,7,5),(1,0,0)),((0,4,5,1),(0,-1,0)),((2,3,7,6),(0,1,0)),((0,2,6,4),(0,0,-1)),((1,5,7,3),(0,0,1))]; j=1+U(-jit,jit)
        for f,n in F: s.put(q[list(f)]@Rr.T+np.array(ct),Rr@np.array(n,float),0,np.array(col)*j,m,[[0,1,2],[0,2,3]])
    def rock(s,ct,sz,col,sub=2,seed=0,m=.25,rough=.35):
        V,T=ico(sub); g=np.random.default_rng(seed); D=un(g.normal(size=(9,3))); o=g.uniform(.72,1.,9); k=np.min(np.where(V@D.T>.05,o/np.maximum(V@D.T,.05),9),1); k=np.minimum(k,1.15)*(1-rough)+rough; V=V*k[:,None]*np.array(sz)+np.array(ct)
        t=V[T]; fn=np.cross(t[:,1]-t[:,0],t[:,2]-t[:,0]); N=np.zeros_like(V)
        for i in range(3): np.add.at(N,T[:,i],fn)
        s.put(V,un(N),0,np.array(col)*(.86+.28*g.random(len(V)))[:,None],m,T)
    def done(s): return [np.concatenate(x) for x in(s.v,s.n,s.w,s.c,s.m,s.t)]
def rot3(p,y,z):
    a,b=np.cos(p),np.sin(p); X=np.array([[1,0,0],[0,a,-b],[0,b,a]]); a,b=np.cos(y),np.sin(y); Y=np.array([[a,0,b],[0,1,0],[-b,0,a]]); a,b=np.cos(z),np.sin(z); return Y@X@np.array([[a,-b,0],[b,a,0],[0,0,1]])
def ico(sub):
    t=(1+5**.5)/2; V=un(np.array([(-1,t,0),(1,t,0),(-1,-t,0),(1,-t,0),(0,-1,t),(0,1,t),(0,-1,-t),(0,1,-t),(t,0,-1),(t,0,1),(-t,0,-1),(-t,0,1)],float)); T=[(0,11,5),(0,5,1),(0,1,7),(0,7,10),(0,10,11),(1,5,9),(5,11,4),(11,10,2),(10,7,6),(7,1,8),(3,9,4),(3,4,2),(3,2,6),(3,6,8),(3,8,9),(4,9,5),(2,4,11),(6,2,10),(8,6,7),(9,8,1)]
    for _ in range(sub):
        V=list(map(tuple,V)); c_={}; o=[]
        def mid(a,b):
            k=(min(a,b),max(a,b))
            if k not in c_: q=np.array(V[a])+np.array(V[b]); V.append(tuple(q/np.linalg.norm(q))); c_[k]=len(V)-1
            return c_[k]
        for a,b,d in T: x,y,z=mid(a,b),mid(b,d),mid(d,a); o+=[(a,x,z),(b,y,x),(d,z,y),(x,y,z)]
        T=o; V=np.array(V)
    return np.array(V),np.array(T)
ball=lambda n:un(r.normal(size=(n,3)))
def grass(n,h,spread,w,lean,col,tip,seed=0,head=None):
    m=M(); a=U(0,6.28,n); q=np.sqrt(U(0,1,n))*spread; p=np.stack([np.cos(a)*q,0*a,np.sin(a)*q],-1); b=a+U(-1.2,1.2,n); d=np.stack([np.cos(b),0*b,np.sin(b)],-1); H=h*U(.6,1.1,n); L=H*lean*U(.5,1.5,n); s=np.stack([-d[:,2],0*b,d[:,0]],-1); f=U(0,3.14,n); s=s*np.cos(f)[:,None]+d*np.sin(f)[:,None]
    up=np.array([0,1.,0]); pm=p+d*L[:,None]*.32+up*H[:,None]*.58; pt=p+d*L[:,None]+up*H[:,None]; W=w*U(.7,1.2,n)[:,None]; p=p-up*.03
    V=np.stack([p-s*W*.5,p+s*W*.5,pm-s*W*.42,pm+s*W*.42,pt],1); N=un(d*.45+up); k=np.arange(n)[:,None]*5; T=np.concatenate([k+[0,1,3],k+[0,3,2],k+[2,3,4]])
    C=np.stack([col,col,mix(col,tip,.55),mix(col,tip,.55),tip],0)[None]*U(.88,1.12,(n,1,1)); m.put(V.reshape(-1,3),np.repeat(N,5,0),np.tile([0,0,.35,.35,1.],n),C.reshape(-1,3),.5,T)
    if head is not None:
        k=head[0]; i=np.argsort(-H)[:k]
        for j in i: m.leaves(pt[j]+np.array([0,-.06,0])+ball(5)*.012-np.array([0,1,0])*np.linspace(0,.16,5)[:,None],up+d[j]*.3+ball(5)*.5,ball(5),.07,.022,head[1],1.,.5,N=un(up+d[j]))
    return m
def flower(n,h,pet,heart,np_=7,pl=.055,pw=.032,cup=.25,leaf=c('5f8f3c'),spread=.16):
    m=M(); up=np.array([0,1.,0])
    for i in range(n):
        a=U(0,6.28); q=U(.2,1)*spread; p=np.array([np.cos(a)*q,0,np.sin(a)*q]); H=h*U(.7,1.1); t=p+np.array([U(-.05,.05),H,U(-.05,.05)]); m.tube([p,(p+t)/2+U(-.01,.01,3),t],[.005,.004,.003],leaf*.8,3,.5,[0,.4,1.])
        f=un(up+np.array([U(-.4,.4),0,U(-.1,.7)])); e=un(np.cross(f,[.3,.1,.9])); g=np.cross(f,e); th=np.linspace(0,6.283,np_,endpoint=False)+U(0,1); d=e*np.cos(th)[:,None]+g*np.sin(th)[:,None]
        m.leaves(t+d*.006,d+f*cup,np.tile(f,(np_,1)),pl,pw,pet*U(.93,1.05),1.,.75,N=f); d6=e*np.cos(th)[:,None]+g*np.sin(th)[:,None]; m.leaves(t+f*.008-d6*.014,d6,np.tile(f,(np_,1)),.028,.018,heart,1.,.75,N=f)
        b=U(0,6.28,3); dl=np.stack([np.cos(b),.55+0*b,np.sin(b)],-1); m.leaves(np.tile(p,(3,1)),dl,np.stack([0*b,1+0*b,0*b],-1)-dl*.3,h*.55,.035,leaf,.3)
    return m
def crown(m,C,col,n,ll,lw,sway,cc,dark=.55,core=True,flat=1.,out=.75,var=.10,needle=False,mat=.5,corecol=None,card=False):
    """덩어리 여럿으로 된 수관. C: (중심, 반지름들)."""
    vol=np.array([np.prod(np.array(q[1]))**(2/3) for q in C]); nn=np.maximum((vol/vol.sum()*n).astype(int),8); top=max(q[0][1]+q[1][1] for q in C); bot=min(q[0][1]-q[1][1] for q in C)
    for (ce,ra),k in zip(C,nn):
        ce,ra=np.array(ce),np.array(ra)
        if core: V,T=ico(1); m.put(V*ra*.70+ce,V,sway*.5,(col*.50 if corecol is None else corecol)*(.75+.4*(V[:,1:2]*.5+.5)),.5,T)
        d=ball(k); d[:,1]=np.where((d[:,1]<-.45)&(U(0,1,k)<.5),-d[:,1]*.6,d[:,1]); d=un(d); rr=(U(.74,1.0,k)+.22*U(0,1,k)**4)[:,None]; p=ce+d*ra*rr; o=un(d/ra); N=un(o*.42+un(p-np.array(cc))*.85+np.array([0,.25,0])+ball(k)*.16); q=un(ball(k)*.9+o*out+np.array([0,-.25,0]))
        sh=dark+(1-dark)*np.clip((p[:,1]-bot)/(top-bot),0,1)**.8; sh=sh*(.72+.28*np.clip(rr[:,0]*2-1.05,0,1)); cl=col*(sh*U(1-var,1+var,k))[:,None]*(1+np.array([.10,.03,-.06])*U(-1,1,k)[:,None])
        if card: m.cards(p-q*ll*.55,q,un(o*.8+ball(k)*.75),ll*U(.8,1.25,k),lw*U(.85,1.2,k),cl,sway,N)
        elif needle:
            for _ in range(needle): dd=un(o*.9+ball(k)*.75+np.array([0,.3,0])); m.leaves(p,dd,ball(k),ll*U(.8,1.2,k),lw,cl,sway,mat,N=N,fold=0)
        else: m.leaves(p-q*ll*.4,q,un(o+ball(k)*.7),ll*U(.75,1.25,k),lw*U(.8,1.2,k),cl,sway,mat,N=N)
def broad(h,w,col,bark,n=1500,ll=.27,lw=.19,blobs=8,seed=1,trunk=.16,airy=False):
    global r,U; r=np.random.default_rng(seed); U=r.uniform; m=M(); C=[]
    for i in range(blobs):
        # 해바라기씨 차례로 둥근 지붕 위에 덩어리를 얹되 크기와 높이를 흩트린다.
        t=(i+.5)/blobs; a=i*2.399+U(-.3,.3); q=w*.78*np.sqrt(t)*U(.85,1.1); y=h*(.86-.40*t**1.25+U(-.05,.05)); s=w*U(.25,.40)*(1.08-.25*t); C.append(((np.cos(a)*q,y,np.sin(a)*q),(s*U(.9,1.25),s*U(.62,.82),s*U(.9,1.25))))
    b=[(0,-.2,0),(U(-.08,.08),h*.16,U(-.08,.08)),(U(-.14,.14),h*.34,U(-.1,.1)),(U(-.1,.1),h*.55,0),(0,h*.75,0)]; m.tube(b,[trunk*1.75,trunk*1.05,trunk*.85,trunk*.6,trunk*.25],bark,9,col2=bark*.8,sway=[0,0,.01,.03,.06])
    for ce,ra in C[1::2]: s=np.array(b[2])*.5+np.array(b[3])*.5; e=np.array(ce); m.tube([s-[0,h*U(.02,.12),0],mix(s,e,.5)+[0,-.05*h*0,0],e],[trunk*.42,trunk*.28,trunk*.1],bark*.85,5,sway=[.01,.04,.08])
    crown(m,C,col,n,ll,lw,.10,(0,h*.55,0),core=not airy,card=True); return m
def pine(seed=3,h=5.2,n=620):
    global r,U; r=np.random.default_rng(seed); U=r.uniform; m=M(); bark,red=c('6d4a38'),c('b4673f'); b=np.array([(0,-.2,0),(.12,h*.2,.05),(.34,h*.42,.0),(.22,h*.62,-.08),(-.05,h*.8,0),(.02,h*.92,.02)]); m.tube(b,[.27,.19,.16,.12,.085,.04],bark,9,col2=red,sway=[0,0,.01,.03,.05,.06]); C=[]
    for y,q,s in((.94,0,.85),(.84,.75,.72),(.80,-.8,.7),(.70,1.05,.66),(.66,-1.0,.72),(.58,.7,.55)):
        a=U(0,6.28); e=np.array([np.cos(a)*abs(q)*1.25,h*y,np.sin(a)*abs(q)*1.25]); i=min(int(y*5.2),4); m.tube([b[i],mix(b[i],e,.55)-[0,.06,0],e-[0,.05,0]],[.07,.05,.02],red*.85,5,sway=.05); C.append((e,(s,s*.36,s)))
        a+=U(.7,1.2); e2=e*[1,1,1]+np.array([np.cos(a)*.55,-.12,np.sin(a)*.55]); C.append((e2,(s*.66,s*.27,s*.66)))
    crown(m,C,c('47713f'),n,.25,.032,.07,(0,h*.7,0),dark=.55,needle=6,var=.14,corecol=c('2c4a2a')); return m
def fir(seed=4,h=5.6,tiers=13):
    global r,U; r=np.random.default_rng(seed); U=r.uniform; m=M(); m.tube([(0,-.2,0),(0,h*.5,0),(0,h*.98,0)],[.17,.10,.02],c('5c4636'),7,sway=[0,.02,.06]); V,T=ico(1); 
    for i in range(tiers):
        t=i/(tiers-1); y=h*(.13+.83*t); R_=1.42*(1-t)**.85+.10; k=int(9+10*(1-t)); a=np.linspace(0,6.283,k,endpoint=False)+i*.7+U(-.12,.12,k)
        for z in a:
            d=np.array([np.cos(z),0,np.sin(z)]); L=R_*U(.82,1.1); dr=-.20-.25*(1-t); g=np.linspace(.18,1,6); p=d*L*g[:,None]+np.array([0,1,0])*(y+(dr*g*g*L*.8+.06*g))[:,None]; side=np.array([-d[2],0,d[0]]); cl=mix(c('2f5138'),c('6c9a5a'),(g*.75+.1*t)[:,None])*U(.85,1.1)
            for sg in(1,-1): m.leaves(p,d*.75+side*sg*.75+np.array([0,-.22,0]),np.tile([0,1.,0],(6,1))+d*.2,.34*(1-.45*t)+.05,.105,cl,.06,N=un(d*.55+np.array([0,.85,0])),fold=-.4)
            m.leaves(p[-2:-1],d+np.array([0,-.2,0]),np.array([[0,1.,0]]),.30,.10,cl[-1:],.07,N=un(d*.6+np.array([0,.8,0])))
    return m
def willow(seed=6,h=4.6):
    global r,U; r=np.random.default_rng(seed); U=r.uniform; m=M(); bark=c('6b5a45'); m.tube([(0,-.2,0),(.1,h*.25,0),(-.05,h*.5,.05),(0,h*.72,0)],[.34,.24,.18,.08],bark,9,sway=[0,0,.02,.04]); 
    for i in range(58):
        a=i*2.399; q=1.9*np.sqrt((i+.5)/58); s=np.array([np.cos(a)*q,h*(1.0-.20*(q/1.9)**2)+U(-.15,.15),np.sin(a)*q]); 
        if i%6==0: m.tube([(0,h*.62,0),s*[.55,.9,.55],s],[.07,.045,.012],bark,5,sway=[.03,.06,.1])
        o=np.array([np.cos(a),0,np.sin(a)]); L=U(1.5,2.7)*(.55+.45*q/1.9); k=int(L*8); g=np.linspace(0,1,k); p=s+o*(.45*np.sqrt(g))[:,None]-np.array([0,1,0])*(L*g**1.25)[:,None]; cl=mix(c('8fae4e'),c('b9cf6c'),g[:,None])*U(.82,1.08)*(.70+.30*q/1.9)
        for z in range(3): m.leaves(p+ball(k)*.05,np.array([0,-1.,0])+ball(k)*.45+o*.15,ball(k)+o,.24,.055,cl,.06+.5*g,N=un(o*.8+np.array([0,.55,0])))
    crown(m,[((0,h*.96,0),(1.35,.42,1.35))],c('9db556'),240,.22,.07,.08,(0,h*.6,0)); return m
def shrub(seed,col,n=230,s=.5,ll=.27,lw=.24,bloom=None):
    global r,U; r=np.random.default_rng(seed); U=r.uniform; m=M(); C=[((0,s*.62,0),(s*.62,s*.55,s*.62)),((s*.5,s*.42,s*.12),(s*.45,s*.40,s*.45)),((-s*.46,s*.40,.1*s),(s*.48,s*.40,s*.45)),((.06*s,s*.36,s*.48),(s*.45,s*.36,s*.4))]
    crown(m,C,col,n,ll,lw,.16,(0,s*.3,0),dark=.5,card=True)
    if bloom is not None:
        for ce,ra in C:
            k=bloom[1]; d=ball(k); d[:,1]=np.abs(d[:,1])*.9+.1; d=un(d); p=np.array(ce)+d*np.array(ra)*1.02
            for j in range(k):
                f=un(d[j]+np.array([0,.3,.2])); e=un(np.cross(f,[.3,.1,.9])); g=np.cross(f,e); th=np.linspace(0,6.283,5,endpoint=False); q=e*np.cos(th)[:,None]+g*np.sin(th)[:,None]; m.leaves(np.tile(p[j],(5,1)),q+f*.45,np.tile(f,(5,1)),bloom[2],bloom[2]*.72,bloom[0]*U(.86,1.08),.16,.75,N=un(f+np.array([0,.2,0])))
    return m
def fern():
    m=M(); k=9
    for i in range(k):
        a=i*6.283/k+U(-.2,.2); o=np.array([np.cos(a),0,np.sin(a)]); L=U(.32,.5); g=np.linspace(.1,1,9); p=o*(L*g)[:,None]+np.array([0,1,0])*(L*1.0*g*(1.25-g))[:,None]; s=np.array([-o[2],0,o[0]]); cl=mix(c('3f7034'),c('86b052'),g[:,None])
        for q in(1,-1): m.leaves(p,s*q+o*.45,np.tile([0,1.,0],(9,1)),.15*np.sin(np.pi*np.clip(g*.9+.12,0,1))+.02,.045,cl,g*.5,N=un(np.array([0,1.,0])+o*.3))
    return m
def reed(n,h,col,tip,head,cat=False):
    m=M(); up=np.array([0,1.,0])
    for i in range(n):
        a=U(0,6.28); q=np.sqrt(U())*.34; p=np.array([np.cos(a)*q,-.25,np.sin(a)*q]); H=h*U(.72,1.08); o=np.array([U(-.16,.24),0,U(-.12,.12)]); t=p+up*(H+.25)+o*H; P=[p,mix(p,t,.5)-o*.12*H,t]; m.tube(P,[.011,.009,.005],col,3,.5,[0,.35,1],col2=mix(col,tip,.6))
        b=U(0,6.28,4); d=np.stack([np.cos(b)*.55,1+0*b,np.sin(b)*.55],-1); g=U(.15,.62,4)[:,None]; m.leaves(mix(p,t,g),d,ball(4),H*.40,.034,mix(col,tip,.4),g[:,0]*.9+.15,N=un(up+d*.3))
        if cat: m.tube([t-up*.10,t-up*.06,t+up*.12,t+up*.15],[.004,.017,.017,.004],head,6,0.,1.); m.tube([t+up*.15,t+up*.26],[.004,.002],tip,3,.5,1.)
        else: k=9; g=np.linspace(0,1,k); m.leaves(t-up*.05+(up*.24+o*.5)*g[:,None],up*.8+ball(k)*.55+o*2.2,ball(k),.12*(1.1-g*.6),.030,head*U(.9,1.1,(k,1)),1.+.25*g,.5,N=un(up+o))
    return m
def iris():
    m=M(); up=np.array([0,1.,0]); k=11; a=U(0,6.28,k); d=np.stack([np.cos(a)*.34,1+0*a,np.sin(a)*.34],-1); m.leaves(np.stack([np.cos(a)*.07,0*a-.15,np.sin(a)*.07],-1),d,ball(k),U(.55,.8,k),.045,c('5c8f4a'),.35,N=un(up+d*.3)); 
    for i in range(3):
        a=U(0,6.28); t=np.array([np.cos(a)*.10,U(.56,.72),np.sin(a)*.10]); m.tube([t*[1,0,1],t],[.007,.005],c('5c8f4a'),3,.5,[0,.5]); th=np.linspace(0,6.283,3,endpoint=False)+U(0,2); o=np.stack([np.cos(th),0*th,np.sin(th)],-1); m.leaves(np.tile(t,(3,1)),o+up*-.25,np.tile(up,(3,1)),.115,.085,c('7a5cc8'),.5,.75,N=un(up+o*.3)); m.leaves(np.tile(t,(3,1)),o*.35+up,o,.09,.05,c('9a7fe0'),.5,.75,N=un(up+o*.3)); m.leaves(np.tile(t+up*.006,(3,1)),o,np.tile(up,(3,1)),.045,.016,c('f4d04a'),.5,.75,N=up)
    return m
def lily():
    m=M(); up=np.array([0,1.,0])
    for i in range(5):
        a=i*1.256+U(-.3,.3); R_=U(.13,.21); q=0 if i==0 else U(.28,.44); p=np.array([np.cos(a)*q,.012+.004*i,np.sin(a)*q]); th=np.linspace(.22,6.06,13)+a; V=np.concatenate([[p],p+np.stack([np.cos(th),0*th+.02,np.sin(th)],-1)*np.array([R_,.5,R_])]); m.put(V,up,0,np.concatenate([[c('3f7a42')*.85],np.tile(c('5f9c50')*U(.88,1.1),(13,1))]),.5,[[0,j+1,j] for j in range(1,13)])
    for p in((.10,.035,.12),):
        p=np.array(p)
        for ring,(k,l,cu) in enumerate(((8,.105,.5),(7,.085,1.1),(5,.06,2.2))): th=np.linspace(0,6.283,k,endpoint=False)+ring*.4; o=np.stack([np.cos(th),0*th,np.sin(th)],-1); m.leaves(np.tile(p,(k,1)),o+up*cu,up*1.-o*.4*cu,l,.042,mix(c('fff4f6'),c('f2a8c0'),.18+.22*ring),0,.75,N=un(up+o*.4))
        m.leaves(np.tile(p+up*.012,(6,1)),ball(6)*[1,0,1]+up*1.3,ball(6),.035,.012,c('f5c542'),0,.75,N=up)
    return m
def deadtree(seed=8):
    global r,U; r=np.random.default_rng(seed); U=r.uniform; m=M(); k=c('6a5f52'); m.tube([(0,-.2,0),(.08,.9,0),(-.05,1.8,.06),(.1,2.7,0)],[.16,.11,.07,.015],k,7)
    for i in range(7): a=i*2.4; y=.9+.24*i; s=np.array([0,y,0]); e=s+np.array([np.cos(a)*.8,.45,np.sin(a)*.8])*(1.1-.09*i); md=mix(s,e,.55)+[0,-.06,0]; m.tube([s,md,e],[.05,.03,.006],k*.95,5); m.tube([md,md+np.array([np.cos(a+1),.5,np.sin(a+1)])*.38],[.02,.004],k*.9,4)
    return m
def stump():
    m=M(); b=c('7c6248'); th=np.linspace(0,6.283,13)[:-1]; m.tube([(0,-.15,0),(0,.05,0),(0,.30,0)],[.34,.25,.215],b,12); V=np.concatenate([[[0,.305,0]],np.stack([np.cos(th)*.215,.30+0*th,np.sin(th)*.215],-1)]); m.put(V,(0,1,0),0,np.concatenate([[c('d8b98c')],np.tile(c('b99668'),(12,1))]),0.,[[0,1+(j+1)%12,1+j] for j in range(12)])
    for i in range(5): a=i*1.3; m.tube([(np.cos(a)*.2,.03,np.sin(a)*.2),(np.cos(a)*.42,-.06,np.sin(a)*.42)],[.07,.02],b*.9,5)
    return m
def log():
    m=M(); b=c('6e5840'); m.tube([(-1.1,.13,0),(-.4,.16,.04),(.5,.15,-.03),(1.15,.12,0)],[.17,.175,.165,.14],b,10,.25); th=np.linspace(0,6.283,11)[:-1]
    for x,y,rr,s in((-1.1,.13,.17,-1),(1.15,.12,.14,1)): V=np.concatenate([[[x+s*.01,y,0]],np.stack([x+0*th,y+np.cos(th)*rr,np.sin(th)*rr],-1)]); t=[[0,1+(j+1)%10,1+j] for j in range(10)]; m.put(V,(s,0,0),0,np.concatenate([[c('d6b688')],np.tile(c('a98a5e'),(10,1))]),0.,t if s<0 else [q[::-1] for q in t])
    m.tube([(.2,.25,0),(.3,.48,.12)],[.05,.03],b,6); return m
def mushroom():
    m=M()
    for x,z,s in((0,0,1),(.09,.05,.7),(-.07,.07,.55)):
        m.tube([(x,-.02,z),(x,.08*s,z)],[.016*s,.012*s],c('efe4cf'),6); P=[(x,.07*s,z),(x,.085*s,z),(x,.115*s,z),(x,.13*s,z)]; m.tube(P,[.052*s,.055*s,.035*s,.003],c('c25a34'),9,0.,col2=c('d97a45'))
    return m
def stones():
    m=M()
    for i in range(5): m.rock((U(-.5,.5),.0,i*.42-.85),(U(.17,.25),.055,U(.14,.2)),c('a39c8c'),1,i+30,rough=.6)
    return m
def planks(m,x0,x1,y,z0,z1,col,n,along='x'):
    for i in range(n):
        t=(i+.5)/n
        if along=='x': m.box((mix(x0,x1,t),y+U(-.006,.006),(z0+z1)/2),((x1-x0)/n*.9,.045,z1-z0+U(-.05,.05)),col,jit=.14)
        else: m.box(((x0+x1)/2,y,mix(z0,z1,t)),(x1-x0,.045,(z1-z0)/n*.9),col,jit=.14)
def cabin():
    """치료소: 이끼 지붕의 나무 집과 툇마루."""
    m=M(); W,D,H=2.5,1.8,1.35; wood,dk=c('a97c50'),c('6b4a30'); 
    for s in(-1,1):
        for i in range(8): m.box((0,.16+i*H/8+.09,s*D/2),(W,H/8*.94,.09),wood,jit=.10); m.box((s*W/2,.16+i*H/8+.09,0),(.09,H/8*.94,D),wood*.95,jit=.10)
        for z in(-1,1): m.box((s*W/2,.8,z*D/2),(.15,1.55,.15),dk)
    for s in(-1,1): m.put([(s*W/2,1.5,-D/2),(s*W/2,1.5,D/2),(s*W/2,2.35,0)],(s,0,0),0,wood*.9,0.,[[0,2,1]] if s>0 else [[0,1,2]]) if 0 else m.put([(s*W/2,1.5,-D/2),(s*W/2,1.5,D/2),(s*W/2,2.35,0)],(s,0,0),0,wood*.9,0.,[[0,1,2],[0,2,1]])
    for s in(-1,1):
        for i in range(6): t=(i+.5)/6; m.box((0,2.46-t*1.02,s*(.02+t*1.26)),(W+.62,.06,.27),mix(c('6f7f45'),c('5d6b3c'),U()),pitch=s*.68,m=.25,jit=.12)
    m.box((0,2.50,0),(W+.66,.10,.16),dk); m.box((-.72,2.45,-.35),(.30,.75,.30),c('8f8a80'),jit=.05); m.box((-.72,2.85,-.35),(.38,.08,.38),c('77736a'))
    m.box((.35,.68,D/2+.03),(.62,1.06,.05),c('7d5636')); m.box((.35,1.05,D/2+.06),(.34,.26,.03),c('ffd48a'),m=1.); m.box((-.62,.92,D/2+.03),(.74,.56,.05),dk); 
    for x in(-.80,-.44): m.box((x,.92,D/2+.055),(.30,.46,.03),c('ffd48a'),m=1.)
    m.box((W/2+.03,.95,.1),(.05,.5,.62),dk); m.box((W/2+.055,.95,.1),(.03,.40,.50),c('ffd48a'),m=1.)
    planks(m,-W/2-.15,W/2+.15,.13,D/2,D/2+.85,c('9a7550'),10); 
    for x in(-W/2-.05,W/2+.05): m.box((x,.75,D/2+.78),(.09,1.5,.09),dk)
    for i in range(4): m.box((0,1.60-i*.055,D/2+.20+i*.20),(W+.35,.05,.24),c('66743f'),pitch=.27,m=.25,jit=.1)
    m.box((.35,.06,D/2+1.02),(.8,.10,.3),c('8f8a80')); m.tube([(-1.02,.15,D/2+.45),(-1.02,.42,D/2+.45)],[.15,.17],c('8a5b3a'),8); return m
def lodge():
    """관찰 오두막: 물가에 기둥으로 선 작은 집."""
    m=M(); wood,dk=c('93704c'),c('5d4430'); 
    for x in(-.9,.9):
        for z in(-.7,.7): m.tube([(x,-1.,z),(x,1.,z)],[.07,.07],dk,6)
    planks(m,-1.1,1.1,1.0,-.9,.9,c('9a7550'),9); 
    for s in(-1,1): 
        for i in range(3): m.box((0,1.12+i*.17,s*.8),(2.1,.155,.06),wood,jit=.12); m.box((s*1.05,1.12+i*.17,0),(.06,.155,1.6),wood,jit=.12)
        for z in(-1,1): m.box((s*1.05,1.62,z*.8),(.09,1.2,.09),dk)
    m.box((0,1.98,-.8),(2.1,.35,.06),wood); 
    for s in(-1,1):
        for i in range(5): t=(i+.5)/5; m.box((0,2.72-t*.62,s*(.02+t*1.06)),(2.6,.06,.27),c('b79a5a')*U(.88,1.08),pitch=s*.53,jit=.12)
    m.box((0,2.02,.6),(.16,.22,.16),c('ffd48a'),m=1.)
    for i in range(6): m.box((1.32,.06+i*.16,0),(.16,.045,.62),wood)
    for z in(-.33,.33): m.box((1.33,.5,z),(.06,1.25,.06),dk,roll=-.05)
    return m
def boardwalk():
    m=M(); planks(m,-1.02,1.02,.26,-.42,.42,c('a58660'),9); 
    for x in(-.7,.7):
        for z in(-.4,.4): m.tube([(x,-.8,z),(x,.36,z)],[.045,.045],c('5d4430'),6)
    return m
def lantern():
    m=M(); m.box((0,.5,0),(.08,1.05,.08),c('6b4a30')); m.box((.12,.98,0),(.30,.05,.05),c('6b4a30')); m.box((.22,.84,0),(.13,.17,.13),c('ffd48a'),m=1.); m.box((.22,.94,0),(.18,.035,.18),c('4f3a28')); return m
def shelter():
    """능선 쉼터: 큰 바위 둘에 걸친 너럭바위."""
    m=M(); g=c('a8a49c'); m.rock((-1.0,.42,-.1),(.62,.72,.75),g,2,41); m.rock((1.02,.45,.05),(.55,.74,.7),g,2,42); m.rock((0,1.18,0),(1.75,.24,1.02),g*1.04,3,43,rough=.55); m.rock((.5,.1,1.05),(.34,.24,.28),g,1,44); return m
def far(col,con,seed):
    global r,U; r=np.random.default_rng(seed); U=r.uniform; m=M(); h=5.4
    if con:
        m.tube([(0,-.3,0),(0,h*.9,0)],[.15,.03],c('54402f'),5)
        for i in range(8): t=i/7; k=9; a=np.linspace(0,6.283,k,endpoint=False)+i*.6; d=np.stack([np.cos(a),0*a,np.sin(a)],-1); R_=1.35*(1-t)**.9+.14; y=h*(.16+.80*t); m.leaves(np.tile([0,y+.28,0],(k,1))+d*.05,d+np.array([0,-.55,0]),d*.5+np.array([0,1.,0]),R_*1.18,R_*.78,col*(.62+.5*t)*U(.88,1.1,(k,1)),.05,N=un(d*.7+np.array([0,.7,0])),fold=-.5)
    else:
        m.tube([(0,-.3,0),(0,h*.5,0)],[.17,.09],c('5f4d3c'),5); C=[((0,h*.72,0),(1.25,1.05,1.25)),((.85,h*.55,.3),(.85,.72,.85)),((-.8,h*.58,-.2),(.9,.75,.9)),((.1,h*.52,.8),(.8,.66,.7))]; crown(m,C,col,210,.85,.72,.06,(0,h*.5,0),card=True)
    return m
def vine():
    m=M(); k=26; a=U(0,6.28,k); q=np.sqrt(U(0,1,k))*.3; p=np.stack([np.cos(a)*q,.03+U(0,.07,k),np.sin(a)*q],-1); m.leaves(p,ball(k)*[1,.25,1],np.tile([0,1.,0],(k,1))+ball(k)*.35,.085,.075,c('5d9140')*U(.82,1.12,(k,1)),.10,N=np.array([0,1.,0])); return m
K={}
def kinds():
    G0,G1=c('4f8038'),c('a5c464')
    K['grass']=grass(7,.25,.13,.022,.55,G0,G1); K['tall']=grass(8,.52,.16,.020,.5,c('6d8a3c'),c('d3c47c'),head=(4,c('dcc287'))); K['clover']=vine()
    K['daisy']=flower(4,.25,c('fffdf4'),c('f6c33c')); K['butter']=flower(5,.22,c('ffd633'),c('f09a1a'),5,.045,.04,.5); K['bell']=flower(4,.34,c('a07be0'),c('f4e6a0'),5,.055,.04,.9); K['pink']=flower(5,.20,c('ff9fb8'),c('fff0b0'),5,.045,.038,.35)
    K['fern']=fern(); K['shrub']=shrub(21,c('5c9444')); K['berry']=shrub(22,c('4f8844'),bloom=(c('fbf7ee'),9,.038)); K['azalea']=shrub(23,c('5f8f4a'),n=130,bloom=(c('f27aa6'),40,.056))
    K['reed']=reed(9,1.25,c('7f9a4a'),c('cfc078'),c('d9bd90')); K['cattail']=reed(7,.98,c('64924a'),c('a9bf68'),c('5e3d2a'),True); K['iris']=iris(); K['lily']=lily(); K['mush']=mushroom()
    def rk(s,*a): m=M(); [m.rock(*q) for q in a]; return m
    g=c('a3988a'); K['pebble']=rk(0,((0,.02,0),(.16,.09,.13),g,1,1),((.22,.01,.1),(.09,.06,.1),g,1,2),((-.14,.01,.17),(.1,.06,.08),g*.95,1,3)); K['rock']=rk(0,((0,.14,0),(.5,.34,.42),g,2,4),((.48,.05,.25),(.24,.17,.2),g,1,5)); K['crag']=rk(0,((0,.5,0),(1.05,.95,.85),g,3,6),((.95,.22,.45),(.55,.48,.5),g,2,7),((-.9,.15,.4),(.45,.35,.42),g,2,9))
    K['oak']=broad(5.0,1.9,c('5f9440'),c('6a5240'),1500,.52,.44,19,1); K['oak2']=broad(4.2,1.6,c('7aa548'),c('75604c'),1150,.48,.40,15,12); K['birch']=broad(5.2,1.15,c('93b858'),c('e9e4d8'),950,.38,.32,15,13,.08); K['maple']=broad(3.4,1.2,c('84ac4c'),c('6f5744'),800,.38,.32,12,14,.10)
    K['pine']=pine(); K['fir']=fir(); K['willow']=willow(); K['farfir']=far(c('5a7f50'),True,31); K['farbrd']=far(c('7a9d4a'),False,32)
    K['dead']=deadtree(); K['stump']=stump(); K['log']=log(); K['stones']=stones(); K['cabin']=cabin(); K['lodge']=lodge(); K['board']=boardwalk(); K['lantern']=lantern(); K['shelter']=shelter()
def scatter():
    g=np.random.default_rng(77); S={k:[] for k in K}; 
    def info(x,z):
        h=height(x,z); e=.25; s=np.hypot(height(x+e,z)-height(x-e,z),height(x,z+e)-height(x,z-e))/(2*e); d,l,w,_=river(x,z); wl=np.where(x>16,0.,l); near=(x>14)|(d<w*1.9+.6); dep=np.where(near,wl-h,-9.); pd,_=_P.query(np.stack([x,z],-1)); pd=np.where(x>21,9,pd); cd=np.hypot(x-CLINIC[0],z-CLINIC[1]); return dict(x=x,z=z,h=h,s=s,d=d-w,dep=dep,pd=pd,cd=cd)
    from land import _P
    hab=lambda x:np.where(x<-14+g.uniform(-2,2,len(x)),MOUNT,np.where(x>15+g.uniform(-2,2,len(x)),WET,FOREST))
    def put(k,q,keep,scale=(.8,1.2),ch=None,thr=(0,.9),sink=0.,tilt=0.,yaw=None,y=None,tint=None):
        i=np.where(keep)[0]; n=len(i); x,z=q['x'][i],q['z'][i]; cc=hab(x) if ch is None else np.full(n,ch); t=thr(x,z,n) if callable(thr) else g.uniform(*thr,n); yw=g.uniform(0,1,n) if yaw is None else np.full(n,yaw/6.2832%1); yy=(q['h'][i] if y is None else np.full(n,y))-sink; S[k].append(np.stack([x,yy,z,yw,g.uniform(*scale,n),cc,t,g.uniform(0,1,n) if tint is None else np.full(n,tint),np.full(n,tilt)],-1))
    def cand(n,box=(X0+.5,X1-.5,Z0+.5,Z1-.3)): return info(g.uniform(box[0],box[1],n),g.uniform(box[2],box[3],n))
    spread=lambda q:np.clip(.15+.55*fbm(q['x']+5,q['z']+21,.33,4)+.022*np.maximum(q['d']-.5,0),.02,.9)
    def grow(extra=.12): return lambda x,z,n:np.clip((.15+.55*fbm(x+5,z+21,.33,4)+.022*np.maximum(river(x,z)[0]-1.5,0))*.85+g.uniform(-.04,extra,n),0.01,.93)
    # 풀: 길과 물과 바위를 비켜 나고, 앞쪽일수록 촘촘하다.
    q=cand(150000); ok=(q['s']<.75)&(q['dep']<np.where(q['x']>15,.05,-.03))&(q['pd']>.62)&(q['cd']>1.9); dens=np.clip(1.05-.45*st(-6,-22,q['z']),0,1)*(.45+.75*fbm(q['x'],q['z'],.5,3)); ok&=g.random(len(ok))<dens; put('grass',q,ok,(.55,1.15),thr=grow())
    q=cand(26000); f=fbm(q['x']+70,q['z']+3,.30,3); ok=(q['s']<.7)&(q['dep']<.06)&(q['pd']>1.1)&(q['cd']>2.3)&(f>.52)&(q['z']<9.5); put('tall',q,ok,(.7,1.15),thr=grow(.25))
    q=cand(9000); f=fbm(q['x']+7,q['z']+63,.35,3); ok=(q['s']<.8)&(q['dep']<-.10)&(q['pd']>.8)&(q['cd']>2)&(f>.50); hb=hab(q['x'])
    for h_ in(MOUNT,WET,FOREST): put('tall',q,ok&(hb==h_),(.45,.85),h_|INV,(.05,.55)) # 마른 풀은 새 풀이 돋으면 사라진다.
    q=cand(16000); f=fbm(q['x']+10,q['z']+50,.45,3); ok=(q['s']<.6)&(q['dep']<-.05)&(q['pd']>.5)&(q['cd']>1.8)&(f>.5); put('clover',q,ok,(.7,1.2),thr=grow())
    for k,sd,x0,x1,n in(('daisy',31,-44,44,11000),('butter',47,-18,44,9000),('bell',59,-44,16,8000),('pink',71,-20,26,8000)):
        q=cand(n); f=fbm(q['x']+sd,q['z']+sd*2,.42,3); ok=(q['s']<.6)&(q['dep']<-.06)&(q['pd']>.7)&(q['cd']>1.9)&(f>.60)&(q['x']>x0)&(q['x']<x1); put(k,q,ok,(.8,1.25),thr=grow(.3))
    q=cand(5000); ok=(q['s']<.9)&(q['dep']<-.05)&(q['x']<15)&(((q['d']<1.9)&(q['d']>.1))|(q['z']<-10))&(q['pd']>.9)&(g.random(5000)<.5); put('fern',q,ok&(q['x']>-14),(.7,1.25),SHRUB,(.03,.8)); put('fern',q,ok&(q['x']<-14),(.7,1.2),CASCADE,(.02,.7))
    # 물가
    q=cand(9000,(13,X1-.5,-16,10)); f=fbm(q['x']+3,q['z']+90,.26,3); ok=(q['dep']>-.10)&(q['dep']<.34)&(f>.50); put('reed',q,ok&(g.random(9000)<np.where(q['z']>-3.2,.045,.5)),(.75,1.2),REED,(0,.85)); q=cand(5000,(6,X1-.5,-14,10)); f=fbm(q['x']+33,q['z']+9,.3,3); ok=(q['dep']>-.06)&(q['dep']<.28)&(f>.56)&(g.random(5000)<np.where(q['z']>-3.2,.05,.6)); put('cattail',q,ok,(.8,1.2),REED,(.02,.8))
    q=cand(6000,(-16,X1-.5,-15,10)); f=fbm(q['x']+13,q['z']+29,.4,3); ok=(q['dep']>-.13)&(q['dep']<.14)&(f>.55)&(q['d']<(2.2+(q['x']>14)*9)); put('iris',q,ok&(g.random(6000)<.55),(.8,1.15),WATERWAY,(0,.8))
    q=cand(2600,(17,X1-.5,-13,8)); f=fbm(q['x']+63,q['z']+49,.3,3); ok=(q['dep']>.22)&(f>.50); S_l=q; put('lily',q,ok&(g.random(2600)<.5),(.9,1.5),WATERWAY,(.03,.85),y=.0)
    # 돌
    q=cand(5200); fall=np.hypot(q['x']+32,q['z']+17.5)>2.6; ok=(q['dep']>-.25)&(q['dep']<.35)&(q['x']<17)&(q['s']<1.2)&fall; put('pebble',q,ok,(.6,1.6),FOREST,(0,0),.02); q=cand(1900); fall=np.hypot(q['x']+32,q['z']+17.5)>2.8; ok=fall&((q['d']<1.3)&(q['d']>-1.)&(q['x']<14)&(q['s']<1.1)&(g.random(1900)<.6))|(fall&(q['s']>.8)&(q['s']<1.5)&(q['x']<-14)&(g.random(1900)<.35)); put('rock',q,ok,(.5,1.25),FOREST,(0,0),.06)
    # 나무와 덤불은 서로 떨어져 선다.
    taken=[]
    def space(q,ok,rad):
        o=np.zeros(len(ok),bool)
        for i in np.where(ok)[0]:
            p=(q['x'][i],q['z'][i])
            if all((p[0]-a)**2+(p[1]-b)**2>(rad+c_)**2 for a,b,c_ in taken): o[i]=True; taken.append((p[0],p[1],rad))
        return o
    for x,z in((CLINIC[0],CLINIC[1]),): taken.append((x,z,2.6))
    taken+= [(26.5,-8.6,1.8),(-39.3,-6.4,2.2),(-31.5,-15,2.2)]
    vista=lambda q:~((np.abs(q['x']+31.2)<3.3)&(q['z']>-16))
    clear=lambda q:vista(q)&(q['s']<1.)&(q['pd']>1.5)&(q['d']>1.1)&(q['dep']<-.12)
    q=cand(900,(-40,-15,-13.5,6.5)); put('crag',q,space(q,clear(q)&(g.random(900)<.25),1.9),(.55,1.0),MOUNT,(0,0),.1)
    def trees(k,n,box,rad,cond,scale,ch,thr): q=cand(n,box); put(k,q,space(q,clear(q)&cond(q),rad),scale,ch,thr,.05)
    back=lambda q:q['z']<-9.2; front=lambda q:(q['z']<-9.)|((q['z']<-1.)&(g.random(len(q['x']))<.05))
    trees('pine',60,(-12,12,-16,-8),1.2,back,(.8,1.),FOREST,(0,.4)); trees('oak',170,(-13,13,-19,8.6),1.25,front,(.85,1.15),FOREST,(0,.75)); trees('oak2',260,(-15,15,-19,8.6),1.1,front,(.8,1.15),FOREST,(0,.8)); trees('birch',420,(-14,18,-18,8.4),.95,front,(.85,1.15),TRAIL,(0,.7)); trees('maple',500,(-14,16,-17,8.4),.85,front,(.8,1.15),SHRUB,(.03,.7))
    trees('willow',60,(15,X1-1,-17,-7),2.1,lambda q:q['dep']>-2.,(.85,1.1),WET,(0,.5)); trees('pine',700,(-42,-14,-15.8,1.),1.3,lambda q:(q['z']<-7)|(g.random(len(q['x']))<.2),(.7,1.1),MOUNT,(0,.7)); trees('fir',900,(-43,-13,-24,-6),.85,back,(.6,1.1),MOUNT,(.02,.8))
    for k,bx,n in(('farfir',(-43.5,43.5,-29.5,-17.5),620),('farbrd',(-24,43.5,-29.5,-17),620)):
        q=cand(n,bx); w=(st(4,-22,q['x']) if k=='farfir' else st(-26,2,q['x'])); ok=(q['s']<1.6)&(q['d']>1.)&(g.random(n)<.25+.75*w); put(k,q,space(q,ok,.72),(.75,1.3),None,(0,.8),.1)
    stage=lambda q,k:np.where((q['z']>-4.8)&(q['z']<4.6),g.random(len(q['x']))<k,g.random(len(q['x']))<np.where(q['z']>=4.6,.30,1.))
    bush=lambda q:(q['s']<.9)&stage(q,.07)&(q['pd']>1.2)&(q['d']>.5)&(q['dep']<-.1)&(q['cd']>2.4)
    q=cand(2600,(-16,18,-15,6.)); f=fbm(q['x']+91,q['z']+17,.3,3); put('shrub',q,space(q,bush(q)&(f>.45)&(g.random(2600)<.35),.36),(.8,1.7),SHRUB,(0,.8),.05); q=cand(1400,(-16,20,-14,6)); put('berry',q,space(q,bush(q)&(g.random(1400)<.2),.4),(.8,1.5),SHRUB,(.02,.85),.05)
    q=cand(5200,(-43,-13,-16,6)); f=fbm(q['x']+21,q['z']+77,.28,3); put('azalea',q,space(q,bush(q)&(f>.45)&(g.random(5200)<.6),.24),(.75,1.6),AZALEA,(0,.85),.05)
    q=cand(500,(-13,13,-13,6)); put('mush',q,(q['s']<.6)&(q['pd']>.9)&(q['d']>1)&(q['z']<-4)&(g.random(500)<.35),(.8,1.6),SHRUB,(.1,.8))
    # 황폐한 때의 그루터기와 마른 나무는 되살아나면서 사라진다.
    q=cand(700,(-42,40,-15,7)); o=(q['s']<.6)&(q['pd']>1.)&(q['d']>.6)&(q['dep']<-.1)&(q['cd']>2.2)&(g.random(700)<.20); i=np.where(o)[0]; hb=hab(q['x'])
    for h_ in(MOUNT,WET,FOREST): put('stump',q,o&(hb==h_),(.7,1.25),h_|INV,(.10,.75),.02)
    q=cand(300,(-42,42,-16,6)); o=(q['s']<.7)&(q['pd']>1.3)&(q['d']>.9)&(q['dep']<-.1)&(q['cd']>2.6)&(g.random(300)<.22); hb=hab(q['x'])
    for h_ in(MOUNT,WET,FOREST): put('dead',q,o&(hb==h_),(.7,1.25),h_|INV,(.06,.55),.02)
    one=lambda x,z:info(np.array([x],float),np.array([z],float)); T_=np.array([True])
    put('cabin',one(*CLINIC),T_,(1,1),CLINIC_,(.001,.001),.03,yaw=.18,y=1.62); put('lodge',one(26.5,-8.6),T_,(1,1),HIDE,(.001,.001),yaw=-.35,y=-.05); put('shelter',one(-39.3,-6.4),T_,(1,1),RIDGE,(.001,.001),.05,yaw=.4)
    for i in range(7): x=19.4+i*1.0; z=3.4-i*1.72; put('board',one(x,z),T_,(1,1),HIDE,(.02+.05*i,)*2,y=.02,yaw=np.arctan2(1.72,1.0))
    for i in range(0,len(PATH),11):
        p=PATH[i]; d=PATH[min(i+1,len(PATH)-1)]-PATH[i-1 if i else 0]; put('stones',one(p[0],p[1]),T_,(.9,1.1),TRAIL,(.01+.6*((i*37)%100)/100,)*2,.0,yaw=np.arctan2(d[0],d[1]))
    for x,z,t,cc in((-3.1,5.6,.16,CLINIC_),(-7.6,5.4,.34,CLINIC_),(2.4,2.5,.22,TRAIL),(-9.6,1.0,.45,TRAIL),(10.2,1.3,.62,TRAIL),(18.6,4.3,.3,HIDE)): put('lantern',one(x,z),T_,(1,1),cc,(t,t),.02,yaw=g.uniform(0,6))
    for x,z,y in((-8.8,-.9,.5),(3.6,-9.6,1.2),(12.3,-8.6,2.2),(-19.4,2.6,.2),(19.2,-9.4,2.7),(-26.4,-11.6,.4)): put('log',one(x,z),T_,(.8,1.1),FOREST,(0,0),.03,yaw=y)
    return {k:(np.concatenate(v) if v else np.zeros((0,9))) for k,v in S.items()}
ZB=[-30.,-17.,-11.,-5.,2.,14.]; CX,CB=30,len(ZB)-1 # 가로 서른 칸, 앞뒤 다섯 띠
LEAFY={'pine','fir','farfir','farbrd','oak','oak2','birch','maple','willow','shrub','berry','azalea','fern'}
def loose(k,t,nv):
    # 따로 떨어진 작은 조각(잎, 바늘잎, 꽃잎)을 골라 섞는다. 멀리 있을 때 앞쪽 몫만 그리려는 것이다.
    from scipy.sparse import coo_matrix; from scipy.sparse.csgraph import connected_components
    e=np.concatenate([t[:,[0,1]],t[:,[1,2]]]); _,lab=connected_components(coo_matrix((np.ones(len(e)),(e[:,0],e[:,1])),shape=(nv,nv)),directed=False); c=lab[t[:,0]]; n=np.bincount(c,minlength=lab.max()+1)
    return ((n[c]<=4) if k in LEAFY else np.zeros(len(t),bool)),np.random.default_rng(5).permutation(lab.max()+1)[c]
def main():
    kinds(); S=scatter(); tot=0
    with open(OUT+'/flora.bin','wb') as o:
        o.write(struct.pack('<4sIII',b'WHF1',len(K),CX,CB)); o.write(struct.pack('<%df'%len(ZB),*ZB))
        for k,m in K.items():
            v,n,w,cl,mt,t=m.done(); nv=len(v); card,lot=loose(k,t,nv); body=t[~card]; lv=t[card]; lv=lv[np.argsort(lot[card],kind='stable')]; t=np.concatenate([body,lv]); assert nv<65536,(k,nv); rad=np.abs(v[:,[0,2]]).max(); rec=np.zeros(nv,np.dtype([('p','<f4',3),('n','i1',4),('c','u1',4)])); rec['p']=v; rec['n'][:,:3]=np.round(un(n)*127); rec['n'][:,3]=np.round(np.clip(w/1.3,0,1)*127); rec['c'][:,:3]=np.round(np.clip(cl,0,1)*255); rec['c'][:,3]=np.round(mt*255)
            s=S[k]; cx=np.clip(((s[:,0]-X0)/(X1-X0)*CX).astype(int),0,CX-1); cb=np.clip(np.searchsorted(ZB,s[:,2])-1,0,CB-1); cell=cx*CB+cb; i=np.lexsort((s[:,6],cell)); s,cell=s[i],cell[i]; cnt=np.bincount(cell,minlength=CX*CB)
            q=np.zeros(len(s),np.dtype([('p','<i2',3),('a','u1',4),('b','u1',2)])); q['p']=np.round(s[:,:3]*400); q['a'][:,0]=np.round(s[:,3]*255); q['a'][:,1]=np.round(s[:,4]*100); q['a'][:,2]=np.round(s[:,6]*255); q['a'][:,3]=np.round(s[:,7]*255); q['b'][:,0]=s[:,5]; q['b'][:,1]=np.round(s[:,8]*100)
            o.write(struct.pack('<8sIIIIff',k.encode(),nv,len(t)*3,len(body)*3,len(s),rad,v[:,1].max())); o.write(rec.tobytes()); o.write(t.astype('<u2').tobytes()+b'\0'*((len(t)*6)%4)); o.write(cnt.astype('<u4').tobytes()); o.write(q.tobytes()); tot+=len(t)*len(s); print(f'{k:8s} 점 {nv:6d} 삼각형 {len(t):6d} 포기 {len(s):6d}')
    print('모두 삼각형',tot//1000,'천',os.path.getsize(OUT+'/flora.bin')//1024,'KB')
if __name__=='__main__': main()
