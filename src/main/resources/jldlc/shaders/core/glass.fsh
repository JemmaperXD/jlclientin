#version 330

// Frosted glass: the blurred scene (Sampler0, same layout as the main framebuffer) seen through
// a rounded box, tinted with the vertex colour (its alpha = tint strength), times vParam opacity.

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};
layout(std140) uniform Globals {
    ivec3 CameraBlockPos;
    vec3 CameraOffset;
    vec2 ScreenSize;
    float GlintAlpha;
    float GameTime;
    int MenuBlurRadius;
    int UseRgss;
};

uniform sampler2D Sampler0;

in vec4 vColor;
in vec2 vLocal;
flat in vec2 vHalf;
flat in vec4 vRadius;
flat in float vSoft;
flat in float vParam;

out vec4 fragColor;

float roundedBox(vec2 p, vec2 b, vec4 r) {
    float rad = p.x < 0.0 ? (p.y < 0.0 ? r.x : r.w) : (p.y < 0.0 ? r.y : r.z);
    rad = min(rad, min(b.x, b.y));
    vec2 q = abs(p) - b + rad;
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - rad;
}

void main() {
    float d = roundedBox(vLocal, vHalf, vRadius);
    float coverage;
    if (vSoft > 0.0) {
        coverage = 1.0 - smoothstep(-vSoft, vSoft, d);
    } else {
        float fw = max(fwidth(d), 1.0e-4);
        coverage = clamp(0.5 - d / fw, 0.0, 1.0);
    }

    vec3 scene = texture(Sampler0, gl_FragCoord.xy / ScreenSize).rgb;
    vec3 rgb = mix(scene, vColor.rgb, vColor.a);
    float a = coverage * vParam;
    if (a <= 0.002) {
        discard;
    }
    fragColor = vec4(rgb, a) * ColorModulator;
}
