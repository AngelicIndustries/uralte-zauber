#version 120

// Glowing, as Minecraft 1.9 draws it: a soft white rim just outside a creature's silhouette, seen through walls.
uniform sampler2D silhouette;
uniform vec2 texel;
uniform vec2 silhouetteScale;
uniform float strength;

varying vec2 uv;

const int RADIUS = 4;

void main() {
    vec2 at = uv * silhouetteScale;
    if (texture2D(silhouette, at).a > 0.05) discard;
    float rim = 0.0;
    for (int x = -RADIUS; x <= RADIUS; x++) {
        for (int y = -RADIUS; y <= RADIUS; y++) {
            float inside = step(0.05, texture2D(silhouette, at + vec2(float(x), float(y)) * texel).a);
            // Nearer pixels of the silhouette light the rim more, so it fades outwards
            float falloff = 1.0 - length(vec2(float(x), float(y))) / (float(RADIUS) + 1.0);
            rim = max(rim, inside * falloff);
        }
    }
    if (rim <= 0.0) discard;
    gl_FragColor = vec4(1.0, 1.0, 1.0, min(1.0, rim * 1.4) * strength);
}
