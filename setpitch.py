# -*- coding: utf-8 -*-
"""把手柄玩家存档里的 Rotation[1]（pitch）改成指定角度，用于截图验证。"""
import gzip, glob, struct, sys

pitch = float(sys.argv[1]) if len(sys.argv) > 1 else 0.0
world = r'D:/MITEbuildmod/MITE-1.6.4-R196/.minecraft/MITE/saves/1.6.4/新的世界/players'
for f in glob.glob(world + '/*.dat'):
    raw = gzip.open(f, 'rb').read()
    i = raw.find(b'Rotation')
    if i < 0:
        continue
    off = i + 16
    old = struct.unpack('>f', raw[off:off + 4])[0]
    if abs(old - pitch) < 0.01:
        print('skip', f, old)
        continue
    new = raw[:off] + struct.pack('>f', pitch) + raw[off + 4:]
    with gzip.open(f, 'wb') as fh:
        fh.write(new)
    print('patched', f, old, '->', pitch)
