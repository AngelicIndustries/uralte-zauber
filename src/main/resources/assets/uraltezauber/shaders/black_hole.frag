#version 120
uniform float time;
uniform float fade;
varying vec2 uv;
void main() {
    float r = length(uv);
    float a = atan(uv.y, uv.x);
    float twist = a - time * 0.85 + 1.6 / max(r, 0.12);
    float filaments = 0.55 + 0.22 * sin(twist * 9.0 + r * 62.0)
        + 0.13 * sin(twist * 17.0 - r * 95.0 + time * 0.4);
    float ring = exp(-pow((r - 0.455) / 0.065, 2.0));
    float halo = exp(-pow((r - 0.47) / 0.20, 2.0));
    float horizon = 1.0 - smoothstep(0.39, 0.43, r);
    float wisps = pow(max(0.0, filaments), 3.0) * halo * smoothstep(0.4, 0.53, r);
    vec3 colour = vec3(0.43, 0.08, 0.95) * (ring * (0.65 + filaments) + wisps * 0.8);
    colour += vec3(0.62, 0.46, 0.94) * pow(ring, 5.0) * max(0.0, filaments - 0.5);
    colour *= 1.0 - horizon;
    float alpha = max(horizon, min(0.95, halo * 0.45 + ring * 0.85 + wisps));
    // The quad boundary is always genuinely transparent, never an alpha-test/depth silhouette.
    alpha *= 1.0 - smoothstep(0.82, 0.98, r);
    gl_FragColor = vec4(colour, alpha * fade);
}
