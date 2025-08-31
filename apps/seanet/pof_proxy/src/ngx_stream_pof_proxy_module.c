/*
 * CREATE on 2020/04/02
 * by Wangch
 * 
 * Use nginx to proxy the pof msg between 
 * switch and zmq msg queue
 */

#include "ngx_pof_proxy_hash.h"
#include "ngx_pof_proxy_chain.h"

#ifndef nginx_version
#error This module cannot be build against an unknown nginx version.
#endif

typedef struct ngx_zmq_srv {
    ngx_zmq_connection_t    *up;
    ngx_zmq_connection_t    *down;

    ngx_event_t             *log_ev;
    ngx_uint_t              requests;       // this req is from the perspective of the switch
    ngx_uint_t              responses;      // same as above
} ngx_zmq_srv_t;

typedef struct ngx_stream_pof_proxy_srv_conf {
    ngx_uint_t          zmq_num;
    ngx_zmq_endpoint_t  zmq_pub_ep;
    ngx_zmq_endpoint_t  zmq_pull_ep;
} ngx_stream_pof_proxy_srv_conf_t;

typedef struct ngx_stream_pof_proxy_ctx_s {
    uint8_t     conn_state;
    uint32_t    hash_value;

    ngx_buf_t       *up_buf;
    ngx_buf_t       *down_buf;
    ngx_event_t     *close_event;
    ngx_zmq_srv_t   *server;
} ngx_stream_pof_proxy_ctx_t;

static void ngx_stream_pof_proxy_handler(ngx_stream_session_t *s);
static void ngx_stream_pof_proxy_cli_read_handler(ngx_event_t *ev);
static void ngx_stream_pof_proxy_cli_write_handler(ngx_event_t *ev);
static void ngx_stream_pof_proxy_cli_close_handler(ngx_event_t *ev);
static void ngx_stream_pof_proxy_srv_read_handler(ngx_event_t *ev);
static void ngx_pof_proxy_check_connection(ngx_event_t *ev, ngx_uint_t is_up);
static void ngx_stream_pof_proxy_log_handler(ngx_event_t *ev);

static void ngx_pof_proxy_process(ngx_stream_session_t *s, ngx_uint_t is_up);
static ngx_int_t ngx_pof_proxy_parse_msg(ngx_uint_t is_up);
static ngx_int_t ngx_pof_proxy_send_msg(ngx_stream_session_t *s, ngx_uint_t is_up);
static ngx_int_t ngx_pof_proxy_send_abnormal_msg(ngx_stream_session_t *s, ngx_uint_t abnum);
static ngx_connection_t *ngx_pof_proxy_get_cli(ngx_chain_t *node);
static void ngx_pof_proxy_finalize(ngx_stream_session_t *s, ngx_int_t rc);

static ngx_stream_pof_proxy_ctx_t *ngx_pof_proxy_create_ctx(ngx_stream_session_t *s);
static char *ngx_stream_pof_proxy_zmq(ngx_conf_t *cf, ngx_command_t *cmd, void *conf);
static char *ngx_stream_pof_proxy_zmq_num(ngx_conf_t *cf, ngx_command_t *cmd, void *conf);
static char *ngx_stream_pof_proxy_zmq_skt_hwm(ngx_conf_t *cf, ngx_command_t *cmd, void *conf);
static char *ngx_stream_pof_proxy_max_merge_size(ngx_conf_t *cf, ngx_command_t *cmd, void *conf);
static void *ngx_stream_pof_proxy_create_srv_conf(ngx_conf_t *cf);
static char *ngx_stream_pof_proxy_merge_srv_conf(ngx_conf_t *cf, void *parent, void *child);

static ngx_int_t ngx_stream_pof_proxy_process_init(ngx_cycle_t *cycle);
static ngx_int_t ngx_pof_proxy_ep_init(ngx_zmq_connection_t *zc, ngx_zmq_endpoint_t *ep, int t);
static ngx_int_t ngx_pof_proxy_srv_start(ngx_zmq_srv_t *zmq_server);
static ngx_int_t ngx_pof_proxy_conn_init(ngx_zmq_connection_t *zc, int fd, ngx_int_t is_up);
void ngx_pof_proxy_print_buf(ngx_buf_t *b);
void ngx_pof_proxy_reuse_buf(ngx_buf_t *b);

ngx_buf_tag_t   pof_proxy_buf_tag;
ngx_pool_t      *pof_proxy_cycle_pool;
ngx_log_t       *pof_proxy_cycle_log;
int             zmq_skt_hwm = 0;

static ngx_command_t  ngx_stream_pof_proxy_commands[] = {

    { ngx_string("zeromq"),
      NGX_STREAM_SRV_CONF|NGX_CONF_TAKE4,
      ngx_stream_pof_proxy_zmq,
      NGX_STREAM_SRV_CONF_OFFSET,
      0,
      NULL },

    { ngx_string("zmq_num"),
      NGX_STREAM_SRV_CONF|NGX_CONF_TAKE1,
      ngx_stream_pof_proxy_zmq_num,
      NGX_STREAM_SRV_CONF_OFFSET,
      0,
      NULL },

    { ngx_string("zmq_skt_hwm"),
      NGX_STREAM_SRV_CONF|NGX_CONF_TAKE1,
      ngx_stream_pof_proxy_zmq_skt_hwm,
      NGX_STREAM_SRV_CONF_OFFSET,
      0,
      NULL },

    { ngx_string("max_merge_size"),
      NGX_STREAM_SRV_CONF|NGX_CONF_TAKE1,
      ngx_stream_pof_proxy_max_merge_size,
      NGX_STREAM_SRV_CONF_OFFSET,
      0,
      NULL },

      ngx_null_command
};


static ngx_stream_module_t  ngx_stream_pof_proxy_module_ctx = {
#if (nginx_version >= 1011002)
    NULL,                                  /* preconfiguration */
#endif
    NULL,                                  /* postconfiguration */

    NULL,                                  /* create main configuration */
    NULL,                                  /* init main configuration */

    ngx_stream_pof_proxy_create_srv_conf,        /* create server configuration */
    ngx_stream_pof_proxy_merge_srv_conf          /* merge server configuration */
};


ngx_module_t  ngx_stream_pof_proxy_module = {
    NGX_MODULE_V1,
    &ngx_stream_pof_proxy_module_ctx,         /* module context */
    ngx_stream_pof_proxy_commands,            /* module directives */
    NGX_STREAM_MODULE,                     /* module type */
    NULL,                                  /* init master */
    NULL,                                  /* init module */
    ngx_stream_pof_proxy_process_init,           /* init process */
    NULL,                                  /* init thread */
    NULL,                                  /* exit thread */
    NULL,                                  /* exit process */
    NULL,                                  /* exit master */
    NGX_MODULE_V1_PADDING
};


static int                  max_merge_size = 2048;
static ngx_pof_proxy_hash_t cli_hash_tb;
static uint8_t              total_cli = 0x00;
static ngx_zmq_srv_t        *srv_array[NGX_POF_PROXY_ZMQ_MAXNUM];
static ngx_zmq_srv_t        *srv_conn;


static void 
ngx_stream_pof_proxy_handler(ngx_stream_session_t *s)
{
    //TODO: every RETURN need to check if need to finalize connection or not
    ngx_stream_pof_proxy_srv_conf_t *zscf;
    ngx_stream_pof_proxy_ctx_t  *ctx;
    ngx_connection_t            *c;
    struct sockaddr_in          *addr;
    unsigned short              port;
    char                        *ip;

    // set this client conn's callback function
    c = s->connection;
    c->read->handler = ngx_stream_pof_proxy_cli_read_handler;
    c->write->handler = ngx_stream_pof_proxy_cli_write_handler;
    ngx_log_error(NGX_LOG_INFO, c->log, 0, "[in] pof_proxy handler, s: %p, c: %p", s, c);

    zscf = ngx_stream_get_module_srv_conf(s, ngx_stream_pof_proxy_module);
    if (zscf == NULL) {
        goto conn_failed;
    }

    ctx = ngx_stream_get_module_ctx(s, ngx_stream_pof_proxy_module);
    if(ctx == NULL) {
        ctx = ngx_pof_proxy_create_ctx(s);
        if (ctx == NULL) {
            ngx_log_error(NGX_LOG_ERR, c->log, 0, "ctx creat error!");
            ngx_pof_proxy_finalize(s, NGX_STREAM_INTERNAL_SERVER_ERROR);
            return;
        }
        ngx_stream_set_ctx(s, ctx, ngx_stream_pof_proxy_module);
    }
    ctx->conn_state = NGX_POF_PROXY_TYPE_UP_STREAM;

    addr = (struct sockaddr_in *)(c->sockaddr); 
    ip = inet_ntoa(addr->sin_addr);
    port = ntohs(addr->sin_port);
    ngx_log_error(NGX_LOG_INFO, c->log, 0, "ip: %s, port: %d", ip, port);

    ctx->hash_value = ngx_pof_proxy_ip_hash(addr);
    if (ngx_pof_proxy_hash_elt_insert(&cli_hash_tb, c) != NGX_OK) {
        ngx_log_error(NGX_LOG_ERR, c->log, 0, "hash insert error!");
        ngx_pof_proxy_finalize(s, NGX_STREAM_INTERNAL_SERVER_ERROR);
        return;
    }

    total_cli += 1;
    // for (i = 0; i < NGX_POF_PROXY_TOPIC_STRLEN; i++) {
    //     ((char *)(&ctx->signature))[i] = (total_cli%NGX_POF_PROXY_MAX_CLINUM) & (1<<i) ? '1' : '0';
    // }
    ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "[PROC:%d][bucket:%d]key:%XuD, port:%ud", 
                        ngx_process_slot, ctx->hash_value%64, ctx->hash_value, port);

    srv_conn = srv_array[total_cli%(zscf->zmq_num)];
    if(srv_conn == NULL) {
        goto conn_failed;
    }
    srv_conn->up->send_buf = ctx->up_buf;
    ctx->server = srv_conn;

    ngx_pof_proxy_process(s, 1);
    ngx_log_error(NGX_LOG_INFO, c->log, 0, "[out] pof_proxy handler");
    return;

conn_failed:
    ngx_log_error(NGX_LOG_ERR, c->log, 0, "[out err] pof_proxy handler: conn err!");
    ngx_stream_finalize_session(s, NGX_STREAM_SERVICE_UNAVAILABLE);
    return;
}

static void 
ngx_stream_pof_proxy_cli_read_handler(ngx_event_t *ev)
{
    ngx_log_error(NGX_LOG_INFO, ev->log, 0, "[in] client_read handler");

    ngx_connection_t            *c = ev->data;
    ngx_stream_session_t        *s = c->data;
    ngx_stream_pof_proxy_ctx_t  *ctx = ngx_stream_get_module_ctx(s, ngx_stream_pof_proxy_module);

    if (ctx == NULL) {
        ev->error = 1;
        ngx_connection_error(c, NGX_ENOMEM, "module DONOT have ctx");
        ngx_stream_finalize_session(s, NGX_STREAM_INTERNAL_SERVER_ERROR);
        return;
    }

    if (ctx->close_event->timer_set) {
        ngx_del_timer(ctx->close_event);
    }

    srv_conn = ctx->server;
    srv_conn->up->send_buf = ctx->up_buf;
    ctx->conn_state = NGX_POF_PROXY_TYPE_UP_STREAM;

    if (c->read->ready) {
        ngx_pof_proxy_check_connection(ev, 1);
    }

    return;
}

static void 
ngx_stream_pof_proxy_cli_write_handler(ngx_event_t *ev)
{
    ngx_log_error(NGX_LOG_INFO, ev->log, 0, "[in] client_write handler");

    ngx_connection_t            *c = ev->data;
    ngx_stream_session_t        *s = c->data;
    ngx_stream_pof_proxy_ctx_t  *ctx = ngx_stream_get_module_ctx(s, ngx_stream_pof_proxy_module);
    ssize_t                     n, tosend_size;

    if(ctx == NULL) {
        ev->error = 1;
        ngx_connection_error(c, NGX_ENOMEM, "module DONOT have ctx");
        ngx_stream_finalize_session(s, NGX_STREAM_INTERNAL_SERVER_ERROR);
        return;
    }
    srv_conn = ctx->server;

    if (c->close || c->destroyed) {
        ngx_log_error(NGX_LOG_INFO, ev->log, 0, "connection is closed");
        ngx_pof_proxy_send_abnormal_msg(s, NGX_POF_PROXY_TYPE_NORMAL_CLOSE);
        ngx_pof_proxy_finalize(s, NGX_POF_PROXY_TYPE_NORMAL_CLOSE);
        return;
    }

    tosend_size = ctx->down_buf->last - ctx->down_buf->pos;
    if (tosend_size > 0) {
        n = c->send(c, ctx->down_buf->pos, tosend_size);

        if (n == tosend_size) {
            ctx->down_buf->pos = ctx->down_buf->start;
            ctx->down_buf->last = ctx->down_buf->start;
        }
        else if (n == NGX_ERROR || n == 0) {
            ngx_pof_proxy_send_abnormal_msg(s, NGX_POF_PROXY_TYPE_NORMAL_CLOSE);
            ngx_pof_proxy_finalize(s, n);
            return;
        }
        else {
            // sent msg incomplete
            if (n > 0) {
                ctx->down_buf->pos += n;
            }

            if (ngx_handle_write_event(c->write, 0) != NGX_OK) {
                ngx_pof_proxy_send_abnormal_msg(s, NGX_POF_PROXY_TYPE_ERROR);
                ngx_pof_proxy_finalize(s, NGX_STREAM_INTERNAL_SERVER_ERROR);
                return;
            }
        }
    }
    ngx_pof_proxy_reuse_buf(ctx->down_buf);

    return;
}

static void 
ngx_stream_pof_proxy_cli_close_handler(ngx_event_t *ev)
{
    ngx_log_error(NGX_LOG_INFO, ev->log, 0, "[in] client_close handler");

    ngx_connection_t            *c = ev->data;
    ngx_stream_session_t        *s = c->data;
    ngx_stream_pof_proxy_ctx_t  *ctx = ngx_stream_get_module_ctx(s, ngx_stream_pof_proxy_module);

    if (ctx != NULL) {
        srv_conn = ctx->server;
        ngx_pof_proxy_send_abnormal_msg(s, (ngx_uint_t)ctx->conn_state);
        ngx_pof_proxy_finalize(s, (ngx_uint_t)ctx->conn_state);
    }
    else {
        ngx_pof_proxy_finalize(s, NGX_STREAM_INTERNAL_SERVER_ERROR);
    }

    return;
}

static void 
ngx_stream_pof_proxy_srv_read_handler(ngx_event_t *ev)
{
    ngx_log_error(NGX_LOG_INFO, ev->log, 0, "[in] server_read handler");

    /*
     * ZeroMQ notifies us about new events in edge-triggered mode
     * by changing state of the notification socket to read-ready.
     * Write-readiness doesn't indicate anything and can be ignored.
     */
    if (ev->write) {
        return;
    }
    if (ev->timer_set) {
        ngx_del_timer(ev);
    }

    srv_conn = (ngx_zmq_srv_t *)ev->data;

    int     events = 0;
    size_t  esize = sizeof(events);
    zmq_getsockopt(srv_conn->down->socket, ZMQ_EVENTS, &events, &esize);
    if (events & ZMQ_POLLIN) {
            ngx_pof_proxy_check_connection(ev, 0);
    }
    
    ngx_add_timer(srv_conn->down->c_ptr->read, NGX_POF_PROXY_SERVER_POLL);
    return;
}

static void 
ngx_pof_proxy_check_connection(ngx_event_t *ev, ngx_uint_t is_up)
{
    ngx_log_error(NGX_LOG_INFO, ev->log, 0, "in process_connection!");

    ngx_connection_t            *c, *check;
    ngx_stream_session_t        *s;

    if(is_up) {
        c = ev->data;
        s = c->data;
        check = c;
    }
    else {
        s = NULL;
        c = NULL;
        check = srv_conn->down->c_ptr;
    }

    if (check->close || check->destroyed) {
        ngx_log_error(NGX_LOG_INFO, ev->log, 0, "connection is closed");
        if (is_up) {
            ngx_pof_proxy_send_abnormal_msg(s, NGX_POF_PROXY_TYPE_NORMAL_CLOSE);
        }
        ngx_pof_proxy_finalize(s, NGX_STREAM_SERVICE_UNAVAILABLE);
        return;
    }
    if (is_up && ev->timedout) {
        ngx_pof_proxy_send_abnormal_msg(s, NGX_POF_PROXY_TYPE_NORMAL_CLOSE);
        ngx_pof_proxy_finalize(s, NGX_STREAM_SERVICE_UNAVAILABLE);
        return;
    }

    ngx_pof_proxy_process(s, is_up);
    return;
}

static void 
ngx_stream_pof_proxy_log_handler(ngx_event_t *ev)
{
    // ngx_zmq_srv_t *server = (ngx_zmq_srv_t *)ev->data;

    // int events = 0;
    // size_t esize = sizeof(events);
    // zmq_getsockopt(srv_conn->down->socket, ZMQ_EVENTS, &events, &esize);

    // ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "up msg: %ui, down msg: %ui, active: %d, ev: %d", 
    //                 server->requests, server->responses, server->down->c_ptr->read->active, events);
    // ngx_add_timer(ev, NGX_POF_PROXY_COUNT_INTERVAL);
}


/* this is the main process function which
 * is doing parsing and proxy
 */
static void 
ngx_pof_proxy_process(ngx_stream_session_t *s, ngx_uint_t is_up) 
{
    ngx_log_error(NGX_LOG_INFO, pof_proxy_cycle_log, 0, "in process!");

    ngx_stream_pof_proxy_ctx_t  *ctx = NULL;
    ngx_connection_t            *src;
    ngx_chain_t                 *ch_head;
    ngx_buf_t                   *b;
    ngx_int_t                   rc;
    ssize_t                     n = 0, size = 0;
    size_t                      esize = sizeof(int);
    char                        *recv_action, *send_action;
    int                         events;

    if (is_up) {
        ctx = ngx_stream_get_module_ctx(s, ngx_stream_pof_proxy_module);
        if (ctx == NULL) {
            ngx_pof_proxy_finalize(s, NGX_STREAM_INTERNAL_SERVER_ERROR);
            return;
        }
        src = s->connection;
        b = srv_conn->up->send_buf;
        ch_head = srv_conn->up->ch_head;
        recv_action = "proxying and reading from client";
        send_action = "proxying and sending to upstream";
    }
    else {
        src = srv_conn->down->c_ptr;
        b = srv_conn->down->send_buf;
        ch_head = srv_conn->down->ch_head;
        recv_action = "proxying and reading from upstream";
        send_action = "proxying and sending to client";

        if (zmq_getsockopt(srv_conn->down->socket, ZMQ_EVENTS, &events, &esize) == -1) {
            ngx_log_error(NGX_LOG_ERR, src->log, 0, "zmq_getsockopt(ZMQ_EVENTS) failed!");
            return;
        }
        ngx_log_error(NGX_LOG_INFO, src->log, 0, "event: %d", events);
    }

    ngx_log_error(NGX_LOG_INFO, src->log, 0, "before r/s b:%p (p:%p l:%p s:%p e:%p)", b, b->pos, b->last, b->start, b->end);

    for ( ;; ) {
        size = b->end - b->last;
        
        /* read from src */
        if (is_up) {
            if (size > 0 && src->read->ready && !src->read->error) {
                n = src->recv(src, b->last, size);
            }
            else {
                n = 0;
                goto read_end;
            }
        }
        else {
            if (size > 0 && (events & ZMQ_POLLIN)) {
                if (src->read->ready) {
                    src->read->eof = 0;
                }
                n = src->recv((ngx_connection_t *)srv_conn->down, b->last, size);
            }
            else {
                n = 0;
                goto read_end;
            }
        }
        src->log->action = recv_action;
        ngx_log_error(NGX_LOG_INFO, src->log, 0, "receive[%z]: p:%p l:%p s:%p e:%p", n, b->pos, b->last, b->start, b->end);

        if (n == NGX_AGAIN) {
            break;
        }
        if (n == NGX_ERROR) {
            src->read->eof = 1;
            ngx_log_error(NGX_LOG_ERR, src->log, 0, "receive: rc = %z, perror: %s", n, sys_errlist[ngx_errno]);
            if (is_up && ngx_errno == NGX_ECONNRESET) {
                ctx->conn_state = NGX_POF_PROXY_TYPE_NORMAL_CLOSE;
                ngx_pof_proxy_send_abnormal_msg(s, (ngx_uint_t)ctx->conn_state);
                ngx_pof_proxy_finalize(s, (ngx_uint_t)ctx->conn_state);
                return;
            }
            break;
        }
        if (n == NGX_OK && ngx_errno != NGX_EINTR) {
            if (is_up) {
                ctx->conn_state = NGX_POF_PROXY_TYPE_NORMAL_CLOSE;
                ngx_pof_proxy_send_abnormal_msg(s, (ngx_uint_t)ctx->conn_state);
                ngx_pof_proxy_finalize(s, (ngx_uint_t)ctx->conn_state);
                return;
            }
        }
        if (n > 0) {
            b->last += n;
            for ( ;; ) {
                rc = ngx_pof_proxy_parse_msg(is_up);
                if (rc == NGX_AGAIN) {
                    break;
                }
                else if (rc == NGX_ERROR) {
                    b->last = b->pos;
                    n = 0;
                    break;
                }
            }
            ngx_log_error(NGX_LOG_INFO, src->log, 0, "after parse b (p:%p l:%p s:%p e:%p)", b->pos, b->last, b->start, b->end);
        }

read_end:
        /* send to dst */
        if (ch_head->next) {
            src->log->action = send_action;

            rc = ngx_pof_proxy_send_msg(s, is_up);
            if (rc == NGX_ERROR) {
                return;
            }
        }

        ngx_pof_proxy_reuse_buf(b);

        if (n > 0) {
            if (is_up) {
                continue;
            }
            else {
                if (zmq_getsockopt(srv_conn->down->socket, ZMQ_EVENTS, &events, &esize) == -1) {
                    ngx_log_error(NGX_LOG_ERR, src->log, 0, "zmq_getsockopt(ZMQ_EVENTS) failed!");
                    ngx_pof_proxy_finalize(s, NGX_STREAM_SERVICE_UNAVAILABLE);
                    return;
                }
                if (events & ZMQ_POLLIN) {
                    continue;
                }
            }
        }

        break;
    }

    ngx_log_error(NGX_LOG_INFO, src->log, 0, "after r/s b:%p (p:%p l:%p s:%p e:%p)", b, b->pos, b->last, b->start, b->end);

    src->log->action = "proxying connection";

    if (is_up && !ctx->close_event->timer_set) {
        ctx->conn_state = NGX_POF_PROXY_TYPE_ERROR;
        // have incomplete msg
        if (b->last != b->pos) {
            ngx_add_timer(ctx->close_event, NGX_POF_PROXY_MSG_LINGERTIME);
        }
        // client has no data to send
        else {
            ngx_add_timer(ctx->close_event, NGX_POF_PROXY_CLIENT_CONN_TIMEOUT);
        }
    }

    if (!is_up && !src->read->timer_set) {
        ngx_add_timer(src->read, NGX_POF_PROXY_SERVER_POLL);
    }

    if (ngx_handle_read_event(src->read, 0) != NGX_OK) {
        ngx_pof_proxy_finalize(s, NGX_STREAM_INTERNAL_SERVER_ERROR);
        return;
    }

    return;
}

static ngx_int_t 
ngx_pof_proxy_parse_msg(ngx_uint_t is_up)
{
    ngx_buf_t   *b;
    ssize_t     n, min_size, size;

    b = is_up ? srv_conn->up->send_buf : srv_conn->down->send_buf;
    min_size = is_up ? NGX_POF_HEADER_LEN : NGX_POF_PROXY_HEADER_LEN;
    size = b->last - b->pos;
    if (size < min_size) {
        return NGX_AGAIN;
    }
    else if (size > b->end - b->start) {
        return NGX_ERROR;
    }

    if (is_up) {
        ssize_t total_n = 0;
        while (size >= min_size) {
            n = *(ssize_t *)(b->pos + sizeof(uint16_t) + total_n);
            n = ntohs(n);

            ngx_log_error(NGX_LOG_INFO, pof_proxy_cycle_log, 0, "parse msg_len: %z, size: %z", n, size);

            if(n == 0 || n > b->end - b->start || n < min_size) {
                return NGX_ERROR;
            }
            else if(n > size) {
                break;
            }
            if ((total_n + n) > max_merge_size) {
                break;
            }

            total_n += n;
            size -= n;
            srv_conn->requests++;
        }

        if (total_n > 0) {
            if (ngx_pof_proxy_chain_insert(srv_conn->up, b->pos, b->pos + total_n, srv_conn->up->c_ptr->pool) != NGX_OK) {
                return NGX_ERROR;
            }
            b->pos += total_n;
        }
        else if (total_n == 0) {
            return NGX_AGAIN;
        }
    }
    else {
        n = *(ssize_t *)(b->pos + NGX_POF_PROXY_LEN_OFFSET);
        n = ntohs(n);

        ngx_log_error(NGX_LOG_INFO, pof_proxy_cycle_log, 0, "parse msg_len: %uz", n);

        if(n == 0 || n > b->end - b->start || n < min_size) {
            return NGX_ERROR;
        }
        else if(n > size) {
            return NGX_AGAIN;
        }

        if (ngx_pof_proxy_chain_insert(srv_conn->down, b->pos, b->pos + n, srv_conn->down->c_ptr->pool) != NGX_OK) {
            return NGX_ERROR;
        }
        b->pos += n;
        srv_conn->responses++;
    }
    return NGX_OK;
}

static ngx_int_t 
ngx_pof_proxy_send_msg(ngx_stream_session_t *s, ngx_uint_t is_up)
{
    ngx_stream_pof_proxy_ctx_t  *ctx;
    ngx_stream_session_t        *client_session = NULL;
    ngx_connection_t            *c;
    ngx_chain_t                 *flag = NULL, *temp, *tofree;
    ngx_uint_t                  need_cache = 0;
    ngx_buf_t                   *dcbuf;
    ssize_t                     n, tosend_size, remain_size;

    if (is_up) {
        ctx = ngx_stream_get_module_ctx(s, ngx_stream_pof_proxy_module);
        if(ctx == NULL) {
            return NGX_ERROR;
        }
        c = s->connection;

        ngx_pof_proxy_header_t pof_header;
        ngx_memset(&pof_header, 0, sizeof(ngx_pof_proxy_header_t));

        pof_header.signature = 0x504F4650585900;    //"POFPXY"
        pof_header.type = NGX_POF_PROXY_TYPE_UP_STREAM;
        if(c->sockaddr->sa_family == AF_INET) {
            struct sockaddr_in *ip = (struct sockaddr_in *)(c->sockaddr);

            pof_header.ip_version = NGX_POF_PROXY_IPV4;
            pof_header.ip_hash_value = htonl(ctx->hash_value);
            pof_header.client_ip[0] = *(uint32_t *)&(ip->sin_addr);
            pof_header.client_port = ip->sin_port;
        }

#if (NGX_HAVE_INET6)
        else if (c->sockaddr->sa_family == AF_INET6) {

        }
#endif

        srv_conn->up->header = &pof_header;
        flag = srv_conn->up->c_ptr->send_chain((ngx_connection_t *)srv_conn->up, srv_conn->up->ch_head->next, 0);
        ngx_pof_proxy_chain_batch_delete(srv_conn->up, NULL, srv_conn->up->c_ptr->pool);

        if (flag != NULL) {
            srv_conn->up->send_buf->pos = srv_conn->up->send_buf->start;
            srv_conn->up->send_buf->last = srv_conn->up->send_buf->start;
            return NGX_ERROR;
        }
    }
    else {
        for (temp = srv_conn->down->ch_head->next; temp != NULL; /* void */) {
            c = ngx_pof_proxy_get_cli(temp);
            /* c == NULL means DONOT have dsp client, drop this msg */
            if (c != NULL) {
                ngx_log_error(NGX_LOG_INFO, c->log, 0, "get the client: %p", c);
                uint8_t *type = NULL;
                type = (uint8_t *)(temp->buf->pos + NGX_POF_PROXY_TYPE_OFFSET);
                if (*type == NGX_POF_PROXY_TYPE_FORCE_CLOSE) {
                    ngx_pof_proxy_finalize((ngx_stream_session_t *)(c->data), NGX_POF_PROXY_TYPE_FORCE_CLOSE);
                }
                else {
                    client_session = (ngx_stream_session_t *)c->data;
                    ctx = ngx_stream_get_module_ctx(client_session, ngx_stream_pof_proxy_module);
                    if(ctx == NULL) {
                        ngx_pof_proxy_finalize(client_session, NGX_STREAM_INTERNAL_SERVER_ERROR);
                    }
                    // this client downstream's cache buf
                    dcbuf = ctx->down_buf;

                    temp->buf->pos += NGX_POF_PROXY_HEADER_LEN;
                    if (dcbuf->last > dcbuf->pos) {
                        ngx_pof_proxy_reuse_buf(dcbuf);

                        tosend_size = dcbuf->last - dcbuf->pos;
                        n = c->send(c, dcbuf->pos, tosend_size);

                        if (n == tosend_size) {
                            dcbuf->pos = dcbuf->start;
                            dcbuf->last = dcbuf->start;
                        }
                        else if (n == NGX_ERROR || n == 0) {
                            ngx_pof_proxy_send_abnormal_msg(client_session, NGX_POF_PROXY_TYPE_NORMAL_CLOSE);
                            ngx_pof_proxy_finalize(client_session, n);
                            goto next_msg;
                        }
                        else {
                            if (n > 0) {
                                dcbuf->pos += n;
                            }
                            need_cache = 1;
                            goto next_msg;
                        }
                    }
                    
                    tosend_size = temp->buf->last - temp->buf->pos;
                    n = c->send(c, temp->buf->pos, tosend_size);

                    if (n == NGX_ERROR || n == 0) {
                        ngx_pof_proxy_send_abnormal_msg(client_session, NGX_POF_PROXY_TYPE_NORMAL_CLOSE);
                        ngx_pof_proxy_finalize(client_session, n);
                    }
                    else if (n < tosend_size) {
                        if (n > 0) {
                            temp->buf->pos += n;
                        }
                        need_cache = 1;
                    }
                }
            }

next_msg:
            if (need_cache) {
                need_cache = 0;
                remain_size = dcbuf->end - dcbuf->last;

                if (remain_size < temp->buf->last - temp->buf->pos) {
                    ngx_log_error(NGX_LOG_WARN, c->log, 0, "down_buf is full, remain:%uz", remain_size);
                }
                else {
                    dcbuf->last = ngx_cpymem(dcbuf->last, temp->buf->pos, temp->buf->last - temp->buf->pos);
                }

                if (ngx_handle_write_event(c->write, 0) != NGX_OK) {
                    ngx_pof_proxy_finalize(client_session, NGX_STREAM_INTERNAL_SERVER_ERROR);
                }
            }

            tofree = temp;
            temp = temp->next;
            ngx_pof_proxy_chain_delete(srv_conn->down, tofree, srv_conn->down->c_ptr->pool);
        }
    }

    return NGX_OK;
}

static ngx_int_t
ngx_pof_proxy_send_abnormal_msg(ngx_stream_session_t *s, ngx_uint_t abnum)
{
    ngx_pof_proxy_header_t      pof_header;
    ngx_stream_pof_proxy_ctx_t  *ctx;
    ngx_connection_t            *c;
    ssize_t                     n;

    ctx = ngx_stream_get_module_ctx(s, ngx_stream_pof_proxy_module);
    if(ctx == NULL) {
        return NGX_ERROR;
    }
    c = s->connection;

    ngx_memset(&pof_header, 0, sizeof(ngx_pof_proxy_header_t));

    pof_header.signature = 0x504F4650585900;    //"POFPXY"
    pof_header.type = (uint8_t)abnum;
    if(c->sockaddr->sa_family == AF_INET) {
        struct sockaddr_in *ip = (struct sockaddr_in *)(c->sockaddr);

        pof_header.ip_version = NGX_POF_PROXY_IPV4;
        pof_header.ip_hash_value = htonl(ctx->hash_value);
        pof_header.client_ip[0] = *(uint32_t *)&(ip->sin_addr);
        pof_header.client_port = ip->sin_port;
    }

#if (NGX_HAVE_INET6)
    else if (c->sockaddr->sa_family == AF_INET6) {

    }
#endif

    srv_conn->up->header = &pof_header;        
    n = srv_conn->up->c_ptr->send((ngx_connection_t *)srv_conn->up, NULL, 0);

    if (n > 0) {
        srv_conn->up->c_ptr->sent += n;
    }
    return (ngx_int_t)n;
}

static ngx_connection_t *
ngx_pof_proxy_get_cli(ngx_chain_t *node)
{
    ngx_connection_t    *c = NULL;
    ngx_buf_t           *buf = node->buf;
    uint32_t            *ip, key;
    uint16_t            *port;
    uint8_t             *ip_ver;

    ip_ver = (uint8_t *)(buf->pos + NGX_POF_PROXY_IPVER_OFFSET);
    key = *(uint32_t *)(buf->pos + NGX_POF_PROXY_HASH_OFFSET);
    key = ntohl(key);
    ip = (uint32_t *)(buf->pos + NGX_POF_PROXY_IP_OFFSET);
    port = (uint16_t *)(buf->pos + NGX_POF_PROXY_PORT_OFFSET);

    ngx_pof_proxy_hash_elt_find(&cli_hash_tb, key, *ip, *ip_ver, *port, &c);
    if (c == NULL) {
        ngx_log_error(NGX_LOG_WARN, pof_proxy_cycle_log, 0, "DONOT find the conn!");
    }
    return c;
}

static void 
ngx_pof_proxy_finalize(ngx_stream_session_t *s, ngx_int_t rc)
{
    ngx_log_error(NGX_LOG_WARN, pof_proxy_cycle_log, 0, "***** in finalize! rc: %d *****", rc);
    if (s == NULL) {
        return;
    }

    ngx_stream_pof_proxy_ctx_t  *ctx = ngx_stream_get_module_ctx(s, ngx_stream_pof_proxy_module);
    ngx_connection_t            *c = s->connection;
    ngx_event_t                 *rev, *wev;

    rev = c->read;
    wev = c->write;
    if (rev->timer_set) {
        ngx_del_timer(rev);
    }
    if (rev->active) {
        ngx_del_event(rev, NGX_READ_EVENT, 0);
    }
    if (wev->timer_set) {
        ngx_del_timer(wev);
    }
    if (wev->active) {
        ngx_del_event(wev, NGX_WRITE_EVENT, 0);
    }
    if (ctx) {
        if (ctx->close_event->timer_set) {
            ngx_del_timer(ctx->close_event);
        }
    }

    // delete the hash node
    ngx_pof_proxy_hash_elt_delete(&cli_hash_tb, c);

    ngx_stream_finalize_session(s, rc);
    return;
}


ngx_stream_pof_proxy_ctx_t *ngx_pof_proxy_create_ctx(ngx_stream_session_t *s)
{
    ngx_stream_pof_proxy_ctx_t    *ctx;
    ngx_connection_t        *c;

    c = s->connection;
    ctx = ngx_pcalloc(c->pool, sizeof(ngx_stream_pof_proxy_ctx_t));
    if (ctx == NULL) {
        return NULL;
    }

    ctx->up_buf = ngx_create_temp_buf(c->pool, NGX_POF_PROXY_UP_BUFSIZE);
    if (ctx->up_buf == NULL) {
        return NULL;
    }

    ctx->down_buf = ngx_create_temp_buf(c->pool, NGX_POF_PROXY_DOWN_BUFSIZE);
    if (ctx->down_buf == NULL) {
        return NULL;
    }

    ctx->close_event = ngx_pcalloc(c->pool, sizeof(ngx_event_t));
    if (ctx->close_event == NULL) {
        return NULL;
    }
    ctx->close_event->data = c;
    ctx->close_event->handler = ngx_stream_pof_proxy_cli_close_handler;
    ctx->close_event->log = pof_proxy_cycle_log;

    return ctx;
}


/* there is four functions for zeromq commands[]
 * for the nginx.config to set the zscf
 */
static char *
ngx_stream_pof_proxy_zmq(ngx_conf_t *cf, ngx_command_t *cmd, void *conf)
{
    ngx_stream_pof_proxy_srv_conf_t   *zscf = conf;
    ngx_stream_core_srv_conf_t  *cscf;
    ngx_str_t                   *value;

    value = cf->args->elts;
    if(cf->args->nelts == 5) {
        if(ngx_strncmp(value[1].data, "PUB", sizeof("PUB") - 1) == 0) {
            zscf->zmq_pub_ep.addr = value[2];
        }
        if (ngx_strncmp(value[3].data, "PULL", sizeof("PULL") - 1) == 0) {
            zscf->zmq_pull_ep.addr = value[4];
        }

        ngx_conf_log_error(NGX_LOG_WARN, cf, 0, "pof_proxy: pub %V, pull %V", 
                                &zscf->zmq_pub_ep.addr, &zscf->zmq_pull_ep.addr);
    }
    else {
        ngx_conf_log_error(NGX_LOG_ERR, cf, 0, "para_num: %d", cf->args->nelts);
        return NGX_CONF_ERROR;
    }

    cscf = ngx_stream_conf_get_module_srv_conf(cf, ngx_stream_core_module);
    cscf->handler = ngx_stream_pof_proxy_handler;

    return NGX_CONF_OK;
}

static char *
ngx_stream_pof_proxy_zmq_num(ngx_conf_t *cf, ngx_command_t *cmd, void *conf)
{
    ngx_stream_pof_proxy_srv_conf_t *zscf = conf;
    ngx_str_t   *value;

    value = cf->args->elts;
    if(cf->args->nelts == 2) {
        int num = atoi((const char *)value[1].data);
        if(num >= 1 && num <= 16) {
            zscf->zmq_num = num;
            ngx_conf_log_error(NGX_LOG_WARN, cf, 0, "pof_proxy: zmq_num %d", zscf->zmq_num);
        }
        else {
            ngx_conf_log_error(NGX_LOG_ERR, cf, 0, "zmq_num should in [1,16]");
            return NGX_CONF_ERROR;
        }
    }
    else {
        ngx_conf_log_error(NGX_LOG_ERR, cf, 0, "para_num: %d", cf->args->nelts);
        return NGX_CONF_ERROR;
    }
    return NGX_CONF_OK;
}

static char *
ngx_stream_pof_proxy_zmq_skt_hwm(ngx_conf_t *cf, ngx_command_t *cmd, void *conf)
{
    ngx_str_t   *value = cf->args->elts;
    if(cf->args->nelts == 2) {
        int num = atoi((const char *)value[1].data);
        zmq_skt_hwm = num;
        ngx_conf_log_error(NGX_LOG_WARN, cf, 0, "pof_proxy: zmq_skt_hwm %d", zmq_skt_hwm);
    }
    else {
        ngx_conf_log_error(NGX_LOG_ERR, cf, 0, "para_num: %d", cf->args->nelts);
        return NGX_CONF_ERROR;
    }
    return NGX_CONF_OK;
}

static char *
ngx_stream_pof_proxy_max_merge_size(ngx_conf_t *cf, ngx_command_t *cmd, void *conf)
{
    ngx_str_t   *value = cf->args->elts;
    if(cf->args->nelts == 2) {
        int num = atoi((const char *)value[1].data);
        max_merge_size = num;
        ngx_conf_log_error(NGX_LOG_WARN, cf, 0, "pof_proxy: max_merge_size %d", max_merge_size);
    }
    else {
        ngx_conf_log_error(NGX_LOG_ERR, cf, 0, "para_num: %d", cf->args->nelts);
        return NGX_CONF_ERROR;
    }
    return NGX_CONF_OK;
}


/* there are two functions which init zscf
 * in pof_proxy module ctx
 */
static void *
ngx_stream_pof_proxy_create_srv_conf(ngx_conf_t *cf)
{
    ngx_stream_pof_proxy_srv_conf_t  *zscf;

    zscf = ngx_palloc(cf->pool, sizeof(ngx_stream_pof_proxy_srv_conf_t));
    if (zscf == NULL) {
        return NULL;
    }

    zscf->zmq_pub_ep.addr.len = 0;
    zscf->zmq_pull_ep.addr.len = 0;
    zscf->zmq_num = 1;

    return zscf;
}

static char *
ngx_stream_pof_proxy_merge_srv_conf(ngx_conf_t *cf, void *parent, void *child)
{
    ngx_stream_pof_proxy_srv_conf_t *prev = parent;
    ngx_stream_pof_proxy_srv_conf_t *zscf = child;

    if (zscf->zmq_pub_ep.addr.len == 0 && prev->zmq_pub_ep.addr.len > 0) {
        ngx_memcpy(&zscf->zmq_pub_ep, &prev->zmq_pub_ep, sizeof(ngx_zmq_endpoint_t));
    }
    if (zscf->zmq_pull_ep.addr.len == 0 && prev->zmq_pull_ep.addr.len > 0) {
        ngx_memcpy(&zscf->zmq_pull_ep, &prev->zmq_pull_ep, sizeof(ngx_zmq_endpoint_t));
    }
    if (zscf->zmq_num == 0 && prev->zmq_num > 0) {
        zscf->zmq_num = prev->zmq_num;
    }
    return NGX_CONF_OK;
}


/* there are one function which init process
 * in pof_proxy module
 */
static ngx_int_t 
ngx_stream_pof_proxy_process_init(ngx_cycle_t *cycle)
{
    ngx_uint_t i;
    ngx_stream_core_main_conf_t *cmcf;
    ngx_stream_core_srv_conf_t  **cscf;
    ngx_stream_pof_proxy_srv_conf_t   *zscf;
    cmcf = (ngx_stream_core_main_conf_t *)ngx_stream_cycle_get_module_main_conf(cycle, ngx_stream_core_module);
    cscf = cmcf->servers.elts;
    zscf = cscf[0]->ctx->srv_conf[ngx_stream_pof_proxy_module.ctx_index];

    /*  create global zmq context and hash table */
    ngx_zmq_ctx = zmq_ctx_new();
    if (ngx_zmq_ctx == NULL) {
        ngx_log_error(NGX_LOG_ERR, cycle->log, 0, "zmq_ctx_new() failed!");
        return NGX_ERROR;
    }
    if (zmq_ctx_set(ngx_zmq_ctx, ZMQ_IO_THREADS, NGX_POF_PROXY_ZMQ_THREAD) == -1) {
        ngx_log_error(NGX_LOG_ERR, cycle->log, 0, "zmq_ctx_set(ZMQ_IO_THREADS) failed!");
        return NGX_ERROR;
    }

    cli_hash_tb.size = NGX_POF_PROXY_HASH_BUCKETS;
    if (ngx_pof_proxy_hash_init(&cli_hash_tb, cycle->pool) != NGX_OK) {
        ngx_log_error(NGX_LOG_ERR, cycle->log, 0, "hash_init() failed!");
        return NGX_ERROR;
    }
    
    pof_proxy_cycle_log = cycle->log;
    pof_proxy_cycle_pool = cycle->pool;
    pof_proxy_buf_tag = (ngx_buf_tag_t) &ngx_stream_pof_proxy_module;

    /* connect to the specific endpoint decided by process num */
    for (i = 0; i < zscf->zmq_num; i++) {
        srv_array[i] = ngx_pcalloc(cycle->pool, sizeof(ngx_zmq_srv_t));
        if (srv_array[i] == NULL) {
            return NGX_ERROR;
        }
        srv_array[i]->up = ngx_pcalloc(cycle->pool, sizeof(ngx_zmq_connection_t));
        srv_array[i]->down = ngx_pcalloc(cycle->pool, sizeof(ngx_zmq_connection_t));
        if (srv_array[i]->up == NULL || srv_array[i]->down == NULL) {
            return NGX_ERROR;
        }

        int t = zscf->zmq_num * ngx_process_slot + i;
        ngx_pof_proxy_ep_init(srv_array[i]->up, &zscf->zmq_pub_ep, t);
        ngx_pof_proxy_ep_init(srv_array[i]->down, &zscf->zmq_pull_ep, t);

        int rc = ngx_pof_proxy_srv_start(srv_array[i]);
        if (rc != NGX_OK) {
            return rc;
        }
    }
    ngx_log_error(NGX_LOG_INFO, cycle->log, 0, "process init DONE");
    return NGX_OK;
}

static ngx_int_t 
ngx_pof_proxy_ep_init(ngx_zmq_connection_t *zc, ngx_zmq_endpoint_t *ep, int t)
{
    ngx_str_t *tmp;
    zc->endpoint = ngx_pcalloc(pof_proxy_cycle_pool, sizeof(ngx_zmq_endpoint_t));
    tmp = &(zc->endpoint->addr);
    tmp->len = ep->addr.len;
    tmp->data = ngx_pcalloc(pof_proxy_cycle_pool, sizeof("tcp://255.255.255.255:65535"));
    ngx_memcpy(tmp->data, ep->addr.data, ep->addr.len);

    int port = atoi((const char *)(tmp->data + tmp->len - 2)) + t;
    snprintf((char *)(tmp->data + tmp->len - 2), 3, "%02d\n", port);

    return NGX_OK;
}

static ngx_int_t 
ngx_pof_proxy_srv_start(ngx_zmq_srv_t *zmq_server) 
{
    ngx_zmq_connection_t *up = zmq_server->up;
    ngx_zmq_connection_t *down = zmq_server->down;
    int         fd = 0;

    /* bind the pub socket */
    up->socket = zmq_socket(ngx_zmq_ctx, ZMQ_PUB);
    if (up->socket == NULL) {
        ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "socket failed (%d: %s)", ngx_errno, zmq_strerror(ngx_errno));
        return NGX_ERROR;
    }
    fd = ngx_zmq_connect(up, 1);
    if (fd == -1) {
        ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "socket connect failed (%d: %s)", ngx_errno, zmq_strerror(ngx_errno));
        return NGX_ERROR;
    }
    if (ngx_pof_proxy_conn_init(up, fd, 1) != NGX_OK) {
        ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "connection init failed");
        return NGX_ERROR;
    }
    ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "[PROC:%d]up bind %V ok", ngx_process_slot, &up->endpoint->addr);


    /* bind the pull socket */
    down->socket = zmq_socket(ngx_zmq_ctx, ZMQ_PULL);
    if (down->socket == NULL) {
        ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "socket failed (%d: %s)", ngx_errno, zmq_strerror(ngx_errno));
        return NGX_ERROR;
    }
    fd = ngx_zmq_connect(down, 0);
    if (fd == -1) {
        ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "socket connect failed (%d: %s)", ngx_errno, zmq_strerror(ngx_errno));
        return NGX_ERROR;
    }
    if (ngx_pof_proxy_conn_init(down, fd, 0) != NGX_OK) {
        ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "connection init failed");
        return NGX_ERROR;
    }
    down->c_ptr->read->handler = ngx_stream_pof_proxy_srv_read_handler;
    down->c_ptr->read->data = zmq_server;
    down->c_ptr->write->handler = ngx_stream_pof_proxy_srv_read_handler;
    down->c_ptr->write->data = zmq_server;

    ngx_add_timer(down->c_ptr->read, NGX_POF_PROXY_SERVER_POLL);
    ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "[PROC:%d]down bind %V ok", ngx_process_slot, &down->endpoint->addr);


    /* init the log event */
    zmq_server->log_ev = ngx_pcalloc(pof_proxy_cycle_pool, sizeof(ngx_event_t));
    if (zmq_server->log_ev == NULL) {
        return NGX_ERROR;
    }
    zmq_server->log_ev->data = zmq_server;
    zmq_server->log_ev->handler = ngx_stream_pof_proxy_log_handler;
    //ngx_add_timer(zmq_server->log_ev, NGX_POF_PROXY_COUNT_INTERVAL);

    return NGX_OK;
}

static ngx_int_t 
ngx_pof_proxy_conn_init(ngx_zmq_connection_t *zc, int fd, ngx_int_t is_up)
{
    ngx_connection_t    *c;
    ngx_event_t         *rev, *wev;

    c = ngx_get_connection(fd, pof_proxy_cycle_log);
    if (c == NULL) {
        goto failed;
    }

    c->pool = ngx_create_pool(NGX_DEFAULT_POOL_SIZE, c->log);
    c->number = ngx_atomic_fetch_add(ngx_connection_counter, 1);
    c->recv = ngx_zmq_recv;
    c->send = ngx_zmq_send;
    c->recv_chain = ngx_zmq_recv_chain;
    c->send_chain = ngx_zmq_send_chain;
    c->log_error = NGX_ERROR_ERR;

    /* these won't be supported by ZeroMQ */
    c->sendfile = 0;
    c->tcp_nopush = NGX_TCP_NOPUSH_DISABLED;
    c->tcp_nodelay = NGX_TCP_NODELAY_DISABLED;

    rev = c->read;
    wev = c->write;
    rev->log = pof_proxy_cycle_log;
    wev->log = pof_proxy_cycle_log;
    rev->data = zc;
    wev->data = zc;

    ngx_memcpy(&zc->c, c, sizeof(ngx_connection_t));
    zc->c_ptr = c;

    if (!is_up) {
        zc->send_buf = ngx_create_temp_buf(c->pool, NGX_POF_PROXY_DOWN_BUFSIZE);
        if (zc->send_buf == NULL) {
            goto failed;
        }
    }

    zc->ch_head = ngx_pcalloc(c->pool, sizeof(ngx_chain_t));
    if (zc->ch_head == NULL) {
        goto failed;
    }
    zc->ch_tail = zc->ch_head;

    /* other member are default zero by pcalloc */

    if (!is_up) {
        if (ngx_event_flags & NGX_USE_CLEAR_EVENT) {
            /* kqueue, epoll */
            if (ngx_add_event(rev, NGX_READ_EVENT, NGX_CLEAR_EVENT|EPOLLPRI) != NGX_OK) {
                goto failed;
            }
        }
        else {
            /* select, poll, /dev/poll */
            if (ngx_add_event(rev, NGX_READ_EVENT, NGX_LEVEL_EVENT) != NGX_OK) {
                goto failed;
            }
        }
    }

    /*
     * ZeroMQ assumes that new socket is read-ready (but it really isn't)
     * and it won't notify us about any new events if we don't fail to read
     * from it first. Sigh.
     */
    rev->ready = 1;
    wev->ready = 0;
    return NGX_OK;

failed:
    ngx_close_connection(c);
    ngx_free_connection(c);
    c->fd = (ngx_socket_t) -1;
    zmq_close(zc->socket);
    zc->socket = NULL;
    return NGX_ERROR;
}

void ngx_pof_proxy_print_buf(ngx_buf_t *b)
{
    if (pof_proxy_cycle_log->log_level < NGX_LOG_INFO) {
        return;
    }

    u_char  *p;
    p = b->pos;
    ngx_log_error(NGX_LOG_INFO, pof_proxy_cycle_log, 0, "buf:%p (p:%p, l:%p, s:%p, e:%p)", 
                    b, b->pos, b->last, b->start, b->end);

    u_char  print[65535];
    u_char  *pt = print, *pt_old;
    ngx_str_t   str;

    str.data = print;
    str.len = 0;
    for ( ; p < b->last; p++) {
        pt_old = pt;
        pt = ngx_sprintf(pt_old, "%Xud ", *(p));
        str.len += pt - pt_old;
    }
    ngx_log_error(NGX_LOG_INFO, pof_proxy_cycle_log, 0, "%V", &str);
    return;
}

void ngx_pof_proxy_reuse_buf(ngx_buf_t *b) 
{
    if ((b->pos - b->start) < (b->end - b->last)) {
        return;
    }

    if (b->last == b->pos) {
        b->pos = b->start;
        b->last = b->start;
    }
    else {
        size_t reuse_size = b->pos - b->start;
        ngx_memmove(b->start, b->pos, b->last - b->pos);
        b->pos = b->start;
        b->last = b->last - reuse_size;
    }
}
