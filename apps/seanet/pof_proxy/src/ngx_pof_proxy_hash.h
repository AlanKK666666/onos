/*
 * CREATE on 2020/09/07
 * by Wangch
 * 
 * some tools for hash table
 *
 */

#ifndef _POF_PROXY_HASH
#define _POF_PROXY_HASH

#include "ngx_stream_pof_proxy_module.h"

typedef struct ngx_pof_proxy_hash_elt {
    uint32_t                    key;
    ngx_connection_t            *c;

    struct ngx_pof_proxy_hash_elt   *next;
} ngx_pof_proxy_hash_elt_t;

typedef struct ngx_pof_proxy_hash
{
    ngx_pof_proxy_hash_elt_t    *buckets;
    ngx_uint_t                  size;       // entry size

    ngx_pool_t                  *pool;
} ngx_pof_proxy_hash_t;


uint32_t ngx_pof_proxy_ip_hash(struct sockaddr_in *addr);

ngx_int_t ngx_pof_proxy_hash_init(ngx_pof_proxy_hash_t *hash_table, ngx_pool_t *pool);

ngx_int_t ngx_pof_proxy_hash_elt_insert(ngx_pof_proxy_hash_t *hash_table, ngx_connection_t *c);

ngx_int_t ngx_pof_proxy_hash_elt_delete(ngx_pof_proxy_hash_t *hash_table, ngx_connection_t *c);

ngx_int_t ngx_pof_proxy_hash_elt_find(ngx_pof_proxy_hash_t *hash_table, 
    uint32_t key, uint32_t ip, ngx_int_t ip_ver, uint16_t port, ngx_connection_t **c);

void ngx_pof_proxy_hash_traversal(ngx_pof_proxy_hash_t *hash_table);


#endif  // _POF_PROXY_HASH