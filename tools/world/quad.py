"""네발짐승의 뼈와 살. 종마다 다른 것은 치수표(beasts.py)에 있다."""
import numpy as np
from kit import *
import face

class Beast:
    def __init__(s): s.prims=[]; s.bones=[]; s.parent=[]; s.head=[]; s.eyes=[]; s.extra=[]
    def bone(s,n,p,at): s.bones.append(n); s.parent.append(s.bones.index(p) if p else -1); s.head.append(np.array(at,float))
    def add(s,*q): s.prims+=q

def quad(P,M,C,N,S,nose,hip,belly,chest,neck,skull,muzzle,fore,hind,tail,ear,eye,w=.06,wh=None,cheek=None,brow=0,nosep=.014,footk=1.,thigh=1.,jaw=True,back=0,toes=.3,skullz=None,neckk=.05,shoulder=1.,mflat=None,look=None,pads=None,bridge=None,chin=None,nosz=None):
    """(z, y) 점과 반지름으로 짐승 하나를 빚는다. fore/hind: 네 점 [(z,y)…]와 반지름 넷."""
    b=Beast(); pt=lambda q,x=0: np.array([x,q[1],q[0]]); wh=wh or w
    P,M,C,N,S,nz=[np.array(q,float) for q in(P,M,C,N,S,nose)]
    b.bone('root',None,pt(P)); b.bone('spine','root',pt((P+M)/2)); b.bone('chest','spine',pt((M+C)/2)); b.bone('neck1','chest',pt(C*.55+N*.45)); b.bone('neck2','neck1',pt(N)); b.bone('head','neck2',pt(S*.8+N*.2))
    md=nz-S; b.bone('jaw','head',pt(S+md*.1-np.array([0,skull[1]*.45])))
    k=max(.045,.5*chest[1]); neckk=max(neckk,.42*neck[0]*1.3); lk=max(.04,.42*chest[1])
    b.add(Ball(pt(P),hip,'root',k)); b.add(Cone(pt(P),pt(M),hip[1]*.82,belly[1],'spine',k,flat=(belly[0]/belly[1],1,1)))
    b.add(Cone(pt(M),pt(C),belly[1],chest[1]*.9,'chest',k,flat=(chest[0]/chest[1],1,1))); b.add(Ball(pt(C),chest,'chest',k))
    if back: b.add(Cone(pt(P+[0,hip[1]*.55]),pt(C+[0,chest[1]*.55]),hip[1]*.42,chest[1]*.42,'spine',.06))
    b.add(Cone(pt(C+[.01,chest[1]*.22]),pt(N),neck[0],neck[1],'neck1',neckk)); b.add(Cone(pt(N),pt(S),neck[1],neck[2],'neck2',neckk))
    sz=skullz or 1; b.add(Ball(pt(S),skull,'head',.03))
    ml=np.linalg.norm(md); md/=ml; up=np.array([-md[1],md[0]])
    a0=S+md*skull[2]*.35-up*skull[1]*.18
    b.add(Cone(pt(a0),pt(nz-md*muzzle[1]),muzzle[0],muzzle[1],'head',.035,flat=mflat))
    if jaw: b.add(Cone(pt(a0-up*muzzle[0]*.55),pt(nz-md*muzzle[1]*1.6-up*muzzle[1]*.75),muzzle[0]*.62,muzzle[1]*.62,'jaw',.018))
    if cheek: 
        for x in(1,-1): b.add(Ball(pt(S+md*cheek[2]-up*cheek[1],x*cheek[0]),cheek[3],'head',.035))
    if brow:
        for x in(1,-1): b.add(Ball(pt(S+md*skull[2]*.45+up*skull[1]*.5,x*skull[0]*.45),brow,'head',.03))
    # 수염이 돋는 볼록한 볼살, 콧등, 턱: (앞으로, 위로, 옆으로), 반지름
    if pads:
        for x in(1,-1): b.add(Ball(pt(S+md*pads[0]+up*pads[1],x*pads[2]),pads[3],'head',pads[4] if len(pads)>4 else .018))
    if bridge: b.add(Cone(pt(S+md*bridge[0]+up*bridge[1]),pt(S+md*bridge[2]+up*bridge[3]),bridge[4],bridge[5],'head',.022))
    if chin: b.add(Ball(pt(S+md*chin[0]+up*chin[1]),chin[2],'jaw',.014))
    b.nose=pt(nz-md*nosep*.6+up*muzzle[1]*.35); b.nosz=nosz or (nosep*1.2,nosep*.86,nosep*.95); b.mouth=(muzzle[0],muzzle[1])
    b.muz=(pt(a0),pt(nz),pt(S),md,up); b.skr=np.array(skull,float); b.ears={}; b.earmake={}
    # 눈
    ez,ey,ex,er=eye
    face.seat_eyes(b,pt(S+md*ez+up*ey,ex),er,look or face.Eye())
    # 귀: (앞뒤, 높이, 옆), 길이, 밑 너비, 끝 너비, 벌어짐, 뒤로 누움, 두께
    (e0,e1,ex),el,r1,r2,spread,lean,thick=ear
    for n,x in(('earL',1),('earR',-1)):
        a=pt(S+md*e0+up*e1,x*ex); d=face.unit([x*np.sin(spread),np.cos(spread)*np.cos(lean),-np.sin(lean)])
        b.bone(n,'head',a); b.ears[n]=(d,el,max(r1,r2)*1.3); b.earmake[n]=(d,el,r1,r2,thick); face.ear_root(b,a,d,el,r1,n)
    # 꼬리
    pn='root'
    for i in range(len(tail)-1):
        n=f'tail{i+1}'; b.bone(n,pn,pt(tail[i][:2])); pn=n; b.add(Cone(pt(tail[i][:2]),pt(tail[i+1][:2]),tail[i][2],tail[i+1][2],n,.03))
    # 다리
    for side,x in(('l',1),('r',-1)):
        for f,leg,par,ww in(('f',fore,'chest',w),('h',hind,'root',wh)):
            q,r=leg; q=[np.array(a,float) for a in q]; xs=[ww*.92,ww*1.02,ww,ww]
            J=[pt(a,x*xx) for a,xx in zip(q,xs)]
            n0=f+side; b.bone(n0+'1',par,J[0]); b.bone(n0+'2',n0+'1',J[1]); b.bone(n0+'3',n0+'2',J[2]); b.bone(n0+'4',n0+'3',J[3])
            if f=='h': b.add(Ball((J[0]*.62+J[1]*.38),(r[0]*.72*thigh,np.linalg.norm(J[1]-J[0])*.62,r[0]*1.18*thigh),n0+'1',lk,turn=(np.arctan2(q[1][0]-q[0][0],-(q[1][1]-q[0][1]))*-1,0,0)))
            else: b.add(Ball(J[0],(r[0]*.7*shoulder,r[0]*1.25*shoulder,r[0]*1.1*shoulder),n0+'1',lk))
            b.add(Cone(J[0],J[1],r[0]*.9,r[1],n0+'1',.035,flat=(.8,1,1))); b.add(Cone(J[1],J[2],r[1],r[2],n0+'2',.02)); b.add(Cone(J[2],J[3]+np.array([0,r[3]*.3,0]),r[2],r[3]*.8,n0+'3',.014))
            p=J[3]; L=r[3]*footk
            b.add(Ball(p+np.array([0,-p[1]+r[3]*.62,L*.55]),(r[3]*1.05,r[3]*.66,L*1.35),n0+'4',.012))
            if toes:
                for tx in(-.55,.55): b.add(Ball(p+np.array([tx*r[3],-p[1]+r[3]*.5,L*1.55]),(r[3]*.48,r[3]*.5,r[3]*.62),n0+'4',.006))
    return b
