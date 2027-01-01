"""0.8.0 규칙 그대로의 시간 흐름. 값은 Haven.kt, BalanceCalculator.kt, AnimalDefinitions.kt에서 옮겼다."""
import math, sys
MS=[10,25,50,75,100,150,200,250,300]; G=1.19
FAC=[('shrub',0,40,.5),('path',0,900,5),('clinic',0,18e3,40),('reed',1,2e6,450),('waterway',1,32e6,3200),('hide',1,520e6,22e3),('azalea',2,64e9,260e3),('cascade',2,960e9,1.8e6),('ridge',2,14e12,12e6)]
HAB=[(0,0),(1e6,5),(24e9,10)]
AN=dict(rabbit=(.2,50),fox=(.5,80),deer=(1.2,150),owl=(1.8,150),lynx=(3.5,400))
TR=[('hedgehog',0,2,20,2,120),('squirrel',0,3,60,6,360),('raccoondog',0,4,100,600,1e4),('mandarin',1,4,125,1e4,3e5),('otter',1,5,150,1e5,3e6),('kingfisher',1,6,190,4e5,1e7),('heron',1,6,225,2e6,5e7),('waterdeer',1,7,170,8e6,2e8),('crane',1,8,210,3e7,7e8),('marten',2,8,210,7e7,2e9),('goral',2,9,250,2e8,5e9),('bear',2,10,220,5e8,1e10)]
for t in TR: AN[t[0]]=(t[4],t[5])
mile=lambda l:sum(l>=m for m in MS)
class S:
    def __init__(s): s.lv={f[0]:0 for f in FAC}; s.sl=1; s.an={'rabbit':1}; s.back=set(); s.hab={0}; s.p=0.; s.tr={}; s.exp=None; s.fac=0
    def prod(s):
        b=s.sl+sum(AN[a][0]*n**1.15 for a,n in s.an.items()); f=sum(x[3]*s.lv[x[0]]*2**mile(s.lv[x[0]]) for x in FAC)
        return (b+f)*(1+.02*len(s.an))*(1+.02*sum(n-1 for n in s.an.values()))*1.12**len(s.back)
def play(awake, hours, light_every=2., chain=1.5):
    """awake(t)->손에 들고 있는가. 들고 있으면 빛을 모으고 살 수 있는 것 가운데 가장 이득인 것을 산다."""
    s=S(); out=[]; acts=[]; pr=s.prod(); off=0
    def note(x): out.append((t,x,pr))
    for t in range(1,int(hours*3600)):
        on=awake(t)
        if on: s.p+=pr+max(2,pr*1.5)*chain/light_every; off=0
        else:
            off+=1
            if off<=8*3600: s.p+=pr
            continue
        d=False
        for a,c in (('fox',s.p>=300),('owl',pr>=5),('deer',s.an['rabbit']>=5),('lynx',len(s.an)>=4)):
            if a not in s.an and c: s.an[a]=1; d=True; note('+'+a)
        if s.exp and t>=s.exp[1]:
            x=s.exp[0]; s.tr[x[0]]=s.tr.get(x[0],0)+s.exp[2]; s.exp=None; acts.append((t,'trace'))
            if s.tr[x[0]]>=x[2]: s.an[x[0]]=1; d=True; note('+'+x[0])
        if not s.exp:
            for h in s.hab:
                x=next((y for y in TR if y[1]==h and y[0] not in s.an),None)
                if x: s.exp=(x,t+x[3]*2.4,3); acts.append((t,'explore')); break
        for h,(c,n) in enumerate(HAB):
            if h not in s.hab and s.p>=c and len(s.an)>=n: s.hab.add(h); s.p-=c; note('서식지 %d'%h)
        for _ in range(60):
            tot=sum(x[3]*s.lv[x[0]]*2**mile(s.lv[x[0]]) for x in FAC)+s.sl+sum(AN[a][0]*n**1.15 for a,n in s.an.items()); best=None
            for x in FAC:
                if x[1] in s.hab:
                    l=s.lv[x[0]]; c=x[2]*G**l; g=(x[3]*(l+1)*2**mile(l+1)-x[3]*l*2**mile(l))*pr/tot
                    if not best or c/g<best[0]: best=(c/g,c,x[0],0)
            for a,n in s.an.items():
                if n<20:
                    c=AN[a][1]*1.42**(n-1)
                    if c/(pr*.02)<best[0]: best=(c/(pr*.02),c,a,1)
            if best[1]>s.p: break
            s.p-=best[1]; acts.append((t,best[2]))
            if best[3]:
                s.an[best[2]]+=1
                if s.an[best[2]]==20: s.back.add(best[2]); note('돌려보냄 '+best[2])
            else: s.lv[best[2]]+=1
            pr=s.prod()
        if d: pr=s.prod()
    return s,out,acts,pr
def show(name,awake,hours):
    s,out,acts,pr=play(awake,hours)
    held=[t for t in range(1,int(hours*3600)) if awake(t)]
    # 손에 들고 있던 시간만 세어 본다.
    idx={t:i for i,t in enumerate(held)}
    print(f'\n== {name}: 손에 든 시간 {len(held)/60:.0f}분, 동물 {len(s.an)}, 돌아감 {len(s.back)}, 초당 {pr:.3g}')
    last=0
    for t,x,p in out:
        i=idx.get(t,0); print(f'  {t/3600:6.2f}시간 (손 {i/60:6.1f}분, +{(i-last)/60:5.1f}) {x}'); last=i
    print(f'  마지막 소식 뒤 손에 든 시간 {(len(held)-last)/60:.0f}분')
    for a in range(0,len(held),max(600,len(held)//12)):
        lo,hi=held[a],held[min(len(held)-1,a+max(600,len(held)//12)-1)]; w=max(600,len(held)//12)
        buys=sum(1 for t,k in acts if lo<=t<=hi and k not in('trace','explore')); kinds=len({k for t,k in acts if lo<=t<=hi})
        news=sum(1 for t,x,p in out if lo<=t<=hi)
        print(f'   손 {a/60:5.0f}분부터: 사기 {buys/w*60:5.1f}번/분, 고른 것 {kinds:2d}가지, 소식 {news}')
if __name__=='__main__':
    show('쉬지 않고',lambda t:True,6)
    def casual(t):
        h=t%86400
        return any(a<=h<a+300 for a in (0,4*3600,9*3600,14*3600))
    show('하루 네 번 5분',casual,24*7)
