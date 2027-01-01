in vec2 vUv; in vec4 vTone; in float vDist; flat in int vKind; out vec4 oColor;
void main(){
  float r=length(vUv),a; vec3 c=vTone.rgb;
  if(vKind==2){ // 가운데 씨앗과 방사형 솜털, 둘레의 은은한 빛
    vec2 o=vUv-vec2(0.,.10); float q=length(o),t=atan(o.y,o.x); float hair=smoothstep(.72,1.,abs(cos(t*7.+.3)))*smoothstep(.44,.30,q)*smoothstep(.02,.10,q); float tip=smoothstep(.045,.0,abs(q-.40))*smoothstep(.86,1.,abs(cos(t*7.+.3))); float stem=smoothstep(.022,.0,abs(vUv.x))*step(vUv.y,.1)*step(-.42,vUv.y); float seed=smoothstep(.075,.03,length((vUv-vec2(0.,-.42))*vec2(1.5,.8))); float glow=pow(max(0.,1.-r),2.2);
    a=clamp(hair*.55+tip*.9+stem*.6+seed+glow*.62,0.,1.); c=mix(c,vec3(1.),clamp(hair*.6+tip+glow*glow*1.3,0.,1.)*.8); c=mix(c,vec3(.62,.38,.16),seed*.7);
  } else if(vKind==3){ vec2 q=vec2(abs(vUv.x),vUv.y); float up=length((q-vec2(.50,.34))*vec2(1.05,1.25)),lo=length((q-vec2(.36,-.40))*vec2(1.5,1.5)); float m=min(up-.50,lo-.46); a=smoothstep(.04,-.02,m); c*=mix(.35,1.,smoothstep(.0,-.13,m)); if(q.x<.07&&abs(vUv.y)<.5){ a=1.; c=vec3(.10,.07,.05); } c*=uSky*.55+uSunColor*.22; if(a<.05) discard; }
  else if(vKind==5) a=pow(max(0.,1.-abs(vUv.x)),1.6)*smoothstep(-1.,-.55,vUv.y)*smoothstep(1.,.1,vUv.y);
  else a=vKind==0?smoothstep(1.,.2,r):pow(max(0.,1.-r),vKind==1?3.2:1.4)+(vKind==1?smoothstep(.16,.05,r):0.);
  oColor=vec4(pow(clamp(c,0.,1.),vec3(.4545)),clamp(a*vTone.a,0.,1.));
}
