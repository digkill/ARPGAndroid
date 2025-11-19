
#include "vulkan_buffers.h"
#include <android/log.h>
#include <vector>
#include <unordered_map>
#include <cstring>

#define LOG_TAG "VulkanBuffers"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

// Кэш для буферов
static std::unordered_map<void*, BufferData> g_vertexBufferCache;
static std::unordered_map<void*, BufferData> g_indexBufferCache;

// Вспомогательная функция для поиска подходящего типа памяти
uint32_t findMemoryType(VkPhysicalDevice physicalDevice, uint32_t typeFilter, VkMemoryPropertyFlags properties) {
    VkPhysicalDeviceMemoryProperties memProperties;
    vkGetPhysicalDeviceMemoryProperties(physicalDevice, &memProperties);

    for (uint32_t i = 0; i < memProperties.memoryTypeCount; i++) {
        if ((typeFilter & (1 << i)) && (memProperties.memoryTypes[i].propertyFlags & properties) == properties) {
            return i;
        }
    }

    LOGE("Failed to find suitable memory type!");
    return -1;
}

// Вспомогательная функция для создания буфера и копирования данных
static BufferData createBuffer(VkPhysicalDevice physicalDevice, VkDevice device, VkCommandPool commandPool, VkQueue queue, void* data, VkDeviceSize bufferSize, VkBufferUsageFlags usage) {
    // 1. Создаем staging buffer (в памяти CPU)
    VkBuffer stagingBuffer;
    VkDeviceMemory stagingBufferMemory;

    VkBufferCreateInfo bufferInfo{};
    bufferInfo.sType = VK_STRUCTURE_TYPE_BUFFER_CREATE_INFO;
    bufferInfo.size = bufferSize;
    bufferInfo.usage = VK_BUFFER_USAGE_TRANSFER_SRC_BIT;
    bufferInfo.sharingMode = VK_SHARING_MODE_EXCLUSIVE;

    if (vkCreateBuffer(device, &bufferInfo, nullptr, &stagingBuffer) != VK_SUCCESS) {
        LOGE("Failed to create staging buffer!");
        return {VK_NULL_HANDLE, VK_NULL_HANDLE};
    }

    VkMemoryRequirements memRequirements;
    vkGetBufferMemoryRequirements(device, stagingBuffer, &memRequirements);

    VkMemoryAllocateInfo allocInfo{};
    allocInfo.sType = VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO;
    allocInfo.allocationSize = memRequirements.size;
    allocInfo.memoryTypeIndex = findMemoryType(physicalDevice, memRequirements.memoryTypeBits, VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK_MEMORY_PROPERTY_HOST_COHERENT_BIT);

    if (vkAllocateMemory(device, &allocInfo, nullptr, &stagingBufferMemory) != VK_SUCCESS) {
        LOGE("Failed to allocate staging buffer memory!");
        vkDestroyBuffer(device, stagingBuffer, nullptr);
        return {VK_NULL_HANDLE, VK_NULL_HANDLE};
    }

    vkBindBufferMemory(device, stagingBuffer, stagingBufferMemory, 0);

    // Копируем данные в staging buffer
    void* mappedData;
    vkMapMemory(device, stagingBufferMemory, 0, bufferSize, 0, &mappedData);
    memcpy(mappedData, data, (size_t)bufferSize);
    vkUnmapMemory(device, stagingBufferMemory);

    // 2. Создаем конечный буфер (в памяти GPU)
    BufferData resultBuffer;
    bufferInfo.usage = usage | VK_BUFFER_USAGE_TRANSFER_DST_BIT;

    if (vkCreateBuffer(device, &bufferInfo, nullptr, &resultBuffer.buffer) != VK_SUCCESS) {
        LOGE("Failed to create device buffer!");
        vkDestroyBuffer(device, stagingBuffer, nullptr);
        vkFreeMemory(device, stagingBufferMemory, nullptr);
        return {VK_NULL_HANDLE, VK_NULL_HANDLE};
    }

    vkGetBufferMemoryRequirements(device, resultBuffer.buffer, &memRequirements);

    allocInfo.allocationSize = memRequirements.size;
    allocInfo.memoryTypeIndex = findMemoryType(physicalDevice, memRequirements.memoryTypeBits, VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT);

    if (vkAllocateMemory(device, &allocInfo, nullptr, &resultBuffer.memory) != VK_SUCCESS) {
        LOGE("Failed to allocate device buffer memory!");
        vkDestroyBuffer(device, stagingBuffer, nullptr);
        vkFreeMemory(device, stagingBufferMemory, nullptr);
        vkDestroyBuffer(device, resultBuffer.buffer, nullptr);
        return {VK_NULL_HANDLE, VK_NULL_HANDLE};
    }

    vkBindBufferMemory(device, resultBuffer.buffer, resultBuffer.memory, 0);

    // 3. Копируем данные из staging в конечный буфер через command buffer
    VkCommandBufferAllocateInfo cmdAllocInfo{};
    cmdAllocInfo.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO;
    cmdAllocInfo.level = VK_COMMAND_BUFFER_LEVEL_PRIMARY;
    cmdAllocInfo.commandPool = commandPool;
    cmdAllocInfo.commandBufferCount = 1;

    VkCommandBuffer commandBuffer;
    vkAllocateCommandBuffers(device, &cmdAllocInfo, &commandBuffer);

    VkCommandBufferBeginInfo beginInfo{};
    beginInfo.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO;
    beginInfo.flags = VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT;
    vkBeginCommandBuffer(commandBuffer, &beginInfo);

    VkBufferCopy copyRegion{};
    copyRegion.size = bufferSize;
    vkCmdCopyBuffer(commandBuffer, stagingBuffer, resultBuffer.buffer, 1, &copyRegion);

    vkEndCommandBuffer(commandBuffer);

    VkSubmitInfo submitInfo{};
    submitInfo.sType = VK_STRUCTURE_TYPE_SUBMIT_INFO;
    submitInfo.commandBufferCount = 1;
    submitInfo.pCommandBuffers = &commandBuffer;

    vkQueueSubmit(queue, 1, &submitInfo, VK_NULL_HANDLE);
    vkQueueWaitIdle(queue); // Ждем завершения копирования

    vkFreeCommandBuffers(device, commandPool, 1, &commandBuffer);

    // 4. Очищаем staging ресурсы
    vkDestroyBuffer(device, stagingBuffer, nullptr);
    vkFreeMemory(device, stagingBufferMemory, nullptr);

    return resultBuffer;
}

BufferData createVertexBuffer(VkPhysicalDevice physicalDevice, VkDevice device, VkCommandPool commandPool, VkQueue queue, JNIEnv* env, jobject vertices, uint32_t count) {
    void* key = env->GetDirectBufferAddress(vertices);
    if (g_vertexBufferCache.count(key)) {
        return g_vertexBufferCache[key];
    }

    VkDeviceSize bufferSize = count * 3 * sizeof(float); // 3 float-компонента на вершину
    BufferData vertexBuffer = createBuffer(physicalDevice, device, commandPool, queue, key, bufferSize, VK_BUFFER_USAGE_VERTEX_BUFFER_BIT);

    if (vertexBuffer.buffer != VK_NULL_HANDLE) {
        g_vertexBufferCache[key] = vertexBuffer;
        LOGI("Vertex buffer created: %d vertices", count);
    }
    return vertexBuffer;
}

BufferData createIndexBuffer(VkPhysicalDevice physicalDevice, VkDevice device, VkCommandPool commandPool, VkQueue queue, JNIEnv* env, jobject indices, uint32_t count, int type) {
    void* key = env->GetDirectBufferAddress(indices);
    if (g_indexBufferCache.count(key)) {
        return g_indexBufferCache[key];
    }

    size_t indexSize = (type == 0) ? sizeof(uint16_t) : sizeof(uint32_t);
    VkDeviceSize bufferSize = count * indexSize;
    BufferData indexBuffer = createBuffer(physicalDevice, device, commandPool, queue, key, bufferSize, VK_BUFFER_USAGE_INDEX_BUFFER_BIT);

    if (indexBuffer.buffer != VK_NULL_HANDLE) {
        g_indexBufferCache[key] = indexBuffer;
        LOGI("Index buffer created: %d indices", count);
    }
    return indexBuffer;
}

void cleanupBuffers(VkDevice device) {
    for (auto const& [key, val] : g_vertexBufferCache) {
        vkDestroyBuffer(device, val.buffer, nullptr);
        vkFreeMemory(device, val.memory, nullptr);
    }
    g_vertexBufferCache.clear();

    for (auto const& [key, val] : g_indexBufferCache) {
        vkDestroyBuffer(device, val.buffer, nullptr);
        vkFreeMemory(device, val.memory, nullptr);
    }
    g_indexBufferCache.clear();

    LOGI("Buffers cleaned up");
}
