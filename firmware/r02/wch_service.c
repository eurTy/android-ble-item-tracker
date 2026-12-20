/* Original GATT binding for CH59xBLE_LIB.h V1.40. No vendor SDK is redistributed. */
#include <string.h>
#include "CH59xBLE_LIB.h"
#include "wch_service.h"

#define UUID_LE(i) {0x11,0xa0,0xc4,0x73,0x20,0xf4,0x13,0xbf,0xa3,0x47,0xd1,0x3f,(i),0x51,0x84,0xb3}
static const uint8_t uuids[4][16]={UUID_LE(0),UUID_LE(1),UUID_LE(2),UUID_LE(3)};
static gattAttrType_t service={ATT_UUID_SIZE,uuids[0]};
static uint8_t rd=GATT_PROP_READ, wr=GATT_PROP_WRITE;
static uint8_t slots[3][20];
static tag *current;
static uint32_t (*clock_ms)(void);
static uint16_t peer=INVALID_CONNHANDLE;

static gattAttribute_t attributes[]={
    {{ATT_BT_UUID_SIZE,primaryServiceUUID},GATT_PERMIT_READ,0,(uint8_t*)&service},
    {{ATT_BT_UUID_SIZE,characterUUID},GATT_PERMIT_READ,0,&rd},
    {{ATT_UUID_SIZE,uuids[1]},GATT_PERMIT_READ,0,slots[0]},
    {{ATT_BT_UUID_SIZE,characterUUID},GATT_PERMIT_READ,0,&wr},
    {{ATT_UUID_SIZE,uuids[2]},GATT_PERMIT_WRITE,0,slots[1]},
    {{ATT_BT_UUID_SIZE,characterUUID},GATT_PERMIT_READ,0,&rd},
    {{ATT_UUID_SIZE,uuids[3]},GATT_PERMIT_READ,0,slots[2]}
};

static bStatus_t read_attr(uint16_t handle,gattAttribute_t *a,uint8_t *out,
                          uint16_t *len,uint16_t offset,uint16_t maxlen,uint8_t method) {
    *len=0;
    if (!current || handle!=peer || !current->live) return ATT_ERR_INSUFFICIENT_AUTHOR;
    if (offset) return ATT_ERR_INVALID_OFFSET;
    if (method!=ATT_READ_REQ) return ATT_ERR_READ_NOT_PERMITTED;
    if (a->pValue==slots[0]) {
        if (maxlen<16) return ATT_ERR_INVALID_VALUE_SIZE;
        if (!tag_challenge(current,clock_ms(),out)) return ATT_ERR_INSUFFICIENT_AUTHOR;
        *len=16;
    } else if (a->pValue==slots[2]) {
        if (maxlen<20) return ATT_ERR_INVALID_VALUE_SIZE;
        if (!tag_read(current,out)) return ATT_ERR_UNLIKELY;
        *len=20;
    } else return ATT_ERR_ATTR_NOT_FOUND;
    return SUCCESS;
}

static bStatus_t write_attr(uint16_t handle,gattAttribute_t *a,uint8_t *data,
                           uint16_t len,uint16_t offset,uint8_t method) {
    if (!current || handle!=peer || !current->live) return ATT_ERR_INSUFFICIENT_AUTHOR;
    if (method!=ATT_WRITE_REQ || a->pValue!=slots[1]) return ATT_ERR_WRITE_NOT_PERMITTED;
    if (offset || len!=20) {
        current->has_nonce=false;
        current->has_answer=false;
        return offset ? ATT_ERR_INVALID_OFFSET : ATT_ERR_INVALID_VALUE_SIZE;
    }
    return tag_write(current,clock_ms(),data,20) ? SUCCESS : ATT_ERR_INSUFFICIENT_AUTHOR;
}

static gattServiceCBs_t callbacks={read_attr,write_attr,NULL};

uint8_t r02_register(tag *state,uint32_t (*now_ms)(void)) {
    if (!state || !now_ms || current) return bleIncorrectMode;
    bStatus_t result=GATTServApp_RegisterService(attributes,GATT_NUM_ATTRS(attributes),
                                                GATT_MAX_ENCRYPT_KEY_SIZE,&callbacks);
    if (result==SUCCESS) { current=state; clock_ms=now_ms; }
    return result;
}

void r02_connected(uint16_t handle) {
    if (!current || peer!=INVALID_CONNHANDLE) { GAPRole_TerminateLink(handle); return; }
    peer=handle;
    tag_link(current,true);
}

void r02_disconnected(uint16_t handle) {
    if (!current || handle!=peer) return;
    peer=INVALID_CONNHANDLE;
    tag_link(current,false);
}

void r02_disconnect(void) {
    if (peer!=INVALID_CONNHANDLE) GAPRole_TerminateLink(peer);
}

uint8_t r02_build_ad(uint8_t ad[31]) {
    if (!current || peer!=INVALID_CONNHANDLE || !tag_advert(current,clock_ms(),ad+21)) return 0;
    ad[0]=2; ad[1]=1; ad[2]=6;
    ad[3]=27; ad[4]=0x21;
    memcpy(ad+5,uuids[0],16);
    return 31;
}
