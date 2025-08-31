/*
 * CREATE on 2020/09/03
 * by Wangch
 * 
 * some tools for chain operating
 *
 */

#include "ngx_pof_proxy_chain.h"

ngx_int_t ngx_pof_proxy_chain_insert(ngx_zmq_connection_t *zc, u_char *pos, u_char *last, ngx_pool_t *pool)
{
    ngx_chain_t *new = NULL;
    ngx_int_t   have_mem;

    if (zc->chain_num > NGX_POF_PROXY_MAX_CHAIN_LEN) {
        ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "send_chain is full!");
        return NGX_ERROR;
    }

    have_mem = (pool->chain == NULL) ? 0 : 1;
    new = ngx_alloc_chain_link(pool);
    if (new == NULL) {
        return NGX_ERROR;
    }
    if (!have_mem) {
        new->buf = ngx_calloc_buf(pool);
        if (new->buf == NULL) {
            ngx_free_chain(pool, new);
            return NGX_ERROR;
        }
    }
    new->next = NULL;
    zc->ch_tail->next = new;
    zc->ch_tail = new;

    new->buf->pos = pos;
    new->buf->last = last;
    new->buf->tag = pof_proxy_buf_tag;
    new->buf->temporary = 1;

    zc->chain_num++;

    ngx_log_error(NGX_LOG_WARN, pof_proxy_cycle_log, 0, "new (p:%p l:%p s:%p e:%p)", 
                        new->buf->pos, new->buf->last, new->buf->start, new->buf->end);
    return NGX_OK;
}

ngx_int_t ngx_pof_proxy_chain_delete(ngx_zmq_connection_t *zc, ngx_chain_t *delete, ngx_pool_t *pool)
{
    ngx_chain_t *temp = zc->ch_head;
    for ( ; temp->next; temp = temp->next) {
        if (temp->next == delete) {
            if (zc->ch_tail == delete) {
                zc->ch_tail = temp;
            }
            temp->next = temp->next->next;
            ngx_free_chain(pool, delete);
            zc->chain_num--;
            break;
        }
    }
    return NGX_OK;
}

ngx_int_t ngx_pof_proxy_chain_batch_delete(ngx_zmq_connection_t *zc, ngx_chain_t *flag, ngx_pool_t *pool)
{
    ngx_chain_t *head = zc->ch_head;
    ngx_chain_t *tofree;
    for ( ; head->next && head->next != flag; /* void */) {
        tofree = head->next;
        head->next = head->next->next;
        ngx_free_chain(pool, tofree);
        zc->chain_num--;
    }
    if (flag == NULL) {
        zc->ch_tail = zc->ch_head;
    }
    return NGX_OK;
}