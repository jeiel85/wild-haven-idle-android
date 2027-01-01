"""골짜기의 땅을 굽는다. 산에서 숲을 지나 습지로 흐르는 물길 하나를 먼저 정하고 땅은 거기서 따라 나온다.
결과: assets/world/land.bin. 다른 굽기(flora.py)도 여기의 height/mask를 불러 쓴다."""
import numpy as np,struct,os
from scipy.spatial import cKDTree
OUT=os.path.join(os.path.dirname(os.path.abspath(__file__)),'../../app/src/main/assets/world')
X0,X1,Z0,Z1=-44.,44.,-30.,14.; NX,NZ=257,129; TX,TZ=768,384
st=lambda a,b,x:(lambda t:t*t*(3-2*t))(np.clip((x-a)/(b-a),0,1)); mix=lambda a,b,t:a+(b-a)*t
_L=np.random.default_rng(11).random((64,64))
def val(x,z):
    i,j=np.floor(x).astype(int),np.floor(z).astype(int); f,g=x-i,z-j; f=f*f*(3-2*f); g=g*g*(3-2*g); a=lambda u,w:_L[u%64,w%64]
    return (a(i,j)*(1-f)+a(i+1,j)*f)*(1-g)+(a(i,j+1)*(1-f)+a(i+1,j+1)*f)*g
def fbm(x,z,f,o=4):
    s=0;w=1;t=0
    for k in range(o): s=s+w*val(x*f+k*17.3,z*f+k*9.1); t+=w; w*=.5; f*=2.03
    return s/t
# 물길: x, z, 수면 높이, 너비의 반
R=np.array([(-34.5,-31,9.7,.8),(-33.6,-24,9.5,.9),(-32.2,-18.6,9.25,1.),(-31.5,-16.6,4.75,1.5),(-29.6,-12.6,4.3,1.3),(-25,-8.2,3.6,1.1),(-18.5,-8.8,2.75,1.1),(-12,-5.2,1.95,1.2),(-5,-7.6,1.4,1.25),(1.5,-4.2,1.0,1.45),(8.5,-6.8,.62,1.45),(14.5,-3.6,.28,1.8),(20,-5.2,.05,2.6),(28,-4.4,0,3.4),(36,-6.,0,3.4),(45,-5,0,3.4)])
def spline(P,n=40):
    o=[]
    for i in range(len(P)-1):
        a,b,c,d=P[max(i-1,0)],P[i],P[i+1],P[min(i+2,len(P)-1)]; t=np.linspace(0,1,n,endpoint=False)[:,None]
        q=.5*(2*b+(c-a)*t+(2*a-5*b+4*c-d)*t*t+(3*b-a-3*c+d)*t**3); q[:,2]=(b[2]+(c[2]-b[2])*t[:,0]); o.append(q)
    return np.concatenate(o)
RV=spline(R); _T=cKDTree(RV[:,:2])
PATH=spline(np.array([(-41,-1.5,0,0),(-34,-.5,0,0),(-27,-2.5,0,0),(-20,-1.5,0,0),(-13,1.6,0,0),(-6,1.,0,0),(0,3.4,0,0),(7,1.2,0,0),(13,3.6,0,0),(20,4.6,0,0)]),30)[:,:2]; _P=cKDTree(PATH)
CLINIC=(-5.2,4.4)
FALL=(-32.0,-17.7)
def river(x,z):
    d,i=_T.query(np.stack([x,z],-1)); q=RV[i]; n=RV[np.minimum(i+1,len(RV)-1)]; f=n[...,:2]-q[...,:2]; f=f/np.maximum(np.linalg.norm(f,axis=-1,keepdims=True),1e-6); return d,q[...,2],q[...,3],f
def level(x,z):
    d,l,w,f=river(x,z); return np.where(x>18,0.,l)
def height(x,z):
    x,z=np.asarray(x,float),np.asarray(z,float); d,l,w,f=river(x,z); n1=fbm(x,z,.11); n2=fbm(x+40,z+9,.42,3); e=d-w*(.8+.5*n2)
    # 물 수준을 따라 내려가는 골짜기 바닥
    fx=np.interp(x,[-44,-34,-30,-25,-18,-12,-5,2,9,15,20,44],[5.2,4.9,4.4,3.7,2.85,2.1,1.5,1.1,.72,.38,.16,.1])
    base=np.where(e<4,mix(l,np.maximum(fx,np.minimum(l,fx)),st(1.,4.,e)),fx)
    bank=np.where(e<0,-.14-.50*st(0,-1.1,e),-.14+.42*st(0,1.,e)+.35*st(1,6,e))
    h=base+bank+(n2-.5)*.5*st(.3,3,e)+(n1-.5)*1.5*st(2,8,e)
    h+=st(-9.5,-26,z)*(3.2+4.6*n1)*st(.5,6,e)*(1-.55*st(14,26,x)); h-=.035*np.maximum(z-2,0)*st(0,4,z)
    # 습지: 얕은 물과 섬
    wl=st(13.5,20,x); hw=-.40+1.05*fbm(x,z,.17,3)**1.15+(n2-.5)*.30; hw=np.where(e<1.2,mix(-.55,hw,st(-1.5,1.2,e)),hw); hw+=st(-10,-17,z)*(1.1+2.6*n1)+st(6,11,z)*.45; h=mix(h,hw,wl)
    # 산: 폭포가 떨어지는 절벽과 바위 턱
    m=st(-15,-23,x); edge=-16.9+2.2*(fbm(x,z*0+3,.22,3)-.5)+1.4*(fbm(x,z*0+7,.9,2)-.5); zz=z-edge; cliff=.44*st(1.5,.9,zz+.5*(n2-.5))+.24*st(.55,.1,zz+.7*(n2-.5))+.32*st(-.35,-.95,zz); cliff=mix(cliff,st(-1.15,-1.5,z+16.9),st(3.6,2.1,np.abs(x+32.))); up=4.55*st(-19,-26,x)
    gorge=st(1.9,.9,d)*(z<-17); h=np.where(x<-15,h*(1-0)+m*cliff*up*(1-gorge*0),h)
    hi=(z<-17.3)&(x<-26); h=np.where(hi&(d<w*1.1),np.minimum(h,l-.35),h); h=np.where(hi&(d>=w*1.1),np.clip(h,l+.10+.10*(d-w),l+.25+.55*(d-w)+(n2-.5)*.5),h)
    for cx,cz,rx,rz,t in((-39.5,-6.5,4.2,3.2,2.9),(-22.5,-14.,3.2,2.2,1.9),(-36.5,3.2,2.6,1.6,1.1),(-16.5,-15.5,3.5,2.5,1.5),(5,-15.5,4,2.4,1.1)):
        q=np.sqrt(((x-cx)/rx)**2+((z-cz)/rz)**2)+(fbm(x+cx,z,.55,3)-.5)*.75; h=h+t*(st(1.,.78,q)*.62+st(.72,.5,q)*.38)
    # 길과 치료소 터는 고르게
    pd,_=_P.query(np.stack([x,z],-1)); h=h-.06*st(.9,.2,pd); c=np.hypot(x-CLINIC[0],z-CLINIC[1]); h=mix(h,1.62,st(2.9,1.7,c))
    return h
def grid(nx,nz): return np.meshgrid(np.linspace(X0,X1,nx),np.linspace(Z0,Z1,nz))
def main():
    gx,gz=grid(NX*2-1,NZ*2-1); H=height(gx,gz); d,_,w,f=river(gx,gz); sx,sz=gx[0,1]-gx[0,0],gz[1,0]-gz[0,0]
    n=np.stack([-np.gradient(H,axis=1)/sx,np.ones_like(H),-np.gradient(H,axis=0)/sz],-1); n/=np.linalg.norm(n,axis=-1,keepdims=True)
    def blur(a,s):
        from scipy.ndimage import gaussian_filter as G; return G(a,s,mode='nearest')
    ao=np.clip(1-np.clip(blur(H,5)-H,0,1)*.55-np.clip(blur(H,14)-H,0,2)*.16,.35,1)
    h,nn,a=H[::2,::2],n[::2,::2],ao[::2,::2]; x,z=gx[::2,::2],gz[::2,::2]
    L=np.where((x>16),0.,river(x,z)[1]); dd,_,ww,ff=river(x,z); L=np.where((x>16)|(dd<ww*1.9+.6),L,-50.); L=np.where((z<-17.6)&(x<-28)&(dd<2.),river(x,z)[1],L); L=np.where((x<-28)&(z>-17.6)&(z<-15)&(L>5),4.75,L)
    # 결 무늬: 바위, 젖음, 길, 되살아나는 차례
    tx,tz=grid(TX,TZ); th=height(tx,tz); gy,gx2=np.gradient(th,tz[1,0]-tz[0,0],tx[0,1]-tx[0,0]); sl=np.hypot(gx2,gy); rock=st(.62,1.15,sl+.35*(fbm(tx,tz,.8,3)-.5)); d,l,w,_=river(tx,tz)
    wl=np.where(tx>16,0.,l); wet=np.maximum(st(.42,-.02,th-wl)*np.where(tx>13,1,st(3.5,1.5,d-w)),0); pd,_=_P.query(np.stack([tx,tz],-1)); pn=fbm(tx,tz,1.3,3); path=st(.95,.38,pd+(pn-.5)*.9)*(1-st(18,22,tx)); c=np.hypot(tx-CLINIC[0],tz-CLINIC[1]); path=np.maximum(path,st(2.5,1.5,c+(pn-.5)*1.2)*.8)
    sp=np.clip(.15+.55*fbm(tx+5,tz+21,.33,4)+.022*np.maximum(d-w-.5,0)-.12*wet+(fbm(tx,tz,1.7,2)-.5)*.35,0.02,.9)
    M=(np.stack([rock,wet,path,sp],-1)*255).round().astype(np.uint8)
    lo,hi=h.min(),h.max(); print('높이',lo,hi,'물 칸',(L>-40).mean())
    with open(OUT+'/land.bin','wb') as o:
        o.write(struct.pack('<4s2i6f2i',b'WHL1',NX,NZ,X0,Z0,(X1-X0)/(NX-1),(Z1-Z0)/(NZ-1),lo,hi,TX,TZ)); o.write(((h-lo)/(hi-lo)*65535).round().astype('<u2').tobytes())
        q=np.zeros((NZ,NX,4),np.int8); q[...,:3]=np.round(nn*127); q[...,3]=np.round(a*127); o.write(q.tobytes()); lv=np.where(L<-40,65535,np.round((L+1)/12*60000)).astype('<u2'); o.write(lv.tobytes())
        o.write(np.round(ff*127).astype(np.int8).tobytes()); o.write(M.tobytes())
    print(os.path.getsize(OUT+'/land.bin')//1024,'KB')
    return h
if __name__=='__main__':
    from PIL import Image; h=main(); s=(h-h.min())/(h.max()-h.min()); tx,tz=grid(NX,NZ); L=np.where(tx>16,0,river(tx,tz)[1]); lx,ly=np.gradient(h); sh=np.clip(.6+ly*.8-lx*.8,0,1); im=np.stack([sh*(.4+.6*s)]*3,-1); w=(h<L)&((river(tx,tz)[0]<4)|(tx>16)); im[w]=im[w]*.5+np.array([.1,.3,.6])*.6; Image.fromarray((np.clip(im,0,1)*255).astype(np.uint8)).resize((1028,516)).save('D:/Users/jeiel/Temp/claude/s/880947798037/scratchpad/land.png')
