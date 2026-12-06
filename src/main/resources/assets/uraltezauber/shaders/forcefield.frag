#version 120

uniform float time;
uniform float fade;
uniform float impact;
uniform float surfaceOpacity;
uniform float formationGlow;
// How grey it turns, as one a sneaking click would let go
uniform float grey;
varying vec3 spherePosition;
varying vec3 eyePosition;
varying vec3 eyeNormal;

// Only the edge glows; the wall itself is the refraction pass beneath.
void main() {
    vec3 n = normalize(spherePosition);
    float facing = abs(dot(normalize(eyeNormal), normalize(-eyePosition)));
    float rim = pow(1.0 - facing, 3.0);
    float surge = impact * (0.35 + 0.65 * pow(0.5 + 0.5 * sin(n.y * 20.0 - time * 12.0), 4.0));

    vec3 colour = mix(vec3(0.24, 0.32, 0.95), vec3(0.24, 0.88, 1.0), 0.3 + rim * 0.7);
    colour = mix(colour, vec3(0.7, 0.96, 1.0), clamp(surge, 0.0, 1.0));
    float alpha = rim * 0.48 + surge * 0.3;
    colour = mix(colour, vec3(0.7, 0.96, 1.0), formationGlow * 0.65);
    alpha += formationGlow * (0.18 + rim * 0.16);
    colour = mix(colour, vec3(dot(colour, vec3(0.299, 0.587, 0.114))), grey);
    gl_FragColor = vec4(colour, min(alpha, 0.8) * fade * surfaceOpacity * (1.0 - 0.5 * grey));
}
