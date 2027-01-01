uniform sampler2DShadow tShadow;
in vec3 vWorld;
out vec4 oColor;

float shadowAt(vec3 p,vec3 n){
  vec4 s=uShadow*vec4(p+n*.035,1.); vec3 c=s.xyz*.5+.5;
  if(c.x<.01||c.y<.01||c.x>.99||c.y>.99||c.z>1.) return 1.;
  float z=c.z-.0016; vec2 e=vec2(1./2048.); float v=0.;
  v+=texture(tShadow,vec3(c.xy+e*vec2(-.7,-.35),z)); v+=texture(tShadow,vec3(c.xy+e*vec2(.35,-.7),z));
  v+=texture(tShadow,vec3(c.xy+e*vec2(.7,.35),z)); v+=texture(tShadow,vec3(c.xy+e*vec2(-.35,.7),z));
  return mix(1.,v*.25,uSun.w);
}
// 공기: 멀수록, 낮을수록 짙고 해 쪽으로는 따뜻하다.
vec3 air(vec3 c,vec3 p){
  vec3 d=p-uEye; float l=length(d); d/=l;
  float f=1.-exp(-max(l-12.,0.)*uAir.x*.40);
  float low=exp(-max(p.y-.1-clamp(-p.x*.05,0.,4.),0.)*.55)*uAir.y*.34*smoothstep(16.,46.,l); f=1.-(1.-f)*(1.-clamp(low,0.,.85));
  float n=wave(p.xz*.12+vec2(uTime*.05,uTime*.02))*.6+wave(p.xz*.31-vec2(uTime*.07,0.))*.4;
  float m=uMist.x*smoothstep(22.,16.,abs(p.x))+uMist.y*smoothstep(17.,23.,p.x)+uMist.z*smoothstep(-17.,-23.,p.x);
  f=1.-(1.-f)*(1.-clamp(m*(.72+.5*n),0.,.985));
  float s=pow(max(dot(d,uSun.xyz),0.),5.);
  return mix(c,mix(uHaze,uHazeSun,s),clamp(f,0.,1.));
}
vec3 film(vec3 c){ c*=uAir.z; return clamp((c*(2.51*c+.03))/(c*(2.43*c+.59)+.14),0.,1.); }
// 알파에는 눈에서 떨어진 거리를 남겨 두었다가 초점 흐림에 쓴다.
void finish(vec3 c,vec3 p){ c=film(air(c,p)); oColor=vec4(pow(c,vec3(1./2.2)),clamp(distance(p,uEye)/64.,0.,1.)); }
vec3 sky(vec3 n){ return mix(uGround,uSky,n.y*.5+.5); }
