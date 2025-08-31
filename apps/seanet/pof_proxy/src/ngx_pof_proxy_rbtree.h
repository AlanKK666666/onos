/*
 * CREATE on 2020/08/26
 * by Wangch
 * 
 * some tools for ip hash and rbtree
 *
 */

#ifndef _POF_PROXY_RBTREE
#define _POF_PROXY_RBTREE

#include "ngx_stream_pof_proxy_module.h"

#define NGX_POF_PROXY_HASHLEN       16
#define NGX_POF_PROXY_HASHMASK      0x7FFF
#define NGX_POF_PROXY_IP4LEN        sizeof("255.255.255.255")

typedef struct ngx_pof_proxy_client_node {
    ngx_rbtree_node_t   node;
    ngx_connection_t    *c;
    uint16_t            serial;
    ngx_rbtree_node_t   *next;
} ngx_pof_proxy_client_node_t;


/* calculate the hash value from ip and port */
uint32_t ngx_pof_proxy_ip_hash(ngx_str_t ip, unsigned short *port);

/* insert node to rbtree */
void ngx_pof_proxy_rbtree_insert_value(ngx_rbtree_node_t *root, ngx_rbtree_node_t *node, ngx_rbtree_node_t *sentinel);

/* delete node from rbtree */
void ngx_pof_proxy_rbtree_delete(ngx_rbtree_node_t *node, ngx_rbtree_node_t *sentinel);

/* use the ip and port to find the node */
ngx_rbtree_node_t *ngx_pof_proxy_rbtree_lookup_ipport(ngx_rbtree_node_t *root, 
    ngx_rbtree_key_t key, struct sockaddr_in *sock, ngx_rbtree_node_t *sentinel);
/* use the serial to find the node */
ngx_rbtree_node_t *ngx_pof_proxy_rbtree_lookup_serial(ngx_rbtree_node_t *root, 
    ngx_rbtree_key_t key, uint16_t serial, ngx_rbtree_node_t *sentinel);

/* recursive print */
void ngx_pof_proxy_rbtree_inorder_traversal(ngx_rbtree_node_t *root, ngx_rbtree_node_t *sentinel);
void ngx_pof_proxy_print_buf(ngx_buf_t *b);

#endif  //_POF_PROXY_RBTREE