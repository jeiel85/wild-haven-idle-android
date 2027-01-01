uniform sampler2D tNoise; uniform float uShells; uniform float uWet; uniform float uGlow; uniform vec3 uTint; uniform int uCoat; uniform vec4 uEyeAt; uniform vec4 uLid; uniform vec3 uGaze; uniform float uBody;
in vec3 vNormal; in vec3 vRest; flat in vec3 vRestN; in vec4 vColor; in float vLayer; in float vFur;
// 그늘은 제 몸 바깥, 해 쪽으로 몸 크기만큼 나간 자리에서 잰다. 감싼 빛이 제 그림자에 칼로 잘리지 않고, 나무와 바위의 그늘은 그대로 남는다.
// 가장자리는 털 결(r)만큼 흩뜨린다.
float furShade(vec3 p,vec3 n,vec3 r){
  p+=uSun.xyz*uBody+(r-.5)*uBody*.02;
  vec4 s=uShadow*vec4(p+n*.035,1.); vec3 c=s.xyz*.5+.5; if(c.x<.01||c.y<.01||c.x>.99||c.y>.99||c.z>1.) return 1.;
  float z=c.z-.0016; vec2 e=vec2(2.6/2048.); float v=texture(tShadow,vec3(c.xy+e*vec2(-.7,-.35),z))+texture(tShadow,vec3(c.xy+e*vec2(.35,-.7),z))+texture(tShadow,vec3(c.xy+e*vec2(.7,.35),z))+texture(tShadow,vec3(c.xy+e*vec2(-.35,.7),z));
  return mix(1.,v*.25,uSun.w);
}
// 칸마다 하나씩 흩어 놓은 둥근 얼룩.
float spot(vec3 g,float r){ vec3 i=floor(g),f=fract(g)-.5; vec3 j=(.46-r)*vec3(sin(dot(i,vec3(5.1,3.7,2.9))),sin(dot(i,vec3(2.3,7.9,4.1))),sin(dot(i,vec3(6.7,1.9,8.3)))); return smoothstep(r,r-.10,length(f-j)); }
void main(){
  if(vColor.a<.4&&vColor.a>.2&&distance(uEye,vWorld)>uBody*5.) discard; // 수염은 가까이서만
  vec3 n=normalize(vNormal); vec3 v=normalize(uEye-vWorld); vec3 base=vColor.rgb*vColor.rgb; float mat=vColor.a;
  bool lid=false; float crease=0.;
  if(mat>.9&&uLid.w>.02){ // 눈꺼풀: 위에서 내려오고 아래에서 조금 올라와 눈알을 덮는다
    vec3 e=(vec3(abs(vRest.x),vRest.yz)-uEyeAt.xyz)/max(uEyeAt.w,1e-4); float bow=dot(e,normalize(vec3(uGaze.z,0.,-uGaze.x))); bow*=.34*bow; float top=mix(1.1,-.36,uLid.w)+bow; float low=mix(-1.3,-.36,uLid.w)+bow;
    lid=dot(e,e)<2.4&&(e.y>top||e.y<low); crease=lid?1.-smoothstep(.0,.16,min(abs(e.y-top),abs(e.y-low))):0.; if(lid) base=uLid.rgb*uLid.rgb*mix(1.,.16,crease);
  }
  if(mat>.9&&!lid){ // 눈: 짙은 눈동자와 하늘이 비친 점
    vec3 r=reflect(-v,n); float rim=pow(1.-max(dot(n,v),0.),3.);
    vec3 c=base*(uSky*.9+uSunColor*max(dot(n,uSun.xyz),0.)*.6)+uSky*rim*.35;
    c+=vec3(1.)*smoothstep(.90,.96,dot(r,normalize(vec3(-.35,.85,.45))))*(.55+.45*length(uSky))*1.3; finish(c,vWorld); return;
  }
  if(uCoat==1){ vec2 g=vec2(vRest.y*9.5,vRest.z*9.5); vec2 k=vec2(g.x+.5*floor(g.y),g.y); vec2 u=fract(k)-.5; float o=.13*sin(floor(k.x)*5.1+floor(k.y)*3.7); float w=smoothstep(.24,.17,length(vec2(u.x+o,u.y*.85-o)))*smoothstep(.70,.76,vRest.y)*smoothstep(.30,.2,vRest.z)*smoothstep(-.46,-.38,vRest.z)*smoothstep(.02,.05,abs(vRest.x)); base=mix(base,vec3(.90,.80,.64),w*.95); }
  else if(uCoat==2){ float w=mix(spot(vRest*vec3(21.,17.,20.),.27),spot(vRest*vec3(12.5,14.5,10.5),.31),smoothstep(.36,.42,vRest.y))*smoothstep(-.60,-.15,vRestN.y)*smoothstep(.31,.20,vRest.z); base=mix(base,vec3(.095,.050,.028),w*.84); }
  else if(uCoat==3&&vFur>.5){ vec3 g=vRest*vec3(260.,250.,240.)*.5; float w=sin(g.x)*sin(g.y)*sin(g.z); base=mix(vec3(.085,.05,.03),vec3(.78,.66,.48),smoothstep(.25,.95,vLayer+w*.3)); }
  float nosy=mat>.6?1.:0.; float strand=1.,tip=vLayer;
  vec3 a=abs(vRestN); vec2 uv=a.x>a.y&&a.x>a.z?vRest.zy:(a.y>a.z?vRest.xz:vRest.xy);
  vec4 t=texture(tNoise,uv*vec2(9.,9.)); float clump=texture(tNoise,uv*2.3).r;
  if(uShells>1.&&vLayer>0.){ strand=t.b*.82+clump*.25; if(uCoat==3&&vFur>.5) strand=texture(tNoise,uv*4.6).b*1.02; if(vFur<.015||strand<vLayer*(.92+.2*vLayer)) discard; }
  float root=uShells<=1.?.97:mix(.97,mix(.52,1.12,vLayer),smoothstep(.01,.16,vFur));
  base*=root*(.86+.28*t.g)*mix(1.,.62,uWet)*uTint;
  float d=dot(n,uSun.xyz); float s=furShade(vWorld,n,t.rgb); float lit=clamp(d*.72+.28,0.,1.)*s;
  float back=pow(clamp(dot(v,-uSun.xyz)*.6+.4,0.,1.),3.)*pow(1.-max(dot(n,v),0.),2.)*(.35+vLayer)*s;
  vec3 c=base*(uSunColor*lit+sky(n))+uSunColor*back*(base+.10)*1.15;
  c+=uSunColor*pow(max(dot(reflect(-v,n),uSun.xyz),0.),mix(14.,40.,max(uWet,nosy)))*(.03+.28*uWet+.30*nosy)*s+uSky*nosy*.22*smoothstep(.1,.9,n.y)*smoothstep(.5,.9,dot(reflect(-v,n),vec3(0.,1.,0.)));
  c+=vec3(1.,.82,.45)*uGlow*pow(1.-max(dot(n,v),0.),2.5);
  finish(c,vWorld);
}
