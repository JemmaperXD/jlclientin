#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

in vec4 vColor;

out vec4 fragColor;

void main() {
    if (vColor.a <= 0.002) {
        discard;
    }
    fragColor = vColor * ColorModulator;
}
