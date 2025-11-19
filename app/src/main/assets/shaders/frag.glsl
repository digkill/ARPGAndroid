#version 450

layout(location = 0) in vec2 fragUV;
layout(location = 1) in vec3 fragWorldPos;
layout(location = 2) in vec3 fragNormal;

layout(location = 0) out vec4 outColor;

// Направление солнца (сверху)
const vec3 sunDirection = normalize(vec3(0.3, 1.0, 0.2));
const vec3 sunColor = vec3(1.0, 0.95, 0.8); // Теплый солнечный свет
const vec3 ambientColor = vec3(0.3, 0.3, 0.4); // Небесный свет
const float sunIntensity = 1.2;

void main() {
    // Базовый цвет (можно заменить на текстуру)
    vec3 baseColor = vec3(0.8, 0.8, 0.8);
    
    // Простая текстура-заглушка (шахматная доска для проверки UV)
    vec2 grid = floor(fragUV * 8.0);
    float checker = mod(grid.x + grid.y, 2.0);
    baseColor = mix(baseColor * 0.7, baseColor, checker);
    
    // Нормализуем нормаль
    vec3 normal = normalize(fragNormal);
    
    // Вычисляем освещение
    float NdotL = max(dot(normal, sunDirection), 0.0);
    
    // Диффузное освещение от солнца
    vec3 diffuse = sunColor * sunIntensity * NdotL;
    
    // Окружающее освещение
    vec3 ambient = ambientColor * 0.3;
    
    // Финальный цвет
    vec3 finalColor = baseColor * (diffuse + ambient);
    
    // Тонирование для атмосферы
    finalColor = pow(finalColor, vec3(1.0 / 2.2)); // Gamma correction
    
    outColor = vec4(finalColor, 1.0);
}
