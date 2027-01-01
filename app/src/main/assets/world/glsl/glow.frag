precision highp float;
in vec2 vUv; out vec4 oColor; uniform sampler2D tColor; uniform vec2 uStep; uniform float uFirst;
void main(){ vec3 s=vec3(0.); float w=0.; for(int i=-6;i<=6;i++){ float k=exp(-float(i*i)/16.); vec3 t=texture(tColor,vUv+uStep*float(i)).rgb; if(uFirst>.5){ float l=max(t.r,max(t.g,t.b)); t*=smoothstep(.70,1.,l); } s+=t*k; w+=k; } oColor=vec4(s/w,1.); }
