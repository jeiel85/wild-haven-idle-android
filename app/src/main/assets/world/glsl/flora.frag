in vec3 vNormal; in vec4 vColor; in vec2 vTip; in float vLife; in vec3 vUv; uniform sampler2D tLeaf;
void main(){
  CLIP
  vec3 n=normalize(vNormal); vec3 v=normalize(uEye-vWorld); vec3 c=vColor.rgb; float a=vColor.a;
#ifndef GRASS
  if(vUv.z>.5){ vec4 t=texture(tLeaf,vUv.xy,-.5); if(t.r<.45) discard; c*=.42+.86*t.g; }
  if(!gl_FrontFacing&&a<.4) n=-n;
  if(a>.9){ vec3 day=vec3(.10,.13,.14)*.6+uSky*(.10+.35*pow(1.-max(dot(n,v),0.),3.)); finish(mix(day,c*c*2.6*vec3(1.2,.92,.55)*(.9+.1*sin(uTime*1.7)),smoothstep(.05,.75,uAir.w)),vWorld); return; }
  if(a<.1){ vec3 w=vWorld; float g=texture(tNoise,vec2((w.x+w.z)*.9,w.y*.13)).g,h=texture(tNoise,vec2((w.x-w.z)*2.1,w.y*.3)).b; c*=.62+.52*g+.22*h; }
  if(a>.2&&a<.3){ float g=texture(tNoise,vWorld.xz*.55+vWorld.y*.2).g; c*=.72+.5*g; c=mix(c,vec3(.13,.20,.055)*(.7+.6*g),smoothstep(.35,.8,n.y+(g-.5)*.7)*smoothstep(.1,.6,vLife)*.85); }
#endif
  float s=shadowAt(vWorld,n); vec3 L=uSun.xyz; float d=dot(n,L);
  vec3 o;
  if(a>.4){ // 잎과 꽃잎: 해를 등지면 속까지 비친다.
    float through=pow(clamp(dot(-v,L)*.5+.5,0.,1.),2.5); float wrap=clamp(d*.6+.4,0.,1.);
    o=c*(uSunColor*(wrap*.80+through*vec3(.58,.66,.42))*s+sky(n)*1.02); 
#ifdef GRASS
    o*=mix(.62,1.0,vTip.x)*vec3(.92,1.,1.04); o+=uSunColor*c*pow(through,3.)*vTip.x*s*.55;
#endif
    if(a>.7) o=mix(o,c*(uSunColor*.55*s+uSky*1.1+uSunColor*through*.6*s),.45);
  } else { o=c*(uSunColor*max(d,0.)*s+sky(n)); o+=uSunColor*pow(1.-max(dot(n,v),0.),3.)*max(dot(-v,L),0.)*s*.20; }
  finish(o,vWorld);
}
