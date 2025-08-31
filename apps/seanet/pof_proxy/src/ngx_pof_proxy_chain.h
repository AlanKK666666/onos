/*
 * CREATE on 2020/09/03
 * by Wangch
 * 
 * some tools for chain operating
 *
 */

#ifndef _POF_PROXY_CHAIN
#define _POF_PROXY_CHAIN

#include "ngx_stream_pof_proxy_module.h"
#include "ngx_zmq_connection.h"

#define NGX_POF_PROXY_MAX_CHAIN_LEN 128*1024


ngx_int_t ngx_pof_proxy_chain_insert(ngx_zmq_connection_t *zc, u_char *pos, u_char *last, ngx_pool_t *pool);

ngx_int_t ngx_pof_proxy_chain_delete(ngx_zmq_connection_t *zc, ngx_chain_t *delete, ngx_pool_t *pool);

ngx_int_t ngx_pof_proxy_chain_batch_delete(ngx_zmq_connection_t *zc, ngx_chain_t *flag, ngx_pool_t *pool);


#endif   // _POF_PROXY_CHAIN