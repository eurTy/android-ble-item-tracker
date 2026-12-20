"""Generate fixed PUBLIC offline test data. Never provision these bytes on a real tag."""
from pathlib import Path
import hmac
import base64

def mac(key, data):
    return hmac.digest(key, data, "sha256")

def build():
    device = bytes.fromhex("10203040")
    factory = bytes(range(1,33))
    v = {"id":device.hex(), "card":"R02:" + device.hex() + ":" +
         base64.urlsafe_b64encode(factory).decode().rstrip("=")}
    owner = None
    def packet(label, op, n, rc, power, sec, event, reason):
        nonlocal owner
        nonce = bytes(range(n,n+16))
        head = bytes([1,op])+bytes(range(128+n,136+n))
        body = bytes([1,op,rc,power,sec,event,0xb8,0x0b,reason,0])
        req = head + mac(owner or factory,b"R02C"+device+nonce+head)[:10]
        if op==1:
            owner=mac(factory,b"R02K"+device+nonce+head)
            v["owner"]=owner.hex()
        ack=body+mac(owner,b"R02A"+device+nonce+head+body)[:10]
        v[label+".nonce"]=nonce.hex()
        v[label+".cmd"]=req.hex()
        v[label+".ack"]=ack.hex()
    packet("bind",1,0,0,1,0,0,0)
    salt=bytes.fromhex("40414243")
    v["adv"]=(bytes([0x11])+salt+mac(owner,b"R02B"+device+salt)[:5]).hex()
    packet("status",2,16,0,1,0,0,0)
    packet("ring",3,32,0,1,10,0,0)
    packet("stop",4,48,0,1,0,0,1)
    packet("blocked",3,64,1,3,0,0,1)
    packet("button",2,80,0,1,0,1,1)
    return v

if __name__ == "__main__":
    out=Path(__file__).with_name("r02-vectors.properties")
    out.write_text("# PUBLIC TEST DATA ONLY. Never use for provisioning.\n" +
                   "".join(f"{k}={v}\n" for k,v in build().items()),encoding="ascii")
