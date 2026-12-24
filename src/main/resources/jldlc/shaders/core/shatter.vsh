#version 330

layout(std140) uniform Projection {
    mat4 ProjMat;
};

layout(std140) uniform JldlcShatter {
    mat4 View;
    vec4 Screen;
    vec4 Tint;
    vec4 Light;
    vec4 Params;
};

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in vec3 Normal;

out vec3 bary;
flat out vec4 edges;
out vec3 worldPos;
out vec3 worldNormal;
out vec2 shard;

void main() {
    bary = Color.rgb;
    int code = int(Color.a * 255.0 + 0.5);
    edges = vec4(float(code % 3), float((code / 3) % 3), float((code / 9) % 3), float(code / 27));
    worldPos = Position;
    worldNormal = Normal;
    shard = UV0;
    gl_Position = ProjMat * View * vec4(Position, 1.0);
}
