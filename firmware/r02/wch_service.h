#ifndef R02_WCH_SERVICE_H
#define R02_WCH_SERVICE_H
#include "tag.h"

/* Register once. Call all functions from the same TMOS task context. */
uint8_t r02_register(tag *state, uint32_t (*now_ms)(void));
void r02_connected(uint16_t handle);
void r02_disconnected(uint16_t handle);
void r02_disconnect(void);
/* Build legacy advertising data. 0 = disable, 31 = send these bytes. */
uint8_t r02_build_ad(uint8_t ad[31]);
#endif
