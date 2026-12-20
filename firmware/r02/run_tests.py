"""Build the host-only C test harness against Python's standard HMAC test oracle."""
from pathlib import Path
import subprocess, sys, tempfile, hmac, os

here=Path(__file__).resolve().parent
sys.path.insert(0,str(here.parents[1]/"protocol"))
import vectors
v=vectors.build()
actual=dict(s.split("=",1) for s in (here.parents[1]/"protocol/r02-vectors.properties").read_text(encoding="ascii").splitlines() if s and not s.startswith("#"))
assert v==actual

def arr(x):
    return "{"+",".join(str(i) for i in x)+"}"
def raw(k):
    return bytes.fromhex(v[k])
def define(k,b):
    return "static const uint8_t "+k+"[]="+arr(b)+";\n"

ident=raw("id")
factory=bytes(range(1,33))
owner=raw("owner")
defs=define("public_id",ident)+define("test_card",factory)+define("expected_owner",owner)+define("bound_adv",raw("adv"))
cases=[]
def record(key,msg):
    cases.append("{"+",".join((str(len(msg)),arr(key),arr(msg),arr(hmac.digest(key,msg,'sha256'))))+"}")
record(owner,b"R02B"+ident+raw("adv")[1:5])
for name in ("bind","status","ring","stop","blocked","button"):
    cmd,ack=raw(name+".cmd"),raw(name+".ack")
    defs+=define(name+"_cmd",cmd)+define(name+"_ack",ack)
    seq=ident+raw(name+".nonce")+cmd[:10]
    record(factory if name=="bind" else owner,b"R02C"+seq)
    if name=="bind":
        record(factory,b"R02K"+seq)
    record(owner,b"R02A"+seq+ack[:10])
defs+="static const struct {uint8_t n, key[32], msg[44], digest[32];} cases[]={\n"+",\n".join(cases)+"};\n"
with tempfile.TemporaryDirectory(prefix="R02_test_") as scratch:
    d=Path(scratch)
    (d/"vectors.h").write_text(defs,encoding="ascii")
    for f in ("tag.h","tag.c","host_test.c"):
        (d/f).write_bytes((here/f).read_bytes())
    subprocess.run([os.environ.get("CC","gcc"),"-std=c99","-O2","-Wall","-Wextra","-Werror","tag.c","host_test.c","-o","host_test.exe"],cwd=d,check=True)
    subprocess.run([str(d/"host_test.exe")],cwd=d,check=True)
