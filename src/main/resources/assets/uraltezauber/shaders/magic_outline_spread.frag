#version 120

// First half of the magical rim's distance: how far along its row the nearest silhouette pixel lies.
uniform sampler2D silhouette;
uniform vec2 texel;
uniform vec2 silhouetteScale;

varying vec2 uv;

const int RADIUS = 15;

void main() {
    vec2 at = uv * silhouetteScale;
    float nearest = float(RADIUS + 1);
    for (int x = -RADIUS; x <= RADIUS; x++) {
        if (texture2D(silhouette, at + vec2(float(x), 0.0) * texel).a > 0.5) nearest = min(nearest, abs(float(x)));
    }
    gl_FragColor = vec4(nearest / float(RADIUS + 1), 0.0, 0.0, 1.0);
}
