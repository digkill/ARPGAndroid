#ifndef VULKAN_INSTANCE_H
#define VULKAN_INSTANCE_H

#include <vulkan/vulkan.h>

VkInstance createVulkanInstance();
void destroyVulkanInstance(VkInstance instance);

#endif // VULKAN_INSTANCE_H

