/*
 * CREATE on 2020/08/26
 * by Wangch
 * 
 * encapsulates the connection, disconnecting, 
 * sending and receiving of ZeroMQ
 *
 */

#include "ngx_zmq_connection.h"

void *ngx_zmq_ctx;


ngx_int_t ngx_zmq_connect(ngx_zmq_connection_t *zc, ngx_int_t is_up)
{
    ngx_zmq_endpoint_t  *ep;
    size_t              fdsize;
    void                *socket;
    int                 fd, zero, skt_buf;

    ep = zc->endpoint;
    socket = zc->socket;

    fdsize = sizeof(int);
    if (zmq_getsockopt(socket, ZMQ_FD, &fd, &fdsize) == -1) {
        ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "zmq_getsockopt(ZMQ_FD) failed!");
        goto zmq_failed;
    }

    zero = 0;
    if (zmq_setsockopt(socket, ZMQ_LINGER, &zero, sizeof(zero)) == -1) {
        ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "zmq_setsockopt(ZMQ_LINGER) failed!");
        goto zmq_failed;
    }

    skt_buf = NGX_ZMQ_SKT_BUF;
    if (is_up) {
        if (zmq_setsockopt(socket, ZMQ_SNDHWM, &zmq_skt_hwm, sizeof(zmq_skt_hwm)) == -1) {
            ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "zmq_setsockopt(ZMQ_SNDHWM) failed!");
            goto zmq_failed;
        }
        if (zmq_setsockopt(socket, ZMQ_SNDBUF, &skt_buf, sizeof(skt_buf)) == -1) {
            ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "zmq_setsockopt(ZMQ_SNDBUF) failed!");
            goto zmq_failed;
        }
    }
    else {
        if (zmq_setsockopt(socket, ZMQ_RCVHWM, &zmq_skt_hwm, sizeof(zmq_skt_hwm)) == -1) {
            ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "zmq_setsockopt(ZMQ_RCVHWM) failed!");
            goto zmq_failed;
        }
        if (zmq_setsockopt(socket, ZMQ_RCVBUF, &skt_buf, sizeof(skt_buf)) == -1) {
            ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "zmq_setsockopt(ZMQ_RCVBUF) failed!");
            goto zmq_failed;
        }
    }
    ngx_log_error(NGX_LOG_WARN, pof_proxy_cycle_log, 0, "zmq_socket(%i: %V)", is_up, &ep->addr);

    if (zmq_bind(socket, (const char *)ep->addr.data) == -1) {
        ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "zmq_bind() failed!");
        goto zmq_failed;
    }
    ngx_log_error(NGX_LOG_WARN, pof_proxy_cycle_log, 0, "zmq_bind %V, fd:%d zc:%p zmq:%p", &ep->addr, fd, zc, socket);

    return (ngx_int_t) fd;

zmq_failed:
    if (zmq_close(socket) == -1) {
        ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "zmq_close() failed!");
    }
    return NGX_ERROR;
}

//TODO
void ngx_zmq_close(ngx_zmq_connection_t *zc)
{
    return;
}


ssize_t ngx_zmq_sendmsg(void *zmq, ngx_event_t *ev, zmq_msg_t *msg, int flags)
{
    size_t  size;
    size = zmq_msg_size(msg);

    // char *ptr = (char *)zmq_msg_data(msg);
    // uint32_t key = *(uint32_t *)(ptr + NGX_POF_PROXY_HASH_OFFSET);
    // key = ntohl(key);
    // uint16_t port = *(uint16_t *)(ptr + NGX_POF_PROXY_PORT_OFFSET);
    // port = ntohs(port);
    // ngx_log_error(NGX_LOG_ERR, ev->log, 0, "send key: %XuD, port: %ul", key, port);

    for (;;) {
        if (zmq_msg_send(msg, zmq, ZMQ_DONTWAIT|flags) == -1) {

            if (ngx_errno == NGX_EAGAIN) {
                ngx_log_error(NGX_LOG_WARN, ev->log, 0, "zmq_send: not ready");
                ev->ready = 0;
                return NGX_AGAIN;
            }

            if (ngx_errno == NGX_EINTR) {
                ngx_log_error(NGX_LOG_WARN, ev->log, 0, "zmq_send: interrupted");
                ev->ready = 0;
                continue;
            }

            ngx_log_error(NGX_LOG_ERR, ev->log, 0, "zmq_msg_send() failed!");
            ev->error = 1;
            return NGX_ERROR;
        }
        break;
    }

    ngx_log_error(NGX_LOG_WARN, ev->log, 0, "zmq_send: %uz eom:%d", size, flags != ZMQ_SNDMORE);
    return size;
}

ssize_t ngx_zmq_send_part(void *zmq, ngx_event_t *wev, ngx_pof_proxy_header_t *header, u_char *buf, size_t size, int flags)
{
    zmq_msg_t  zmq_msg;
    ssize_t    n;
    size_t     total_size;

    total_size = NGX_POF_PROXY_HEADER_LEN + size;
    if (zmq_msg_init_size(&zmq_msg, total_size) == -1) {
        ngx_log_error(NGX_LOG_ERR, wev->log, 0, "zmq_msg_init_size(%uz) failed (%d: %s)",
                      total_size, ngx_errno, zmq_strerror(ngx_errno));
        return NGX_ERROR;
    }

    header->msg_len = htons((uint16_t)total_size);

    ngx_memcpy(zmq_msg_data(&zmq_msg), header, NGX_POF_PROXY_HEADER_LEN);
    ngx_memcpy((uint8_t *)zmq_msg_data(&zmq_msg) + NGX_POF_PROXY_HEADER_LEN, buf, size);
    n = ngx_zmq_sendmsg(zmq, wev, &zmq_msg, flags);

    if (zmq_msg_close(&zmq_msg) == -1) {
        ngx_log_error(NGX_LOG_ERR, wev->log, 0, "zmq_msg_close() failed!");
        return NGX_ERROR;
    }

    return n;
}

ssize_t ngx_zmq_send(ngx_connection_t *c, u_char *buf, size_t size)
{
    ngx_zmq_connection_t    *zc = (ngx_zmq_connection_t *)c;
    ngx_event_t             *wev = c->write;
    ssize_t                 n;

    n = ngx_zmq_send_part(zc->socket, wev, zc->header, buf, size, 0);
    zc->c_ptr->sent += n;
    return n;
}

ngx_chain_t *ngx_zmq_send_chain(ngx_connection_t *c, ngx_chain_t *in, off_t limit)
{
    ngx_zmq_connection_t    *zc = (ngx_zmq_connection_t *)c;
    ngx_event_t             *wev = c->write;
    ngx_chain_t             *cl;
    ngx_buf_t               *b;
    ssize_t                 n;

    for (cl = in; cl; cl = cl->next) {
        b = cl->buf;
        if (ngx_buf_special(cl->buf)) {
            continue;
        }

        n = ngx_zmq_send_part(zc->socket, wev, zc->header, b->pos, b->last - b->pos, cl->next ? ZMQ_SNDMORE : 0);
        if (n < 0) {
            if (n == NGX_AGAIN) {
                return cl;
            }
            return (ngx_chain_t *) n;
        }

        b->pos = b->last;
        zc->c_ptr->sent += n;
    }

    return NULL;
}


ssize_t ngx_zmq_recvmsg(void *zmq, ngx_event_t *ev, zmq_msg_t *msg)
{
    int  more;

    for (;;) {
        if (zmq_msg_recv(msg, zmq, ZMQ_DONTWAIT) == -1) {

            if (ngx_errno == NGX_EAGAIN) {
                ngx_log_error(NGX_LOG_WARN, ev->log, 0, "zmq_recv: not ready");
                ev->ready = 0;
                return NGX_AGAIN;
            }

            if (ngx_errno == NGX_EINTR) {
                ngx_log_error(NGX_LOG_WARN, ev->log, 0, "zmq_recv: interrupted");
                ev->ready = 0;
                continue;
            }

            ngx_log_error(NGX_LOG_ERR, ev->log, 0, "zmq_msg_recv() failed!");
            ev->error = 1;
            return NGX_ERROR;
        }
        break;
    }

    more = zmq_msg_get(msg, ZMQ_MORE);

    if (more == -1) {
        ngx_log_error(NGX_LOG_ERR, ev->log, 0, "zmq_msg_more() failed!");
        ev->error = 1;
        return NGX_ERROR;
    }

    ev->eof = more ? 0 : 1;
    ngx_log_error(NGX_LOG_WARN, ev->log, 0, "zmq_recv: %uz eom:%d", zmq_msg_size(msg), ev->eof);

    return zmq_msg_size(msg);
}

ssize_t ngx_zmq_recv_part(void *zmq, ngx_event_t *rev, u_char *buf, size_t size)
{
    zmq_msg_t  zmq_msg;
    ssize_t    n;

    if (zmq_msg_init(&zmq_msg) == -1) {
        ngx_log_error(NGX_LOG_ERR, rev->log, 0, "zmq_msg_init() failed!");
        return NGX_ERROR;
    }

    n = ngx_zmq_recvmsg(zmq, rev, &zmq_msg);
    if (n < 0) {
        goto done;
    }
    else if ((size_t) n > size) {
        ngx_log_error(NGX_LOG_ERR, rev->log, 0, "zmq_recv: zmq_msg part too big (%uz) to fit into buffer (%uz)", n, size);
        n = NGX_ERROR;
        goto done;
    }

    ngx_memcpy(buf, zmq_msg_data(&zmq_msg), n);

done:
    if (zmq_msg_close(&zmq_msg) == -1) {
        ngx_log_error(NGX_LOG_ERR, rev->log, 0, "zmq_msg_close() failed!");
        return NGX_ERROR;
    }

    return n;
}

ssize_t ngx_zmq_recv(ngx_connection_t *c, u_char *buf, size_t size)
{
    ngx_zmq_connection_t    *zc = (ngx_zmq_connection_t *)c;
    ngx_event_t             *rev = c->read;

    if (rev->eof) {
        ngx_log_error(NGX_LOG_WARN, rev->log, 0, "zmq_recv->eom = 1");
        return 0;
    }

    return ngx_zmq_recv_part(zc->socket, rev, buf, size);
}

ssize_t ngx_zmq_recv_chain(ngx_connection_t *c, ngx_chain_t *cl, off_t limit)
{
    ngx_zmq_connection_t    *zc = (ngx_zmq_connection_t *)c;
    ngx_event_t             *rev = c->read;
    ngx_buf_t               *b;
    ssize_t                 n, size;

    if (rev->eof) {
        ngx_log_error(NGX_LOG_WARN, rev->log, 0, "zmq_recv->eof = 1");
        return 0;
    }

    size = 0;
    for (; cl; cl = cl->next) {
        b = cl->buf;
        n = ngx_zmq_recv_part(zc->socket, rev, b->last, b->end - b->last);
        if (n < 0) {
            return n;
        }

        b->last += n;
        b->end = b->last;
        size += n;

        if (rev->eof) {
            break;
        }
    }

    return size;
}
