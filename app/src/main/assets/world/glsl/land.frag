in vec3 vNormal; in float vOpen;
void main(){
  CLIP
  vec2 q=vWorld.xz; vec4 m=texture(tMask,maskUv(q)); vec4 n=texture(tNoise,q*.045); vec4 n2=texture(tNoise,q*.31); vec4 n3=texture(tNoise,q*1.35);
  vec3 N=normalize(vNormal); float live; vec3 c=turf(q,m,n,n2,live);
  // 잔결로 법선을 흔든다.
  float e=.03; float hx=texture(tNoise,(q+vec2(e,0.))*.9).g-texture(tNoise,(q-vec2(e,0.))*.9).g,hz=texture(tNoise,(q+vec2(0.,e))*.9).g-texture(tNoise,(q-vec2(0.,e))*.9).g;
  float rough=mix(.55,.30,live); N=normalize(N-vec3(hx,0.,hz)*rough*.8);
  // 낙엽이 깔린 나무 밑, 길, 바위, 젖은 흙
  float trail=m.b*smoothstep(.15,.7,m.b+(n2.g-.5)*.5); c=mix(c,mix(vec3(.36,.27,.165),vec3(.50,.40,.265),n2.r)*(.85+.3*n3.g),trail*.88);
  float rk=smoothstep(.35,.72,m.r+(n2.r-.5)*.35); vec3 av=abs(vNormal); vec2 ru=vec2(av.x>av.z?vWorld.z:vWorld.x,vWorld.y);
  float strata=texture(tNoise,vec2(ru.x*.06,ru.y*.42)).r,grain=texture(tNoise,ru*.5).g,crack=texture(tNoise,ru*vec2(.22,.34)).a;
  vec3 stone=mix(vec3(.215,.195,.170),vec3(.46,.415,.355),strata*.65+grain*.35)*mix(.55,1.,smoothstep(.0,.20,crack)); stone=mix(stone,vec3(.15,.21,.07),smoothstep(.45,.9,N.y+(grain-.5)*.5)*live*.85);
  N=normalize(mix(N,N+vec3((grain-.5)*.6,0.,(strata-.5)*.5),rk)); c=mix(c,stone,rk);
  float lv=drought(q.x); float wet=smoothstep(.15,.85,m.g); c=mix(c,c*vec3(.50,.47,.42)+vec3(.012,.012,.008),wet*(1.-rk*.5)); c=mix(c,mix(vec3(.17,.135,.085),vec3(.30,.245,.160),n2.g),smoothstep(.86,1.,m.g)*.6);
  float ao=vOpen; for(int i=0;i<16;i++){ vec2 d=q-uBody[i].xy; float r=uBody[i].z; if(r>0.) ao*=1.-uBody[i].w*exp(-dot(d,d)/(r*r)); }
  float s=shadowAt(vWorld,N); float d=max(dot(N,uSun.xyz),0.); vec3 v=normalize(uEye-vWorld);
  vec3 o=c*(uSunColor*d*s+sky(N)*ao*mix(1.,.82,live)); float sp=pow(max(dot(reflect(-v,N),uSun.xyz),0.),22.); o+=uSunColor*sp*s*(.05+.5*wet)*.35;
  finish(o,vWorld);
}
