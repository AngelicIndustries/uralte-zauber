#version 120

uniform float time;
uniform float fade;
uniform float impact;
uniform float surfaceOpacity;
uniform float formationGlow;
varying vec3 spherePosition;
varying vec3 eyePosition;
varying vec3 eyeNormal;

void main() {
    vec3 n = normalize(spherePosition);
    float facing = abs(dot(normalize(eyeNormal), normalize(-eyePosition)));
    float rim = pow(1.0 - facing, 3.0);

    // Seamless object-space interference: flowing, fine energy filaments, not
    // a latitude/longitude grid. Derivative antialiasing avoids distant glitter.
    float flow = sin(n.x * 12.0 + sin(n.z * 8.0 - time * 0.55) + time * 0.45)
               * sin(n.y * 13.0 + sin(n.x * 7.0 + time * 0.35) - time * 0.5);
    float width = max(0.025, fwidth(flow) * 1.25);
    float filaments = 1.0 - smoothstep(0.0, width, abs(flow - 0.45));
    float halo = 1.0 - smoothstep(0.0, width * 4.0, abs(flow - 0.45));
    float shimmer = 0.5 + 0.5 * sin(n.z * 8.0 + n.y * 5.0 - time * 0.65);
    float sweep = pow(0.5 + 0.5 * sin(n.y * 9.0 - time * 1.2), 24.0);
    float surge = impact * (0.35 + 0.65 * pow(0.5 + 0.5 * sin(n.y * 20.0 - time * 12.0), 4.0));
    vec3 orbitNormal = normalize(vec3(sin(time * 0.18) * 0.45, 1.0, cos(time * 0.18) * 0.45));
    float orbitDistance = dot(n, orbitNormal) - 0.22;
    float orbitWidth = max(0.006, fwidth(orbitDistance) * 1.25);
    float orbit = (1.0 - smoothstep(0.0, orbitWidth, abs(orbitDistance)))
                * pow(0.5 + 0.5 * sin(atan(n.z, n.x) * 3.0 + time * 0.8), 3.0);

    vec3 colour = mix(vec3(0.24, 0.32, 0.95), vec3(0.24, 0.88, 1.0), shimmer * 0.65 + rim * 0.35);
    colour = mix(colour, vec3(0.7, 0.96, 1.0), clamp(filaments * 0.8 + orbit + surge, 0.0, 1.0));
    float alpha = 0.025 + rim * 0.48 + filaments * 0.38 + halo * 0.05 + orbit * 0.4 + sweep * 0.065 + surge * 0.3;
    colour = mix(colour, vec3(0.7, 0.96, 1.0), formationGlow * 0.65);
    alpha += formationGlow * (0.18 + rim * 0.16);
    gl_FragColor = vec4(colour, min(alpha, 0.8) * fade * surfaceOpacity);
}
