#include <jni.h>
#include <android/log.h>
#include <android/native_window_jni.h>
#include <android/asset_manager_jni.h>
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

bool g_isDebug = false;

struct VulkanContext {
    AAssetManager* assetManager = nullptr;
    VkInstance instance = VK_NULL_HANDLE;
    VkPhysicalDevice physicalDevice = VK_NULL_HANDLE;
    VkDevice device = VK_NULL_HANDLE;
    VkSurfaceKHR surface = VK_NULL_HANDLE;
    VkSwapchainKHR swapchain = VK_NULL_HANDLE;
    VkRenderPass renderPass = VK_NULL_HANDLE;
    VkPipelineLayout pipelineLayout = VK_NULL_HANDLE;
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

void bindPipelineAndSetState(VkCommandBuffer cmd, VkPipeline pipeline) {
    vkCmdBindPipeline(cmd, VK_PIPELINE_BIND_POINT_GRAPHICS, pipeline);

    VkViewport viewport{};
    viewport.x = 0.0f;
    viewport.y = 0.0f;
    viewport.width = static_cast<float>(g_context.swapchainExtent.width);
    viewport.height = static_cast<float>(g_context.swapchainExtent.height);
    viewport.minDepth = 0.0f;
    viewport.maxDepth = 1.0f;
    vkCmdSetViewport(cmd, 0, 1, &viewport);

    VkRect2D scissor{};
    scissor.offset = {0, 0};
    scissor.extent = g_context.swapchainExtent;
    vkCmdSetScissor(cmd, 0, 1, &scissor);
}

extern "C" {

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_setDebugMode(JNIEnv *env, jobject thiz, jboolean is_debug) {
    g_isDebug = is_debug;
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_setAssetManager(JNIEnv *env, jobject thiz, jobject assetManager) {
    g_context.assetManager = AAssetManager_fromJava(env, assetManager);
}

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
    g_context.device = createLogicalDevice(g_context.physicalDevice, g_context.surface, &g_context.graphicsQueueFamilyIndex);
    
    if (g_context.device != VK_NULL_HANDLE) {
        vkGetDeviceQueue(g_context.device, g_context.graphicsQueueFamilyIndex, 0, &g_context.graphicsQueue);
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
    
    uint32_t formatCount;
    vkGetPhysicalDeviceSurfaceFormatsKHR(g_context.physicalDevice, g_context.surface, &formatCount, nullptr);
    std::vector<VkSurfaceFormatKHR> formats(formatCount);
    vkGetPhysicalDeviceSurfaceFormatsKHR(g_context.physicalDevice, g_context.surface, &formatCount, formats.data());
    g_context.swapchainFormat = formats[0].format;
    g_context.swapchainExtent = { (uint32_t)width, (uint32_t)height };
    
    g_context.swapchain = createSwapchain(g_context.device, g_context.physicalDevice, g_context.surface, width, height, g_context.swapchainImages);
    
    createImageViews(g_context.device, g_context.swapchainImages, g_context.swapchainFormat, g_context.swapchainImageViews);
    
    return reinterpret_cast<jlong>(g_context.swapchain);
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_destroySwapchain(JNIEnv *env, jobject thiz, jlong device, jlong swapchain) {
    LOGI("destroySwapchain called");
    destroyFramebuffers(g_context.device, g_context.swapchainFramebuffers);
    destroyImageViews(g_context.device, g_context.swapchainImageViews);
    destroySwapchain(g_context.device, g_context.swapchain);
    g_context.swapchain = VK_NULL_HANDLE;
}

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_createRenderPass(JNIEnv *env, jobject thiz, jlong device, jlong format) {
    LOGI("createRenderPass called");
    VkFormat swapchainFormat = (format != 0) ? static_cast<VkFormat>(format) : g_context.swapchainFormat;
    if (swapchainFormat == VK_FORMAT_UNDEFINED) {
        swapchainFormat = VK_FORMAT_B8G8R8A8_SRGB;
    }
    g_context.renderPass = createRenderPass(g_context.device, swapchainFormat);

    createFramebuffers(g_context.device, g_context.swapchainFramebuffers, g_context.swapchainImageViews, g_context.renderPass, g_context.swapchainExtent);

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
    g_context.commandPool = createCommandPool(g_context.device, g_context.graphicsQueueFamilyIndex);

    createCommandBuffers(g_context.device, g_context.commandPool, g_context.commandBuffers, g_context.swapchainFramebuffers.size());

    return reinterpret_cast<jlong>(g_context.commandPool);
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_destroyCommandPool(JNIEnv *env, jobject thiz, jlong device, jlong commandPool) {
    LOGI("destroyCommandPool called");
    destroyCommandPool(g_context.device, g_context.commandPool);
    g_context.commandPool = VK_NULL_HANDLE;
}

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_beginFrame(JNIEnv *env, jobject thiz, jlong device, jlong swapchain, jlong renderPass) {
    uint32_t imageIndex;
    VkResult result = vkAcquireNextImageKHR(g_context.device, g_context.swapchain, UINT64_MAX, VK_NULL_HANDLE, VK_NULL_HANDLE, &imageIndex);

    if (result != VK_SUCCESS) {
        LOGE("Failed to acquire swap chain image!");
        return -1;
    }
    
    VkCommandBufferBeginInfo beginInfo{};
    beginInfo.sType = VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO;
    vkBeginCommandBuffer(g_context.commandBuffers[imageIndex], &beginInfo);

    VkRenderPassBeginInfo renderPassInfo{};
    renderPassInfo.sType = VK_STRUCTURE_TYPE_RENDER_PASS_BEGIN_INFO;
    renderPassInfo.renderPass = g_context.renderPass;
    renderPassInfo.framebuffer = g_context.swapchainFramebuffers[imageIndex];
    renderPassInfo.renderArea.offset = {0, 0};
    renderPassInfo.renderArea.extent = g_context.swapchainExtent;
    VkClearValue clearColor = {{{0.0f, 0.0f, 0.0f, 1.0f}}};
    renderPassInfo.clearValueCount = 1;
    renderPassInfo.pClearValues = &clearColor;

    vkCmdBeginRenderPass(g_context.commandBuffers[imageIndex], &renderPassInfo, VK_SUBPASS_CONTENTS_INLINE);

    return imageIndex;
}

JNIEXPORT jboolean JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_endFrame(JNIEnv *env, jobject thiz, jlong device, jlong swapchain, jlong imageIndex, jlong commandBufferHandle) {
    VkCommandBuffer cmd = reinterpret_cast<VkCommandBuffer>(commandBufferHandle);
    if (cmd == VK_NULL_HANDLE) {
        LOGE("endFrame: command buffer is null!");
        return JNI_FALSE;
    }

    vkCmdEndRenderPass(cmd);
    vkEndCommandBuffer(cmd);

    VkSubmitInfo submitInfo{};
    submitInfo.sType = VK_STRUCTURE_TYPE_SUBMIT_INFO;
    submitInfo.commandBufferCount = 1;
    submitInfo.pCommandBuffers = &cmd;

    if (vkQueueSubmit(g_context.graphicsQueue, 1, &submitInfo, VK_NULL_HANDLE) != VK_SUCCESS) {
        LOGE("failed to submit draw command buffer!");
        return JNI_FALSE;
    }

    VkSwapchainKHR swapChains[] = {g_context.swapchain};
    uint32_t uImageIndex = imageIndex;
    VkPresentInfoKHR presentInfo{};
    presentInfo.sType = VK_STRUCTURE_TYPE_PRESENT_INFO_KHR;
    presentInfo.swapchainCount = 1;
    presentInfo.pSwapchains = swapChains;
    presentInfo.pImageIndices = &uImageIndex;

    vkQueuePresentKHR(g_context.graphicsQueue, &presentInfo);
    return JNI_TRUE;
}

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanRenderer_getCommandBuffer(JNIEnv* env, jobject thiz, jlong imageIndex) {
    if (imageIndex < 0 || (size_t)imageIndex >= g_context.commandBuffers.size()) {
        LOGE("getCommandBuffer: Invalid imageIndex %ld", (long)imageIndex);
        return 0;
    }
    return reinterpret_cast<jlong>(g_context.commandBuffers[imageIndex]);
}

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanMeshRenderer_createDescriptorSetLayout(JNIEnv *env, jobject thiz, jlong device) {
    return reinterpret_cast<jlong>(createDescriptorSetLayout(g_context.device));
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanMeshRenderer_destroyDescriptorSetLayout(JNIEnv *env, jobject thiz, jlong device, jlong layout) {
    destroyDescriptorSetLayout(g_context.device, reinterpret_cast<VkDescriptorSetLayout>(layout));
}

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanMeshRenderer_createGraphicsPipeline(JNIEnv *env, jobject thiz, jlong device, jlong renderPass, jlong descriptorSetLayout) {
    return reinterpret_cast<jlong>(createGraphicsPipeline(g_context.device, g_context.renderPass, reinterpret_cast<VkDescriptorSetLayout>(descriptorSetLayout), &g_context.pipelineLayout, g_context.assetManager));
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanMeshRenderer_destroyGraphicsPipeline(JNIEnv *env, jobject thiz, jlong device, jlong pipeline) {
    destroyGraphicsPipeline(g_context.device, reinterpret_cast<VkPipeline>(pipeline), g_context.pipelineLayout);
}

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanMeshRenderer_getOrCreateVertexBuffer(JNIEnv *env, jobject thiz, jlong device, jlong commandPool, jobject vertices, jint count) {
    return reinterpret_cast<jlong>(createVertexBuffer(g_context.physicalDevice, g_context.device, g_context.commandPool, g_context.graphicsQueue, env, vertices, count).buffer);
}

JNIEXPORT jlong JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanMeshRenderer_getOrCreateIndexBuffer(JNIEnv *env, jobject thiz, jlong device, jlong commandPool, jobject indices, jint count, jint type) {
    return reinterpret_cast<jlong>(createIndexBuffer(g_context.physicalDevice, g_context.device, g_context.commandPool, g_context.graphicsQueue, env, indices, count, type).buffer);
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanMeshRenderer_drawMeshIndexed(JNIEnv *env, jobject thiz, jlong commandBuffer, jlong pipeline, jlong vertexBuffer, jlong indexBuffer, jint indexCount, jint indexType, jfloatArray mvpMatrix, jfloatArray modelMatrix) {
    if (commandBuffer == 0 || pipeline == 0 || vertexBuffer == 0 || indexBuffer == 0 || mvpMatrix == nullptr) {
        LOGE("drawMeshIndexed validation failed");
        return;
    }

    VkCommandBuffer cmd = reinterpret_cast<VkCommandBuffer>(commandBuffer);
    VkPipeline gfxPipeline = reinterpret_cast<VkPipeline>(pipeline);
    VkBuffer vertBuffer = reinterpret_cast<VkBuffer>(vertexBuffer);
    VkBuffer idxBuffer = reinterpret_cast<VkBuffer>(indexBuffer);

    bindPipelineAndSetState(cmd, gfxPipeline);

    VkBuffer vertexBuffers[] = {vertBuffer};
    VkDeviceSize offsets[] = {0};
    vkCmdBindVertexBuffers(cmd, 0, 1, vertexBuffers, offsets);

    VkIndexType vkIndexType = (indexType == 0) ? VK_INDEX_TYPE_UINT16 : VK_INDEX_TYPE_UINT32;
    vkCmdBindIndexBuffer(cmd, idxBuffer, 0, vkIndexType);

    jfloat* mvp = env->GetFloatArrayElements(mvpMatrix, nullptr);
    jfloat* model = env->GetFloatArrayElements(modelMatrix, nullptr);
    
    // Объединяем MVP и Model матрицы в один буфер
    float pushConstants[32];
    memcpy(pushConstants, mvp, sizeof(float) * 16);
    memcpy(pushConstants + 16, model, sizeof(float) * 16);
    
    vkCmdPushConstants(cmd, g_context.pipelineLayout, VK_SHADER_STAGE_VERTEX_BIT, 0, sizeof(float) * 32, pushConstants);
    
    env->ReleaseFloatArrayElements(mvpMatrix, mvp, JNI_ABORT);
    env->ReleaseFloatArrayElements(modelMatrix, model, JNI_ABORT);

    vkCmdDrawIndexed(cmd, indexCount, 1, 0, 0, 0);
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanMeshRenderer_drawMeshArrays(JNIEnv *env, jobject thiz, jlong commandBuffer, jlong pipeline, jlong vertexBuffer, jint vertexCount, jfloatArray mvpMatrix) {
     if (commandBuffer == 0 || pipeline == 0 || vertexBuffer == 0 || mvpMatrix == nullptr) {
        LOGE("drawMeshArrays validation failed");
        return;
    }

    VkCommandBuffer cmd = reinterpret_cast<VkCommandBuffer>(commandBuffer);
    VkPipeline gfxPipeline = reinterpret_cast<VkPipeline>(pipeline);
    VkBuffer vertBuffer = reinterpret_cast<VkBuffer>(vertexBuffer);

    bindPipelineAndSetState(cmd, gfxPipeline);

    VkBuffer vertexBuffers[] = {vertBuffer};
    VkDeviceSize offsets[] = {0};
    vkCmdBindVertexBuffers(cmd, 0, 1, vertexBuffers, offsets);

    jfloat* mvp = env->GetFloatArrayElements(mvpMatrix, nullptr);
    vkCmdPushConstants(cmd, g_context.pipelineLayout, VK_SHADER_STAGE_VERTEX_BIT, 0, sizeof(float) * 16, mvp);
    env->ReleaseFloatArrayElements(mvpMatrix, mvp, JNI_ABORT);

    vkCmdDraw(cmd, vertexCount, 1, 0, 0);
}

JNIEXPORT void JNICALL
Java_org_mediarise_arpg_framework_graphics_vulkan_VulkanMeshRenderer_cleanupBuffers(JNIEnv *env, jobject thiz, jlong device) {
    cleanupBuffers(g_context.device);
}

} // extern "C"
