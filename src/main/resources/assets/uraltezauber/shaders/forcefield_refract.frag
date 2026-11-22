#version 120

uniform sampler2D scene;
uniform sampler2D sceneDepth;
uniform vec4 viewport;
uniform float bend;
uniform float useDepth;
uniform float fade;
varying vec3 eyePosition;
varying vec3 eyeNormal;

// The wall as glass: the world behind it shifts with the wall's slant, splits a little by colour and takes a cold
// tint. The side nearest the eye is drawn alone, so it reads the same from inside as from outside.
void main() {
    vec2 uv = (gl_FragCoord.xy - viewport.xy) / viewport.zw;
    vec3 n = normalize(eyeNormal);
    if (dot(n, eyePosition) > 0.0) n = -n;
    vec2 shift = n.xy * bend * vec2(viewport.w / viewport.z, 1.0);
    // Never through the wall at what stands before it.
    if (useDepth > 0.5 && texture2D(sceneDepth, uv + shift * 1.25).r < gl_FragCoord.z) shift = vec2(0.0);
    vec3 colour = vec3(
        texture2D(scene, uv + shift * 0.8).r,
        texture2D(scene, uv + shift).g,
        texture2D(scene, uv + shift * 1.25).b);
    gl_FragColor = vec4(colour * vec3(0.82, 0.93, 1.06), fade);
}
