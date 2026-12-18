#version 120

uniform float time;
uniform float fade;
uniform float dispel;
uniform float dark;
varying vec3 spherePosition;
varying vec3 eyePosition;
varying vec3 eyeNormal;

vec4 water(vec3 n, float facing) {
    float rim = pow(1.0 - facing, 2.2);
    // A thin film catches two curved highlights and a faint moving band of colour.
    float film = 0.5 + 0.5 * sin(12.0 * facing + 3.0 * n.y + time * 1.35);
    vec3 tint = mix(vec3(0.43, 0.87, 1.0), vec3(0.83, 0.74, 1.0), film);
    float key = max(dot(n, normalize(vec3(-0.55, 0.64, 0.54))), 0.0);
    float fill = max(dot(n, normalize(vec3(0.49, -0.78, 0.39))), 0.0);
    float shine = pow(key, 54.0) + 0.55 * pow(fill, 36.0);
    float arc = (facing - 0.45) / 0.095;
    shine += 0.6 * exp(-arc * arc) * pow(key, 8.0);
    vec3 colour = mix(tint, vec3(0.96, 1.0, 1.0), clamp(shine + rim * 0.65, 0.0, 1.0));
    return vec4(colour, min(0.88, 0.045 + 0.82 * rim + 0.74 * shine));
}

vec4 shadow(vec3 p, float facing) {
    // Twist the mist in object space so the wisps stay on the shell as the camera moves.
    float a = time * 0.58 + 2.7 * p.y;
    vec2 q = mat2(cos(a), sin(a), -sin(a), cos(a)) * p.xz;
    float mist = sin(7.0 * q.x + 3.0 * p.y + sin(6.0 * q.y - time));
    mist += 0.46 * sin(13.0 * q.y - 8.0 * p.y + 2.0 * mist + time * 0.45);
    float band = (facing - 0.62 + 0.055 * mist) / 0.195;
    float violet = exp(-band * band) * (0.75 + 0.16 * mist);
    vec3 colour = mix(vec3(0.027, 0.005, 0.055), vec3(0.67, 0.095, 0.80), violet);
    float opacity = 0.12 + 0.78 * (1.0 - smoothstep(0.28, 0.94, facing));
    return vec4(colour, opacity);
}

void main() {
    vec3 n = normalize(eyeNormal);
    float facing = clamp(abs(dot(n, normalize(-eyePosition))), 0.0, 1.0);
    vec4 shell = dark > 0.5 ? shadow(normalize(spherePosition), facing) : water(n, facing);
    shell.a *= smoothstep(0.0, 0.17, facing) * (gl_FrontFacing ? 1.0 : 0.35);
    float grey = dot(shell.rgb, vec3(0.299, 0.587, 0.114));
    gl_FragColor = vec4(mix(shell.rgb, vec3(grey), dispel), shell.a * (1.0 - fade * dispel));
}
