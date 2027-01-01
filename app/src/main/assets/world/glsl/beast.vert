layout(location=0) in vec3 aPos; layout(location=1) in vec4 aNormal; layout(location=2) in vec4 aColor;
layout(location=3) in uvec4 aBone; layout(location=4) in vec4 aWeight;
uniform vec4 uBone[120]; uniform float uShells; uniform float uFur; uniform float uWet; uniform vec4 uEyeAt; uniform vec4 uLid; uniform vec3 uGaze;
out vec3 vWorld; out vec3 vNormal; out vec3 vRest; flat out vec3 vRestN; out vec4 vColor; out float vLayer; out float vFur;
void main(){
  vec4 r0=vec4(0),r1=vec4(0),r2=vec4(0);
  for(int i=0;i<4;i++){ int b=int(aBone[i])*3; float w=aWeight[i]; r0+=uBone[b]*w; r1+=uBone[b+1]*w; r2+=uBone[b+2]*w; }
  vec3 at=aPos;
  if(uLid.w>0.&&aColor.a>.51&&aColor.a<.60){ // 눈꺼풀을 감는다: 테가 눈알을 타고 한 줄로 모인다
    vec3 e=(vec3(abs(aPos.x),aPos.yz)-uEyeAt.xyz)/max(uEyeAt.w,1e-4); float l=length(e),w=clamp((aColor.a-.52)/.06,0.,1.)*uLid.w;
    vec3 h=normalize(vec3(uGaze.z,0.,-uGaze.x)),u=cross(uGaze,h); float a=dot(e,h),y=l*(-.36+.34*a*a/(l*l));
    e=mix(e,h*a+u*y+uGaze*sqrt(max(l*l-a*a-y*y,.02)),w); e*=l*(1.+.34*w-.24*w*w)/max(length(e),1e-4); at=uEyeAt.xyz+e*uEyeAt.w; if(aPos.x<0.) at.x=-at.x;
  }
  if(uLid.w>0.&&aColor.a>.9){ vec3 c=vec3(aPos.x<0.?-uEyeAt.x:uEyeAt.x,uEyeAt.yz); at=c+(aPos-c)*(1.-.30*uLid.w+.06*uLid.w*uLid.w); } // 감긴 눈알은 눈꺼풀 뒤로 물러난다
  vec3 n=aNormal.xyz; vec4 q=vec4(at,1.);
  vec3 p=vec3(dot(r0,q),dot(r1,q),dot(r2,q)); vec3 wn=normalize(vec3(dot(r0.xyz,n),dot(r1.xyz,n),dot(r2.xyz,n)));
  float layer=uShells>1.?float(gl_InstanceID)/(uShells-1.):0.; float fur=max(aNormal.w,0.)*uFur*(1.-.55*uWet);
  // 털은 몸을 따라 뒤로 누우며 자란다.
  vec3 c=vec3(0.,-.32,-1.); c-=n*dot(c,n); vec3 wc=vec3(dot(r0.xyz,c),dot(r1.xyz,c),dot(r2.xyz,c));
  float s=length(vec3(r0.x,r1.x,r2.x)); wc/=max(s,1e-4);
  p+=(wn*(.72-.3*uWet)+wc*layer*(.95+uWet)+wind(p)*.10*layer*layer)*fur*layer;
  vWorld=p; vNormal=wn; vRest=aPos; vRestN=n; vColor=aColor; vLayer=layer; vFur=aNormal.w;
  gl_Position=uView*vec4(p,1.);
}
