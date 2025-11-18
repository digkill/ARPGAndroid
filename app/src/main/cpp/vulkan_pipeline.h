#ifndef VULKAN_PIPELINE_H
#define VULKAN_PIPELINE_H

#include <vulkan/vulkan.h>

VkRenderPass createRenderPass(VkDevice device, VkFormat swapchainFormat);
void destroyRenderPass(VkDevice device, VkRenderPass renderPass);
VkDescriptorSetLayout createDescriptorSetLayout(VkDevice device);
void destroyDescriptorSetLayout(VkDevice device, VkDescriptorSetLayout layout);
VkPipeline createGraphicsPipeline(VkDevice device, VkRenderPass renderPass, VkDescriptorSetLayout descriptorSetLayout);
void destroyGraphicsPipeline(VkDevice device, VkPipeline pipeline);

#endif // VULKAN_PIPELINE_H

