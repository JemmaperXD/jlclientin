#version 330

// A menu wallpaper that is one of the animated skies (see sky_lib.glsl), looking up over the horizon.
// The target is sampled like a GUI picture afterwards: its row 0 is the TOP of the picture.

layout(std140) uniform JldlcWall {
    vec4 Target;  // width, height, aspect, unused
    vec4 Params;  // x: style, y: time, z: motion, w: particles
    vec4 Color1;  // rgb, w: noise octaves
    vec4 Color2;  // rgb, w: stars
};

in vec2 texCoord;
out vec4 fragColor;

#jldlc_include "sky_lib.glsl"

void main() {
    float up = 1.0 - texCoord.y;
    vec3 dir = normalize(vec3((texCoord.x - 0.5) * Target.z * 1.1, 0.1 + up * 0.95, -1.0));
    vec3 col = skyColor(dir, int(Params.x + 0.5), Params.y, Color1.rgb, Color2.rgb, int(Color1.w + 0.5), Color2.w);
    fragColor = vec4(col + skyDither(gl_FragCoord.xy), 1.0);
}
