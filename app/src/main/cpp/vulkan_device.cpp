#include "vulkan_device.h"
#include "vulkan_instance.h"
#include <android/log.h>
#include <vulkan/vulkan.h>
#include <vector>

#define LOG_TAG "VulkanDevice"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

VkPhysicalDevice selectPhysicalDevice(VkInstance instance) {
    uint32_t deviceCount = 0;
    vkEnumeratePhysicalDevices(instance, &deviceCount, nullptr);
    
    if (deviceCount == 0) {
        LOGE("No Vulkan-capable devices found");
        return VK_NULL_HANDLE;
    }
    
    std::vector<VkPhysicalDevice> devices(deviceCount);
    vkEnumeratePhysicalDevices(instance, &deviceCount, devices.data());
    
    // Выбираем первое доступное устройство
    // В реальной реализации можно добавить проверку возможностей
    VkPhysicalDevice selectedDevice = devices[0];
    
    VkPhysicalDeviceProperties properties;
    vkGetPhysicalDeviceProperties(selectedDevice, &properties);
    LOGI("Selected device: %s", properties.deviceName);
    
    return selectedDevice;
}

VkDevice createLogicalDevice(VkPhysicalDevice physicalDevice, VkSurfaceKHR surface) {
    // Находим семейство очередей для графики
    uint32_t queueFamilyCount = 0;
    vkGetPhysicalDeviceQueueFamilyProperties(physicalDevice, &queueFamilyCount, nullptr);
    
    std::vector<VkQueueFamilyProperties> queueFamilies(queueFamilyCount);
    vkGetPhysicalDeviceQueueFamilyProperties(physicalDevice, &queueFamilyCount, queueFamilies.data());
    
    uint32_t graphicsQueueFamilyIndex = UINT32_MAX;
    for (uint32_t i = 0; i < queueFamilyCount; i++) {
        VkBool32 presentSupport = false;
        vkGetPhysicalDeviceSurfaceSupportKHR(physicalDevice, i, surface, &presentSupport);
        
        if (queueFamilies[i].queueFlags & VK_QUEUE_GRAPHICS_BIT && presentSupport) {
            graphicsQueueFamilyIndex = i;
            break;
        }
    }
    
    if (graphicsQueueFamilyIndex == UINT32_MAX) {
        LOGE("No suitable queue family found");
        return VK_NULL_HANDLE;
    }
    
    float queuePriority = 1.0f;
    VkDeviceQueueCreateInfo queueCreateInfo{};
    queueCreateInfo.sType = VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO;
    queueCreateInfo.queueFamilyIndex = graphicsQueueFamilyIndex;
    queueCreateInfo.queueCount = 1;
    queueCreateInfo.pQueuePriorities = &queuePriority;
    
    VkPhysicalDeviceFeatures deviceFeatures{};
    
    VkDeviceCreateInfo createInfo{};
    createInfo.sType = VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO;
    createInfo.pQueueCreateInfos = &queueCreateInfo;
    createInfo.queueCreateInfoCount = 1;
    createInfo.pEnabledFeatures = &deviceFeatures;
    createInfo.enabledExtensionCount = 0;
    
    VkDevice device = VK_NULL_HANDLE;
    VkResult result = vkCreateDevice(physicalDevice, &createInfo, nullptr, &device);
    
    if (result != VK_SUCCESS) {
        LOGE("Failed to create logical device: %d", result);
        return VK_NULL_HANDLE;
    }
    
    LOGI("Logical device created successfully");
    return device;
}

void destroyLogicalDevice(VkDevice device) {
    if (device != VK_NULL_HANDLE) {
        vkDestroyDevice(device, nullptr);
        LOGI("Logical device destroyed");
    }
}
