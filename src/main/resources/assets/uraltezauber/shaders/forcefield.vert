#version 120

varying vec3 spherePosition;
varying vec3 eyePosition;
varying vec3 eyeNormal;

void main() {
    spherePosition = gl_Vertex.xyz;
    eyePosition = (gl_ModelViewMatrix * gl_Vertex).xyz;
    eyeNormal = gl_NormalMatrix * gl_Vertex.xyz;
    gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex;
}
