#version 330

uniform sampler2D Sampler0;

layout(std140) uniform JldlcGlow {
    mat4 View;
    vec4 Params;
};

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    vec4 t = texture(Sampler0, texCoord0);
    vec3 c = t.rgb * t.a * vertexColor.rgb * vertexColor.a;
    float peak = max(c.r, max(c.g, c.b));
    if (peak < 0.004) {
        discard;
    }
    fragColor = vec4(c, peak);
}
