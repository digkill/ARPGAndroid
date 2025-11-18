#ifndef VULKAN_DEVICE_H
#define VULKAN_DEVICE_H

#include <vulkan/vulkan.h>

VkPhysicalDevice selectPhysicalDevice(VkInstance instance);
VkDevice createLogicalDevice(VkPhysicalDevice physicalDevice, VkSurfaceKHR surface);
void destroyLogicalDevice(VkDevice device);

#endif // VULKAN_DEVICE_H

