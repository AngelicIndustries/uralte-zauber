#version 120
uniform float time, fade, useDepth, horizon;
uniform vec3 tint;
uniform sampler2D scene, sceneDepth;
uniform vec4 viewport;
varying vec2 uv;

float bell(float x) {
    return exp(-x*x);
}

// Distance behind the lens in horizon radii. Read depth in eye space so the blend
// follows the ground even when the camera moves, the FOV changes or the spell grows.
float clearance(vec2 at) {
    float z = texture2D(sceneDepth, at).r * 2.0 - 1.0;
    if (z >= 1.0) return 10.0;
    float distanceToScene = gl_ProjectionMatrix[3].z / (z + gl_ProjectionMatrix[2].z);
    return (distanceToScene - 1.0 / gl_FragCoord.w) / max(horizon, 0.001);
}

// The fold needs scenery on the opposite side of the hole. As the centre leaves
// the frame, reduce the bend across the whole lens to avoid leaving a slice.
float lensVisibility() {
    vec4 centre = gl_ModelViewProjectionMatrix[3];
    vec2 radius = horizon * vec2(gl_ProjectionMatrix[0].x, gl_ProjectionMatrix[1].y);
    vec2 room = (centre.w - abs(centre.xy)) / radius;
    return smoothstep(0.0, 1.6, min(room.x, room.y));
}

// A clipped sample contributes no colour. Its weight stays on the original scene.
vec4 sampleScene(vec2 at, float feather) {
    vec2 border = min(at, 1.0 - at) * viewport.zw;
    if (min(border.x, border.y) <= 0.5) return vec4(0.0);
    float weight = smoothstep(0.0, 0.8, clearance(at)) * smoothstep(0.5, feather, min(border.x, border.y));
    return vec4(texture2D(scene, at).rgb, 1.0) * weight;
}

void main() {
    // Work in multiples of the event horizon. The surrounding image folds back on itself.
    vec2 p = 5.0 * uv;
    float r = length(p);
    vec2 pixel = max(fwidth(p), vec2(0.00001));
    float aa = min(0.12, 0.65 * pixel.x);
    vec2 screen = (gl_FragCoord.xy - viewport.xy) / viewport.zw;
    float gap = useDepth > 0.5 ? clearance(screen) : 10.0;

    // Intersect a shallow, curved core with the terrain. Convert depth to distance
    // along the image so the cut and the outer arc share one constant-width rim.
    float depth = min(0.14, 0.22 / max(horizon, 0.001));
    float contact = gap + depth * (1.0 - r * r);
    float slope = length(vec2(dFdx(contact), dFdy(contact)) / pixel);
    // A depth jump at a foreground block must not turn into a glowing stripe.
    if (r >= 5.0 || (useDepth < 0.5 && r >= 2.45) || gap <= -3.0 * depth) discard;
    float cut = 1.0 - contact / clamp(slope, 0.05, 2.5);
    // Round just the two corners where the cut meets the arc.
    const float rounding = 0.18;
    float join = max(0.0, rounding - abs(r - cut));
    float contour = max(r, cut) + 0.25 * join * join / rounding;
    float inside = 1.0 - smoothstep(1.0 - aa, 1.0 + aa, contour);
    vec3 base = vec3(0.0);
    float coverage = inside;
    float lens = useDepth > 0.5 ? lensVisibility() : 0.0;
    if (lens > 0.0 && r > 1.0 - aa && gap > 0.0) {
        // Fold the far scenery around the horizon. Outside the fold, keep a much
        // gentler pull on distant trees and clouds, returning continuously to zero.
        float reach = 1.0 - smoothstep(2.0, 5.0, r);
        float bend = 3.3 * reach / (r * (0.75 + 0.25 * r));
        float ground = smoothstep(0.0, 4.5, gap);
        vec2 direction = (p / r) / (pixel * viewport.zw);
        float shift = lens * ground * bend;
        vec2 at = screen - direction * shift;
        float feather = max(8.0, 0.5 / pixel.y);
        vec4 warped = sampleScene(at, feather);
        // Near the optical axis a single texel can fill a whole ring. Average a
        // small radial footprint there, without softening the distant clouds.
        float footprint = 0.16 * (1.0 - smoothstep(0.0, 0.38, abs(r - shift)));
        if (footprint > 0.0) {
            vec2 stepUV = direction * footprint;
            warped += sampleScene(at + stepUV, feather) + sampleScene(at - stepUV, feather);
            warped += sampleScene(at + 2.0 * stepUV, feather) + sampleScene(at - 2.0 * stepUV, feather);
            warped *= 0.2;
        }
        warped *= (1.0 - inside) * smoothstep(0.0, 2.0, gap);
        base = warped.rgb;
        coverage += warped.a;
    }

    if (r > 2.45) {
        if (coverage == 0.0) discard;
        gl_FragColor = vec4(base / coverage, coverage * fade);
        return;
    }

    // The near edge arcs over the black centre. The far edge is eclipsed by it.
    vec2 q = vec2(dot(p, vec2(0.95106, 0.30902)), dot(p, vec2(-0.30902, 0.95106)));
    float d = length(vec2(q.x, q.y * 4.40));
    // Material flows fastest along the inner track.
    float phase = 4.0 * time + 3.4 * q.x + 6.0 * d;
    float lane = d + 0.070 * sin(phase) + 0.035 * sin(1.7 * phase - 4.0 * time);
    float streams = 1.16 * bell((lane - 1.08) / 0.22) + 0.95 * bell((lane - 1.58) / 0.24)
                  + 0.43 * bell((lane - 2.0) / 0.19);
    float heat = 0.25 * bell((d - 1.45) / 0.75) + streams * (0.9 + 0.18 * sin(phase * 1.9));
    heat *= 1.0 - inside * (1.0 - smoothstep(-0.04, 0.04, q.y));
    // The approaching limb is hotter. Its glow wraps past the dark silhouette.
    heat *= (1.18 - 0.35 * q.x) * (1.0 - smoothstep(1.37, 2.43, r));
    heat *= smoothstep(-depth, 0.45 * depth, gap);
    float edge = abs(contour - 1.026);
    float rim = 1.62 * bell(edge / (0.020 + aa)) + 0.6 * bell((contour - 1.09) / (0.023 + aa));
    rim += 0.53 * bell((contour - 1.053) / 0.12) * (1.0 - inside);
    rim *= smoothstep(-3.0 * depth, -2.0 * depth, gap);
    float light = max(heat, rim) + 0.22 * min(heat, rim);
    base *= 1.0 - 0.82 * smoothstep(0.0, 1.2, light);
    vec3 emission = tint * min(light, 1.25) + vec3(smoothstep(1.13, 2.20, light));
    // With no scene texture, blend just the luminous disc and silhouette over the world.
    float alpha = max(coverage, clamp(light, 0.0, 1.0));
    gl_FragColor = vec4((base + emission) / max(alpha, 0.001), alpha * fade);
}
