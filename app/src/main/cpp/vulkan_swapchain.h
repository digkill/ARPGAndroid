#ifndef VULKAN_SWAPCHAIN_H
#define VULKAN_SWAPCHAIN_H

#include <vulkan/vulkan.h>
#include <vector>

VkSwapchainKHR createSwapchain(VkDevice device, VkPhysicalDevice physicalDevice, VkSurfaceKHR surface, uint32_t width, uint32_t height, std::vector<VkImage>& swapchainImages);
void destroySwapchain(VkDevice device, VkSwapchainKHR swapchain);

void createImageViews(VkDevice device, const std::vector<VkImage>& swapchainImages, VkFormat swapchainFormat, std::vector<VkImageView>& swapchainImageViews);
void destroyImageViews(VkDevice device, std::vector<VkImageView>& swapchainImageViews);

void createFramebuffers(VkDevice device, std::vector<VkFramebuffer>& swapchainFramebuffers, const std::vector<VkImageView>& swapchainImageViews, VkRenderPass renderPass, VkExtent2D swapchainExtent);
void destroyFramebuffers(VkDevice device, std::vector<VkFramebuffer>& swapchainFramebuffers);

#endif // VULKAN_SWAPCHAIN_H
