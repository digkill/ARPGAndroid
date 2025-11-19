#version 450

layout(location = 0) in vec3 inPosition;
layout(location = 1) in vec2 inUV;

layout(push_constant) uniform PushConstants {
    mat4 mvp;
    mat4 model;
} pc;

layout(location = 0) out vec2 fragUV;
layout(location = 1) out vec3 fragWorldPos;
layout(location = 2) out vec3 fragNormal;

void main() {
    gl_Position = pc.mvp * vec4(inPosition, 1.0);
    fragUV = inUV;
    fragWorldPos = (pc.model * vec4(inPosition, 1.0)).xyz;
    // Простая нормаль (можно улучшить, добавив нормали из модели)
    fragNormal = normalize(cross(
        dFdx(fragWorldPos),
        dFdy(fragWorldPos)
    ));
}
