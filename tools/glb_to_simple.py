import json
import math
import struct
from pathlib import Path

COMPONENT_BYTE_SIZES = {5120: 1, 5121: 1, 5122: 2, 5123: 2, 5125: 4, 5126: 4}
TYPE_COMPONENTS = {
    'SCALAR': 1,
    'VEC2': 2,
    'VEC3': 3,
    'VEC4': 4,
    'MAT3': 9,
    'MAT4': 16,
}

JSON_CHUNK = 0x4E4F534A
BIN_CHUNK = 0x004E4942
GLB_MAGIC = 0x46546C67

def read_glb(path: Path):
    data = path.read_bytes()
    magic, version, total_len = struct.unpack_from('<III', data, 0)
    if magic != GLB_MAGIC or version != 2:
        raise RuntimeError('Unsupported GLB header')
    offset = 12
    json_chunk = None
    bin_chunk = None
    while offset < len(data):
        chunk_len, chunk_type = struct.unpack_from('<II', data, offset)
        offset += 8
        chunk_data = data[offset:offset + chunk_len]
        offset += chunk_len
        if chunk_type == JSON_CHUNK:
            json_chunk = chunk_data
        elif chunk_type == BIN_CHUNK:
            bin_chunk = chunk_data
    if json_chunk is None or bin_chunk is None:
        raise RuntimeError('Missing GLB chunks')
    return json.loads(json_chunk.decode('utf-8')), bin_chunk


def read_accessor(gltf, bin_chunk: bytes, accessor_index: int):
    accessor = gltf['accessors'][accessor_index]
    buffer_view = gltf['bufferViews'][accessor['bufferView']]
    component_type = accessor['componentType']
    comp_size = COMPONENT_BYTE_SIZES[component_type]
    count = accessor['count']
    type_components = TYPE_COMPONENTS[accessor['type']]
    stride = buffer_view.get('byteStride', comp_size * type_components)
    start = buffer_view.get('byteOffset', 0) + accessor.get('byteOffset', 0)

    view = memoryview(bin_chunk)
    data = []
    is_float = component_type == 5126
    for i in range(count):
        base = start + i * stride
        for c in range(type_components):
            off = base + c * comp_size
            if is_float:
                value = struct.unpack_from('<f', view, off)[0]
            elif component_type == 5121:
                value = struct.unpack_from('<B', view, off)[0]
            elif component_type == 5123:
                value = struct.unpack_from('<H', view, off)[0]
            elif component_type == 5125:
                value = struct.unpack_from('<I', view, off)[0]
            else:
                raise RuntimeError('Unsupported component type')
            data.append(value)
    return data


def triangulated_indices(indices):
    return indices


def create_glb(vertices, indices):
    if not vertices or not indices:
        raise RuntimeError('Empty geometry data')
    vertex_count = len(vertices) // 3
    mins = [math.inf, math.inf, math.inf]
    maxs = [-math.inf, -math.inf, -math.inf]
    for i in range(0, len(vertices), 3):
        for axis in range(3):
            value = vertices[i + axis]
            mins[axis] = min(mins[axis], value)
            maxs[axis] = max(maxs[axis], value)

    position_bytes = struct.pack('<{}f'.format(len(vertices)), *vertices)
    index_bytes = struct.pack('<{}I'.format(len(indices)), *indices)

    def pad4(blob: bytes) -> bytes:
        padding = (4 - (len(blob) % 4)) % 4
        return blob + (b' ' * padding)

    position_offset = 0
    indices_offset = len(position_bytes)
    bin_chunk = pad4(position_bytes + index_bytes)

    gltf = {
        'asset': {'version': '2.0'},
        'buffers': [{'byteLength': len(bin_chunk)}],
        'bufferViews': [
            {'buffer': 0, 'byteOffset': position_offset, 'byteLength': len(position_bytes), 'target': 34962},
            {'buffer': 0, 'byteOffset': indices_offset, 'byteLength': len(index_bytes), 'target': 34963},
        ],
        'accessors': [
            {'bufferView': 0, 'componentType': 5126, 'count': vertex_count, 'type': 'VEC3', 'min': mins, 'max': maxs},
            {'bufferView': 1, 'componentType': 5125, 'count': len(indices), 'type': 'SCALAR'},
        ],
        'meshes': [{'primitives': [{'attributes': {'POSITION': 0}, 'indices': 1}]}],
        'nodes': [{'mesh': 0}],
        'scenes': [{'nodes': [0]}],
        'scene': 0,
    }

    json_chunk = pad4(json.dumps(gltf, separators=(',', ':')).encode('utf-8'))
    total_length = 12 + 8 + len(json_chunk) + 8 + len(bin_chunk)
    glb_bytes = bytearray()
    glb_bytes += struct.pack('<III', GLB_MAGIC, 2, total_length)
    glb_bytes += struct.pack('<I4s', len(json_chunk), b'JSON')
    glb_bytes += json_chunk
    glb_bytes += struct.pack('<I4s', len(bin_chunk), b'BIN\x00')
    glb_bytes += bin_chunk
    return bytes(glb_bytes)


def convert(input_path: Path, output_path: Path):
    gltf, bin_chunk = read_glb(input_path)
    primitive = gltf['meshes'][0]['primitives'][0]
    pos_accessor = primitive['attributes']['POSITION']
    vertices = read_accessor(gltf, bin_chunk, pos_accessor)
    idx_accessor = primitive.get('indices')
    if idx_accessor is not None:
        indices = read_accessor(gltf, bin_chunk, idx_accessor)
    else:
        indices = list(range(len(vertices) // 3))
    glb_data = create_glb(vertices, indices)
    output_path.write_bytes(glb_data)


def main():
    import sys
    if len(sys.argv) != 3:
        print('Usage: python tools/glb_to_simple.py <input.glb> <output.glb>')
        sys.exit(1)
    convert(Path(sys.argv[1]), Path(sys.argv[2]))

if __name__ == '__main__':
    main()
