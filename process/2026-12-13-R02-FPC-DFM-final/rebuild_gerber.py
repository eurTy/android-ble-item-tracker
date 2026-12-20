"""Reproduce the R0.2 DFM coverlay conversion from this directory's native5.zip.

Use Python 3.12+ with Shapely 2.2.0. Pass an unused ZIP path as the only argument.
The input hash and the topology checks deliberately restrict this to this board.
"""
import hashlib
import io
import re
import sys
import zipfile
from pathlib import Path

import shapely as sh

def disk(x,y,d):
    return sh.Point(x,y).buffer(d/2,quad_segs=64)
def flash(x,y,k,v):
    w,h=(v+[0])[:2]
    if k=='C':return disk(x,y,w)
    if k=='R':return sh.box(x-w/2,y-h/2,x+w/2,y+h/2)
    if k=='O':r=min(w,h)/2
    elif k=='RoundRect':
        d,x0,y0,x1,y1=v;r=d/2;w=2*(r+max(abs(x0),abs(x1)));h=2*(r+max(abs(y0),abs(y1)))
    else: raise Exception(k)
    r=min(w/2-1e-9,h/2-1e-9,r)
    return sh.box(x-w/2+r,y-h/2+r,x+w/2-r,y+h/2-r).buffer(r,quad_segs=64)
def gerber(source):
    s=source.decode()
    assert '%FSLAX45Y45*%' in s and '%MOMM*%' in s and '%LPC' not in s and 'G02' not in s and 'G03' not in s
    ap={int(i):(k,list(map(float,a.split('X')))) for i,k,a in re.findall(r'%ADD(\d+)([a-zA-Z]+),([^*]+)\*%',s)}
    reg=False;arr=[];pts=[];block='';cur=None
    for t in s.splitlines():
        if t.startswith('G04 ') and t.endswith(' Start*'):block=t[4:-7]
        if t=='G36*':reg=True;pts=[];continue
        if t=='G37*':
            reg=False;g=sh.Polygon(pts)
            if not g.is_valid:g=g.buffer(0)
            arr.append((block,g,None));continue
        m=re.fullmatch(r'(?:G54)?D(\d+)\*',t)
        if m:use=int(m[1]);continue
        m=re.fullmatch(r'(?:G01)?X(-?\d+)Y(-?\d+)D0([123])\*',t)
        if not m:
            if 'D0' in t:raise Exception(t)
            continue
        x,y,op=m.groups();p=(int(x)/1e5,int(y)/1e5)
        if reg:
            assert op=='1' or len(pts)==0
            pts.append(p)
        elif op=='1':
            k,a=ap[use];assert k=='C'
            arr.append((block,sh.LineString([cur,p]).buffer(a[0]/2,quad_segs=64),(cur,p,a[0])))
        elif op=='3':
            k,a=ap[use];arr.append((block,flash(*p,k,a),p))
        cur=p
    return arr

def consolidate(data):
    elements=gerber(data)
    openings=sh.union_all([x[1] for x in elements])
    grouped=[];individual=set()
    for shape in sh.get_parts(openings):
        pieces=[a for a in elements if a[1].intersection(shape).area>1e-8]
        if len(pieces)==1:
            assert pieces[0][0]=='Pad'
            individual.add(tuple(round(n*100000) for n in pieces[0][2]))
        else:
            assert shape.is_valid and not shape.interiors
            simple=shape.simplify(.00003,preserve_topology=True)
            assert simple.is_valid
            if not simple.exterior.is_ccw:simple=sh.reverse(simple)
            grouped.append(simple)
    assert len(grouped)==9 and len(individual)==22
    text=data.decode('utf8')
    head=text[:text.index('G04 PolygonModel Start*')]
    out=['G04 PolygonModel Start*']
    for q in grouped:
        out.append('G36*')
        previous=None
        for x,y in q.exterior.coords:
            pt=(round(x*100000),round(y*100000))
            if pt==previous:continue
            out.append('G01X%dY%dD0%d*'%(pt[0],pt[1],1 if previous else 2))
            previous=pt
        out.append('G37*')
    out+=['G04 PolygonModel End*','G04 Pad Start*']
    tool=None; used=None
    for line in text.split('G04 Pad Start*')[1].split('G04 Pad End*')[0].splitlines():
        if line.startswith('G54'):tool=line
        elif 'D03' in line:
            xy=tuple(map(int,re.match('G01X(-?[0-9]+)Y(-?[0-9]+)D03',line).groups()))
            if xy in individual:
                if tool!=used:out.append(tool);used=tool
                out.append(line)
    out+=['G04 Pad End*','M02*','']
    neo=(head+'\r\n'.join(out)).encode('utf8')
    ele2=gerber(neo);assert len(ele2)==31 and all(a[1].is_valid for a in ele2)
    m=sh.union_all([a[1] for a in ele2])
    assert openings.buffer(.00005).covers(m) and m.buffer(.00005).covers(openings)
    print('GTS',len(elements),len(ele2),openings.symmetric_difference(m).area,openings.boundary.hausdorff_distance(m.boundary))
    return neo

def main():
    if not __debug__ or len(sys.argv) != 2:
        raise SystemExit("Run without -O and give an unused output ZIP path.")
    source = Path(__file__).with_name("native5.zip").read_bytes()
    if hashlib.sha256(source).hexdigest() != "10540dbe14e9f29c1c6e45773fa3d5ba223eaddaa0758c70c7ec8bbf2b17e4c0":
        raise SystemExit("Unexpected source. Do not use this conversion on a different export.")
    with zipfile.ZipFile(io.BytesIO(source)) as archive:
        files = {}
        for layer in ("GTL", "GBL", "GTS", "GBS", "GTP", "GTO", "GBO", "GKO"):
            member, = (s for s in archive.namelist() if s.endswith("." + layer))
            data = archive.read(member)
            files["R02." + layer] = consolidate(data) if layer == "GTS" else data
        files["R02-Bottom-PI-020mm.gbr"] = archive.read("Gerber_BottomStiffenerLayer_pib_0.2.GBSL")
        files["R02-PTH.DRL"] = archive.read("Drill_PTH_Through_Via.DRL")
    with zipfile.ZipFile(sys.argv[1], "x", zipfile.ZIP_DEFLATED) as target:
        for key, data in files.items():
            target.writestr(key, data)


if __name__ == "__main__":
    main()
