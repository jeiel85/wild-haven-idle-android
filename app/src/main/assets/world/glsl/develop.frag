precision highp float;
in vec2 vUv; out vec4 oColor; uniform sampler2D tColor; uniform sampler2D tSoft; uniform sampler2D tGlow; uniform vec4 uFocus; uniform vec4 uGrade; uniform vec2 uStep;
float blurOf(float a){ float d=a*64.; return clamp(max((uFocus.x*.66-uFocus.y*.5-d)/uFocus.x*2.2,(d-uFocus.x-uFocus.y)/uFocus.z),0.,1.); }
void main(){
  vec4 c=texture(tColor,vUv); vec4 s=texture(tSoft,vUv); float b=max(blurOf(c.a),s.a*.92); b=smoothstep(.06,.62,b)*uFocus.w;
  vec3 o=mix(c.rgb,s.rgb,b); vec3 g=texture(tGlow,vUv).rgb; o=1.-(1.-o)*(1.-g*uGrade.x);
  float l=dot(o,vec3(.3,.59,.11)); o=mix(vec3(l),o,uGrade.y); o=mix(o,o*o*(3.-2.*o),uGrade.z);
  vec2 q=vUv-.5; o*=1.-dot(q,q)*uGrade.w; oColor=vec4(o,1.);
}
