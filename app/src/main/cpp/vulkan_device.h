#ifndef VULKAN_DEVICE_H
#define VULKAN_DEVICE_H

#include <vulkan/vulkan.h>
#include <vector>

VkPhysicalDevice selectPhysicalDevice(VkInstance instance);
VkDevice createLogicalDevice(VkPhysicalDevice physicalDevice, VkSurfaceKHR surface, uint32_t* graphicsQueueFamilyIndex);
void destroyLogicalDevice(VkDevice device);

VkCommandPool createCommandPool(VkDevice device, uint32_t queueFamilyIndex);
void destroyCommandPool(VkDevice device, VkCommandPool commandPool);

void createCommandBuffers(VkDevice device, VkCommandPool commandPool, std::vector<VkCommandBuffer>& commandBuffers, uint32_t count);

#endif // VULKAN_DEVICE_H
