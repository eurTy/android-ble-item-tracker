#ifndef R02_TAG_H
#define R02_TAG_H
#include <stdint.h>
#include <stdbool.h>

/* Single-link lab profile, driven by the WCH event loop. The timebase must run in sleep. */
enum { T_BIND=1, T_STATUS, T_RING, T_STOP };
enum { POWER_UNKNOWN, POWER_OK, POWER_LOW, POWER_BLOCK };
enum { STOP_NONE, STOP_APP, STOP_KEY, STOP_TIMER, STOP_POWER };

typedef struct {
    bool (*random)(uint8_t *out, uint8_t len);
    bool (*hmac)(const uint8_t key[32], const uint8_t *msg, uint8_t len, uint8_t out[32]);
    bool (*save_owner)(const uint8_t *owner_or_null);
    bool (*sound)(bool on);
} tag_hal;

typedef struct {
    tag_hal io;
    uint8_t id[4], card[32], owner[32], nonce[16], answer[20];
    uint32_t window_start, ring_start, issued;
    uint16_t mv;
    uint8_t power, btn, end;
    bool bound, pairing, live, ringing, has_nonce, has_answer;
} tag;

void tag_init(tag *s, tag_hal io, const uint8_t id[4], const uint8_t card[32], const uint8_t *owner_or_null);
void tag_tick(tag *s, uint32_t now);
void tag_link(tag *s, bool up);
void tag_battery(tag *s, uint8_t power, uint16_t mv);
void tag_button(tag *s, uint32_t now, uint32_t held_ms, bool double_click);
bool tag_advert(tag *s, uint32_t now, uint8_t out[10]);
bool tag_challenge(tag *s, uint32_t now, uint8_t out[16]);
bool tag_write(tag *s, uint32_t now, const uint8_t *data, uint8_t len);
bool tag_read(tag *s, uint8_t out[20]);
#endif
