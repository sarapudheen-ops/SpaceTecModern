#!/usr/bin/env python3
import sys, struct, os, zlib

MAGIC = b'PK\x03\x04'
DDMAG = b'PK\x07\x08'

class ZipLocal:
    def __init__(self, off, ver, flags, method, mtime, mdate, crc32, csize, usize, namelen, extralen, name, extra):
        self.off = off
        self.ver = ver
        self.flags = flags
        self.method = method
        self.mtime = mtime
        self.mdate = mdate
        self.crc32 = crc32
        self.csize = csize
        self.usize = usize
        self.namelen = namelen
        self.extralen = extralen
        self.name = name
        self.extra = extra

    def __repr__(self):
        return f"ZipLocal(off={self.off}, name={self.name!r}, method={self.method}, csize={self.csize}, usize={self.usize}, flags=0x{self.flags:04x})"


def parse_locals(buf):
    offs = []
    i = 0
    buflen = len(buf)
    while True:
        i = buf.find(MAGIC, i)
        if i < 0:
            break
        if i + 30 > buflen:
            break
        try:
            header = buf[i+4:i+30]
            ver, flags, method, mtime, mdate, crc32, csize, usize, namelen, extralen = struct.unpack('<HHHHHIIIHH', header)
            name = buf[i+30:i+30+namelen]
            extra = buf[i+30+namelen:i+30+namelen+extralen]
            zl = ZipLocal(i, ver, flags, method, mtime, mdate, crc32, csize, usize, namelen, extralen, name, extra)
            offs.append(zl)
            # advance to next plausible header to continue scan
            data_off = i + 30 + namelen + extralen
            # Heuristic size if unknown or insane
            if zl.csize == 0 or data_off + zl.csize > buflen:
                # try find data descriptor
                dd = buf.find(DDMAG, data_off)
                next_hdr = buf.find(MAGIC, data_off + 1)
                if dd != -1 and (next_hdr == -1 or dd < next_hdr) and dd > data_off:
                    csize_guess = dd - data_off
                    zl.csize = csize_guess
                elif next_hdr != -1:
                    zl.csize = max(0, next_hdr - data_off)
                else:
                    zl.csize = max(0, buflen - data_off)
            i = data_off + zl.csize
        except Exception:
            i += 1
    return offs


def try_decompress(method, data):
    try:
        if method == 0:
            return data
        if method == 8:
            return zlib.decompress(data, -15)
    except Exception:
        return None
    return None


def safe_filename(name_bytes, idx):
    try:
        name = name_bytes.decode('utf-8')
    except Exception:
        name = f'entry_{idx}'
    if not name:
        name = f'entry_{idx}'
    # Keep only safe characters and limit length
    name = ''.join(c if c.isalnum() or c in ('-', '_', '.', '/') else '_' for c in name)
    if len(name) > 80:
        name = name[:80]
    if name.endswith('/'):
        name = name.rstrip('/')
    if not name:
        name = f'entry_{idx}'
    return name


def carve(fpath, outdir):
    buf = open(fpath, 'rb').read()
    zls = parse_locals(buf)
    if not zls:
        print(f"No local headers found in {fpath}")
        return
    os.makedirs(outdir, exist_ok=True)
    report = []
    for idx, zl in enumerate(zls):
        data_off = zl.off + 30 + zl.namelen + zl.extralen
        data = buf[data_off:data_off + zl.csize] if zl.csize else b''
        name = safe_filename(zl.name, idx)
        if not name:
            name = f'entry_{idx}'
        raw_path = os.path.join(outdir, f"raw_{idx}_{name}")
        with open(raw_path, 'wb') as wf:
            wf.write(data)
        dec = try_decompress(zl.method, data) if data else None
        dec_path = None
        if dec is not None:
            dec_path = os.path.join(outdir, f"dec_{idx}_{name}")
            with open(dec_path, 'wb') as wf:
                wf.write(dec)
        report.append({
            'index': idx,
            'offset': zl.off,
            'name': name,
            'method': zl.method,
            'flags': zl.flags,
            'csize': zl.csize,
            'usize': zl.usize,
            'raw_path': os.path.basename(raw_path),
            'decompressed_path': os.path.basename(dec_path) if dec_path else None,
        })
    import json
    with open(os.path.join(outdir, 'carve_report.json'), 'w') as jf:
        jf.write(json.dumps(report, indent=2))
    print(f"Carved {len(zls)} entries from {fpath} -> {outdir}")


if __name__ == '__main__':
    if len(sys.argv) < 3:
        print('Usage: tmp_rovodev_zipcarve.py <input.so> <outdir>')
        sys.exit(1)
    carve(sys.argv[1], sys.argv[2])
