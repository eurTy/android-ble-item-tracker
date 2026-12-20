/* Host only. Public deterministic test values supplied by run_tests.py. */
#include "tag.h"
#include <assert.h>
#include <stdio.h>
#include <string.h>
#include "vectors.h"

static uint8_t next_random;
static bool playing, stored;
static unsigned starts;
static bool fake_random(uint8_t *out, uint8_t n) {
    for (int i=0;i<n;++i) out[i]=(uint8_t)(next_random+i);
    return true;
}
static bool output(bool on) {
    if (on) ++starts;
    playing=on;
    return true;
}
static bool persist(const uint8_t *owner) {
    if (owner) assert(memcmp(owner,expected_owner,32)==0);
    stored=owner!=NULL;
    return true;
}
/* Test oracle only. Every input (including key, domain and byte order) must match. */
static bool fixture_mac(const uint8_t *key, const uint8_t *msg, uint8_t n, uint8_t *out) {
    for (size_t i=0;i<sizeof(cases)/sizeof(*cases);++i) {
        if (cases[i].n==n && !memcmp(key,cases[i].key,32) && !memcmp(msg,cases[i].msg,n)) {
            memcpy(out,cases[i].digest,32);
            return true;
        }
    }
    return false;
}
static tag s;
static void ask(uint32_t now, uint8_t seed) {
    uint8_t n[16];
    next_random=seed;
    assert(tag_challenge(&s,now,n) && n[0]==seed);
}
static void exchange(uint32_t now, uint8_t seed, const uint8_t *cmd, const uint8_t *ack) {
    uint8_t out[20];
    ask(now,seed);
    assert(tag_write(&s,now,cmd,20));
    assert(tag_read(&s,out) && !memcmp(out,ack,20));
    assert(!tag_read(&s,out));
}
int main(void) {
    tag_hal io={fake_random,fixture_mac,persist,output};
    uint8_t adv[10],bad[20];
    tag_init(&s,io,public_id,test_card,NULL);
    assert(!tag_advert(&s,0,adv));
    tag_button(&s,2,1999,false);
    assert(!s.pairing);
    tag_button(&s,100,2000,false);
    assert(tag_advert(&s,100,adv) && adv[0]==0x10 && !memcmp(adv+1,public_id,4));
    assert(!tag_advert(&s,60100,adv));
    tag_button(&s,61000,2000,false);
    tag_link(&s,true);
    tag_battery(&s,POWER_OK,3000);
    ask(61001,0);
    memcpy(bad,bind_cmd,20); bad[13]^=1;
    assert(!tag_write(&s,61002,bad,20) && !stored && !s.bound);
    assert(!tag_write(&s,61003,bind_cmd,20));
    exchange(61004,0,bind_cmd,bind_ack);
    assert(stored && s.bound && !s.pairing);
    tag_link(&s,false);
    next_random=64;
    assert(tag_advert(&s,61100,adv) && !memcmp(adv,bound_adv,10));
    tag_link(&s,true);
    ask(61101,0);
    assert(!tag_write(&s,61101,bind_cmd,20));
    exchange(61200,16,status_cmd,status_ack);
    ask(61300,32);
    assert(!tag_write(&s,66300,ring_cmd,20) && !playing);
    ask(66400,32);
    assert(!tag_write(&s,66401,ring_cmd,19) && !playing);
    exchange(67000,32,ring_cmd,ring_ack);
    assert(playing && starts==1);
    assert(!tag_write(&s,67001,ring_cmd,20) && starts==1);
    exchange(67500,48,stop_cmd,stop_ack);
    assert(!playing);
    tag_battery(&s,POWER_BLOCK,3000);
    exchange(68000,64,blocked_cmd,blocked_ack);
    assert(!playing);
    tag_battery(&s,POWER_OK,3000);
    tag_button(&s,68100,100,true);
    exchange(68200,80,button_cmd,button_ack);
    assert(s.btn==1);
    tag_button(&s,69000,2000,false);
    assert(s.bound && !s.pairing);
    tag_init(&s,io,public_id,test_card,expected_owner);
    tag_link(&s,true); tag_battery(&s,POWER_OK,3000);
    exchange(70000,32,ring_cmd,ring_ack);
    tag_button(&s,70200,60,false);
    assert(!playing && s.end==STOP_KEY);
    exchange(72000,32,ring_cmd,ring_ack);
    tag_battery(&s,POWER_BLOCK,3000);
    assert(!playing && s.end==STOP_POWER);
    tag_battery(&s,POWER_OK,3000);
    const uint32_t late=0xfffff100u;
    exchange(late,32,ring_cmd,ring_ack);
    tag_link(&s,false);
    tag_tick(&s,late+9999u); assert(playing);
    tag_tick(&s,late+10000u); assert(!playing && s.end==STOP_TIMER);
    tag_button(&s,20000,7999,false);
    assert(stored && s.bound);
    tag_button(&s,30000,8000,false);
    assert(!stored && !s.bound && s.pairing && !s.live);
    tag_link(&s,true);
    ask(30010,32);
    assert(!tag_write(&s,30011,ring_cmd,20) && !playing);
    puts("PASS 6 shared frames + pairing window, bad card, length, timeout, duplicate, button, cutoff, reset and offline timer across wrap");
    return 0;
}
