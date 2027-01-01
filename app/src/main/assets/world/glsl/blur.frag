precision highp float;
in vec2 vUv; out vec4 oColor; uniform sampler2D tColor; uniform vec2 uStep;
void main(){ vec4 s=vec4(0.); float w=0.; for(int i=-5;i<=5;i++){ float k=exp(-float(i*i)/11.); vec4 t=texture(tColor,vUv+uStep*float(i)); float m=k*(.12+t.a); s.rgb+=t.rgb*m; s.a+=t.a*k; w+=m; } oColor=vec4(s.rgb/w,s.a/5.71); }
