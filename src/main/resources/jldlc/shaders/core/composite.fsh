#version 330

// The world with an image laid over one rectangle (a GUI window's background), so glass inside
// that window refracts the image while glass elsewhere still shows the world.
uniform sampler2D InSampler;   // world (framebuffer orientation)
uniform sampler2D WallSampler; // image (GUI orientation: v = 0 is its top row)

layout(std140) uniform JldlcComposite {
    vec4 Rect;   // window in target UV: x0, y0 (bottom), x1, y1 (top)
    vec4 Params; // x = image opacity, yzw = what the image is multiplied by
};

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec3 color = texture(InSampler, texCoord).rgb;
    vec2 local = (texCoord - Rect.xy) / max(Rect.zw - Rect.xy, vec2(1.0e-6));
    if (local.x >= 0.0 && local.x <= 1.0 && local.y >= 0.0 && local.y <= 1.0) {
        vec3 image = texture(WallSampler, vec2(local.x, 1.0 - local.y)).rgb * Params.yzw;
        color = mix(color, image, Params.x);
    }
    fragColor = vec4(color, 1.0);
}
