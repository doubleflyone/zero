import struct, zlib, os

W, H = 81, 81
OUT = os.path.dirname(os.path.abspath(__file__))

def png(path, rgba):
    def chunk(typ, data):
        c = struct.pack(">I", len(data)) + typ + data
        c += struct.pack(">I", zlib.crc32(typ + data) & 0xffffffff)
        return c
    raw = b"".join(b"\x00" + bytes(rgba[y*W*4:(y+1)*W*4]) for y in range(H))
    sig = b"\x89PNG\r\n\x1a\n"
    ihdr = struct.pack(">IIBBBBB", W, H, 8, 6, 0, 0, 0)
    idat = zlib.compress(raw, 9)
    open(path, "wb").write(sig + chunk(b"IHDR", ihdr) + chunk(b"IDAT", idat) + chunk(b"IEND", b""))

buf = [0,0,0,0] * (W*H)

def cls():
    global buf
    buf = [0,0,0,0] * (W*H)

def px(x, y, r, g, b, a=255):
    if 0 <= x < W and 0 <= y < H:
        i = (y*W + x) * 4
        # alpha blending onto existing
        if buf[i+3] == 0:
            buf[i], buf[i+1], buf[i+2], buf[i+3] = r, g, b, a
        else:
            ia = a/255.0
            buf[i]   = int(buf[i]   * (1-ia) + r * ia)
            buf[i+1] = int(buf[i+1] * (1-ia) + g * ia)
            buf[i+2] = int(buf[i+2] * (1-ia) + b * ia)
            buf[i+3] = max(buf[i+3], a)

def line(x0, y0, x1, y1, r, g, b, a=255, t=2):
    dx, dy = abs(x1-x0), abs(y1-y0)
    sx = 1 if x0 < x1 else -1
    sy = 1 if y0 < y1 else -1
    err = dx - dy
    while True:
        for ox in range(-t, t+1):
            for oy in range(-t, t+1):
                if ox*ox+oy*oy <= t*t:
                    px(x0+ox, y0+oy, r, g, b, a)
        if x0 == x1 and y0 == y1: break
        e2 = 2*err
        if e2 > -dy: err -= dy; x0 += sx
        if e2 < dx:  err += dx; y0 += sy

def rect(x0, y0, x1, y1, r, g, b, a=255):
    for x in range(x0, x1+1):
        for y in range(y0, y1+1):
            px(x, y, r, g, b, a)

def frect(x0, y0, x1, y1, r, g, b, a=255):
    rect(x0, y0, x1, y1, r, g, b, a)
    for x in range(x0, x1+1):
        line(x, y0, x, y1, r, g, b, a, 0)
def circle(cx, cy, rad, r, g, b, a=255, t=2):
    x = rad
    y = 0
    err = 0
    while x >= y:
        for ox in range(-t, t+1):
            for oy in range(-t, t+1):
                px(cx+x+ox, cy+y+oy, r, g, b, a)
                px(cx+y+ox, cy+x+oy, r, g, b, a)
                px(cx-y+ox, cy+x+oy, r, g, b, a)
                px(cx-x+ox, cy+y+oy, r, g, b, a)
                px(cx-x+ox, cy-y+oy, r, g, b, a)
                px(cx-y+ox, cy-x+oy, r, g, b, a)
                px(cx+y+ox, cy-x+oy, r, g, b, a)
                px(cx+x+ox, cy-y+oy, r, g, b, a)
        y += 1
        err += 1 + 2*y
        if 2*(err-x) + 1 > 0:
            x -= 1
            err += 1 - 2*x

def fcircle(cx, cy, rad, r, g, b, a=255):
    for dy in range(-rad, rad+1):
        dx = int((rad*rad - dy*dy) ** 0.5)
        for x in range(cx-dx, cx+dx+1):
            px(x, cy+dy, r, g, b, a)

# --- icon: inspection (clipboard with checkmark) ---
def draw_inspection(color):
    r, g, b = color
    # clipboard body
    line(24, 20, 57, 20, r, g, b, 255, 2)
    line(24, 20, 24, 64, r, g, b, 255, 2)
    line(57, 20, 57, 64, r, g, b, 255, 2)
    line(24, 64, 57, 64, r, g, b, 255, 2)
    # clip
    frect(33, 15, 48, 22, r, g, b, 255)
    # checkmark
    line(30, 38, 37, 45, r, g, b, 255, 3)
    line(37, 45, 52, 30, r, g, b, 255, 3)
    # lines
    line(30, 52, 52, 52, r, g, b, 255, 1)

# --- icon: blog/announcement (speech bubble) ---
def draw_blog(color):
    r, g, b = color
    # rounded rect bubble
    line(20, 22, 61, 22, r, g, b, 255, 2)
    line(20, 22, 20, 50, r, g, b, 255, 2)
    line(61, 22, 61, 50, r, g, b, 255, 2)
    line(20, 50, 34, 50, r, g, b, 255, 2)
    line(61, 50, 47, 50, r, g, b, 255, 2)
    # tail
    line(34, 50, 30, 58, r, g, b, 255, 2)
    line(30, 58, 40, 50, r, g, b, 255, 2)
    line(40, 50, 47, 50, r, g, b, 255, 2)
    # dots inside
    fcircle(30, 36, 3, r, g, b, 255)
    fcircle(41, 36, 3, r, g, b, 255)
    fcircle(52, 36, 3, r, g, b, 255)

# --- icon: profile (user avatar) ---
def draw_profile(color):
    r, g, b = color
    # head
    circle(41, 30, 11, r, g, b, 255, 2)
    # body
    line(26, 66, 26, 58, r, g, b, 255, 2)
    line(56, 66, 56, 58, r, g, b, 255, 2)
    # shoulders arc
    cx, cy, rad = 41, 62, 18
    for deg in range(20, 161):
        import math
        a = math.radians(deg)
        x = int(cx + rad * math.cos(a))
        y = int(cy + rad * math.sin(a))
        for ox in range(-2, 3):
            for oy in range(-2, 3):
                px(x+ox, y+oy, r, g, b, 255)

NORMAL = (148, 163, 184)   # slate-400
ACTIVE = (37, 99, 235)     # blue-600

icons = [
    ("inspection", draw_inspection),
    ("blog", draw_blog),
    ("profile", draw_profile),
]

for name, fn in icons:
    cls(); fn(NORMAL); png(os.path.join(OUT, name + ".png"), buf)
    cls(); fn(ACTIVE); png(os.path.join(OUT, name + "-active.png"), buf)
    print("generated", name)
