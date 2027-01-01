"""얼굴의 정밀한 부품: 눈알, 눈꺼풀, 귀, 코, 입선, 털 다발, 수염.
격자로 뽑은 몸은 1cm 안팎보다 작은 것을 그리지 못한다. 그래서 작은 것은 곡면을 따로 만들어 살갗 위에 얹고, 가장자리는 살갗 아래로 묻는다."""
import numpy as np
from kit import *
unit=lambda a: np.asarray(a,float)/max(np.linalg.norm(a),1e-9)
def ss(a,b,x): t=np.clip((x-a)/(b-a),0,1); return t*t*(3-2*t)
def mix(a,b,t): t=np.asarray(t,float); t=t[...,None] if t.ndim else t; return np.asarray(a)*(1-t)+np.asarray(b)*t
def skin(b): return [p for p in b.prims if not p.cut]
def settle(prims,p,off=0.,n=10):
    """점들을 살갗 위 [off] 높이로 옮긴다."""
    p=np.array(p,float)
    for _ in range(n): p=p-normal(prims,p,.0010)*(field(prims,p)-off)[:,None]*.85
    return p
def axes(b):
    """얼굴의 앞, 위."""
    md,up=b.muz[3],b.muz[4]; return np.array([0,md[1],md[0]]),np.array([0,up[1],up[0]])
def mesh_normals(V,T):
    n=np.zeros_like(V); f=np.cross(V[T[:,1]]-V[T[:,0]],V[T[:,2]]-V[T[:,0]])
    for i in range(3): np.add.at(n,T[:,i],f)
    return n/np.maximum(np.linalg.norm(n,axis=1,keepdims=True),1e-12)
def sheet(nu,nv,wrap=False):
    """nu줄 x nv칸의 삼각형. wrap이면 한 줄이 고리로 닫힌다."""
    i=np.arange(nu-1)[:,None]*nv; m=nv if wrap else nv-1; j=np.arange(m)[None]; k=(j+1)%nv; return np.stack([i+j,i+nv+j,i+k,i+k,i+nv+j,i+nv+k],-1).reshape(-1,3)
def put(b,V,T,N,c,bone,m=.5,fur=0.,base=None,w=None,whole=False):
    """조각을 더한다. [base] 뼈와 w(0~1)로 섞어 붙일 수 있다."""
    f=np.cross(V[T[:,1]]-V[T[:,0]],V[T[:,2]]-V[T[:,0]]); back=(f*N[T].mean(1)).sum(1); back=np.full(len(T),back.sum()<0) if whole else back<0; T=np.where(back[:,None],T[:,::-1],T); k=len(V)
    J=np.zeros((k,4),np.uint8); J[:,0]=b.bones.index(bone); W=np.zeros((k,4),np.uint8); W[:,0]=255
    if base: w=np.clip(w,0,1); J[:,1]=b.bones.index(base); W[:,1]=np.round(255*(1-w)); W[:,0]=255-W[:,1]
    b.more=getattr(b,'more',[])+[dict(v=V,t=T,n=N,c=np.clip(np.broadcast_to(c,V.shape),0,1),j=J,w=W,m=m,f=np.broadcast_to(np.asarray(fur,float),(k,)))]
def look_of(b,V,N):
    """몸과 똑같이 칠한다."""
    ao=np.clip(np.mean([field(skin(b),V+N*h)/h for h in(.03,.08)],0),0,1); return np.clip(b.col(V,N),0,1)*(.55+.45*ao[:,None])
def hair_of(b,V,N):
    from bake_beasts import coat
    return b.coat(V,N) if hasattr(b,'coat') else coat(b,V)

class Eye:
    """눈 한 짝의 생김새. gaze: 보는 쪽(바깥, 위, 앞). open: 눈 벌어짐의 반각(옆, 위, 아래, 도). tilt: 눈꼬리가 올라간 정도(도). seat: 눈알이 살 속에 잠긴 깊이(반지름의 몫)."""
    def __init__(s,gaze=(.80,.05,.60),open=(64,47,40),tilt=6,seat=.62,iris=(.10,.055,.030),pupil=27,ring=52,liner=(.055,.040,.034),line=1.,tear=0.,point=1.25): s.gaze,s.open,s.tilt,s.seat,s.iris,s.pupil,s.ring,s.liner,s.line,s.tear,s.point=gaze,open,tilt,seat,iris,pupil,ring,liner,line,tear,point
def seat_eyes(b,at,r,e):
    """살갗을 찾아 눈알을 앉히고, 눈두덩을 돋우고, 안쪽을 비운다."""
    b.look=e; b.eyes=[]; s0=skin(b); g=unit(e.gaze); ts=np.linspace(-3*r,8*r,111); d=field(s0,np.array(at)+g*ts[:,None]); k=np.where(d<0)[0]; top=np.array(at)+g*(ts[k[-1]] if len(k) else 0); c=top-g*r*e.seat
    for n,x in(('eyeL',1),('eyeR',-1)):
        f=np.array([x,1,1]); q=c*f; b.bone(n,'head',q); b.eyes.append((q,r)); b.add(Ball(q,r*1.16,'head',r*.95)); b.add(Ball(q+g*f*r*.75,r*1.10,None,r*.10,cut=True))
def tuck(b,V,N):
    """눈 둘레의 몸 그물을 눈꺼풀 아래로 밀어 넣는다. 파낸 자리의 거친 테와 그늘이 밖으로 나오지 않는다."""
    s0=skin(b); g=unit(b.look.gaze); V,N=V.copy(),N.copy()
    for c,r in b.eyes:
        x=np.sign(c[0]); d=np.linalg.norm(V-(c+g*[x,1,1]*r*.35),axis=1)/r; k=d<2.5; sn=normal(s0,V[k]); N[k]=sn; h=field(s0,V[k]); V[k]-=sn*np.maximum(0,h+r*(.34*ss(2.25,1.75,d[k])+.45*ss(1.75,1.25,d[k])))[:,None]
    return V,N
def eyes(b):
    e=b.look; F,_=axes(b); s0=skin(b)
    for (c,r),bn in zip(b.eyes,('eyeL','eyeR')):
        x=np.sign(c[0]); g=unit(np.array(e.gaze)*[x,1,1]); h=unit(F-g*(F@g)); u=np.cross(g,h); u=u*np.sign(u[1]); a=-np.radians(e.tilt); h,u=h*np.cos(a)+u*np.sin(a),u*np.cos(a)-h*np.sin(a)
        A,H1,H2=np.radians(e.open)
        # 눈알: 보는 쪽을 축으로 한 고리들. 눈동자와 홍채의 경계에는 고리를 겹쳐 두어 또렷하다.
        P,R=e.pupil,e.ring; th=np.radians([0,P*.6,P-.6,P+.6,(P+R)/2,R-4,R-.6,R+.6,70,88,110,140,180]); n=24; q=np.linspace(0,2*np.pi,n,endpoint=False); D=g*np.cos(th)[:,None,None]+(h*np.cos(q)[:,None]+u*np.sin(q)[:,None])[None]*np.sin(th)[:,None,None]; V=(c+D*r).reshape(-1,3); N=D.reshape(-1,3)
        ir=np.array(e.iris); black=np.array([.012,.009,.009]); white=ir*.28+np.array([.030,.022,.018]); C=np.stack([black,black,black,ir*1.05,ir*1.15,ir*.72,ir*.30,white,white,white*.8,white*.5,white*.3,white*.3]); C=np.repeat(C[:,None],n,1)
        fib=1+.16*np.sin(q*11+1.3)*np.sin(q*5); C[3:6]*=fib[None,:,None]; Y=np.sin(th)[:,None]*np.sin(q)[None]; C=C*(.38+.62*ss(np.sin(H1)*1.08,np.sin(H1)*.35,Y))[...,None] # 윗눈꺼풀의 그늘
        put(b,V,sheet(len(th),n,True),N,C.reshape(-1,3),bn,1.)
        # 눈꺼풀: 눈알에 닿은 테에서 시작해 눈두덩을 넘어 살갗으로 이어지고, 마지막 줄은 살 속에 묻힌다.
        m=32; q=np.linspace(0,2*np.pi,m,endpoint=False); ca,sa=np.cos(q),np.sin(q); X=A*ca; Yy=np.where(sa>0,H1,H2)*np.sign(sa)*np.abs(sa)**e.point
        def on(k,rr): X_,Y_=X*k,Yy*k; t=np.maximum(np.hypot(X_,Y_),1e-6); return c+(g*np.cos(t)[:,None]+(h*X_[:,None]+u*Y_[:,None])*(np.sin(t)/t)[:,None])*rr
        rows=[on(.985,r*.985),on(1.,r*1.045),on(1.+.10*e.line,r*1.10),on(1.+.20*e.line,r*1.135),on(1.04+.24*e.line,r*1.165)]; k0=len(rows)
        for w,off in((1.28,.105),(1.50,.11),(1.75,.11),(2.05,.095),(2.40,-.25)): rows.append(settle(s0,c+g*r*(.62-.30*w)+(h*ca[:,None]*1.06+u*sa[:,None])*w*r,off*r))
        V=np.concatenate(rows); T=sheet(len(rows),m,True); nn=mesh_normals(V,T); nn*=np.sign((nn*(V-c)).sum(1).mean()); sn=normal(s0,V); i=np.repeat(np.arange(len(rows)),m); N=mix(nn,sn,ss(k0-1.5,k0+1,i)); N/=np.linalg.norm(N,axis=1,keepdims=True)
        col=look_of(b,V,N); ln=np.array(e.liner); edge=ss(3.6,2.2,i+0.); ang=np.tile(ca,len(rows)); up=np.tile(sa,len(rows)); edge=np.maximum(edge,e.tear*ss(.90,.985,ang)*ss(7.4,5,i+0.)); edge=np.maximum(edge,e.tear*.8*ss(-.90,-.985,ang)*ss(7.,4.5,i+0.)); col=mix(col,ln,edge); col*=(1+.25*ss(.2,.9,up)*ss(1,3,i+0.)*ss(6,4,i+0.))[:,None]
        close=np.array([1,1,.96,.91,.87,.30]+[0]*(len(rows)-6))[i] # 눈을 감을 때 따라오는 정도. 재질 칸에 실어 보낸다.
        put(b,V,T,N,col,'head',np.where(close>0,.52+.06*close,.5),np.where(i<k0+1,0,hair_of(b,V,sn)),whole=True)

class EarLook:
    """귀의 빛깔. inner 안쪽, back 뒤쪽, rim 가장자리, tip 끝. hair는 안쪽 털의 길이(미터)."""
    def __init__(s,inner,back,rim=None,tip=None,tipat=.8,hair=.010,fuzz=.005,deep=.45): s.inner,s.back,s.rim,s.tip,s.tipat,s.hair,s.fuzz,s.deep=inner,back,rim,tip,tipat,hair,fuzz,deep
def ear_root(b,a,d,el,r1,bone):
    """귀가 돋는 자리의 살."""
    b.add(Cone(a-d*min(el*.3,r1*.9),a+d*el*.03,r1*.58,r1*.30,bone,r1*.5))
def outline(t,r1,r2):
    """밑(0)에서 끝(1)까지 귀의 반 너비. r2가 r1에 가까우면 둥글고, 작으면 뾰족하다. 아주 작으면 밑이 넓은 세모다(여우)."""
    o=np.clip((r2/r1-.3)/.5,0,1); t=np.clip(t,0,1)
    if r2<r1*.15: sharp=np.maximum(1-t,0)**.80*(1.04+.30*t)*np.clip(.66+1.2*t,0,1)
    else: sharp=np.maximum(1-t,0)**.62*(.84+.95*t)*(1-.25*(1-t)**6)
    rnd=np.where(t<.45,.80+.36*np.sin(t/.45*1.57),1.16*np.sqrt(np.maximum(1-((t-.45)/.55)**2,0))); return r1*(sharp*(1-o)+rnd*o)
def ears(b):
    L=b.earlook; s0=skin(b); head=b.bones.index('head')
    for n,x in(('earL',1),('earR',-1)):
        a=b.head[b.bones.index(n)]; d,el,r1,r2,th=b.earmake[n]; f=np.array([x*.50,0,.87]); f=unit(f-d*(f@d)); s=np.cross(d,f); nt,ns=15,13
        t=1-np.cos(np.linspace(0,np.pi/2,nt)[::-1]); t=np.interp(np.linspace(0,1,nt),[0,1],[0,1]); t=-.16+1.16*np.sin(t*np.pi/2)**.92; q=np.sin(np.linspace(-np.pi/2,np.pi/2,ns)); w=outline(t,r1,r2)+.0004; w=np.where(t<0,w*(1+t*1.2),w)
        X=w[:,None]*q[None]; mid=.62*X*X/r1-r1*.16+(.10*el*t*t)[:,None]; h=(th*.40*(1-.55*np.clip(t,0,1)))[:,None]*np.sqrt(np.maximum(1-q*q,0))[None]**.9
        at=a+d*(el*t)[:,None,None]+s*X[...,None]; fr=at+f*(mid+h)[...,None]; bk=at+f*(mid-h)[...,None]; V=np.concatenate([fr.reshape(-1,3),bk.reshape(-1,3)]); k=nt*ns; T0=sheet(nt,ns)
        N=np.concatenate([mesh_normals(V[:k],T0),mesh_normals(V[k:],T0)]); N[:k]*=np.sign((N[:k]@f).mean()); N[k:]*=-np.sign((N[k:]@f).mean())
        e=np.zeros(k,bool); e.reshape(nt,ns)[:,[0,-1]]=True; e.reshape(nt,ns)[-1]=True; side=s*(np.tile(q,nt)[e])[:,None]+d*np.repeat(np.clip(t,0,1)**3,ns)[e][:,None]; side/=np.maximum(np.linalg.norm(side,axis=1,keepdims=True),1e-6); N[:k][e]=side; N[k:][e]=side; N/=np.linalg.norm(N,axis=1,keepdims=True)
        tt=np.repeat(t,ns); qq=np.abs(np.tile(q,nt)); root=ss(.02,.20,tt); own=np.clip(b.col(V,N),0,1); rim=L.rim if L.rim is not None else L.back; tip=L.tip if L.tip is not None else rim
        li=np.asarray(L.inner)*[1.04,.96,.83]; cf=mix(np.broadcast_to(li,(k,3)),li*L.deep,ss(.75,.0,qq)*ss(.75,.15,tt)); cf=mix(cf,rim,ss(.84,.97,qq)); cf=mix(cf,tip,ss(L.tipat-.06,L.tipat+.06,tt)*(L.tip is not None)); cb=mix(np.broadcast_to(L.back,(k,3)),rim,ss(.90,.99,qq)*.8); cb=mix(cb,tip,ss(L.tipat-.10,L.tipat+.04,tt)*(L.tip is not None))
        cf=mix(own[:k],cf,root); cb=mix(own[k:],cb,root); fz=L.fuzz/b.fur; ff=np.maximum(fz*(.75+.25*ss(.72,1.,qq)),L.hair/b.fur*ss(.85,.10,tt)*ss(1.05,.35,qq)); fb=np.full(k,fz)
        put(b,V,np.concatenate([T0,T0+k]),N,np.concatenate([cf,cb]),n,.5,np.clip(np.concatenate([ff,fb]),0,1),'head',np.tile(ss(-.05,.22,tt),2))

def nose(b,size,col,taper=.35,nostril=(.50,-.10),hole=.16,drop=0.,back=0.,groove=.10):
    """코: 위가 넓고 아래가 좁은 덩이에 콧구멍 둘과 가운데 골. size는 반 너비, 반 높이, 앞뒤."""
    F,U=axes(b); S=np.array([1.,0,0]); nx,ny,nz=size; o=b.nose-F*back-U*drop; m,n=15,26; th=np.linspace(0,np.pi*.78,m); q=np.linspace(0,2*np.pi,n,endpoint=False); p=np.stack([np.outer(np.sin(th),np.cos(q)),np.outer(np.sin(th),np.sin(q)),np.repeat(np.cos(th)[:,None],n,1)],-1).reshape(-1,3)
    c=unit([nostril[0],nostril[1],.78]); g=np.exp(-(((p-c)**2)*[1,1.7,1]).sum(1)/hole**2)+np.exp(-(((p-c*[-1,1,1])**2)*[1,1.7,1]).sum(1)/hole**2); mid=np.exp(-(p[:,0]/.10)**2)*ss(.35,-.25,p[:,1])*ss(-.2,.4,p[:,2]); sq=lambda a,e: np.sign(a)*np.abs(a)**e
    V=o+S*(nx*sq(p[:,0],.86)*(1+taper*p[:,1]))[:,None]+U*(ny*sq(p[:,1],.90))[:,None]+F*(nz*p[:,2]*(1-.40*g-groove*mid))[:,None]; T=sheet(m,n,True); N=mesh_normals(V,T); N*=np.sign((N*(V-o)).sum(1).mean()); put(b,V,T,N,np.asarray(col)*(1-.88*np.clip(g,0,1)-.55*mid)[:,None]*(1+.5*ss(.1,.8,p[:,1]))[:,None],'head',.75)
def ribbon(b,P,W,col,bone='head',off=.0011):
    """살갗에 붙은 가는 띠. 입선과 무늬 줄에 쓴다."""
    s0=skin(b); P=settle(s0,np.array(P,float),off); N=normal(s0,P); d=np.gradient(P,axis=0); s=np.cross(N,d); s/=np.maximum(np.linalg.norm(s,axis=1,keepdims=True),1e-9); W=np.broadcast_to(W,(len(P),))[:,None]; V=np.concatenate([settle(s0,P-s*W,off*.55),P,settle(s0,P+s*W,off*.55)]); k=len(P); T0=sheet(2,k); put(b,V,np.concatenate([T0,T0+k]),np.tile(N,(3,1)),col,bone)
def spline(P,n):
    P=np.array(P,float); t=np.linspace(0,len(P)-1,n); i=np.clip(t.astype(int),0,len(P)-2); u=(t-i)[:,None]; p=lambda k:P[np.clip(k,0,len(P)-1)]; a,b_,c,d=p(i-1),p(i),p(i+1),p(i+2); return .5*((2*b_)+(c-a)*u+(2*a-5*b_+4*c-d)*u*u+(3*b_-a-3*c+d)*u**3)
def mouth(b,w,back=.60,low=.58,col=(.13,.085,.072),lip=.95,rise=.10):
    """코 밑에서 내려와 양옆으로 갈라지는 입선. back은 입꼬리가 닿는 자리(주둥이 길이의 몫)."""
    F,U=axes(b); a0,nz=b.muz[0],b.muz[1]; m0,m1=b.mouth; ax=lambda s:a0+(nz-F*m1-a0)*s; rad=lambda s:m0+(m1-m0)*s
    for x in(1,-1):
        P=[b.nose-U*(b.nosz[1]*.75)+F*m1*.5,ax(1)+F*m1*.9-U*m1*(low-.16)]+[ax(s)+np.array([x*rad(s)*1.3*k,0,0])+F*m1*f-U*rad(s)*(low+dip-rise*(1-s)*2) for s,k,f,dip in((lip,.50,.8,.02),(.88,1,.3,.16),(.70,1,0,.14),(.52,1,0,.06),(back,1,0,0))]; P=spline(P,60); P[:,0]=x*np.maximum(0,x*P[:,0]); off=max(.0009,m1*.075); q=settle(skin(b),P); deep=np.where((hair_of(b,q,normal(skin(b),q))*b.fur>off*.9)&(np.arange(60)>16))[0]; P=spline(P[:max(20,deep[0]) if len(deep) else 60],18) # 털이 선을 덮기 시작하는 데서 끝낸다
        ribbon(b,P,w*np.interp(np.linspace(0,1,18),[0,.15,.5,1],[.8,1,.9,.12]),col,off=off)
def lock(b,bone,p,d,up,L,W,col,tip=None,sag=.25,n=5,flat=.16):
    """털 다발 하나: 밑이 묻히고 끝이 뾰족한 잎 모양. 앞뒤 두 겹."""
    p=np.array(p,float); d=unit(d); s=unit(np.cross(d,up)); u=np.cross(s,d); g=np.linspace(0,1,n+1); w=W*.5*np.interp(g,[0,.25,.6,.85,1],[.55,1,.80,.38,.03]); tip=col if tip is None else tip
    M=p+d*(L*g)[:,None]-u*(L*sag*g*g)[:,None]; k=n+1; V=np.concatenate([M-s*w[:,None],M+u*(W*flat),M+s*w[:,None]]); T0=sheet(3,k); c=mix(np.broadcast_to(col,(k,3)),tip,ss(.25,.95,g)); C=np.concatenate([c*.94,c*1.04,c*.94]); N=np.concatenate([u-s*.45]*1+[u]+[u+s*.45]); N=np.repeat(N.reshape(3,3),k,0); N/=np.linalg.norm(N,axis=1,keepdims=True)
    put(b,np.concatenate([V,V-u*.0006]),np.concatenate([T0,T0+3*k]),np.concatenate([N,-N]),np.concatenate([C,C*.86]),bone)
def whiskers(b,at,n=4,L=.07,col=(.85,.80,.72),w=.00045,fan=(.55,-.35),back=.25):
    """수염: 가까이서만 보이는 가는 털. at은 (앞으로, 위로, 옆으로) 볼살의 자리."""
    F,U=axes(b); S=b.muz[2]; s0=skin(b)
    for x in(1,-1):
        for i in range(n):
            t=i/max(n-1,1); p=settle(s0,[S+F*(at[0]-.010*(i%2)*L/.07)+U*(at[1]-.010*t*L/.07)+np.array([x*at[2],0,0])],-.001)[0]; a=fan[0]*(1-t)+fan[1]*t; d=unit(np.array([x,0,0])+U*a*.6-F*back); g=np.linspace(0,1,6); M=p+d*(L*g)[:,None]-U*(L*.16*g*g)[:,None]-F*(L*.10*g*g)[:,None]; s=unit(np.cross(d,F)); k=6; ww=(w*(1-g*.85))[:,None]; V=np.concatenate([M-s*ww,M+s*ww]); T0=sheet(2,k); N=np.tile(unit(F+U*.5),(2*k,1)); put(b,np.concatenate([V,V]),np.concatenate([T0,T0+2*k]),np.concatenate([N,-N]),col,'head',.3)

def dress(b):
    """몸을 칠한 뒤에 얼굴의 부품을 모두 얹는다."""
    eyes(b)
    if getattr(b,'earmake',None): ears(b); nose(b,b.nosz,getattr(b,'nosec',(.085,.070,.068)),**getattr(b,'nosek',{})); mouth(b,getattr(b,'lip',b.nosz[0]*.052),**getattr(b,'mouthk',{}))
    for f in getattr(b,'extras',[]): f()
