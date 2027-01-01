uniform int uKind; uniform int uGold; uniform vec3 uLook; uniform vec3 uRight; uniform vec3 uUp; uniform vec4 uSpot[32]; uniform float uAmount; uniform float uSpan;
out vec2 vUv; out vec4 vTone; out float vDist; flat out int vKind;
float h1(float n){ return fract(sin(n*127.1)*43758.5453); }
void main(){
  float id=float(gl_InstanceID); vec2 q=vec2(float(gl_VertexID&1),float(gl_VertexID>>1))*2.-1.; vUv=q; vKind=uKind; vec3 p; float s=.02; vec3 rt=uRight,up=uUp; vTone=vec4(1.);
  vec3 a=vec3(h1(id+.1),h1(id+7.3),h1(id+13.7));
  if(uKind==0){ // 꽃가루
    vec3 b=(a-.5)*vec3(uSpan*1.5,5.5,uSpan*1.7); b+=vec3(uTime*.22+sin(uTime*.5+id)*.5,sin(uTime*.33+id*2.)*.5,cos(uTime*.4+id*1.3)*.5); vec3 o=vec3(uSpan*1.5,5.5,uSpan*1.7); b=mod(b-uLook*vec3(1.,0.,1.)+o*.5,o)-o*.5; p=uLook+b+vec3(0.,1.7,0.);
    s=.016+.018*a.x; vTone=vec4(mix(uSunColor*.30,vec3(1.),.3),(.25+.55*a.y)*(1.-uAir.w)*(.55+.45*sin(uTime*1.4+id)));
  } else if(uKind==1){ // 반딧불이
    vec3 o=vec3(uSpan*1.4,2.6,uSpan*1.5); vec3 b=(a-.5)*o+vec3(sin(uTime*.37+id*3.1),sin(uTime*.9+id)*.35,cos(uTime*.31+id*1.7))*1.3; b=mod(b-uLook*vec3(1.,0.,1.)+o*.5,o)-o*.5; p=uLook+b+vec3(0.,1.0,0.); float k=pow(max(0.,sin(uTime*(.8+a.x)+id*5.)),3.);
    s=.17; vTone=vec4(vec3(.75,1.,.30)*1.3,k*uAir.w*uAmount);
  } else if(uKind==2){ // 거두는 빛: 솜털 씨앗
    vec4 t=uSpot[gl_InstanceID]; p=t.xyz; s=(.30+.05*sin(id*2.7))*t.w; float tw=sin(uTime*1.3+id*2.)*.22; rt=uRight*cos(tw)+uUp*sin(tw); up=uUp*cos(tw)-uRight*sin(tw); vTone=vec4(mix(vec3(1.,.93,.72),vec3(.90,1.,.72),uAir.w),1.); if(((uGold>>gl_InstanceID)&1)==1) vTone=vec4(1.,.66,.10,1.);
  } else if(uKind==3){ // 나비
    vec4 t=uSpot[gl_InstanceID]; p=t.xyz; float f=sin(uTime*13.+id*3.)*1.1; float side=q.x<0.?-1.:1.; vec3 d=normalize(vec3(sin(t.w),0.,cos(t.w))),r=vec3(d.z,0.,-d.x); rt=r*cos(f*.9)+vec3(0.,1.,0.)*abs(sin(f*.9)+.2); up=d; s=.13; p+=rt*side*0.; if(side<0.) rt=vec3(-r.x*-1.,0.,-r.z*-1.)*cos(f*.9)+vec3(0.,-1.,0.)*abs(sin(f*.9)+.2);
    vTone=vec4(mix(vec3(1.,.74,.16),mix(vec3(.55,.76,1.),vec3(1.,.97,.9),step(.5,a.y)),step(.5,id)),1.);
  } else if(uKind==4){ // 물보라
    float l=fract(uTime*(.16+.1*a.x)+a.y); p=vec3(-31.7+(a.x-.5)*3.2,4.5+l*2.1,-16.4+(a.z-.5)*1.6+l*1.2); s=.45+1.1*l; vTone=vec4(mix(uSky*.75,uSunColor*.28,.35)+.10,.17*(1.-l)*smoothstep(0.,.2,l)*uAmount);
  } else { // 햇살 줄기
    vec2 c=vec2((id-4.5)*uSpan*.17+(a.x-.5)*2.,-3.5-a.y*6.); vec3 b=vec3(floor(uLook.x/3.)*3.+c.x,0.,uLook.z+c.y); vec3 L=normalize(uSun.xyz); float len=11.; p=b+vec3(0.,uLook.y-1.,0.)+L*len*(q.y*.5+.5); rt=normalize(cross(L,uEye-p)); up=vec3(0.); s=.35+.8*a.z; q.y=0.; vTone=vec4(uSunColor*.16,(.10+.10*sin(uTime*.25+id*2.))*uAmount);
  }
  p+=(rt*q.x+up*q.y)*s; vec4 k=uView*vec4(p,1.); vDist=distance(p,uEye); gl_Position=k; if(vTone.a<=.003) gl_Position=vec4(2.,2.,2.,1.);
}
