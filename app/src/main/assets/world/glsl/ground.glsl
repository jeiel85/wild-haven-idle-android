uniform sampler2D tMask; uniform sampler2D tNoise; uniform float uGrow[12]; uniform vec4 uBody[16];
const vec2 LAND0=vec2(-44.,-30.),LAND1=vec2(88.,44.);
vec2 maskUv(vec2 q){ return (q-LAND0)/LAND1; }
vec3 region(float x){ float w=smoothstep(13.,18.,x),m=smoothstep(-12.,-17.,x); return vec3(1.-w-m,w,m); }
float lifeAt(float x){ return dot(region(x),vec3(uGrow[9],uGrow[10],uGrow[11])); }
float drought(float x){ return .42*(1.-smoothstep(0.,.55,lifeAt(x)))*(1.-.25*smoothstep(-12.,-17.,x)); }
// 되살아난 땅과 마른 땅의 빛깔. 풀의 밑동도 같은 셈을 써서 땅에 녹아든다.
vec3 turf(vec2 q,vec4 m,vec4 n,vec4 n2,out float live){
  vec3 r=region(q.x); float g=dot(r,vec3(uGrow[9],uGrow[10],uGrow[11]));
  live=smoothstep(m.a*.85-.03,m.a*.85+.13,g+(n.g-.5)*.10);
  vec3 dry=mix(vec3(.118,.088,.060),vec3(.205,.160,.108),n.r)*(.82+.36*n2.g); dry*=mix(1.,.72,smoothstep(.20,.0,n2.a)*.9); dry=mix(dry,vec3(.175,.160,.085),smoothstep(.5,.85,n.g)*.5);
  vec3 f=mix(vec3(.105,.205,.040),vec3(.190,.315,.075),smoothstep(.25,.8,n.r)); f=mix(f,vec3(.255,.335,.10),smoothstep(.62,.95,n.g)*.5);
  vec3 w=mix(vec3(.095,.170,.050),vec3(.215,.290,.075),smoothstep(.25,.8,n.r)); vec3 h=mix(vec3(.130,.200,.070),vec3(.235,.300,.115),smoothstep(.2,.8,n.r));
  vec3 lush=(f*r.x+w*r.y+h*r.z)*(.85+.3*n2.g);
  return mix(dry,lush,live);
}
