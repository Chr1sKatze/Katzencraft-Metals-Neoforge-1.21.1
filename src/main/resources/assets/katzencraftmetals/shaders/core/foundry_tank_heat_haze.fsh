#version 150

uniform sampler2D Sampler0;
uniform vec2 HazeScreenSize;
uniform float HazeTime;
uniform vec4 HazeParams;

in vec2 localUV;
in vec2 planePos;
in float viewDist;
in float heightAboveBase;
flat in vec3 hazeColor;
flat in float heatIntensity;
flat in vec4 edgeFlags;
flat in int isTopFace;

out vec4 fragColor;

float hash21(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float vnoise2(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);

    float n00 = hash21(i);
    float n10 = hash21(i + vec2(1.0, 0.0));
    float n01 = hash21(i + vec2(0.0, 1.0));
    float n11 = hash21(i + vec2(1.0, 1.0));

    return mix(mix(n00, n10, u.x), mix(n01, n11, u.x), u.y);
}

void main() {
    vec4 ef = mix(
        vec4(1.0),
        smoothstep(vec4(0.0), vec4(0.14, 0.14, 0.05, 0.14), vec4(localUV.x, 1.0 - localUV.x, localUV.y, 1.0 - localUV.y)),
        edgeFlags
    );
    float edgeFade = ef.x * ef.y * ef.z * ef.w;

    float distFade = (1.0 - smoothstep(18.0, 28.0, viewDist)) / (1.0 + viewDist * 0.035);
    float heightFalloff = 1.0 - 0.35 * clamp(heightAboveBase / 3.5, 0.0, 1.0);
    float effectStrength = edgeFade * heightFalloff * heatIntensity * distFade * HazeParams.y;
    if (effectStrength < 0.004) {
        discard;
    }

    float nx;
    float ny;
    float fogDensity;
    if (isTopFace == 0) {
        // Axis-aligned 2D rising convection plumes with shared organic meander warp.
        float w = vnoise2(vec2(planePos.x * 1.4, planePos.y * 0.9 - HazeTime * 0.85)) - 0.5;
        vec2 p = vec2(planePos.x + w * 0.55, planePos.y);

        float broadX = vnoise2(vec2(p.x * 3.0, p.y * 1.8 - HazeTime * 2.2));
        float fineX  = vnoise2(vec2(p.x * 6.8 + 7.1, p.y * 4.2 - HazeTime * 4.4));
        nx = (mix(broadX, fineX, 0.35) - 0.5) * 2.0;

        ny = (vnoise2(vec2(p.x * 3.4 + 17.3, p.y * 2.1 - HazeTime * 2.6 + 4.1)) - 0.5) * 2.0;

        float plumeA = vnoise2(vec2(p.x * 1.9 + 41.2, p.y * 1.3 - HazeTime * 0.85));
        float plumeB = vnoise2(vec2(p.x * 3.7 + 19.8, p.y * 2.6 - HazeTime * 1.65));
        fogDensity = clamp(mix(plumeA, plumeB, 0.38), 0.0, 1.0);
    } else {
        vec2 shiftA = vec2(HazeTime * 1.3, -HazeTime * 1.1);
        vec2 shiftB = vec2(-HazeTime * 2.4, HazeTime * 1.9);
        float broadX = vnoise2(planePos * 3.4 + shiftA);
        float fineX  = vnoise2(planePos * 7.2 + shiftB + vec2(5.3, 11.7));
        nx = (mix(broadX, fineX, 0.35) - 0.5) * 2.0;

        ny = (vnoise2(planePos * 3.6 - shiftA + vec2(17.3, 29.7)) - 0.5) * 2.0;

        float fogA = vnoise2(planePos * 2.1 + vec2(HazeTime * 0.65, HazeTime * 0.55) + vec2(41.2, 13.5));
        float fogB = vnoise2(planePos * 4.2 + vec2(-HazeTime * 1.15, HazeTime * 0.95) + vec2(19.8, 53.1));
        fogDensity = clamp(mix(fogA, fogB, 0.38), 0.0, 1.0);
    }

    vec2 distortWave = vec2(nx, ny * 0.55);
    vec3 upperMist = clamp(hazeColor * 0.90 + vec3(0.04), 0.0, 1.0);
    vec3 lowerGlow = clamp(hazeColor * 1.08, 0.0, 1.0);
    vec3 fogColor = mix(upperMist, lowerGlow, clamp(heightFalloff * heatIntensity, 0.0, 1.0));

    if (HazeParams.x > 0.5) {
        vec2 safeSize = max(HazeScreenSize, vec2(1.0));
        float basePixels = clamp(safeSize.y * 0.0036, 1.8, 6.6);
        vec2 pixelOffset = distortWave * (basePixels * effectStrength);
        vec2 baseUV = gl_FragCoord.xy / safeSize;
        vec2 refractedUV = clamp(baseUV + pixelOffset / safeSize, vec2(0.001), vec2(0.999));

        // 5-tap soft-focus heat blur behind the refracted tank air.
        vec2 blurStep = vec2(clamp(safeSize.y * 0.0020, 1.0, 3.6) * effectStrength) / safeSize;
        vec3 blurred = texture(Sampler0, refractedUV).rgb * 0.40
                + texture(Sampler0, clamp(refractedUV + vec2( blurStep.x,  blurStep.y), vec2(0.001), vec2(0.999))).rgb * 0.15
                + texture(Sampler0, clamp(refractedUV + vec2(-blurStep.x,  blurStep.y), vec2(0.001), vec2(0.999))).rgb * 0.15
                + texture(Sampler0, clamp(refractedUV + vec2( blurStep.x, -blurStep.y), vec2(0.001), vec2(0.999))).rgb * 0.15
                + texture(Sampler0, clamp(refractedUV + vec2(-blurStep.x, -blurStep.y), vec2(0.001), vec2(0.999))).rgb * 0.15;

        float fogMix = clamp((0.10 + 0.17 * fogDensity) * effectStrength, 0.0, 0.30);
        vec3 finalRgb = mix(blurred, fogColor, fogMix);
        fragColor = vec4(finalRgb, smoothstep(0.0, 0.14, edgeFade));
    } else {
        // Iris/shader-pack safe fallback: organic billowing furnace fog without FBO blit.
        float alpha = clamp((0.09 + 0.14 * fogDensity) * effectStrength, 0.0, 0.24);
        fragColor = vec4(fogColor, alpha);
    }
}
