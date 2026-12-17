#version 120

uniform float fade;
varying vec2 uv;
varying float flare;
varying float dispel;
varying float intensity;

void main() {
    flare = gl_Color.b;
    dispel = gl_Color.g;
    intensity = gl_Color.r * (1.0 - fade * dispel);
    uv = gl_MultiTexCoord0.xy;
    vec4 point = gl_ModelViewMatrix * gl_Vertex;
    if (flare > 0.5) {
        uv = uv * 2.0 - 1.0;
        point.xy += uv * (0.60 * gl_Color.r);
    }
    gl_Position = gl_ProjectionMatrix * point;
}
