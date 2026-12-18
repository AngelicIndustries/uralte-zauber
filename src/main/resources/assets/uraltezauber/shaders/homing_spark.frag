#version 120

uniform float time;
uniform float fade;
uniform float dispel;
uniform vec3 colour;
varying vec2 uv;

void main() {
    float r = length(uv);
    float beat = sin(time * 5.0);
    float ring = (r - 0.61 - 0.012 * beat) / (0.045 + fwidth(r));
    // The little cyan spark sits inside a darker blue flare with a single luminous ring.
    vec3 blue = colour * vec3(0.65, 0.56, 1.0);
    vec3 light = blue * (0.85 * exp(-3.5 * r * r) + 0.22 * exp(-ring * ring));
    light += colour * (0.93 + 0.06 * beat) * exp(-9.5 * r * r);
    light += vec3(0.74, 0.98, 1.0) * exp(-95.0 * r * r);
    float grey = dot(light, vec3(0.299, 0.587, 0.114));
    float alpha = (1.0 - smoothstep(0.78, 1.0, r)) * (1.0 - fade * dispel);
    gl_FragColor = vec4(mix(light, vec3(grey), dispel), alpha);
}
