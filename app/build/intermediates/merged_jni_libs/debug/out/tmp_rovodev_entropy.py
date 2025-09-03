#!/usr/bin/env python3
import sys, math
for path in sys.argv[1:]:
    with open(path,'rb') as f:
        b=f.read()
    size=len(b)
    freq=[0]*256
    for x in b:
        freq[x]+=1
    ent=0.0
    for c in freq:
        if c:
            p=c/size
            ent-=p*math.log2(p)
    print(f"{path}: size={size} bytes, entropy={ent:.4f} bits/byte")
