package org.mediarise.arpg.framework.graphics.vulkan

/**
 * Константы для Vulkan, заменяющие OpenGL ES константы.
 * Эти значения соответствуют Vulkan enum'ам.
 */
object VulkanConstants {
    // Типы индексов (соответствуют VkIndexType)
    const val INDEX_TYPE_UINT16 = 0  // VK_INDEX_TYPE_UINT16
    const val INDEX_TYPE_UINT32 = 1  // VK_INDEX_TYPE_UINT32
    const val INDEX_TYPE_UINT8_EXT = 2  // VK_INDEX_TYPE_UINT8_EXT (если поддерживается)
    
    // Режимы рисования (соответствуют VkPrimitiveTopology)
    const val PRIMITIVE_TOPOLOGY_POINT_LIST = 0      // VK_PRIMITIVE_TOPOLOGY_POINT_LIST
    const val PRIMITIVE_TOPOLOGY_LINE_LIST = 1       // VK_PRIMITIVE_TOPOLOGY_LINE_LIST
    const val PRIMITIVE_TOPOLOGY_LINE_STRIP = 2      // VK_PRIMITIVE_TOPOLOGY_LINE_STRIP
    const val PRIMITIVE_TOPOLOGY_TRIANGLE_LIST = 3   // VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST
    const val PRIMITIVE_TOPOLOGY_TRIANGLE_STRIP = 4  // VK_PRIMITIVE_TOPOLOGY_TRIANGLE_STRIP
    const val PRIMITIVE_TOPOLOGY_TRIANGLE_FAN = 5    // VK_PRIMITIVE_TOPOLOGY_TRIANGLE_FAN
    
    // Маппинг из OpenGL констант в Vulkan (для совместимости)
    fun glIndexTypeToVulkan(glType: Int): Int {
        return when (glType) {
            5121 -> INDEX_TYPE_UINT8_EXT  // GL_UNSIGNED_BYTE
            5123 -> INDEX_TYPE_UINT16     // GL_UNSIGNED_SHORT
            5125 -> INDEX_TYPE_UINT32     // GL_UNSIGNED_INT
            else -> INDEX_TYPE_UINT16     // По умолчанию
        }
    }
    
    fun glDrawModeToVulkan(glMode: Int): Int {
        return when (glMode) {
            0 -> PRIMITIVE_TOPOLOGY_POINT_LIST        // GL_POINTS
            1 -> PRIMITIVE_TOPOLOGY_LINE_LIST        // GL_LINES
            3 -> PRIMITIVE_TOPOLOGY_LINE_STRIP       // GL_LINE_STRIP
            4 -> PRIMITIVE_TOPOLOGY_TRIANGLE_LIST    // GL_TRIANGLES
            5 -> PRIMITIVE_TOPOLOGY_TRIANGLE_STRIP   // GL_TRIANGLE_STRIP
            6 -> PRIMITIVE_TOPOLOGY_TRIANGLE_FAN     // GL_TRIANGLE_FAN
            else -> PRIMITIVE_TOPOLOGY_TRIANGLE_LIST // По умолчанию
        }
    }
}

