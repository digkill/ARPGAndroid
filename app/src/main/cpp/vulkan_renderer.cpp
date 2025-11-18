#include <jni.h>
#include <android/log.h>
#include <android/native_window_jni.h>
#include <vulkan/vulkan.h>
#include <vulkan/vulkan_android.h>
#include "vulkan_instance.h"
#include "vulkan_device.h"
#include "vulkan_swapchain.h"
#include "vulkan_pipeline.h"
#include "vulkan_buffers.h"
#include <unordered_map>
#include <vector>
#include <cstring>

#define LOG_TAG "VulkanRenderer"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)

// Глобальные структуры для хранения состояния Vulkan
struct VulkanContext {
    VkInstance instance = VK_NULL_HANDLE;
    VkPhysicalDevice physicalDevice = VK_NULL_HANDLE;
    VkDevice device = VK_NULL_HANDLE;
    VkSurfaceKHR surface = VK_NULL_HANDLE;
    VkSwapchainKHR swapchain = VK_NULL_HANDLE;
    VkRenderPass renderPass = VK_NULL_HANDLE;
    VkCommandPool commandPool = VK_NULL_HANDLE;
    VkQueue graphicsQueue = VK_NULL_HANDLE;
    uint32_t graphicsQueueFamilyIndex = 0;
    std::vector<VkImage> swapchainImages;
    std::vector<VkImageView> swapchainImageViews;
    std::vector<VkFramebuffer> swapchainFramebuffers;
    std::vector<VkCommandBuffer> commandBuffers;
    VkFormat swapchainFormat = VK_FORMAT_UNDEFINED;
    VkExtent2D swapchainExtent{};
};

static VulkanContext g_context;

extern "C" {

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_createVulkanInstance(JNIEnv *env, jobject thiz) {
    LOGI("createVulkanInstance called");
    g_context.instance = createVulkanInstance();
    return reinterpret_cast<jlong>(g_context.instance);
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_destroyVulkanInstance(JNIEnv *env, jobject thiz, jlong instance) {
    LOGI("destroyVulkanInstance called");
    destroyVulkanInstance(g_context.instance);
    g_context.instance = VK_NULL_HANDLE;
}

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_selectPhysicalDevice(JNIEnv *env, jobject thiz, jlong instance) {
    LOGI("selectPhysicalDevice called");
    g_context.physicalDevice = selectPhysicalDevice(g_context.instance);
    return reinterpret_cast<jlong>(g_context.physicalDevice);
}

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_createSurface(JNIEnv *env, jobject thiz, jlong instance, jobject surface) {
    LOGI("createSurface called");
    
    VkAndroidSurfaceCreateInfoKHR createInfo{};
    createInfo.sType = VK_STRUCTURE_TYPE_ANDROID_SURFACE_CREATE_INFO_KHR;
    createInfo.window = ANativeWindow_fromSurface(env, surface);
    
    VkResult result = vkCreateAndroidSurfaceKHR(g_context.instance, &createInfo, nullptr, &g_context.surface);
    if (result != VK_SUCCESS) {
        LOGE("Failed to create Android surface: %d", result);
        return 0;
    }
    
    LOGI("Android surface created successfully");
    return reinterpret_cast<jlong>(g_context.surface);
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_destroySurface(JNIEnv *env, jobject thiz, jlong instance, jlong surface) {
    LOGI("destroySurface called");
    if (g_context.surface != VK_NULL_HANDLE) {
        vkDestroySurfaceKHR(g_context.instance, g_context.surface, nullptr);
        g_context.surface = VK_NULL_HANDLE;
    }
}

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_createLogicalDevice(JNIEnv *env, jobject thiz, jlong physicalDevice, jlong surface) {
    LOGI("createLogicalDevice called");
    g_context.device = createLogicalDevice(g_context.physicalDevice, g_context.surface);
    
    if (g_context.device != VK_NULL_HANDLE) {
        // Получаем очередь
        vkGetDeviceQueue(g_context.device, 0, 0, &g_context.graphicsQueue);
    }
    
    return reinterpret_cast<jlong>(g_context.device);
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_destroyLogicalDevice(JNIEnv *env, jobject thiz, jlong device) {
    LOGI("destroyLogicalDevice called");
    destroyLogicalDevice(g_context.device);
    g_context.device = VK_NULL_HANDLE;
    g_context.graphicsQueue = VK_NULL_HANDLE;
}

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_createSwapchain(JNIEnv *env, jobject thiz, jlong device, jlong surface, jint width, jint height) {
    LOGI("createSwapchain called: %dx%d", width, height);
    
    // Получаем формат поверхности
    uint32_t formatCount;
    vkGetPhysicalDeviceSurfaceFormatsKHR(g_context.physicalDevice, g_context.surface, &formatCount, nullptr);
    std::vector<VkSurfaceFormatKHR> formats(formatCount);
    vkGetPhysicalDeviceSurfaceFormatsKHR(g_context.physicalDevice, g_context.surface, &formatCount, formats.data());
    g_context.swapchainFormat = formats[0].format;
    
    g_context.swapchain = createSwapchain(g_context.device, g_context.physicalDevice, g_context.surface, width, height);
    return reinterpret_cast<jlong>(g_context.swapchain);
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_destroySwapchain(JNIEnv *env, jobject thiz, jlong device, jlong swapchain) {
    LOGI("destroySwapchain called");
    destroySwapchain(g_context.device, g_context.swapchain);
    g_context.swapchain = VK_NULL_HANDLE;
}

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_createRenderPass(JNIEnv *env, jobject thiz, jlong device, jlong format) {
    LOGI("createRenderPass called");
    VkFormat swapchainFormat = (format != 0) ? static_cast<VkFormat>(format) : g_context.swapchainFormat;
    if (swapchainFormat == VK_FORMAT_UNDEFINED) {
        swapchainFormat = VK_FORMAT_B8G8R8A8_SRGB; // Формат по умолчанию
    }
    g_context.renderPass = createRenderPass(g_context.device, swapchainFormat);
    return reinterpret_cast<jlong>(g_context.renderPass);
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_destroyRenderPass(JNIEnv *env, jobject thiz, jlong device, jlong renderPass) {
    LOGI("destroyRenderPass called");
    destroyRenderPass(g_context.device, g_context.renderPass);
    g_context.renderPass = VK_NULL_HANDLE;
}

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_createCommandPool(JNIEnv *env, jobject thiz, jlong device) {
    LOGI("createCommandPool called");
    
    VkCommandPoolCreateInfo poolInfo{};
    poolInfo.sType = VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO;
    poolInfo.flags = VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT;
    poolInfo.queueFamilyIndex = 0; // Упрощенно
    
    VkResult result = vkCreateCommandPool(g_context.device, &poolInfo, nullptr, &g_context.commandPool);
    if (result != VK_SUCCESS) {
        LOGE("Failed to create command pool: %d", result);
        return 0;
    }
    
    LOGI("Command pool created successfully");
    return reinterpret_cast<jlong>(g_context.commandPool);
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_destroyCommandPool(JNIEnv *env, jobject thiz, jlong device, jlong commandPool) {
    LOGI("destroyCommandPool called");
    if (g_context.commandPool != VK_NULL_HANDLE) {
        vkDestroyCommandPool(g_context.device, g_context.commandPool, nullptr);
        g_context.commandPool = VK_NULL_HANDLE;
    }
}

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_beginFrame(JNIEnv *env, jobject thiz, jlong device, jlong swapchain, jlong renderPass) {
    LOGI("beginFrame called");
    // Упрощенная версия - в реальности нужна синхронизация и получение изображения из swapchain
    // Пока возвращаем заглушку
    return 0;
}

JNIEXPORT jboolean JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_endFrame(JNIEnv *env, jobject thiz, jlong device, jlong swapchain, jlong commandBuffer) {
    LOGI("endFrame called");
    // Упрощенная версия - в реальности нужна отправка команд и представление изображения
    return JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_clearScreen(JNIEnv *env, jobject thiz, jlong commandBuffer, jfloat r, jfloat g, jfloat b, jfloat a) {
    LOGI("clearScreen called: rgba(%.2f, %.2f, %.2f, %.2f)", r, g, b, a);
    // Упрощенная версия - в реальности нужно записать команды очистки в command buffer
}

// VulkanMeshRenderer functions

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanMeshRenderer_createDescriptorSetLayout(JNIEnv *env, jobject thiz, jlong device) {
    LOGI("createDescriptorSetLayout called");
    VkDescriptorSetLayout layout = createDescriptorSetLayout(g_context.device);
    return reinterpret_cast<jlong>(layout);
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanMeshRenderer_destroyDescriptorSetLayout(JNIEnv *env, jobject thiz, jlong device, jlong layout) {
    LOGI("destroyDescriptorSetLayout called");
    destroyDescriptorSetLayout(g_context.device, reinterpret_cast<VkDescriptorSetLayout>(layout));
}

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanMeshRenderer_createGraphicsPipeline(JNIEnv *env, jobject thiz, jlong device, jlong renderPass, jlong descriptorSetLayout) {
    LOGI("createGraphicsPipeline called");
    VkPipeline pipeline = createGraphicsPipeline(g_context.device, g_context.renderPass, reinterpret_cast<VkDescriptorSetLayout>(descriptorSetLayout));
    return reinterpret_cast<jlong>(pipeline);
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanMeshRenderer_destroyGraphicsPipeline(JNIEnv *env, jobject thiz, jlong device, jlong pipeline) {
    LOGI("destroyGraphicsPipeline called");
    destroyGraphicsPipeline(g_context.device, reinterpret_cast<VkPipeline>(pipeline));
}

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanMeshRenderer_getOrCreateVertexBuffer(JNIEnv *env, jobject thiz, jlong device, jlong commandPool, jobject vertices, jint count) {
    LOGI("getOrCreateVertexBuffer called: count=%d", count);
    VkBuffer buffer = createVertexBuffer(g_context.device, g_context.commandPool, g_context.graphicsQueue, env, vertices, count);
    return reinterpret_cast<jlong>(buffer);
}

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanMeshRenderer_getOrCreateIndexBuffer(JNIEnv *env, jobject thiz, jlong device, jlong commandPool, jobject indices, jint count, jint type) {
    LOGI("getOrCreateIndexBuffer called: count=%d, type=%d", count, type);
    VkBuffer buffer = createIndexBuffer(g_context.device, g_context.commandPool, g_context.graphicsQueue, env, indices, count, type);
    return reinterpret_cast<jlong>(buffer);
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanMeshRenderer_drawMesh(JNIEnv *env, jobject thiz, jlong commandBuffer, jlong pipeline, jlong descriptorSetLayout, jlong vertexBuffer, jlong indexBuffer, jint vertexCount, jint indexCount, jint indexType, jfloatArray mvpMatrix) {
    LOGI("drawMesh called: vertices=%d, indices=%d", vertexCount, indexCount);
    // Упрощенная версия - в реальности нужно записать команды рисования в command buffer
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanMeshRenderer_cleanupBuffers(JNIEnv *env, jobject thiz, jlong device) {
    LOGI("cleanupBuffers called");
    cleanupBuffers(g_context.device);
}

} // extern "C"
