layout(location=0) in vec3 aPos; layout(location=1) in vec4 aNormal; layout(location=2) in vec4 aColor;
layout(location=3) in vec3 aSpot; layout(location=4) in vec4 aLook; layout(location=5) in vec2 aKind; // 방향, 크기, 문턱, 빛깔 / 채널, 기울기
uniform highp vec4 uClear; uniform highp float uTall;
out vec3 vWorld; out vec3 vNormal; out vec4 vColor; out vec2 vTip; out float vLife; out vec3 vUv;
void main(){
  vec3 o=aSpot/400.; int ch=int(aKind.x+.5); bool gone=ch>127; float g=uGrow[gone?ch-128:ch]; float t=aLook.z;
  float k=t<.002&&!gone?1.:smoothstep(t,t+.07,g); if(gone) k=1.-smoothstep(t,t+.16,g);
  float size=aLook.y*2.55*k;
  if(uClear.w>0.){ vec2 ab=uClear.xy-uEye.xz; float q=dot(o.xz-uEye.xz,ab)/dot(ab,ab); float l=length(o.xz-uEye.xz-ab*q); float cut=clamp(uClear.z*.55/max(.05,uTall*aLook.y*2.55),0.,1.); cut*=step(.16,cut); size*=mix(1.,cut,smoothstep(uClear.z*2.1+uTall*.22,uClear.z*1.1+uTall*.16,l)*smoothstep(1.06,.93,q)*smoothstep(-.05,.02,q)*uClear.w); } float yaw=aLook.x*6.2832; float cs=cos(yaw),sn=sin(yaw);
  vec3 p=aPos*size; vec3 n=aNormal.xyz; p=vec3(p.x*cs+p.z*sn,p.y,-p.x*sn+p.z*cs); n=vec3(n.x*cs+n.z*sn,n.y,-n.x*sn+n.z*cs);
  float sw=max(aNormal.w,0.)*1.3; vec3 b=o+p; vec3 w=wind(o+p*.35+vec3(yaw*.13,0.,0.));
#ifdef GRASS
  // 가까이 선 동물의 몸에 밀려 풀이 눕는다.
  vec2 push=vec2(0.); for(int i=0;i<16;i++){ float r=uBody[i].z; if(r<=0.) continue; vec2 d=o.xz-uBody[i].xy; float l=length(d)+.01; push+=d/l*exp(-l*l/(r*r*.8))*1.6; }
  w.xz+=push; w.y-=dot(push,push)*.5; b+=w*sw*p.y*.62;
#else
  b+=w*sw*(.10+.16*min(p.y,2.5)); 
  if(aColor.a>.4) b+=vec3(sin(uTime*2.7+dot(p,vec3(9.,7.,5.))),cos(uTime*3.1+dot(p,vec3(5.,9.,7.))),0.)*.007*(1.+2.*length(w.xz));
#endif
  int id=gl_VertexID&3; vUv=vec3(float(id&1),1.-float(id>>1),aColor.a>.56&&aColor.a<.66?1.:0.);
  vWorld=b; vNormal=n; vTip=vec2(p.y,aLook.w); vLife=lifeAt(o.x); vColor=vec4(aColor.rgb*aColor.rgb,aColor.a); vColor.rgb*=.86+.28*aLook.w; if(aColor.a>.4&&aColor.a<.66) vColor.rgb*=mix(vec3(.86,1.,1.06),vec3(1.14,1.02,.86),fract(aLook.w*7.3));
#ifdef GRASS
  vec4 m=textureLod(tMask,maskUv(o.xz),0.); float live; vec3 tone=turf(o.xz,m,textureLod(tNoise,o.xz*.045,0.),textureLod(tNoise,o.xz*.31,0.),live);
  float h=clamp(aPos.y/.25,0.,1.); vColor.rgb=mix(tone*.62,mix(tone*1.22,vColor.rgb*(.75+.5*tone/max(.05,dot(tone,vec3(.33)))),.55),smoothstep(0.,1.,h)); vTip.x=h;
#endif
  gl_Position=k<=.001?vec4(2.,2.,2.,1.):uView*vec4(b,1.);
}
