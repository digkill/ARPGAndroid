#ifndef VULKAN_BUFFERS_H
#define VULKAN_BUFFERS_H

#include <jni.h>
#include <vulkan/vulkan.h>

VkBuffer createVertexBuffer(VkDevice device, VkCommandPool commandPool, VkQueue queue, JNIEnv* env, jobject vertices, uint32_t count);
VkBuffer createIndexBuffer(VkDevice device, VkCommandPool commandPool, VkQueue queue, JNIEnv* env, jobject indices, uint32_t count, int type);
void cleanupBuffers(VkDevice device);

#endif // VULKAN_BUFFERS_H

