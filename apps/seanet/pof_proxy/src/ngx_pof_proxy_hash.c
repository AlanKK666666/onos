/*
 * CREATE on 2020/09/07
 * by Wangch
 * 
 * some tools for hash table
 *
 */

#include "ngx_pof_proxy_hash.h"

uint32_t ngx_pof_proxy_ip_hash(struct sockaddr_in *addr)
{
    if (addr->sin_family == AF_INET) {
        return ngx_crc32_short((u_char *)addr, sizeof(struct sockaddr_in));
    }
    else {
        return ngx_crc32_short((u_char *)addr, sizeof(struct sockaddr_in6));
    }
}

ngx_int_t ngx_pof_proxy_hash_init(ngx_pof_proxy_hash_t *hash_table, ngx_pool_t *pool)
{
    hash_table->buckets = ngx_pcalloc(pool, hash_table->size * sizeof(ngx_pof_proxy_hash_elt_t));
    if (hash_table->buckets == NULL) {
        return NGX_ERROR;
    }
    hash_table->pool = pool;
    return NGX_OK;
}

ngx_int_t ngx_pof_proxy_hash_elt_insert(ngx_pof_proxy_hash_t *hash_table, ngx_connection_t *c)
{
    ngx_pof_proxy_hash_elt_t *node, *pre;
    ngx_pof_proxy_hash_elt_t *buckets;
    uint32_t    key;
    int         find;

    buckets = hash_table->buckets;
    key = ngx_pof_proxy_ip_hash((struct sockaddr_in *)(c->sockaddr));
    pre = &buckets[key%(hash_table->size)];
    node = pre->next;

    find = 0;
    while (node != NULL) {
        if (node->c == c) {
            find = 1;
            break;
        }

        pre = pre->next;
        node = node->next;
    }

    if (find == 0) {
        node = (ngx_pof_proxy_hash_elt_t *)ngx_pcalloc(hash_table->pool, sizeof(ngx_pof_proxy_hash_elt_t));
        if (node == NULL) {
            return NGX_ERROR;
        }
        node->key = key;
        int index = node->key % hash_table->size;
        node->c = c;
        node->next = (buckets[index]).next;
        buckets[index].next = node;
    }

    return NGX_OK;
}

ngx_int_t ngx_pof_proxy_hash_elt_delete(ngx_pof_proxy_hash_t *hash_table, ngx_connection_t *c)
{
    ngx_pof_proxy_hash_elt_t    *node, *pre;
    uint32_t                    key;

    key = ngx_pof_proxy_ip_hash((struct sockaddr_in *)(c->sockaddr));
    pre = &(hash_table->buckets)[key%(hash_table->size)];
    node = pre->next;

    while (node != NULL) {
        if (node->c == c) {
            pre->next = node->next;
            ngx_pfree(hash_table->pool, node);
            break;
        }

        pre = pre->next;
        node = node->next;
    }
    return NGX_OK;
}

ngx_int_t ngx_pof_proxy_hash_elt_find(ngx_pof_proxy_hash_t *hash_table, 
    uint32_t key, uint32_t ip, ngx_int_t ip_ver, uint16_t port, ngx_connection_t **c)
{
    ngx_pof_proxy_hash_elt_t    *node, *pre;
    struct sockaddr_in          *node_addr;

    pre = &(hash_table->buckets)[key % (hash_table->size)];
    node = pre->next;

    ngx_log_error(NGX_LOG_WARN, pof_proxy_cycle_log, 0, "tofind: key:%uD, ip:%uD, ipver:%d, port:%ul", 
                    key, ip, ip_ver, port);

    while (node != NULL) {
        // key is equal DONOT means ip and port is equal
        if (node->key == key) {
            node_addr = (struct sockaddr_in *)(node->c->sockaddr);
            if (ip_ver == NGX_POF_PROXY_IPV4 && node_addr->sin_family == AF_INET) {
                if (memcmp(&ip, &node_addr->sin_addr, sizeof(struct in_addr)) == 0 
                            && port == node_addr->sin_port) {
                    break;
                }
            }
            else if (ip_ver == NGX_POF_PROXY_IPV4 && node_addr->sin_family == AF_INET) {
                struct sockaddr_in6 *node_addr_v6 = (struct sockaddr_in6 *)node_addr;
                if (memcmp(&ip, &node_addr_v6->sin6_addr, sizeof(struct in6_addr)) == 0 
                            && port == node_addr_v6->sin6_port) {
                    break;
                }
            }
        }

        pre = pre->next;
        node = node->next;
    }

    if (node != NULL) {
        if (c != NULL) {
            *c = node->c;
        }
        return 1;
    }
    else {
        if (c != NULL) {
            *c = NULL;
        }
        return 0;
    }
}

void ngx_pof_proxy_hash_traversal(ngx_pof_proxy_hash_t *hash_table)
{
    ngx_pof_proxy_hash_elt_t *print;
    int i = 0;
    for (; i < (int)hash_table->size; i++) {
        print = (hash_table->buckets)[i].next;
        while (print) {
            ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "[%d]node:%p, key:%ui, c:%p, ip:%V", 
                            i, print, print->key, print->c, &print->c->addr_text);
            print = print->next;
        }
    }
}
