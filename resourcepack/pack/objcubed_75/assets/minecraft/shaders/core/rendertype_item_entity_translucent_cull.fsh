#version 330
// Vanilla 1.21.11, plus light texels: pure light (glows, beams, lightning, inscriptions) is neither shaded by its
// direction nor darkened by the world, and it can be faint.
//
// A light texel is marked by its alpha: 16k - 3 (13, 29 ... 253) means "light at opacity k/16". Everything else in the
// game draws exactly as before. The tint of a light texel is its colour times its opacity: the brightest channel is the
// opacity, the rest the colour (white = as painted, mid grey = half faded). White-hot pixels keep their white core.
// Art: art/vfx/light.py. Other client versions ignore all this and show the sprites as ordinary lit items.

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec4 vertexColor;
in vec4 tint;
in vec2 texCoord0;
in vec2 texCoord1;

out vec4 fragColor;

void main() {
    vec4 texel = texture(Sampler0, texCoord0);
    int a = int(texel.a * 255.0 + 0.5);
    vec4 color;
    if ((a & 15) == 13) {
        float strength = max(tint.r, max(tint.g, tint.b));
        vec3 hue = tint.rgb / max(strength, 0.004);
        float core = smoothstep(0.90, 1.0, min(texel.r, min(texel.g, texel.b)));
        color = vec4(texel.rgb * mix(hue, vec3(1.0), core * 0.85), float(a + 3) / 256.0 * strength) * ColorModulator;
        // too faint to see, but it would still write depth and cut holes in clouds and lights drawn after it
        if (color.a < 0.05) {
            discard;
        }
    } else {
        color = texel * vertexColor * ColorModulator;
        if (color.a < 0.1) {
            discard;
        }
    }
    fragColor = apply_fog(color, sphericalVertexDistance, cylindricalVertexDistance, FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, FogColor);
}
