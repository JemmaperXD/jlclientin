#version 330

in vec2 local;
in vec4 tint;
out vec4 fragColor;

void main() {
    float d = length(local);
    if (d >= 1.0) {
        discard;
    }
    float a = d < 0.1 ? mix(1.0, 0.95, d * 10.0) : d < 0.32 ? mix(0.95, 0.3, (d - 0.1) / 0.22) : mix(0.3, 0.0, (d - 0.32) / 0.68);
    vec3 c = mix(vec3(1.0), tint.rgb, smoothstep(0.0, 0.1, d));
    fragColor = vec4(c * a * tint.a, 1.0);
}
