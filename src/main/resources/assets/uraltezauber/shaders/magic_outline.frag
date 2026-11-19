#version 120

// A magical rim around a creature, white unless tinted, with light flowing along it. The second half of its distance runs down the
// column over the first half's rows. Blocks in front of the creature hide it, as they hide the creature.
uniform sampler2D spread;
uniform sampler2D sceneDepth;
uniform vec2 texel;
uniform vec2 silhouetteScale;
uniform vec2 screenSize;
uniform float entityDepth;
uniform float time;
uniform float strength;
uniform vec3 tint;

varying vec2 uv;

const int RADIUS = 15;

void main() {
    vec2 at = uv * silhouetteScale;
    float nearest = float(RADIUS + 1);
    for (int y = -RADIUS; y <= RADIUS; y++) {
        float across = floor(texture2D(spread, at + vec2(0.0, float(y)) * texel).r * float(RADIUS + 1) + 0.5);
        if (across <= float(RADIUS)) nearest = min(nearest, length(vec2(across, float(y))));
    }
    // Inside the silhouette, or beyond the rim
    if (nearest < 0.5 || nearest > float(RADIUS)) discard;
    // Hidden where something stands nearer than the creature
    if (texture2D(sceneDepth, gl_FragCoord.xy / screenSize).r < entityDepth - 0.00002) discard;

    float rim = 1.0 - nearest / float(RADIUS + 1);
    float flow = 0.6 + 0.4 * sin((gl_FragCoord.x * 0.7 - gl_FragCoord.y * 0.5) * 0.06 - time * 4.0);
    // A bright inner edge, then a softer halo
    float edge = smoothstep(0.55, 0.85, rim);
    float intensity = (pow(rim, 1.6) * 0.7 + edge * 0.5) * flow;
    gl_FragColor = vec4(tint, clamp(intensity, 0.0, 1.0) * strength);
}
