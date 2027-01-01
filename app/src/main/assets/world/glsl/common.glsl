precision highp float;
precision highp sampler2DShadow;
uniform mat4 uView;       // 세계 → 화면
uniform vec3 uEye;
uniform vec4 uSun;        // 해(또는 달) 쪽 방향, w = 그림자 세기
uniform vec3 uSunColor;
uniform vec3 uSky;        // 위에서 오는 빛
uniform vec3 uGround;     // 땅에서 되비친 빛
uniform vec3 uHaze;       // 먼 공기의 빛깔
uniform vec3 uHazeSun;    // 해 쪽 공기의 빛깔
uniform vec4 uAir;        // x = 짙기, y = 낮은 안개, z = 노출, w = 밤(0..1)
uniform float uTime;
uniform vec4 uGust[4];    // x, z, 반지름, 세기
uniform mat4 uShadow;
uniform vec4 uMist;       // 숲·습지·산이 안개에 덮인 정도, w = 비

float hash(vec2 p){ vec3 q=fract(vec3(p.xyx)*.1031); q+=dot(q,q.yzx+33.33); return fract((q.x+q.y)*q.z); }
float wave(vec2 p){ vec2 i=floor(p),f=fract(p); f=f*f*(3.-2.*f); return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+vec2(1,1)),f.x),f.y); }

// 바람: 골짜기를 훑고 지나가는 결과, 손끝에서 퍼지는 돌풍의 고리.
vec3 wind(vec3 p){
  float t=uTime; float a=sin(p.x*.35+p.z*.21-t*1.35)*.5+.5; a*=a;
  float b=sin(p.x*1.7-t*3.1+p.z*1.1)*.35+sin(p.z*2.3+t*2.6)*.2;
  vec2 w=vec2(.9,.25)*(a*.9+.12+b*.35);
  for(int i=0;i<4;i++){ vec2 d=p.xz-uGust[i].xy; float l=length(d)+.001; float r=(l-uGust[i].z)/.9; w+=d/l*exp(-r*r)*uGust[i].w; }
  return vec3(w.x,-dot(w,w)*.16,w.y);
}
