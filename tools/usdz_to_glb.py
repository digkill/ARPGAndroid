import json
import math
import struct
import sys
from pathlib import Path

from pxr import Usd, UsdGeom


def gather_mesh_data(stage):
    vertices = []
    indices = []

    vertex_offset = 0

    for prim in stage.Traverse():
        if prim.GetTypeName() != "Mesh":
            continue

        mesh = UsdGeom.Mesh(prim)
        points = mesh.GetPointsAttr().Get()
        face_counts = mesh.GetFaceVertexCountsAttr().Get()
        face_indices = mesh.GetFaceVertexIndicesAttr().Get()

        if not points or not face_counts or not face_indices:
            continue

        # Append vertices
        for point in points:
            vertices.extend((float(point[0]), float(point[1]), float(point[2])))

        cursor = 0
        for count in face_counts:
            face = face_indices[cursor:cursor + count]
            cursor += count

            if len(face) < 3:
                continue

            # Fan triangulation
            v0 = face[0]
            for i in range(1, len(face) - 1):
                indices.extend([
                    vertex_offset + v0,
                    vertex_offset + face[i],
                    vertex_offset + face[i + 1]
                ])

        vertex_offset += len(points)

    return vertices, indices


def create_glb(vertices, indices):
    if not vertices or not indices:
        raise RuntimeError("Empty geometry data.")

    vertex_count = len(vertices) // 3

    min_vals = [math.inf, math.inf, math.inf]
    max_vals = [-math.inf, -math.inf, -math.inf]
    for i in range(0, len(vertices), 3):
        for axis in range(3):
            value = vertices[i + axis]
            min_vals[axis] = min(min_vals[axis], value)
            max_vals[axis] = max(max_vals[axis], value)

    position_bytes = struct.pack("<{}f".format(len(vertices)), *vertices)
    index_bytes = struct.pack("<{}I".format(len(indices)), *indices)

    def pad4(data: bytes) -> bytes:
        padding = (4 - (len(data) % 4)) % 4
        if padding:
            data += b" " * padding
        return data

    position_offset = 0
    indices_offset = len(position_bytes)
    bin_chunk = pad4(position_bytes + index_bytes)

    gltf = {
        "asset": {"version": "2.0"},
        "buffers": [{"byteLength": len(bin_chunk)}],
        "bufferViews": [
            {
                "buffer": 0,
                "byteOffset": position_offset,
                "byteLength": len(position_bytes),
                "target": 34962
            },
            {
                "buffer": 0,
                "byteOffset": indices_offset,
                "byteLength": len(index_bytes),
                "target": 34963
            }
        ],
        "accessors": [
            {
                "bufferView": 0,
                "componentType": 5126,
                "count": vertex_count,
                "type": "VEC3",
                "min": min_vals,
                "max": max_vals
            },
            {
                "bufferView": 1,
                "componentType": 5125,
                "count": len(indices),
                "type": "SCALAR"
            }
        ],
        "meshes": [
            {
                "primitives": [
                    {
                        "attributes": {"POSITION": 0},
                        "indices": 1
                    }
                ]
            }
        ],
        "nodes": [{"mesh": 0}],
        "scenes": [{"nodes": [0]}],
        "scene": 0
    }

    json_chunk = json.dumps(gltf, separators=(",", ":")).encode("utf-8")
    json_chunk = pad4(json_chunk)

    total_length = 12 + 8 + len(json_chunk) + 8 + len(bin_chunk)

    glb_data = bytearray()
    glb_data += struct.pack("<III", 0x46546C67, 2, total_length)
    glb_data += struct.pack("<I4s", len(json_chunk), b"JSON")
    glb_data += json_chunk
    glb_data += struct.pack("<I4s", len(bin_chunk), b"BIN\0")
    glb_data += bin_chunk

    return bytes(glb_data)


def convert(input_path: Path, output_path: Path):
    stage = Usd.Stage.Open(str(input_path))
    if stage is None:
        raise RuntimeError(f"Failed to open USDZ file: {input_path}")

    vertices, indices = gather_mesh_data(stage)
    glb_data = create_glb(vertices, indices)
    output_path.write_bytes(glb_data)


def main():
    if len(sys.argv) != 3:
        print("Usage: python tools/usdz_to_glb.py <input.usdz> <output.glb>")
        sys.exit(1)

    input_path = Path(sys.argv[1]).resolve()
    output_path = Path(sys.argv[2]).resolve()
    convert(input_path, output_path)
    print(f"Converted {input_path} -> {output_path}")


if __name__ == "__main__":
    main()
