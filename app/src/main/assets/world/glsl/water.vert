layout(location=0) in vec3 aPos; layout(location=1) in vec4 aFlow; // 흐르는 쪽, 깊이, 폭포
out vec3 vWorld; out vec4 vFlow; out vec4 vClip; out float vHigh;
void main(){ vec3 p=aPos; float dr=drought(p.x); if(aFlow.w<=0.) p.y-=dr; float full=1.-dr/.42; if(aFlow.w>0.){ p.x=(p.x+31.95)*mix(.30,1.,uGrow[7]*.6+full*.4)-31.95; p.x+=sin(p.y*2.-uTime*3.)*.03; }
  vWorld=p; vFlow=vec4(aFlow.xy,aFlow.z-dr,aFlow.w); vHigh=smoothstep(-12.,-17.,p.x); gl_Position=uView*vec4(p,1.); vClip=gl_Position; }
