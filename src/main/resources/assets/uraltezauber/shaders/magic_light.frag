#version 120

uniform vec3 colour;
uniform vec3 glow;
varying vec2 uv;
varying float flare;
varying float dispel;
varying float intensity;

// The original flare has a pale center and a violet ring two thirds of the way out.
vec3 halo() {
    float r = length(uv);
    float ring = (r - 0.66) / 0.105;
    float center = exp(-6.2 * r * r);
    vec3 violet = vec3(0.62, 0.42, 1.0);
    vec3 light = vec3(0.68, 0.72, 0.59) * center
               + violet * (0.34 * exp(-2.1 * r * r) + 0.19 * exp(-ring * ring));
    return light * (1.0 - smoothstep(0.79, 1.0, r));
}

// Interpolated coordinates run from (0,0) at the center to (1,+/-1) at the two tips.
vec3 wedge() {
    float along = uv.x;
    float edge = along - abs(uv.y);
    float side = smoothstep(0.0, 0.16 * along + fwidth(edge), edge);
    float tip = 1.0 - smoothstep(0.91 - fwidth(along), 1.0, along);
    vec3 tint = mix(glow, colour, 0.74 * along) * mix(vec3(1.0), vec3(1.0, 0.95, 1.0), along);
    return tint * (0.55 * along * side * tip);
}

void main() {
    vec3 light = flare > 0.5 ? halo() : wedge();
    float grey = dot(light, vec3(0.299, 0.587, 0.114));
    gl_FragColor = vec4(mix(light, vec3(grey), dispel) * intensity, 0.0);
}
