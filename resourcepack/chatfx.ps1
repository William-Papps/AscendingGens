# 18K: animated chat. Dot-sourced by build-pack.ps1 (uses its $work and Write-Json).
#
# A chat line can't be changed once the server sends it, so the client animates it: this replaces Minecraft's text
# vertex shader (rendertype_text / rendertype_text_intensity) with the vanilla one plus a colour step. The plugin
# marks a letter by its colour (red's low 4 bits = 1010, blue's = 0101, green's low 4 bits = the style, see
# SetFx.live). Every other text keeps its colour, so nothing else changes. Players without the pack see the
# normal still colours.
#
# Shaders change between Minecraft versions, so these only load (as overlays) on versions whose vanilla shader this
# was copied from: 1.21.7-1.21.8 (pack format 64, GLSL 150) and 1.21.9-1.21.11 (formats 69-75, GLSL 330). Other
# versions use their own shader: chat is still coloured, just still.

$ChatFxBody = @'

#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:globals.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;

uniform sampler2D Sampler2;

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;

// ---- Abyssal Gens: animated chat (styles match SetFx; ids from SetFx.chatId) ----

vec3 agHex(int h) {
    return vec3(float((h >> 16) & 255), float((h >> 8) & 255), float(h & 255)) / 255.0;
}

int agCount(int s) {
    if (s == 5) return 4;
    if (s == 7) return 2;
    return 3;
}

// the sets' colours (Cosmetics.java)
int agColor(int s, int i) {
    if (s == 1) return i == 0 ? 0xFFE600 : (i == 1 ? 0xFFF59D : 0xFFB300);
    if (s == 2) return i == 0 ? 0x00E676 : (i == 1 ? 0xB9F6CA : 0x00A152);
    if (s == 3) return i == 0 ? 0x2979FF : (i == 1 ? 0x80D8FF : 0x0026CA);
    if (s == 4) return i == 0 ? 0xFF4FD8 : (i == 1 ? 0xFFB3EC : 0xFF1493);
    if (s == 5) return i == 0 ? 0x2B2B2B : (i == 1 ? 0x8C8C8C : (i == 2 ? 0x0A0A0A : 0xBDBDBD));
    if (s == 6) return i == 0 ? 0xA0522D : (i == 1 ? 0xFFCC80 : 0xFFFFFF);
    if (s == 7) return i == 0 ? 0xFF1744 : 0xFFFFFF;
    if (s == 8) return i == 0 ? 0xE1F5FE : (i == 1 ? 0x4FC3F7 : 0xFFFFFF);
    if (s == 9) return i == 0 ? 0xD50000 : (i == 1 ? 0x2E7D32 : 0xFFD600);
    if (s == 10) return i == 0 ? 0x00E676 : (i == 1 ? 0x00E5FF : 0xD500F9);
    return 0xFFFFFF;
}

// the looping gradient through a set's colours
vec3 agSample(int s, float p) {
    int n = agCount(s);
    float x = fract(p) * float(n);
    int a = int(floor(x));
    if (a >= n) a = n - 1;
    int b = a + 1;
    if (b >= n) b = 0;
    return mix(agHex(agColor(s, a)), agHex(agColor(s, b)), x - float(a));
}

float agHash(float a, float b) {
    return fract(sin(a * 12.9898 + b * 78.233) * 43758.5453);
}

// keeps dark colours readable on the chat background
vec3 agLift(vec3 c) {
    float l = dot(c, vec3(0.299, 0.587, 0.114));
    return l >= 0.3 ? c : mix(c, vec3(0.784), (0.3 - l) / 0.3 * 0.6);
}

// a bright band sweeping left to right (x in GUI pixels), once every 1/speed seconds
float agBand(float x, float t, float speed, float width) {
    float pos = fract(t * speed) * 560.0 - 80.0;
    return max(0.0, 1.0 - abs(x - pos) / width);
}

vec4 agAnimate(vec4 col) {
    ivec3 c = ivec3(round(col.rgb * 255.0));
    if ((c.r & 15) != 10 || (c.b & 15) != 5) return col;
    int s = c.g & 15;
    if (s > 10) return col;
    float t = GameTime * 1200.0;                 // seconds
    float x = Position.x;
    float g = float(gl_VertexID / 4);            // which letter (4 corners each)
    vec3 base = vec3(c & ivec3(240)) / 255.0 + vec3(0.03);
    vec3 shine = vec3(1.0);
    vec3 o = base;
    if (s == 0) {
        // ranks: the letter's own colour with a white shine passing through
        o = mix(base, shine, 0.7 * agBand(x, t, 0.15, 22.0));
    } else if (s == 7) {
        // Candy Cane: red and white barber-pole stripes drifting along
        float q = fract(x / 26.0 - t * 0.3);
        float e = smoothstep(0.42, 0.5, q) - smoothstep(0.92, 1.0, q);
        o = mix(agHex(0xFF1744), vec3(1.0), e);
        o = mix(o, shine, 0.45 * agBand(x, t, 0.12, 20.0));
    } else if (s == 9) {
        // Holly: red, green and gold fairy lights chasing along, twinkling
        int k = int(mod(g + floor(t * 1.0), 3.0));
        o = mix(agHex(agColor(9, k)), vec3(1.0), 0.18);
        if (agHash(g, floor(t * 1.2)) < 0.1) o = mix(o, vec3(1.0, 0.96, 0.62), 0.8);
    } else {
        vec3 flow = agSample(s, x / 140.0 - t * 0.08);
        o = flow;
        if (s == 1) {
            // Yellow: a sunbeam sweep and little glints
            o = mix(flow, shine, 0.75 * agBand(x, t, 0.18, 18.0));
            if (agHash(g, floor(t * 1.2)) < 0.06) o = mix(o, shine, 0.6);
        } else if (s == 2) {
            // Green: light rolling through like wind through grass
            float w = 0.5 + 0.5 * sin(x * 0.06 - t * 1.0);
            o = mix(mix(flow, vec3(0.945, 1.0, 0.957), 0.4 * w * w), vec3(0.0), 0.12 * (1.0 - w));
        } else if (s == 3) {
            // Blue: bright wave crests moving like water
            float w = sin(x * 0.08 - t * 1.3);
            o = mix(flow, vec3(0.51, 0.694, 1.0), 0.25);
            if (w > 0.55) o = mix(o, vec3(0.89, 0.965, 1.0), 0.65 * (w - 0.55) / 0.45);
        } else if (s == 4) {
            // Pink: a ba-dum heartbeat that travels along the line
            float ph = mod(t * 0.7 - x * 0.003, 1.6);
            float beat = exp(-ph * ph * 60.0) + 0.7 * exp(-(ph - 0.3) * (ph - 0.3) * 60.0);
            o = mix(flow, shine, min(0.75, 0.5 * beat));
        } else if (s == 5) {
            // Black: smoky greys, a thin silver glint, letters flickering out
            o = mix(mix(flow, vec3(0.604), 0.4), vec3(0.925), 0.85 * agBand(x, t, 0.12, 10.0));
            if (agHash(g, floor(t * 2.0)) < 0.05) o *= 0.6;
        } else if (s == 6) {
            // Gingerbread: icing drizzles sliding across and a warm glaze shine
            if (fract(x / 32.0 + t * 0.2) < 0.16) o = mix(o, vec3(1.0, 0.973, 0.882), 0.85);
            o = mix(o, vec3(1.0, 0.878, 0.698), 0.5 * agBand(x, t, 0.12, 20.0));
        } else if (s == 8) {
            // Frostbite: frost crystals glinting on and off, and a cold shimmer
            float h = agHash(g, floor(t * 1.5));
            o = mix(flow, shine, 0.5 * agBand(x, t, 0.1, 30.0));
            if (h < 0.12) o = mix(o, shine, 0.9);
            else if (h < 0.2) o = mix(o, vec3(0.506, 0.831, 0.98), 0.4);
        } else {
            // Northern Lights: swaying aurora curtains with stars glinting through
            float sway = sin(t * 0.25 + x * 0.05) * 0.15;
            o = agSample(10, x / 200.0 + sway - t * 0.05);
            float w = 0.5 + 0.5 * sin(x * 0.06 + t * 0.8);
            o = mix(o, shine, 0.35 * w * w * w);
            if (agHash(g, floor(t)) < 0.05) o = mix(o, shine, 0.85);
        }
    }
    return vec4(agLift(o), col.a);
}

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);

    sphericalVertexDistance = fog_spherical_distance(Position);
    cylindricalVertexDistance = fog_cylindrical_distance(Position);
    vertexColor = agAnimate(Color) * texelFetch(Sampler2, UV2 / 16, 0);
    texCoord0 = UV0;
}
'@

foreach ($ov in @(@{dir = 'chatfx_64'; ver = '#version 150'}, @{dir = 'chatfx_69'; ver = '#version 330'})) {
    $core = Join-Path $work "$($ov.dir)\assets\minecraft\shaders\core"
    New-Item -ItemType Directory -Force $core | Out-Null
    foreach ($name in 'rendertype_text', 'rendertype_text_intensity') {
        Write-Json (Join-Path $core "$name.vsh") (($ov.ver + "`n" + $ChatFxBody) -replace "`r`n", "`n")
    }
}
"Animated chat shader: overlays chatfx_64 (1.21.7-1.21.8) and chatfx_69 (1.21.9-1.21.11)"
