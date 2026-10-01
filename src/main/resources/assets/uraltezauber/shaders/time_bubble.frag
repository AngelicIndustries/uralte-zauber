#version 120

uniform float time;
uniform float fade;
uniform float accelerated;
uniform float formationGlow;
varying vec3 spherePosition;
varying vec3 eyePosition;
varying vec3 eyeNormal;

// Seamless 3D value noise: three fixed samples shared by both membranes, no textures or history.
float mistNoise(vec3 p) {
    vec3 cell = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float seed = dot(cell, vec3(1.0, 57.0, 113.0));
    vec4 corners = seed + vec4(0.0, 1.0, 57.0, 58.0);
    vec4 lower = fract(sin(corners) * 43758.5453);
    vec4 upper = fract(sin(corners + 113.0) * 43758.5453);
    vec4 layer = mix(lower, upper, f.z);
    return mix(mix(layer.x, layer.y, f.x), mix(layer.z, layer.w, f.x), f.y);
}

void main() {
    vec3 n = normalize(spherePosition);
    float facing = clamp(abs(dot(normalize(eyeNormal), normalize(-eyePosition))), 0.0, 1.0);

    // Both time spells share the approved misty membrane, with distinct palettes and orbiting comets.
    vec3 drift = vec3(time * 0.025, -time * 0.019, time * 0.013);
    float billow = mistNoise(n * 3.8 + drift);
    vec3 curl = vec3(billow, -billow * 0.7, billow * 0.5);
    float wisps = mistNoise(n * vec3(13.0, 23.0, 13.0) + curl * 2.2 + drift * 1.5);
    float grain = mistNoise(n * 47.0 + curl * 3.0 - drift);
    // Fine detail fades gracefully at a distance instead of sparkling.
    grain = mix(grain, 0.5, smoothstep(0.15, 0.65, length(fwidth(n * 47.0))));
    float haze = billow * 0.6 + wisps * 0.4;
    float grazing = 1.0 - facing;
    float shoulder = pow(grazing, 1.4);
    float rim = pow(grazing, 4.0);
    float ripples = pow(wisps, 3.0) * (0.55 + grain * 0.45);
    vec3 base = mix(vec3(0.18, 0.43, 0.65), vec3(0.36, 0.66, 0.83), haze);
    vec3 highlight = vec3(0.58, 0.85, 1.0);
    if (accelerated > 0.5) {
        base = mix(vec3(0.16, 0.36, 0.88), vec3(0.53, 0.25, 0.79), smoothstep(-0.90, 0.12, n.y));
        base = mix(base, vec3(0.94, 0.25, 0.44), smoothstep(-0.12, 0.92, n.y));
        highlight = mix(base, vec3(0.94, 0.87, 1.0), 0.55);
        base = mix(base, highlight, haze * 0.18);
    }
    vec3 colour = mix(base, highlight, clamp(shoulder * 0.48 + rim * 0.28 + ripples * 0.55, 0.0, 0.85));
    // A coloured floor keeps the walls readable from the centre too. Neither face disappears.
    float alpha = 0.16 + haze * 0.065 + ripples * 0.10;
    alpha += shoulder * 0.13 + rim * (0.18 + wisps * 0.22 + grain * 0.08);
    // The expanding shell carries a soft pulse which settles away without an extra billboard or solid belt.
    colour = mix(colour, highlight, formationGlow * 0.65);
    alpha += formationGlow * (0.16 + shoulder * 0.12);
    // Identical material on the inner and outer faces, with no camera-distance transition.
    gl_FragColor = vec4(colour, min(0.65, alpha) * fade);
}
