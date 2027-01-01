"""새. 접은 날개는 몸에 붙은 모양이고, 펼친 날개는 깃 조각으로 따로 만들어 날 때만 키워 보인다."""
import numpy as np
from kit import *
from quad import Beast
import face
from beasts import C,st,noise,horn,K0
def feather(b,bone,p,d,up,L,W,col,tip=None,th=.0,n=4):
    """깃 하나: 넓적하고 끝이 둥근 판. 앞뒤 두 겹이라 어느 쪽에서도 보인다."""
    p,d,up=[np.array(a,float) for a in(p,d,up)]; d/=np.linalg.norm(d); s=np.cross(d,up); s/=np.linalg.norm(s); u=np.cross(s,d); g=np.linspace(0,1,n+1); w=W*np.array([.45,.95,1.,.86,.18])[:n+1]*.5; tip=col if tip is None else tip
    M=p+d*(L*g)[:,None]-u*(L*.10*g*g)[:,None]; V=np.concatenate([M-s*w[:,None],M+s*w[:,None],M+u*(W*.09)]); k=n+1; T=[]
    for i in range(n): a,bb,m=i,i+k,i+2*k; T+=[(a,a+1,m),(a+1,m+1,m),(m,m+1,bb),(m+1,bb+1,bb)]
    c=np.stack([np.asarray(col)*(1-q)+np.asarray(tip)*q for q in st(.45,.85,g)]); cc=np.concatenate([c*.92,c*.92,c*1.06]); N=np.concatenate([np.tile(u-s*.3,(k,1)),np.tile(u+s*.3,(k,1)),np.tile(u,(k,1))]); N/=np.linalg.norm(N,axis=1,keepdims=True); T=np.array(T)
    V=np.concatenate([V,V-u*.002]); T=np.concatenate([T,T[:,::-1]+3*k]); N=np.concatenate([N,-N]); cc=np.concatenate([cc,cc*.9]); m=len(V); J=np.zeros((m,4),np.uint8); J[:,0]=b.bones.index(bone); w_=np.zeros((m,4),np.uint8); w_[:,0]=255
    b.more.append(dict(v=V,t=T,n=N,c=np.clip(cc,0,1),j=J,w=w_,m=.5))
def bird(body,rad,tilt,neck,skull,beak,hip,knee,hock,foot,leg,eye,tail,wing,w=.05,eyef=0.,fold=None,legc=None,toe=.06,skt=0.,look=None):
    b=Beast(); b.more=[]; pt=lambda q,x=0: np.array([x,q[1],q[0]]); B=np.array(body,float); R=np.array(rad,float); ct,sn=np.cos(tilt),np.sin(tilt); ax=np.array([ct,sn]) # 몸의 앞쪽(z,y)
    b.bone('root',None,pt(B-ax*R[2]*.35)); b.bone('spine','root',pt(B)); b.bone('chest','spine',pt(B+ax*R[2]*.35)); N=[np.array(q,float) for q in neck]; m=len(N)//2
    b.bone('neck1','chest',pt(N[0])); b.bone('neck2','neck1',pt(N[m])); S=N[-1]; b.bone('head','neck2',pt(S)); b.add(Ball(pt(B),(R[0],R[1],R[2]),'chest',max(.03,R[1]*.35),turn=(-tilt,0,0))); b.add(Ball(pt(B-ax*R[2]*.62-np.array([0,0])),(R[0]*.72,R[1]*.66,R[2]*.62),'root',max(.03,R[1]*.4),turn=(-tilt,0,0)))
    for i in range(len(N)-1): b.add(Cone(pt(N[i]),pt(N[i+1]),N[i][2],N[i+1][2],'neck1' if i<m else 'neck2',max(.018,N[i][2]*.6)))
    b.add(Ball(pt(S),skull,'head',.02,turn=(skt,0,0))); bl,br,bc,bd,hk=beak; f=np.array([np.cos(bd),np.sin(bd)]); up=np.array([-f[1],f[0]]); o=S+f*skull[2]*.72 if 0 else S[:2]+f*skull[2]*.72
    b.muz=(pt(S),pt(o+f*bl),pt(S),f,up); b.skr=np.array(skull,float); b.nose=pt(o+f*bl); b.beak=beak
    g=np.linspace(0,1,6); horn(b,'head',[pt(o+f*bl*t-up*(hk*t*t)) for t in g],br*np.maximum(1-g,.04)**.7,bc,0,8); b.bone('jaw','head',pt(o))
    ez,ey,ex,er=eye
    face.seat_eyes(b,pt(S[:2]+f*ez+up*ey,ex),er,look)
    b.bone('tail1','root',pt(tail[0])); 
    for x in(1,-1):
        s='l' if x>0 else 'r'; J=[pt(q,x*w) for q in(hip,knee,hock,foot)]; n0='h'+s
        for i,p in enumerate(('root',n0+'1',n0+'2',n0+'3')): b.bone(f'{n0}{i+1}',p,J[i])
        b.add(Cone(J[0],J[1],leg[0]*1.1,leg[1]*1.1,n0+'1',.03)); b.add(Cone(J[1],J[2],leg[1],leg[2],n0+'2',.014)); b.add(Cone(J[2],J[3],leg[2],leg[3],n0+'3',.006))
        for a in(-.55,0,.55,3.14): L=toe*(.55 if a>2 else 1); b.add(Cone(J[3],J[3]+np.array([np.sin(a)*L,-J[3][1]+leg[3]*.55,np.cos(a)*L]),leg[3]*.85,leg[3]*.45,n0+'4',.004))
    span,cho,cA,cB,cT=wing
    for x in(1,-1):
        s='L' if x>0 else 'R'; sh=pt(B+ax*R[2]*.42+np.array([0,R[1]*.45]),x*R[0]*.62); e1=sh+np.array([x*span*.30,.02*span,-.05*span]); e2=sh+np.array([x*span*.60,.03*span,.05*span]); b.bone('w'+s+'1','chest',sh); b.bone('w'+s+'2','w'+s+'1',e1); b.bone('w'+s+'3','w'+s+'2',e2); U=(0,1,0)
        for i in range(9): t=i/8; a=.15+1.35*(1-t)**1.0; feather(b,'w'+s+'3',e2+np.array([x*.02*span*t,0,-.01*span]),(x*np.cos(a*.9),0,-np.sin(a*.9)-.05),U,cho*(1.05+.55*t),cho*.24,cA,cT)
        for i in range(8): t=i/7; feather(b,'w'+s+'2',mix3(e1,e2,t),(x*.16,0,-1),U,cho*(1.0+.05*t),cho*.25,cA,cT)
        for i in range(6): t=i/5; feather(b,'w'+s+'1',mix3(sh,e1,t),(x*.06,0,-1),U,cho*(.92+.08*t),cho*.25,cA,cT)
        for bn,pa,pb,k in(('1',sh,e1,7),('2',e1,e2,7),('3',e2,e2+np.array([x*span*.30,0,-.05*span]),6)):
            for i in range(k): t=i/max(k-1,1); feather(b,'w'+s+bn,mix3(pa,pb,t)+np.array([0,.012*span,.03*span]),(x*(.10+.35*(bn=='3')),0,-1),U,cho*(.60 if bn!='3' else .5),cho*.27,cB)
            b.more[-1:]=b.more[-1:]; horn(b,'w'+s+bn,[pa+np.array([0,0,.02*span]),mix3(pa,pb,.5)+np.array([0,.006*span,.025*span]),pb+np.array([0,0,.02*span])],[.034*span,.028*span,.018*span],cB,0,7)
    b.spread=True; b.coat=lambda V,n: np.clip((np.linalg.norm(V-b.nose,axis=1)-bl)/.05,0,1)*.0+np.where(V[:,1]<hock[1]+.1*(knee[1]-hock[1]),0.,1.)*np.clip((np.linalg.norm(V-pt(S),axis=1))/(skull[2]*2.2),.25,1)
    soft=b.coat; b.coat=lambda V,n: np.minimum.reduce([soft(V,n)]+[np.clip((np.linalg.norm(V-c,axis=1)-r*1.5)/(r*3),0,1) for c,r in b.eyes]+[np.clip((np.linalg.norm(V-b.nose,axis=1)-bl)/(br*2.5),0,1)]) # 눈과 부리 둘레는 깃이 짧다
    return b
mix3=lambda a,b,t: np.asarray(a)*(1-t)+np.asarray(b)*t
def quills(b,x,ps,bone='root'):
    """접은 날개 끝과 꼬리에 얹는 깃."""
    for(p,d,L,W,c,t) in ps: feather(b,bone,(p[0]*x,p[1],p[2]),(d[0]*x,d[1],d[2]),(x*.6,1,0) if p[0] else (0,1,0),L,W,c,t)
class Plume:
    def __init__(s,b,p,n,base,neckz=9): s.b,s.p,s.n=b,p,n; s.x=np.abs(p[...,0]); s.y,s.z=p[...,1],p[...,2]; S=b.muz[2]; q=np.stack([s.z-S[2],s.y-S[1]],-1); s.f,s.g=q@b.muz[3],q@b.muz[4]; r=b.skr; s.d=np.sqrt((s.f/r[2])**2+(s.g/r[1])**2+(s.x/r[0])**2); s.head=st(1.5,1.1,s.d); s.c=np.broadcast_to(base,p.shape).copy()
    def put(s,c,w): w=np.clip(w,0,1)[...,None]; s.c=s.c*(1-w)+np.asarray(c)*w; return s
    def rows(s,f=70,k=.10): return s.c*(1+k*np.sin(s.z*f+2.2*np.sin(s.x*f*.9+s.y*f*.5))[...,None])
def owl():
    A,Bc,D=C('a87c4c'),C('7a5534'),C('33241a')
    b=bird((-.02,.27),(.135,.135,.205),1.15,[(.03,.40,.110),(.045,.465,.105),(.06,.53,.10)],(.125,.108,.105),(.098,.027,C('26211f'),-.50,.036),(-.01,.17),(.045,.13),(.005,.065),(.03,.02),(.055,.045,.030,.017),(.088,.012,.050,.030),[(-.14,.13)],(.78,.26,A,Bc,D),w=.055,eyef=1.,toe=.055,look=face.Eye((.34,.02,.94),(66,60,60),0,.52,(.95,.46,.05),25,58,(.05,.035,.028),1.2,0,1.))
    def col(p,n):
        k=Plume(b,p,n,A); s=noise(p,64,2)+.4*noise(p,130,1); k.put(D,st(.25,.6,s)*st(.3,-.2,n[...,2])*.85); k.put(C('d9b684'),st(-.25,-.6,s)*.5); fr=st(-.1,.45,n[...,2])*(1-k.head); k.put(C('d2a66c'),fr*.85); k.put(D,fr*st(.05,.55,np.sin(k.x*128+.9*np.sin(k.y*31)))*st(-.75,-.1,np.sin(k.y*64+5*np.sin(k.x*64)))*st(.16,.22,k.y)*.85); k.put(C('f1e6d0'),fr*st(.055,.03,np.abs(k.y-.405))*st(.085,.05,k.x)); disc=k.head*st(.02,.05,k.f); r=np.hypot(k.x-.050,k.g-.012); k.put(C('d8b88c'),disc*st(.066,.05,r)); k.put(D,disc*st(.007,.002,np.abs(r-.064))*.85); k.put(C('efe4cf'),disc*st(.018,.008,k.x)*st(-.05,-.02,k.g)*st(.05,.03,k.g)); k.put(D,k.head*st(.013,.005,np.abs(k.g-.040-.95*(k.x-.018)))*st(.012,.022,k.x)*st(.105,.085,k.x)*st(.0,.03,k.f)); k.put(C('f0e4cc'),disc*st(.030,.012,k.x)*.9); k.put(C('f3ead8'),st(.43,.45,k.y)*st(.475,.46,k.y)*st(-.1,.4,n[...,2])*st(.08,.04,k.x)); k.put(C('c9a878'),st(.14,.10,k.y)); k.put(D,st(.026,.016,k.y)); return k.rows(90,.06)
    b.col=col; b.fur=.016; b.grid=.008; b.tris=7800
    for x in(1,-1):
        for i in range(5): feather(b,'head',(x*(.046+.009*i),.600,.062-.006*i),(x*(.46+.13*i),.9,-.16-.07*i),(0,.3,1),.128-.014*i,.021,mix3(D,Bc,.35*(i%2)),D)
        quills(b,x,[((.115,.27-.045*i,-.055-.016*i),(-.10,-1,-.30),.20,.055,mix3(A,Bc,(i%2)),D) for i in range(5)],'chest')
    quills(b,1,[((.03*i,.15,-.125),(.05*i,-1,-.35),.12,.05,A,D) for i in(-1,0,1)]); return b
def mandarin():
    O,G,W=C('d9761f'),C('1f5a46'),C('f6efe2')
    b=bird((-.03,.115),(.092,.078,.160),.06,[(.10,.150,.050),(.120,.185,.042),(.130,.222,.040)],(.045,.043,.052),(.040,.0165,C('d1422f'),-.18,.004),(-.03,.07),(.01,.055),(-.03,.03),(.0,.01),(.022,.014,.010,.009),(.012,.006,.041,.0105),[(-.18,.13)],(.34,.13,C('6a5a4c'),C('7c6650'),C('2c2a33')),w=.035,toe=.035,look=face.Eye((.95,.08,.30),(66,62,62),0,.46,(.16,.075,.035),32,60,(.05,.035,.03),.9,0,1.))
    def col(p,n):
        k=Plume(b,p,n,C('8a6a46')); k.put(C('e0b070'),st(.2,-.3,n[...,1])*st(.0,-.06,np.abs(k.z)-.08)*st(.05,.07,k.x)*.95); k.put(W,st(-.2,-.7,n[...,1])); k.put(C('4a2352'),st(.045,.075,k.z)*st(.165,.14,k.y)); k.put(W,st(.010,.005,np.abs(k.z-.055+.3*(k.y-.11)))*st(.055,.07,k.x)*.95); k.put(O,st(.075,.095,k.z)*st(.14,.165,k.y)*st(.24,.22,k.y)); k.put(C('e9943a'),k.head*st(.0,-.015,k.g)*.8); k.put(W,k.head*st(.022,.014,np.abs(k.g-.010+.25*k.f))*st(.012,.024,k.x)); k.put(G,k.head*st(.016,.024,k.g)*st(.03,.02,k.f)); k.put(C('a8481f'),k.head*st(.022,.03,k.g)*st(.0,-.02,k.f)*.9); k.put(C('2c2a33'),st(-.14,-.17,k.z)*.8); return k.rows(110,.05)
    b.col=col; b.fur=.0075; b.grid=.006
    for x in(1,-1):
        quills(b,x,[((.066,.170,-.02),(-.12,1,-.55),.100,.036,O,C('f2a24a')),((.064,.170,-.045),(-.14,1,-.95),.105,.034,C('c4631a'),O),((.060,.168,-.065),(-.14,.8,-1.3),.095,.030,C('a9501a'),O)],'chest'); quills(b,x,[((.045,.215-.01*i,.095),(.25,-.55-.1*i,-.60),.085,.018,O,C('f0a24c')) for i in range(3)],'neck1')
    quills(b,1,[((0,.225,.085),(0,-.25,-1),.10,.040,G,C('8a3b1c'))],'head'); quills(b,1,[((.025*i,.125,-.17),(.06*i,.05,-1),.09,.045,C('5a4a3c'),C('2c2a33')) for i in(-1,0,1)]); return b
def kingfisher():
    T,Bd,O=C('1c8fb4'),C('0f5f8c'),C('e37a25')
    b=bird((-.005,.088),(.046,.046,.068),.75,[(.025,.125,.038),(.034,.145,.036),(.042,.160,.036)],(.038,.036,.042),(.070,.0115,C('231f1e'),-.08,.0),(-.005,.045),(.015,.035),(-.002,.018),(.008,.006),(.014,.010,.006,.005),(.014,.007,.0345,.0092),[(-.055,.055)],(.20,.085,Bd,T,C('0c3e60')),w=.016,toe=.016,look=face.Eye((.93,.08,.35),(66,62,62),0,.44,(.10,.05,.03),36,62,(.03,.025,.025),.9,0,1.))
    def col(p,n):
        k=Plume(b,p,n,Bd); k.put(C('35c4de'),st(.3,.8,-n[...,2])*st(.022,.010,k.x)); s=noise(p,230,3); k.put(C('45b8d8'),st(.35,.6,s)*.6*st(.1,-.2,n[...,2])); k.put(O,st(.0,.45,n[...,2])*(1-k.head)); k.put(O,k.head*st(.010,.0,k.g)*st(.0,.01,k.f+.01)*st(.016,.026,k.x)); k.put(C('faf3e6'),k.head*st(-.006,-.016,k.g)*st(.028,.018,k.x)); k.put(C('faf3e6'),k.head*st(.011,.005,np.hypot(k.f+.020,k.g+.004))*st(.02,.028,k.x)); k.put(C('d24a2a'),st(.022,.014,k.y)); return k.rows(200,.05)
    b.col=col; b.fur=.0045; b.grid=.0034; b.tris=3200
    for x in(1,-1): quills(b,x,[((.038,.10-.012*i,-.022-.006*i),(-.14,-1,-.62),.062,.020,Bd if i%2 else T,C('0c3e60')) for i in range(4)],'chest')
    quills(b,1,[((.008*i,.052,-.052),(.05*i,-.8,-1),.040,.018,T,Bd) for i in(-1,0,1)]); return b
def heron():
    G,Bk,W=C('8d98a5'),C('23262d'),C('f3f2ee')
    b=bird((-.06,.50),(.088,.092,.185),.42,[(.07,.585,.060),(.135,.655,.040),(.125,.735,.030),(.085,.810,.026),(.10,.880,.026),(.145,.915,.030)],(.036,.034,.052),(.155,.0165,C('e0a53a'),-.06,.004),(-.05,.44),(.03,.39),(-.045,.235),(.0,.02),(.042,.024,.0125,.0105),(.016,.004,.029,.0095),[(-.24,.43)],(.86,.30,C('5d6873'),G,C('23262d')),w=.038,toe=.075,look=face.Eye((.93,.04,.36),(66,62,60),0,.44,(.95,.74,.12),24,60,(.05,.045,.045),1.2,0,1.))
    def col(p,n):
        k=Plume(b,p,n,G); k.put(W,st(-.1,-.6,n[...,1])*st(.38,.44,k.y)*.8); nk=st(.58,.64,k.y); k.put(C('e9e7e3'),nk); k.put(Bk,nk*st(.011,.005,np.abs(k.x-.009))*st(.2,.55,n[...,2])*(.55+.45*np.sin(k.y*210))); k.put(W,k.head); k.put(Bk,k.head*st(.010,.016,k.g)*st(.012,.018,k.x)*st(.045,.03,k.f)); k.put(Bk,st(.10,.14,k.z)*st(.62,.58,k.y)*st(.055,.07,k.x)*.8); k.put(C('a08a5a'),st(.35,.30,k.y)); return k.rows(70,.05)
    b.col=col; b.fur=.011; b.grid=.0088
    for x in(1,-1): quills(b,x,[((.070-.006*i,.545-.022*i,-.10-.03*i),(-.10,-.42,-1),.26-.012*i,.055,G if i<4 else C('4a5560'),C('4a5560')) for i in range(6)],'chest')
    quills(b,1,[((.010*i,.925,.105),(.10*i,-.30,-1),.16,.011,Bk,Bk) for i in(-1,1)],'head'); quills(b,1,[((.03*i,.44,-.22),(.08*i,-.35,-1),.14,.055,G,C('5d6873')) for i in(-1,0,1)]); quills(b,1,[((.018*i,.60,.115),(.05*i,-1,.15),.14,.016,W,W) for i in(-1,0,1)],'neck1'); return b
def crane():
    # 재두루미: 몸은 잿빛, 목덜미와 머리는 희고, 목 옆으로 잿빛 줄이 올라가며, 눈 둘레가 붉다.
    W,Bk,Gr,Si=C('f4f3ee'),C('1f2023'),C('7f858e'),C('c3c8cc')
    b=bird((-.08,.74),(.115,.122,.235),.30,[(.10,.83,.072),(.19,.915,.048),(.215,1.02,.036),(.195,1.12,.031),(.20,1.215,.031),(.245,1.275,.035)],(.042,.040,.058),(.150,.0175,C('a7a865'),-.10,.004),(-.06,.66),(.04,.58),(-.06,.34),(.0,.022),(.060,.032,.0155,.0125),(.016,.004,.034,.0105),[(-.31,.68)],(1.12,.38,Gr,Si,Bk),w=.050,toe=.085,look=face.Eye((.93,.04,.36),(66,62,60),0,.44,(.92,.48,.08),25,60,(.06,.03,.03),1.,0,1.))
    def col(p,n):
        k=Plume(b,p,n,Gr); nk=st(.84,.95,k.y); back=st(.25,-.25,n[...,2]); k.put(C('5d636c'),nk*(1-back)*st(1.20,1.12,k.y)); k.put(W,np.maximum(nk*back,st(1.12,1.19,k.y))); k.put(W,k.head); k.put(C('2b2c30'),k.head*st(.030,.024,np.hypot(k.f-.010,k.g-.004))); k.put(C('c8332c'),k.head*st(.025,.019,np.hypot(k.f-.010,k.g-.004))); k.put(C('b06a70'),st(.54,.48,k.y)); return k.rows(60,.02)
    b.col=col; b.fur=.011; b.grid=.0115; b.tris=4600
    for x in(1,-1):
        quills(b,x,[((.095-.010*i,.80-.022*i,-.13-.03*i),(-.10,-.36,-1),.27,.075,Gr,Si) for i in range(5)],'chest'); quills(b,x,[((.060-.012*i,.765+.006*i,-.25-.015*i),(-.16,-.62-.10*i,-1),.30-.02*i,.060,Si,W) for i in range(5)],'root')
    return b
ALL=dict(owl=owl,mandarin=mandarin,kingfisher=kingfisher,heron=heron,crane=crane)
