precision mediump float;
in highp vec3 vUv; uniform sampler2D tLeaf;
void main(){ if(vUv.z>.5&&texture(tLeaf,vUv.xy).r<.45) discard; }
