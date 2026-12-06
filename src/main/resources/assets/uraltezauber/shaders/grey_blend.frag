#version 120
uniform sampler2D source;
uniform float amount;
varying vec2 uv;
void main() {
    vec4 colour = texture2D(source, uv);
    float grey = dot(colour.rgb, vec3(0.299, 0.587, 0.114));
    gl_FragColor = vec4(mix(colour.rgb, vec3(grey), amount), colour.a);
}
