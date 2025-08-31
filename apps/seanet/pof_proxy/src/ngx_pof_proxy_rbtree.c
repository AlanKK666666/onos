/*
 * CREATE on 2020/08/26
 * by Wangch
 * 
 * some tools for ip hash and rbtree
 *
 */

#include "ngx_pof_proxy_rbtree.h"

uint32_t ngx_pof_proxy_ip_hash(ngx_str_t ip, unsigned short *port)
{
    u_char      buf[NGX_POF_PROXY_IP4LEN + sizeof(unsigned short)];
    uint32_t    hash;
    size_t      len;

    len = ip.len > NGX_POF_PROXY_IP4LEN ? NGX_POF_PROXY_IP4LEN : ip.len;
    ngx_memcpy(buf, ip.data, len);
    ngx_memcpy(buf + len, port, sizeof(unsigned short));

    len += sizeof(unsigned short);
    hash = ngx_crc32_short(buf, len);
    hash = (hash >> NGX_POF_PROXY_HASHLEN) & NGX_POF_PROXY_HASHMASK;
    return hash;
}

void ngx_pof_proxy_rbtree_insert_value(ngx_rbtree_node_t *root, ngx_rbtree_node_t *node, ngx_rbtree_node_t *sentinel)
{
    ngx_pof_proxy_client_node_t *n, *t;
    ngx_rbtree_node_t           *temp;
    ngx_rbtree_node_t           **p;
    uint16_t                    serial = 0;
    ngx_log_error(NGX_LOG_WARN, pof_proxy_cycle_log, 0, "insert node: %p", node);

    temp = root;
    n = (ngx_pof_proxy_client_node_t *)node;
    for ( ;; ) {
        t = (ngx_pof_proxy_client_node_t *)temp;

        if (node->key != temp->key) {
            p = (node->key < temp->key) ? &temp->left : &temp->right;
        }
        else {
            p = &t->next;
            serial++;
        }

        if (*p == sentinel) {
            break;
        }

        temp = *p;
    }

    *p = node;
    node->parent = temp;
    
    node->left = sentinel;
    node->right = sentinel;
    n->serial = serial;
    n->next = sentinel;
    if (serial == 0) {
        ngx_rbt_red(node);
    }
    else {
        ngx_rbt_black(node);
    }

    return;
}

void ngx_pof_proxy_rbtree_delete(ngx_rbtree_node_t *node, ngx_rbtree_node_t *sentinel)
{
    ngx_pof_proxy_client_node_t *n = (ngx_pof_proxy_client_node_t *)node;
    ngx_rbtree_node_t *temp, *parent;
    temp = n->next;
    parent = node->parent;

    if (n->serial == 0 && n->next != sentinel) {
        // parent change
        temp->parent = parent;
        if (parent != NULL) {
            if (parent->left == node) {
                parent->left = temp;
            }
            else {
                parent->right = temp;
            }
        }
        
        // children change
        temp->left = node->left;
        if (temp->left != sentinel) {
            temp->left->parent = temp;
        }
        temp->right = node->right;
        if (temp->right != sentinel) {
            temp->right->parent = temp;
        }
        node->left = NULL;
        node->right = NULL;
    }
    else if (n->serial == 0 && n->next == sentinel) {
        // use official ngx_rbtree_delete()
    }
    else if (n->next != sentinel) {
        temp->parent = node->parent;
        ((ngx_pof_proxy_client_node_t *)parent)->next = temp;
    }
    else {
        ((ngx_pof_proxy_client_node_t *)parent)->next = sentinel;
    }
    node->parent = NULL;
    node->key = 0;
    n->next = NULL;
    n->c = NULL;

    // serial change
    for (; temp != sentinel; temp = ((ngx_pof_proxy_client_node_t *)temp)->next) {
        ((ngx_pof_proxy_client_node_t *)temp)->serial = n->serial;
        n->serial++;
    }
    return;
}

ngx_rbtree_node_t *ngx_pof_proxy_rbtree_lookup_ipport(ngx_rbtree_node_t *root, 
    ngx_rbtree_key_t key, struct sockaddr_in *sock, ngx_rbtree_node_t *sentinel)
{
    ngx_rbtree_node_t   *temp = root;
    ngx_pof_proxy_client_node_t *t;
    char* addr = inet_ntoa(sock->sin_addr);
    unsigned short port = ntohs(sock->sin_port);

    while(temp != sentinel) {
        if (key != temp->key) {
            temp = (key < temp->key) ? temp->left : temp->right;
            continue;
        }
        else {
            t = (ngx_pof_proxy_client_node_t *)temp;
            struct sockaddr_in *t_sock = (struct sockaddr_in *)(t->c->sockaddr);
            char* t_addr = inet_ntoa(t_sock->sin_addr);
            unsigned short t_port = ntohs(t_sock->sin_port);

            if ((ngx_strcmp(addr, t_addr) != 0) || (port != t_port)) {
                temp = t->next;
                continue;
            }
        }
        break;
    }
    return temp;
}

ngx_rbtree_node_t *ngx_pof_proxy_rbtree_lookup_serial(ngx_rbtree_node_t *root, 
    ngx_rbtree_key_t key, uint16_t serial, ngx_rbtree_node_t *sentinel)
{
    ngx_rbtree_node_t   *temp = root;
    ngx_pof_proxy_client_node_t *t;

    while(temp != sentinel) {
        if (key != temp->key) {
            temp = (key < temp->key) ? temp->left : temp->right;
            continue;
        }
        else {
            ngx_uint_t i;
            for (i = 0; i < serial; i++) {
                t = (ngx_pof_proxy_client_node_t *)temp;
                temp = t->next;
            }
        }
        break;
    }
    return temp;
}

void ngx_pof_proxy_rbtree_inorder_traversal(ngx_rbtree_node_t *node, ngx_rbtree_node_t *sentinel)
{
    ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "in traversal");
    if(node == sentinel) {
        return;
    }

    ngx_pof_proxy_rbtree_inorder_traversal(node->left, sentinel);

    ngx_pof_proxy_client_node_t *temp = (ngx_pof_proxy_client_node_t *)node;
    while (temp != (ngx_pof_proxy_client_node_t *)sentinel) {
        ngx_log_error(NGX_LOG_ERR, pof_proxy_cycle_log, 0, "node:%p, key:%ui, serial:%ud, color:%d, c:%p, ip:%V", 
                        temp, temp->node.key, temp->serial, (int)node->color, temp->c, &temp->c->addr_text);
        temp = (ngx_pof_proxy_client_node_t *)temp->next;
    }
    
    ngx_pof_proxy_rbtree_inorder_traversal(node->right, sentinel);
    return;
}

void ngx_pof_proxy_print_buf(ngx_buf_t *b)
{
    if (pof_proxy_cycle_log->log_level < NGX_LOG_WARN) {
        return;
    }

    u_char  *p;
    p = b->pos;
    ngx_log_error(NGX_LOG_WARN, pof_proxy_cycle_log, 0, "buf:%p (p:%p, l:%p, s:%p, e:%p)", 
                    b, b->pos, b->last, b->start, b->end);

    u_char  print[4 * NGX_POF_PROXY_MAX_MSGSIZE];
    u_char  *pt = print, *pt_old;
    ngx_str_t   str;

    str.data = print;
    str.len = 0;
    for ( ; p < b->last; p++) {
        pt_old = pt;
        pt = ngx_sprintf(pt_old, "%Xud ", *(p));
        str.len += pt - pt_old;
    }
    ngx_log_error(NGX_LOG_WARN, pof_proxy_cycle_log, 0, "%V", &str);
    return;
}
