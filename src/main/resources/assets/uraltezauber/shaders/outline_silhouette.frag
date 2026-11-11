#version 120

// A creature's silhouette, wherever no block stands in front of it.
uniform sampler2D entityTexture;
uniform sampler2D sceneDepth;
uniform vec2 screenSize;

varying vec2 texcoord;

void main() {
    if (texture2D(entityTexture, texcoord).a < 0.1) discard;
    // The scene holds the creature too, at the same depth; only something nearer hides it
    if (gl_FragCoord.z > texture2D(sceneDepth, gl_FragCoord.xy / screenSize).r + 0.00002) discard;
    gl_FragColor = vec4(1.0);
}
