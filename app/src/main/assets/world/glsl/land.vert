layout(location=0) in vec3 aPos; layout(location=1) in vec4 aNormal;
out vec3 vWorld; out vec3 vNormal; out float vOpen;
void main(){ vWorld=aPos; vNormal=aNormal.xyz; vOpen=aNormal.w; gl_Position=uView*vec4(aPos,1.); }
