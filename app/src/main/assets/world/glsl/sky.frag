in vec2 vUv; out vec4 oColor;
uniform mat4 uUnview; uniform vec3 uZenith; uniform vec3 uHorizon; uniform sampler2D tNoise;
vec3 film(vec3 c){ c*=uAir.z; return clamp((c*(2.51*c+.03))/(c*(2.43*c+.59)+.14),0.,1.); }
float ridge(float a,float seed,float rough){ float h=0.,w=.5; float x=a*rough+seed; for(int i=0;i<5;i++){ h+=w*(1.-abs(wave(vec2(x,seed))*2.-1.)); x=x*2.03+1.7; w*=.47; } return h; }
void main(){
  vec4 a=uUnview*vec4(vUv*2.-1.,1.,1.); vec3 d=normalize(a.xyz/a.w-uEye);
  float s=max(dot(d,uSun.xyz),0.); float up=max(d.y,0.);
  vec3 c=mix(uHorizon,uZenith,1.-exp(-up*3.4));
  vec2 q=d.xz/(d.y+.16); float cl=texture(tNoise,q*.10+vec2(uTime*.0016,0.)).r*.65+texture(tNoise,q*.27+vec2(uTime*.003,.3)).r*.35;
  cl=smoothstep(.50,.80,cl)*smoothstep(.02,.22,d.y); c=mix(c,mix(uHorizon,uSunColor*.22+uSky*.55,.55)*1.12,cl*.62);
  c+=uHazeSun*(pow(s,7.)*.42+pow(s,60.)*.5)*(1.-uAir.w*.55)+vec3(1.)*smoothstep(.99935,.9996,s)*mix(1.6,.85,uAir.w);
  if(uAir.w>.05){ vec2 g=floor(q*95.); float h=hash(g); vec2 f=fract(q*95.)-.5; c+=vec3(.9,.95,1.)*step(.965,h)*smoothstep(.30,.0,length(f))*1.6*uAir.w*smoothstep(.04,.3,d.y)*(.6+.4*sin(uTime*2.+h*99.)); }
  // 뒤로 물러나며 옅어지는 산줄기
  float az=atan(d.x,-d.z); float par=uEye.x;
  for(int i=0;i<4;i++){ float k=float(i); float far=1.-k*.27; float h=.052+.048*far+ridge(az+par*(.0006+.0011*k),3.7+k*5.3,2.2+k*1.3)*(.105-.018*k)-.030*k-.012;
    float m=smoothstep(h+.0016,h-.0016,d.y); vec3 tone=mix(uHaze*mix(.58,.36,k/3.)*mix(vec3(.80,.92,1.08),vec3(.52,.86,.74),k/3.*(1.-uAir.w)),mix(uHaze*vec3(.82,.92,1.08),uHorizon,.35),far*.72); tone=mix(tone,uHazeSun*.85,pow(s,6.)*.5*far);
    tone=mix(mix(uHaze,uHazeSun,pow(s,5.)*.6),tone,smoothstep(h-.10,h-.01,d.y)*.75+.25); c=mix(c,tone,m); }
  c=mix(c,mix(uHaze,uHazeSun,pow(s,5.)),smoothstep(.02,-.02,d.y));
  oColor=vec4(pow(film(c),vec3(1./2.2)),mix(.50,.30,uAir.w));
}
