#include "tag.h"
#include <string.h>

static void wipe(void *p, unsigned n) {
    volatile uint8_t *x = p;
    while (n--) *x++ = 0;
}

static bool equal10(const uint8_t *a, const uint8_t *b) {
    uint8_t diff = 0;
    for (int i=0; i<10; ++i) diff |= a[i] ^ b[i];
    return diff == 0;
}

static bool mac(tag *s, const uint8_t *key, char domain, const uint8_t *part,
                const uint8_t *reply, uint8_t out[32]) {
    uint8_t msg[44] = {'R','0','2',0};
    msg[3] = (uint8_t)domain;
    memcpy(msg+4,s->id,4);
    if (domain=='B') {
        memcpy(msg+8,part,4);
        return s->io.hmac(key,msg,12,out);
    }
    memcpy(msg+8,s->nonce,16);
    memcpy(msg+24,part,10);
    if (reply) memcpy(msg+34,reply,10);
    return s->io.hmac(key,msg,reply ? 44 : 34,out);
}

static void silence(tag *s, uint8_t why) {
    if (s->ringing) {
        s->io.sound(false);
        s->ringing=false;
        s->end=why;
    }
}

void tag_init(tag *s, tag_hal io, const uint8_t id[4], const uint8_t card[32], const uint8_t *owner) {
    memset(s,0,sizeof(*s));
    s->io=io;
    io.sound(false);
    memcpy(s->id,id,4);
    memcpy(s->card,card,32);
    if (owner) { memcpy(s->owner,owner,32); s->bound=true; }
}

void tag_link(tag *s, bool up) {
    s->live=up;
    s->has_nonce=false;
    s->has_answer=false;
    wipe(s->nonce,sizeof(s->nonce));
    wipe(s->answer,sizeof(s->answer));
    /* Disconnect never restarts or cancels the independent ring timer. */
}

void tag_battery(tag *s, uint8_t power, uint16_t mv) {
    s->power=power<=POWER_BLOCK ? power : POWER_UNKNOWN;
    s->mv=mv;
    if (s->power==POWER_BLOCK) silence(s,STOP_POWER);
}

void tag_tick(tag *s, uint32_t now) {
    if (s->pairing && now-s->window_start >= 60000u) {
        s->pairing=false;
        s->has_nonce=false;
    }
    if (s->ringing && now-s->ring_start >= 10000u) silence(s,STOP_TIMER);
    if (s->has_nonce && now-s->issued >= 5000u) s->has_nonce=false;
}

void tag_button(tag *s, uint32_t now, uint32_t held_ms, bool double_click) {
    tag_tick(s,now);
    if (held_ms < 30u) return;
    if (s->bound && held_ms>=8000u) {
        silence(s,STOP_KEY);
        if (!s->io.save_owner(NULL)) return;
        wipe(s->owner,sizeof(s->owner));
        s->bound=false;
        s->btn=0;
        tag_link(s,false);
    } else if (s->bound) {
        if (held_ms<800u) {
            if (s->ringing) silence(s,STOP_KEY);
            else if (double_click && s->live) ++s->btn;
        }
        return;
    }
    if (held_ms>=2000u) { s->window_start=now; s->pairing=true; }
}

bool tag_advert(tag *s, uint32_t now, uint8_t out[10]) {
    tag_tick(s,now);
    if (s->live) return false;
    if (!s->bound) {
        if (!s->pairing) return false;
        out[0]=0x10;
        memcpy(out+1,s->id,4);
        return s->io.random(out+5,5);
    }
    uint8_t digest[32];
    out[0]=0x11;
    if (!s->io.random(out+1,4) || !mac(s,s->owner,'B',out+1,NULL,digest)) return false;
    memcpy(out+5,digest,5);
    wipe(digest,32);
    return true;
}

bool tag_challenge(tag *s, uint32_t now, uint8_t out[16]) {
    tag_tick(s,now);
    s->has_nonce=false;
    s->has_answer=false;
    if (!s->live || !(s->bound || s->pairing) || !s->io.random(s->nonce,16)) return false;
    memcpy(out,s->nonce,16);
    s->has_nonce=true;
    s->issued=now;
    return true;
}

bool tag_write(tag *s, uint32_t now, const uint8_t *data, uint8_t len) {
    uint8_t digest[32], result=0;
    tag_tick(s,now);
    s->has_answer=false;
    if (!s->live || !s->has_nonce) return false;
    s->has_nonce=false;
    if (len!=20 || !data || data[0]!=1 || data[1]<T_BIND || data[1]>T_STOP) return false;
    const uint8_t op=data[1];
    if (op==T_BIND ? (s->bound || !s->pairing) : !s->bound) return false;
    if (!mac(s,s->bound ? s->owner : s->card,'C',data,NULL,digest) ||
        !equal10(digest,data+10)) { wipe(digest,32); return false; }
    if (op==T_BIND) {
        if (!mac(s,s->card,'K',data,NULL,digest) || !s->io.save_owner(digest)) {
            wipe(digest,32); return false;
        }
        memcpy(s->owner,digest,32);
        s->bound=true;
        s->pairing=false;
    } else if (op==T_RING) {
        if (s->power==POWER_BLOCK) result=1;
        else if (s->ringing) result=2;
        else if (!s->io.sound(true)) { s->io.sound(false); result=3; }
        else { s->ring_start=now; s->ringing=true; s->end=STOP_NONE; }
    } else if (op==T_STOP) silence(s,STOP_APP);
    uint8_t *a=s->answer;
    a[0]=1; a[1]=op; a[2]=result; a[3]=s->power;
    a[4]=s->ringing ? (uint8_t)((10999u-(now-s->ring_start))/1000u) : 0;
    a[5]=s->btn;
    a[6]=(uint8_t)s->mv; a[7]=(uint8_t)(s->mv>>8);
    a[8]=s->end; a[9]=0;
    if (!mac(s,s->owner,'A',data,a,digest)) { wipe(digest,32); return false; }
    memcpy(a+10,digest,10);
    wipe(digest,32);
    s->has_answer=true;
    return true;
}

bool tag_read(tag *s, uint8_t out[20]) {
    if (!s->live || !s->has_answer) return false;
    memcpy(out,s->answer,20);
    s->has_answer=false;
    return true;
}
