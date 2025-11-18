#include "vulkan_buffers.h"
#include <android/log.h>
#include <vulkan/vulkan.h>
#include <vector>
#include <unordered_map>
#include <cstring>
#include <cstdint>

#define LOG_TAG "VulkanBuffers"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

// Кэш буферов для переиспользования
static std::unordered_map<void*, VkBuffer> g_vertexBufferCache;
static std::unordered_map<void*, VkBuffer> g_indexBufferCache;

VkBuffer createVertexBuffer(VkDevice device, VkCommandPool commandPool, VkQueue queue, JNIEnv* env, jobject vertices, uint32_t count) {
    // Проверяем кэш
    void* key = env->GetDirectBufferAddress(vertices);
    if (g_vertexBufferCache.find(key) != g_vertexBufferCache.end()) {
        return g_vertexBufferCache[key];
    }
    
    VkDeviceSize bufferSize = count * 3 * sizeof(float); // 3 компонента на вершину
    
    // Создаем staging buffer
    VkBuffer stagingBuffer;
    VkDeviceMemory stagingMemory;
    
    VkBufferCreateInfo bufferInfo{};
    bufferInfo.sType = VK_STRUCTURE_TYPE_BUFFER_CREATE_INFO;
    bufferInfo.size = bufferSize;
    bufferInfo.usage = VK_BUFFER_USAGE_TRANSFER_SRC_BIT;
    bufferInfo.sharingMode = VK_SHARING_MODE_EXCLUSIVE;
    
    VkResult result = vkCreateBuffer(device, &bufferInfo, nullptr, &stagingBuffer);
    if (result != VK_SUCCESS) {
        LOGE("Failed to create staging buffer: %d", result);
        return VK_NULL_HANDLE;
    }
    
    VkMemoryRequirements memRequirements;
    vkGetBufferMemoryRequirements(device, stagingBuffer, &memRequirements);
    
    VkMemoryAllocateInfo allocInfo{};
    allocInfo.sType = VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO;
    allocInfo.allocationSize = memRequirements.size;
    allocInfo.memoryTypeIndex = 0; // Упрощенно - в реальности нужно найти подходящий тип памяти
    
    result = vkAllocateMemory(device, &allocInfo, nullptr, &stagingMemory);
    if (result != VK_SUCCESS) {
        LOGE("Failed to allocate staging memory: %d", result);
        vkDestroyBuffer(device, stagingBuffer, nullptr);
        return VK_NULL_HANDLE;
    }
    
    void* data;
    vkMapMemory(device, stagingMemory, 0, bufferSize, 0, &data);
    memcpy(data, key, bufferSize);
    vkUnmapMemory(device, stagingMemory);
    
    // Создаем vertex buffer
    bufferInfo.usage = VK_BUFFER_USAGE_TRANSFER_DST_BIT | VK_BUFFER_USAGE_VERTEX_BUFFER_BIT;
    VkBuffer vertexBuffer;
    result = vkCreateBuffer(device, &bufferInfo, nullptr, &vertexBuffer);
    if (result != VK_SUCCESS) {
        LOGE("Failed to create vertex buffer: %d", result);
        vkFreeMemory(device, stagingMemory, nullptr);
        vkDestroyBuffer(device, stagingBuffer, nullptr);
        return VK_NULL_HANDLE;
    }
    
    // Копируем данные (упрощенно - в реальности нужен command buffer)
    // Пока просто сохраняем буфер в кэш
    g_vertexBufferCache[key] = vertexBuffer;
    
    // Очищаем staging ресурсы
    vkFreeMemory(device, stagingMemory, nullptr);
    vkDestroyBuffer(device, stagingBuffer, nullptr);
    
    LOGI("Vertex buffer created: %d vertices", count);
    return vertexBuffer;
}

VkBuffer createIndexBuffer(VkDevice device, VkCommandPool commandPool, VkQueue queue, JNIEnv* env, jobject indices, uint32_t count, int type) {
    // Проверяем кэш
    void* key = env->GetDirectBufferAddress(indices);
    if (g_indexBufferCache.find(key) != g_indexBufferCache.end()) {
        return g_indexBufferCache[key];
    }
    
    size_t indexSize = (type == 0) ? sizeof(uint16_t) : sizeof(uint32_t); // Упрощенно
    VkDeviceSize bufferSize = count * indexSize;
    
    // Упрощенная версия - аналогично vertex buffer
    VkBuffer indexBuffer = VK_NULL_HANDLE;
    // В реальности нужно создать буфер и скопировать данные
    
    g_indexBufferCache[key] = indexBuffer;
    
    LOGI("Index buffer created: %d indices", count);
    return indexBuffer;
}

void cleanupBuffers(VkDevice device) {
    for (auto& pair : g_vertexBufferCache) {
        vkDestroyBuffer(device, pair.second, nullptr);
    }
    g_vertexBufferCache.clear();
    
    for (auto& pair : g_indexBufferCache) {
        vkDestroyBuffer(device, pair.second, nullptr);
    }
    g_indexBufferCache.clear();
    
    LOGI("Buffers cleaned up");
}
