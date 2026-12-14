#version 150

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 CameraPos;

out vec2 localUV;
out vec2 planePos;
out float viewDist;
out float heightAboveBase;
flat out vec3 hazeColor;
flat out float heatIntensity;
flat out vec4 edgeFlags;
flat out int isTopFace;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vec3 wp = Position + CameraPos;
    int mask = UV2.x & 15;
    int axis = (UV2.x >> 4) & 3;
    planePos = (axis == 0) ? wp.xy : ((axis == 1) ? wp.zy : wp.xz);
    viewDist = length(Position);
    localUV = UV0;
    heightAboveBase = (float(UV2.y) / 32767.0) * 4.0;
    hazeColor = Color.rgb;
    heatIntensity = Color.a;
    edgeFlags = vec4(
        (mask & 1) != 0 ? 1.0 : 0.0,
        (mask & 2) != 0 ? 1.0 : 0.0,
        (mask & 4) != 0 ? 1.0 : 0.0,
        (mask & 8) != 0 ? 1.0 : 0.0
    );
    isTopFace = (axis == 2) ? 1 : 0;
}
