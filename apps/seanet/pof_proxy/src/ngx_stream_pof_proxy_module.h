/*
 * CREATE on 2020/08/26
 * by Wangch
 * 
 * Use nginx to proxy the pof msg between 
 * switch and zmq msg queue
 */

#ifndef _POF_PROXY_MODULE
#define _POF_PROXY_MODULE

#include <nginx.h>
#include <ngx_core.h>
#include <ngx_config.h>
#include <ngx_string.h>
#include <ngx_stream.h>

#define NGX_POF_HEADER_LEN          8
#define NGX_POF_PROXY_HEADER_LEN    48      // six uint64_t structs
#define NGX_POF_PROXY_UP_BUFSIZE    1*1024*1024
#define NGX_POF_PROXY_DOWN_BUFSIZE  1*1024*1024

#define NGX_POF_PROXY_ZMQ_MAXNUM    16
#define NGX_POF_PROXY_ZMQ_THREAD    8
#define NGX_POF_PROXY_HASH_BUCKETS  4096

#define NGX_POF_PROXY_TYPE_UP_STREAM    0
#define NGX_POF_PROXY_TYPE_DOWN_STREAM  1
#define NGX_POF_PROXY_TYPE_NORMAL_CLOSE 2
#define NGX_POF_PROXY_TYPE_ERROR        3
#define NGX_POF_PROXY_TYPE_FORCE_CLOSE  4

#define NGX_POF_PROXY_IPV4  0x04
#define NGX_POF_PROXY_IPV6  0x06

#define NGX_POF_PROXY_TYPE_OFFSET   8   // sig
#define NGX_POF_PROXY_IPVER_OFFSET  9   // sig/type, U64+U8
#define NGX_POF_PROXY_LEN_OFFSET    10  // sig/type/ipver, U64+U8+U8
#define NGX_POF_PROXY_HASH_OFFSET   12  // len_offset + len, 10+U16
#define NGX_POF_PROXY_IP_OFFSET     16  // hash_offset + len, 12+U32
#define NGX_POF_PROXY_PORT_OFFSET   32  // ip_offset + len, 16+4*U32

#define NGX_POF_PROXY_SERVER_POLL           200     // ms
#define NGX_POF_PROXY_CLOSE_LINGERTIME      100     // ms
#define NGX_POF_PROXY_CLIENT_CONN_TIMEOUT   60000   // ms
#define NGX_POF_PROXY_MSG_LINGERTIME        3000    // ms
#define NGX_POF_PROXY_COUNT_INTERVAL        5000    // ms

#ifndef WIN32
#   define htonll(val) (uint64_t)((((uint64_t)htonl(val)) << 32) | htonl(val >> 32))
#   define ntohll(val) (uint64_t)((((uint64_t)ntohl(val)) << 32) | ntohl(val >> 32))
#endif

typedef struct ngx_pof_proxy_header {
    uint64_t		signature;		// “POFPXY”
	uint8_t 		type;			// 0:upstream, 1:downstream, 2:normal_close, 3:error
	uint8_t 		ip_version;		// v4 or v6
    uint16_t		msg_len;		// include pof_proxy_header and pof msg behind
	uint32_t		ip_hash_value;
	uint32_t		client_ip[4];	// only first 32 bits for ipv4 address
    uint16_t        client_port;
    uint16_t        padding1;
    uint32_t        padding2;
	uint64_t		msg_id;			// identify the msg‘s serial number of this connection
} ngx_pof_proxy_header_t;


extern ngx_buf_tag_t    pof_proxy_buf_tag;
extern ngx_pool_t       *pof_proxy_cycle_pool;
extern ngx_log_t        *pof_proxy_cycle_log;
extern int              zmq_skt_hwm;

#endif //_POF_PROXY_MODULE
