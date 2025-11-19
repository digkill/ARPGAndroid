#ifndef MODEL_DATA_H
#define MODEL_DATA_H

#include <cstdint>
#include <vector>

struct ModelData {
    std::vector<float> vertices;
    uint32_t vertexCount = 0;
    uint32_t vertexStride = 3; // x, y, z
    
    std::vector<uint32_t> indices;
    uint32_t indexCount = 0;
    
    bool hasIndices() const { return indexCount > 0; }
};

#endif // MODEL_DATA_H

