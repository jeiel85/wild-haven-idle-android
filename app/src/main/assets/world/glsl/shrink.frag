precision highp float;
in vec2 vUv; out vec4 oColor; uniform sampler2D tColor; uniform vec2 uStep; uniform vec4 uFocus;
// 네 점을 모아 줄인다. 알파에는 흐려질 정도를 적는다.
float blurOf(float a){ float d=a*64.; return clamp(max((uFocus.x*.66-uFocus.y*.5-d)/uFocus.x*2.2,(d-uFocus.x-uFocus.y)/uFocus.z),0.,1.); }
void main(){ vec4 s=vec4(0.); float w=0.;
  for(int i=0;i<4;i++){ vec2 o=vec2(float(i&1)*2.-1.,float(i>>1)*2.-1.); vec4 t=texture(tColor,vUv+o*uStep); float b=blurOf(t.a); float k=.25+b; s+=vec4(t.rgb*k,b); w+=k; }
  oColor=vec4(s.rgb/w,s.a*.25); }
