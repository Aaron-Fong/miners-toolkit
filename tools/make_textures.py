#!/usr/bin/env python3
"""生成矿工助手的物品贴图与模组图标(纯标准库写 PNG,不依赖 PIL)。"""
import math
import struct
import zlib
from pathlib import Path

RES = Path(__file__).resolve().parent.parent / "src/main/resources/assets/minerstoolkit"

TRANSPARENT = (0, 0, 0, 0)
RING = (206, 210, 220, 255)
RING_DARK = (128, 134, 148, 255)
GLASS = (168, 226, 240, 210)
GLASS_HIGHLIGHT = (232, 250, 255, 235)
HANDLE = (126, 84, 46, 255)
HANDLE_DARK = (88, 56, 30, 255)
GOLD = (255, 214, 92, 255)
GOLD_DARK = (206, 160, 44, 255)


def draw_magnifier(size):
    """在 size x size 的画布上画一个放大镜,整体按比例缩放。"""
    px = [[TRANSPARENT for _ in range(size)] for _ in range(size)]
    scale = size / 16.0
    cx, cy = 5.6 * scale, 5.6 * scale
    outer = 5.0 * scale
    inner = 3.9 * scale
    handle_x, handle_y = 9.3 * scale, 9.3 * scale
    handle_w = 1.35 * scale
    handle_len = math.hypot(size - handle_x - 0.4 * scale, size - handle_y - 0.4 * scale)

    for y in range(size):
        for x in range(size):
            fx, fy = x + 0.5, y + 0.5
            dx, dy = fx - cx, fy - cy
            dist = math.hypot(dx, dy)

            if dist <= outer:
                if dist > inner:
                    # 镜圈:左下侧加一点阴影,右上侧高光
                    px[y][x] = RING_DARK if (dx + dy) > 0 else RING
                else:
                    px[y][x] = GLASS

                    # 镜片里的矿石高光
                    ore_dx, ore_dy = fx - (cx + 0.9 * scale), fy - (cy + 1.2 * scale)
                    ore_dist = math.hypot(ore_dx, ore_dy)

                    if ore_dist <= 1.5 * scale:
                        px[y][x] = GOLD_DARK if (ore_dx + ore_dy) > 0 else GOLD
                    elif fx - (cx - 1.4 * scale) < 0.9 * scale and fy - (cy - 1.9 * scale) < 0.9 * scale:
                        px[y][x] = GLASS_HIGHLIGHT
            else:
                # 手柄:从镜圈右下角延伸到画布右下角
                vx, vy = (size - 0.5 * scale) - handle_x, (size - 0.5 * scale) - handle_y
                t = ((fx - handle_x) * vx + (fy - handle_y) * vy) / (vx * vx + vy * vy)
                t = max(0.0, min(1.0, t))
                px_x, py_y = handle_x + vx * t, handle_y + vy * t

                if math.hypot(fx - px_x, fy - py_y) <= handle_w and t > 0.02:
                    px[y][x] = HANDLE_DARK if (fx - px_x) + (fy - py_y) > 0 else HANDLE

    return px


def write_png(path, pixels, size):
    raw = bytearray()

    for y in range(size):
        raw.append(0)  # filter type 0
        for x in range(size):
            raw.extend(bytes(pixels[y][x]))

    def chunk(tag, data):
        return (struct.pack(">I", len(data)) + tag + data
                + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF))

    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", struct.pack(">IIBBBBB", size, size, 8, 6, 0, 0, 0))
    png += chunk(b"IDAT", zlib.compress(bytes(raw), 9))
    png += chunk(b"IEND", b"")

    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png)
    print(f"wrote {path} ({len(png)} bytes)")


if __name__ == "__main__":
    write_png(RES / "textures/item/ore_detector.png", draw_magnifier(16), 16)
    write_png(RES / "icon.png", draw_magnifier(64), 64)
