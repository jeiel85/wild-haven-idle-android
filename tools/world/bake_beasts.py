"""동물 그물을 굽는다: python bake_beasts.py [이름,이름]   결과는 assets/world/<이름>.beast"""
import sys,os,struct,subprocess,tempfile; import numpy as np
from kit import *; import beasts
ALL=dict(beasts.ALL)
try:
    import birds; ALL.update(birds.ALL)
except ImportError: pass
OUT=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../app/src/main/assets/world'); BL=r'C:\Program Files\Blender Foundation\Blender 5.2\blender.exe'
def orb(c,r,n=14,m=10):
    V=[c+r*np.array([np.sin(a)*np.cos(b),np.cos(a),np.sin(a)*np.sin(b)]) for a in np.linspace(0,np.pi,m) for b in np.linspace(0,2*np.pi,n,endpoint=False)]; T=[]
    for i in range(m-1):
        for j in range(n):
            a,b=i*n+j,i*n+(j+1)%n; T+=[(a,b,a+n),(b,b+n,a+n)]
    return np.array(V),np.array(T)
def main(names):
    tmp=tempfile.mkdtemp(); raw={}; B={}
    for n in names:
        b=B[n]=ALL[n](); V,T=nets(b.prims,getattr(b,'grid',.0085)); raw[n+'_v'],raw[n+'_t'],raw[n+'_n']=V,T,getattr(b,'tris',4200)
        S=b.muz[2] if hasattr(b,'muz') else None
        if S is not None: raw[n+'_w']=np.clip(1-(np.linalg.norm(V-(S+b.nose)/2,axis=1)-.06)/.09,0,1)
        print(n,len(V),len(T),flush=True)
    np.savez(tmp+'/a.npz',**raw); subprocess.run([BL,'-b','--factory-startup','-P','thin.py','--',tmp+'/a.npz',tmp+'/b.npz'],check=True,stdout=subprocess.DEVNULL); d=np.load(tmp+'/b.npz')
    for n in names:
        b=B[n]; V,T=d[n+'_v'],d[n+'_t']
        for _ in range(2): nn=normal(b.prims,V); V=V-nn*field(b.prims,V)[:,None]*.8
        nn=normal(b.prims,V); tn=np.cross(V[T[:,1]]-V[T[:,0]],V[T[:,2]]-V[T[:,0]]); flip=(tn*nn[T].mean(1)).sum(1)<0
        if flip.mean()>.5: T=T[:,::-1]
        col=np.clip(b.col(V,nn),0,1); ao=np.clip(np.mean([field(b.prims,V+nn*h)/h for h in(.03,.08)],0),0,1); col=col*(.55+.45*ao[:,None])
        fur=b.coat(V,nn) if hasattr(b,'coat') else coat(b,V); J,Wt=weights(b.prims,b.bones,V); mat=np.zeros(len(V))
        for (c,r),bn in zip(b.eyes,('eyeL','eyeR')):
            ev,et=orb(np.array(c),r); k=len(V); V=np.concatenate([V,ev]); T=np.concatenate([T,et+k]); nn=np.concatenate([nn,(ev-c)/r]); fw=np.array([0,0,1.]) if c[2]-b.muz[2][2]>abs(c[0])*1.1 and hasattr(b,'spread') else np.array([np.sign(c[0]),0,.35])/1.06; pu=((ev-c)/r)@fw>.80; col=np.concatenate([col,np.where(pu[:,None],(.02,.016,.014),getattr(b,'iris',(.06,.034,.022)))]); fur=np.concatenate([fur,np.zeros(len(ev))]); mat=np.concatenate([mat,np.ones(len(ev))])
            j=np.zeros((len(ev),4),np.uint8); j[:,0]=b.bones.index(bn); w=np.zeros_like(j); w[:,0]=255; J=np.concatenate([J,j]); Wt=np.concatenate([Wt,w])
        for x in getattr(b,'more',[]): # 깃·뿔처럼 따로 만든 조각
            k=len(V); V=np.concatenate([V,x['v']]); T=np.concatenate([T,x['t']+k]); nn=np.concatenate([nn,x['n']]); col=np.concatenate([col,x['c']]); m=len(x['v']); fur=np.concatenate([fur,np.zeros(m)]); mat=np.concatenate([mat,np.full(m,x.get('m',0.5))]); J=np.concatenate([J,x['j']]); Wt=np.concatenate([Wt,x['w']])
        nv=len(V); rec=np.zeros(nv,np.dtype([('p','<f4',3),('n','i1',4),('c','u1',4),('j','u1',4),('w','u1',4)]))
        rec['p']=V; rec['n'][:,:3]=np.round(np.clip(nn,-1,1)*127); rec['n'][:,3]=np.round(np.clip(fur,0,1)*127); rec['c'][:,:3]=np.round(np.clip(col,0,1)*255); rec['c'][:,3]=np.round(mat*255); rec['j']=J; rec['w']=Wt
        assert nv<65536
        with open(f'{OUT}/{n}.beast','wb') as f:
            f.write(struct.pack('<4sIIIf',b'WHB1',nv,len(T)*3,len(b.bones),b.fur))
            for bn,p,h in zip(b.bones,b.parent,b.head): f.write(struct.pack('<8si3f',bn.encode()[:8],p,*h))
            f.write(rec.tobytes()); f.write(T.astype('<u2').tobytes())
        print('구움',n,nv,len(T),os.path.getsize(f'{OUT}/{n}.beast')//1024,'KB',flush=True)
def coat(b,V):
    """털 길이: 코·눈·발·귀는 짧고 몸은 길다."""
    f=np.ones(len(V)); dn=np.linalg.norm(V-b.nose,axis=1); S=b.muz[2]; ds=np.linalg.norm(V-S,axis=1); L=np.linalg.norm(b.nose-S)
    f=np.minimum(f,np.clip((dn-.012)/(L*1.5),0,1)); f=np.minimum(f,.28+.72*np.clip((ds-L*.55)/(L*.9),0,1))
    for c,r in b.eyes: f=np.minimum(f,np.clip((np.linalg.norm(V-c,axis=1)-r*1.25)/(r*3),0,1))
    f*=np.clip(V[:,1]/max(.05,b.head[b.bones.index('fl2')][1]),.12,1) if 'fl2' in b.bones else 1
    for e in('earL','earR'):
        if e in b.bones: h=b.head[b.bones.index(e)]; f=np.where((V[:,1]>h[1]+.015)&(np.abs(V[:,2]-h[2])<.09),np.minimum(f,.2),f)
    return f
if __name__=='__main__': main(sys.argv[1].split(',') if len(sys.argv)>1 else list(ALL))
