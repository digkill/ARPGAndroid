#ifndef VULKAN_BUFFERS_H
#define VULKAN_BUFFERS_H

#include <jni.h>
#include <vulkan/vulkan.h>

// Структура для хранения буфера и его памяти
struct BufferData {
    VkBuffer buffer;
    VkDeviceMemory memory;
};

// Вспомогательная функция для поиска подходящего типа памяти
uint32_t findMemoryType(VkPhysicalDevice physicalDevice, uint32_t typeFilter, VkMemoryPropertyFlags properties);

BufferData createVertexBuffer(VkPhysicalDevice physicalDevice, VkDevice device, VkCommandPool commandPool, VkQueue queue, JNIEnv* env, jobject vertices, uint32_t count);
BufferData createIndexBuffer(VkPhysicalDevice physicalDevice, VkDevice device, VkCommandPool commandPool, VkQueue queue, JNIEnv* env, jobject indices, uint32_t count, int type);
void cleanupBuffers(VkDevice device);

#endif // VULKAN_BUFFERS_H
