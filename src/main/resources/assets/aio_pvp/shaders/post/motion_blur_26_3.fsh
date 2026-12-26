#version 330
#extension GL_ARB_separate_shader_objects : require

// Motion Blur (Kerf Client), wersja dla 26.3 (nowy format shaderów): smuga wzdłuż ruchu piksela na ekranie między klatkami.
// Pozycja piksela w świecie (względem kamery) wychodzi z głębi i odwróconych macierzy tej klatki;
// ta sama pozycja rzutowana macierzami poprzedniej klatki daje, gdzie piksel był wcześniej.

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;

layout(std140) uniform MotionBlurInfo {
    mat4 InvViewProj;
    mat4 PrevViewProj;
    vec4 CameraDelta;
    vec4 Params;
    vec4 Grade;
};

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

const int MAX_SAMPLES = 24;

// Server UI drawn in the world by resource pack shaders sits right at the near plane (closer than 0.06 block),
// where no block or entity can be: it stays sharp and does not bleed into the world around it.
const float UI_NEARNESS = 0.89;

// 1 = at the near plane, 0 = far away. Grade.y = 1: reversed depth (26.2 and newer).
float nearness(vec2 uv) {
    float d = texture(DepthSampler, uv).r;
    return Grade.y > 0.5 ? d : 1.0 - d;
}

// Najbliższa głębia z piksela i 4 sąsiadów: krawędź bliskiego obiektu nie łapie ruchu tła za nim (brak obwódek).
float nearestDepth(vec2 uv, vec2 texel) {
    float d = nearness(uv);
    d = max(d, nearness(uv + vec2(texel.x, 0.0)));
    d = max(d, nearness(uv - vec2(texel.x, 0.0)));
    d = max(d, nearness(uv + vec2(0.0, texel.y)));
    d = max(d, nearness(uv - vec2(0.0, texel.y)));
    return Grade.y > 0.5 ? d : 1.0 - d;
}

// World Color: nasycenie (0 = czarno-biały, 1 = bez zmian, 2 = podwójne).
vec3 grade(vec3 c) {
    float luma = dot(c, vec3(0.2126, 0.7152, 0.0722));
    return clamp(mix(vec3(luma), c, Grade.x), 0.0, 1.0);
}

float noise(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

void main() {
    float strength = Params.x;
    float maxLength = Params.y;
    vec2 texel = Params.zw;

    float depth = nearestDepth(texCoord, texel);
    // CameraDelta.w = 1: głębia 0..1 (rzutowanie "zero to one"), inaczej -1..1 jak w OpenGL.
    float ndcZ = CameraDelta.w > 0.5 ? depth : depth * 2.0 - 1.0;
    vec4 here = InvViewProj * vec4(texCoord * 2.0 - 1.0, ndcZ, 1.0);
    here /= here.w;
    vec4 before = PrevViewProj * vec4(here.xyz + CameraDelta.xyz, 1.0);

    vec3 color = texture(InSampler, texCoord).rgb;
    if (before.w <= 0.0 || nearness(texCoord) > UI_NEARNESS) {
        fragColor = vec4(grade(color), 1.0);
        return;
    }

    vec2 velocity = (texCoord - (before.xy / before.w * 0.5 + 0.5)) * strength;
    float length2 = length(velocity);
    if (length2 > maxLength) {
        velocity *= maxLength / length2;
    }

    float pixels = length(velocity / texel);
    if (pixels < 1.0) {
        fragColor = vec4(grade(color), 1.0);
        return;
    }

    // Tyle próbek, ile pikseli ma smuga (co drugi), z przesunięciem zależnym od piksela zamiast pasków.
    int samples = clamp(int(pixels * 0.5) + 2, 2, MAX_SAMPLES);
    float offset = noise(gl_FragCoord.xy) - 0.5;
    vec3 sum = vec3(0.0);
    float count = 0.0;
    for (int i = 0; i < MAX_SAMPLES; i++) {
        if (i >= samples) {
            break;
        }

        float t = (float(i) + 0.5 + offset) / float(samples) - 0.5;
        vec2 at = texCoord + velocity * t;
        if (nearness(at) > UI_NEARNESS) {
            continue;
        }

        vec3 c = texture(InSampler, at).rgb;
        // Średnia z kwadratów (bliżej światła liniowego): jasne punkty nie szarzeją w smudze.
        sum += c * c;
        count += 1.0;
    }

    fragColor = vec4(grade(count > 0.0 ? sqrt(sum / count) : color), 1.0);
}
