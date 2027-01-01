in vec4 vFlow; in vec4 vClip; in float vHigh; uniform sampler2D tMirror; uniform float uLevel; uniform float uHasMirror; uniform vec4 uRing[8];
float h(vec2 q){ return texture(tNoise,q).g; }
// 흐름을 따라 번진 결. 자리에서 가까운 점만 보므로 흐름이 굽어도 줄이 꺾이지 않는다.
float trail(vec2 p,vec2 d){ float a=h((p-d*2.)*.75)+h((p-d)*.75)+h(p*.75)+h((p+d)*.75)+h((p+d*2.)*.75); return clamp((a*.2-.5)*1.9+.5,0.,1.); }
void main(){
  vec3 v=uEye-vWorld; float dist=length(v); v/=dist; vec3 L=uSun.xyz;
  if(vFlow.w>0.){ // 폭포
    vec2 q=vec2((vWorld.x+31.95),vWorld.y); float a=texture(tNoise,vec2(q.x*.55,q.y*.05+uTime*.30)).g,b=texture(tNoise,vec2(q.x*1.5,q.y*.11+uTime*.52)).g,c=texture(tNoise,vec2(q.x*.2,q.y*.03+uTime*.2)).r;
    float f=smoothstep(.25,.85,a*.55+b*.45+c*.2+vFlow.w*.16); float e=smoothstep(1.,.72,abs(q.x)/mix(1.02,1.5,vFlow.w)+(b-.5)*.35);
    float s=shadowAt(vWorld,vec3(0.,0.,1.)); vec3 o=mix(vec3(.16,.30,.33),vec3(.93,.97,1.),f)*(uSunColor*.34*s+uSky*.95); finish(o,vWorld); oColor.a=e*mix(.55,.97,f); return;
  }
  float depth=vFlow.z; if(depth<-.05) discard;
  vec2 f=vFlow.xy; float sp=mix(.10,.62,smoothstep(20.,8.,vWorld.x)); sp=mix(sp,1.15,vHigh); vec2 q=vWorld.xz;
  // 흐름을 따라 미는 결 두 겹을 번갈아 섞는다.
  float t=uTime*.45,p0=fract(t),p1=fract(t+.5),k=abs(p0*2.-1.); vec2 a=q-f*sp*(p0-.5)*2.2,b=q-f*sp*(p1-.5)*2.2+7.3; float e=.045;
  vec2 g0=vec2(h(a*.24+vec2(e*.24,0.))-h(a*.24-vec2(e*.24,0.)),h(a*.24+vec2(0.,e*.24))-h(a*.24-vec2(0.,e*.24))),g1=vec2(h(b*.24+vec2(e*.24,0.))-h(b*.24-vec2(e*.24,0.)),h(b*.24+vec2(0.,e*.24))-h(b*.24-vec2(0.,e*.24)));
  vec2 g=mix(g0,g1,k)*mix(.30,1.15,smoothstep(.2,1.,sp)); g+=vec2(h(q*.07+uTime*.013)-.5,h(q*.07+.4-uTime*.011)-.5)*.10; vec3 wd=wind(vWorld); g+=vec2(sin(dot(q,vec2(5.,2.))-uTime*4.),cos(dot(q,vec2(2.,6.))-uTime*3.6))*.018*length(wd.xz);
  float ring=0.; for(int i=0;i<8;i++){ vec4 r=uRing[i]; if(r.w<=0.) continue; vec2 d=q-r.xy; float l=length(d)+.001; float w=exp(-pow((l-r.z)*5.,2.))*r.w; g+=d/l*w*cos((l-r.z)*26.)*.55; ring+=w; }
  vec3 n=normalize(vec3(-g.x,1.,-g.y)); float fres=.03+.97*pow(1.-max(dot(n,v),0.),5.);
  vec3 r=reflect(-v,n); r.y=abs(r.y); vec3 far=mix(uHaze*1.0,uSky*.95,smoothstep(0.,.55,r.y)); vec3 refl=far;
  if(uHasMirror>.5){ vec2 u=vClip.xy/vClip.w*.5+.5; vec3 m=texture(tMirror,u+n.xz*vec2(.055,.10)).rgb; m=m*m; float near=exp(-abs(vWorld.y-uLevel)*.9); refl=mix(far,m*1.25,near*.92); fres=max(fres,mix(.0,.38,near)); }
  float s=shadowAt(vWorld,vec3(0.,1.,0.)); float dd=max(depth,0.);
  vec3 body=mix(vec3(.13,.22,.15),vec3(.018,.085,.088),1.-exp(-dd*2.2)); body=mix(body,body*vec3(.8,1.15,1.25),uGrow[4]); body*=uSunColor*.34*mix(.5,1.,s)+uSky*.9;
  vec3 c=mix(body,refl,clamp(fres,0.,.94)); float glint=pow(max(dot(reflect(-L,n),v),0.),240.); c+=uSunColor*glint*s*2.2; c+=uSunColor*pow(max(dot(reflect(-L,normalize(vec3(-g.x*.6,1.,-g.y*.6))),v),0.),28.)*s*.10;
  // 여울과 물가의 거품
  vec2 fs=normalize(f+vec2(1e-4)); float calm=texture(tNoise,a*.55).g*(1.-k)+texture(tNoise,b*.55).g*k,st_=calm; if(sp>.25){ vec2 d=fs*.10; float s0=trail(a,d),s1=trail(b,d); st_=mix(s0,s1,k); } float fn=mix(calm,st_,smoothstep(.25,.6,sp)); float shore=smoothstep(.085,.0,dd+(fn-.5)*.06)*.6; float rapid=smoothstep(.62,.95,fn+(sp-.85)*.5)*smoothstep(.6,1.15,sp); float base=vHigh*exp(-dot(q-vec2(-31.7,-16.3),q-vec2(-31.7,-16.3))*.35)*(.5+fn);
  float foam=clamp(shore+rapid*.8+base+ring*.25,0.,1.); c=mix(c,vec3(.86,.92,.93)*(uSunColor*.30*s+uSky),foam*.82);
  finish(c,vWorld); float alpha=mix(.30,.95,1.-exp(-dd*3.4)); alpha=max(alpha,max(foam*.9,fres)); oColor.a=alpha*smoothstep(-.05,.03,depth);
}
