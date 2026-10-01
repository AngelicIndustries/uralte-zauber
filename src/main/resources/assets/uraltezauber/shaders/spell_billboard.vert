#version 120
varying vec2 uv;
void main() {
    uv = gl_MultiTexCoord0.xy * 2.0 - 1.0;
    gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex;
}
