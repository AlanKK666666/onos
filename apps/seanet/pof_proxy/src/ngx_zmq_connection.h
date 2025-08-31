/*
 * CREATE on 2020/08/26
 * by Wangch
 * 
 * encapsulates the connection, disconnecting, 
 * sending and receiving of ZeroMQ
 *
 */

#ifndef _ZMQ_CONN
#define _ZMQ_CONN

#include "ngx_stream_pof_proxy_module.h"
#include <zmq.h>

#define NGX_ZMQ_SKT_HWM             10*1024
#define NGX_ZMQ_SKT_BUF             128*1024*1024

typedef struct ngx_zmq_endpoint {
    ngx_str_t   addr;
} ngx_zmq_endpoint_t;

typedef struct ngx_zmq_connection {
    ngx_connection_t        c;
    ngx_connection_t        *c_ptr;
    ngx_zmq_endpoint_t      *endpoint;
    void                    *socket;

    ngx_pof_proxy_header_t  *header;
    ngx_buf_t               *send_buf;
    ngx_chain_t             *ch_head;
    ngx_chain_t             *ch_tail;
    ngx_uint_t              chain_num;
} ngx_zmq_connection_t;


ngx_int_t ngx_zmq_connect(ngx_zmq_connection_t *zc, ngx_int_t is_up);
void ngx_zmq_close(ngx_zmq_connection_t *zc);

ssize_t ngx_zmq_sendmsg(void *zmq, ngx_event_t *ev, zmq_msg_t *msg, int flags);
ssize_t ngx_zmq_send_part(void *zmq, ngx_event_t *wev, ngx_pof_proxy_header_t *header, u_char *buf, size_t size, int flags);
ssize_t ngx_zmq_send(ngx_connection_t *c, u_char *buf, size_t size);
ngx_chain_t *ngx_zmq_send_chain(ngx_connection_t *c, ngx_chain_t *in, off_t limit);

ssize_t ngx_zmq_recvmsg(void *zmq, ngx_event_t *ev, zmq_msg_t *msg);
ssize_t ngx_zmq_recv_part(void *zmq, ngx_event_t *rev, u_char *buf, size_t size);
ssize_t ngx_zmq_recv(ngx_connection_t *c, u_char *buf, size_t size);
ssize_t ngx_zmq_recv_chain(ngx_connection_t *c, ngx_chain_t *cl, off_t limit);


extern void *ngx_zmq_ctx;

#endif  //_ZMQ_CONN