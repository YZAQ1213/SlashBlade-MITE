import sys, zlib, struct

def read_png(path):
    d = open(path,'rb').read()
    assert d[:8] == b'\x89PNG\r\n\x1a\n'
    i = 8; idat = b''; info = None; plte=None; trns=None
    while i < len(d):
        ln = struct.unpack('>I', d[i:i+4])[0]; typ = d[i+4:i+8]; data = d[i+8:i+8+ln]; i += 12+ln
        if typ == b'IHDR':
            w,h,bd,ct,cm,fm,im = struct.unpack('>IIBBBBB', data)
            info=(w,h,bd,ct,im)
        elif typ == b'IDAT': idat += data
        elif typ == b'PLTE': plte = data
        elif typ == b'IEND': break
    w,h,bd,ct,im = info
    assert bd==8 and im==0, ('unsupported', info)
    ch = {0:1,2:3,3:1,4:2,6:4}[ct]
    raw = zlib.decompress(idat)
    stride = w*ch
    out = bytearray(h*stride); prev = bytearray(stride); pos=0
    for y in range(h):
        f = raw[pos]; pos+=1
        line = bytearray(raw[pos:pos+stride]); pos+=stride
        if f==1:
            for x in range(ch, stride): line[x]=(line[x]+line[x-ch])&255
        elif f==2:
            for x in range(stride): line[x]=(line[x]+prev[x])&255
        elif f==3:
            for x in range(stride):
                a = line[x-ch] if x>=ch else 0
                line[x]=(line[x]+((a+prev[x])>>1))&255
        elif f==4:
            for x in range(stride):
                a = line[x-ch] if x>=ch else 0
                b = prev[x]; c = prev[x-ch] if x>=ch else 0
                p=a+b-c; pa=abs(p-a); pb=abs(p-b); pc=abs(p-c)
                pr = a if (pa<=pb and pa<=pc) else (b if pb<=pc else c)
                line[x]=(line[x]+pr)&255
        out[y*stride:(y+1)*stride]=line; prev=line
    return w,h,ch,ct,bytes(out)

def write_png(path,w,h,ch,ct,data):
    def chunk(t,d):
        return struct.pack('>I',len(d))+t+d+struct.pack('>I',zlib.crc32(t+d)&0xffffffff)
    raw=bytearray()
    stride=w*ch
    for y in range(h):
        raw.append(0); raw+=data[y*stride:(y+1)*stride]
    png=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',w,h,8,ct,0,0,0))+chunk(b'IDAT',zlib.compress(bytes(raw),6))+chunk(b'IEND',b'')
    open(path,'wb').write(png)

def crop(src,dst,x0,y0,x1,y1,scale=1):
    w,h,ch,ct,data=read_png(src)
    x0=max(0,min(w,x0)); x1=max(0,min(w,x1)); y0=max(0,min(h,y0)); y1=max(0,min(h,y1))
    cw,chh=x1-x0,y1-y0
    out=bytearray(cw*scale*chh*scale*ch)
    for y in range(chh*scale):
        sy=y0+y//scale
        for x in range(cw*scale):
            sx=x0+x//scale
            si=(sy*w+sx)*ch; di=(y*cw*scale+x)*ch
            out[di:di+ch]=data[si:si+ch]
    write_png(dst,cw*scale,chh*scale,ch,ct,bytes(out))
    return cw*scale,chh*scale

if __name__=='__main__':
    print(crop(sys.argv[1],sys.argv[2],*[int(v) for v in sys.argv[3:]]))
