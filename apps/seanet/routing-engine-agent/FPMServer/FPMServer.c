/*
 * Copyright (C) 2012  Internet Systems Consortium, Inc. ("ISC")
 *
 * Permission to use, copy, modify, and/or distribute this software for any
 * purpose with or without fee is hereby granted, provided that the above
 * copyright notice and this permission notice appear in all copies.
 *
 * THE SOFTWARE IS PROVIDED "AS IS" AND ISC DISCLAIMS ALL WARRANTIES WITH
 * REGARD TO THIS SOFTWARE INCLUDING ALL IMPLIED WARRANTIES OF MERCHANTABILITY
 * AND FITNESS.  IN NO EVENT SHALL ISC BE LIABLE FOR ANY SPECIAL, DIRECT,
 * INDIRECT, OR CONSEQUENTIAL DAMAGES OR ANY DAMAGES WHATSOEVER RESULTING FROM
 * LOSS OF USE, DATA OR PROFITS, WHETHER IN AN ACTION OF CONTRACT, NEGLIGENCE
 * OR OTHER TORTIOUS ACTION, ARISING OUT OF OR IN CONNECTION WITH THE USE OR
 * PERFORMANCE OF THIS SOFTWARE.
 *
 *
 * This file uses code from fpm_stub.c
 */
#include "FPMServer.h"

#include <stdint.h>
#include <memory.h>
#include <stdio.h>
#include <string.h>
#include <errno.h>
#include <stdlib.h>
#include <assert.h>

#include <sys/socket.h>
#include <arpa/inet.h>
#include <linux/netlink.h>
#include <linux/rtnetlink.h>
#include <curl/curl.h>
#include <ifaddrs.h>
#include <time.h>

#include "cJSON.h"
#include "fpm/fpm.h"

// INTERFACE_NUM from 100 to 1024, in case of overflow.
// 2021.05.20 - jiaxh
#define INTERFACE_NUM 1024
#define INTERFACE_LEN 100
#define MAX_INTERFACE_SIZE 128
#define PRINT_BUF_SIZE 128
#define PRINT_BUF_STRING_SIZE 128

glob_t glob_space;
glob_t *glob = &glob_space;

cJSON *route_table = NULL;

int log_level = 1;
char interfaces[INTERFACE_NUM][INTERFACE_LEN];
//memset(interfaces, 0, sizeof(interfaces));

void print_system_time() {
    struct tm *sysTime;
    time_t nowTime;
    time(&nowTime);
    sysTime = localtime(&nowTime);
    printf("[%d-%d-%d %d:%d:%d]  ", 1900 + sysTime->tm_year, sysTime->tm_mon + 1, sysTime->tm_mday, sysTime->tm_hour, sysTime->tm_min, sysTime->tm_sec);
}

/*
 * get_print_buf
 */
static char *
get_print_buf(size_t *buf_len)
{
    print_system_time();
    printf("get_print_buf()\n");
    static char print_bufs[PRINT_BUF_SIZE][PRINT_BUF_STRING_SIZE];  // TODO: overflow: 2020.11.25
    static int counter;

    counter++;
    if (counter >= PRINT_BUF_SIZE)
    {
        counter = 0;
    }

    *buf_len = PRINT_BUF_STRING_SIZE;
    return &print_bufs[counter][0];
}

/*
 * create_listen_sock
 */
int create_listen_sock(int port, int *sock_p)
{
    print_system_time();
    printf("create_listen_sock()\n");
    int sock;
    struct sockaddr_in addr;
    int reuse;

    sock = socket(PF_INET, SOCK_STREAM, IPPROTO_TCP);
    if (sock < 0)
    {
        err_msg(0, "Failed to create socket: %s", strerror(errno));
        printf(0, "Failed to create socket: %s", strerror(errno));
        return -1;
    }

    reuse = 1;
    if (setsockopt(sock, SOL_SOCKET, SO_REUSEADDR, &reuse, sizeof(reuse)) < 0)
    {
        warn_msg("Failed to set reuse addr option: %s", strerror(errno));
        printf("Failed to set reuse addr option: %s", strerror(errno));
    }

    memset(&addr, 0, sizeof(addr));
    addr.sin_family = AF_INET;
    addr.sin_addr.s_addr = htonl(INADDR_ANY);
    addr.sin_port = htons(port);

    if (bind(sock, (struct sockaddr *)&addr, sizeof(addr)) < 0)
    {
        err_msg("Failed to bind to port %d: %s", port, strerror(errno));
        printf("Failed to bind to port %d: %s", port, strerror(errno));
        close(sock);
        return -1;
    }

    if (listen(sock, 5))
    {
        err_msg("Failed to listen on socket: %s", strerror(errno));
        printf("Failed to listen on socket: %s", strerror(errno));
        close(sock);
        return -1;
    }

    *sock_p = sock;
    return 0;
}

/*
 * accept_conn
 */
int accept_conn(int listen_sock)
{
    print_system_time();
    printf("accept_conn()\n");
    int sock;
    struct sockaddr_in client_addr;
    unsigned int client_len;

    while (1)
    {
        trace(1, "Waiting for client connection...");
        client_len = sizeof(client_addr);
        sock = accept(listen_sock, (struct sockaddr *)&client_addr,
                      &client_len);

        if (sock >= 0)
        {
            trace(1, "Accepted client %s", inet_ntoa(client_addr.sin_addr));
            return sock;
        }

        err_msg("Failed to accept socket: %s", strerror(errno));
        printf("Failed to accept socket: %s", strerror(errno));
    }
}

/*
 * read_fpm_msg
 */
fpm_msg_hdr_t *
read_fpm_msg(char *buf, size_t buf_len)
{
    print_system_time();
    printf("read_fpm_msg()\n");
    //printf("args buf_len = %d\n", buf_len);
    char *cur, *end;
    int need_len, bytes_read, have_len;
    fpm_msg_hdr_t *hdr;
    int reading_full_msg;

    end = buf + buf_len;
    cur = buf;
    hdr = (fpm_msg_hdr_t *)buf;
    //print_system_time();
    //printf("fpm_msg_len(hdr) = %d\n", fpm_msg_len(hdr));

    while (1)
    {
        reading_full_msg = 0;

        have_len = cur - buf;
        printf("have_len = %d\n", have_len);

        if (have_len < FPM_MSG_HDR_LEN)
        {
            need_len = FPM_MSG_HDR_LEN - have_len;
        }
        else
        {
            need_len = fpm_msg_len(hdr) - have_len;
            print_system_time();
            printf("Checking need length.\n");  // TODO: 2020.11.25
            assert(need_len >= 0 && need_len < (end - cur));  

            if (!need_len)
                return hdr;

            reading_full_msg = 1;
        }

        trace(3, "Looking to read %d bytes", need_len);
        printf("Looking to read %d bytes\n", need_len);
        bytes_read = read(glob->sock, cur, need_len);

        if (bytes_read <= 0)
        {
            err_msg("Error reading from socket: %s", strerror(errno));
            printf("Error reading from socket: %s\n", strerror(errno));
            //if (errno != EINPROGRESS) 
			return NULL;
        }

        trace(3, "Read %d bytes", bytes_read);
        printf("Read %d bytes\n", bytes_read);
        cur += bytes_read;

        if (bytes_read < need_len)
        {
            continue;
        }

        // TODO: keep routeflow style: 2020.11.25
        assert(bytes_read == need_len);

        if (reading_full_msg)
            return hdr;

        if (!fpm_msg_ok(hdr, buf_len))
        {
            assert(0);
            err_msg("Malformed fpm message");
            return NULL;
        }
    }
}

/*
 * load_interfaces
 */
int load_interfaces() 
{
    print_system_time();
    printf("load_interfaces()\n");
    struct ifaddrs *ifaddr, *ifa;
    int cnt = 1;
    memset(interfaces, 0, sizeof(interfaces));


    if (getifaddrs(&ifaddr) == -1) {
        printf("getifaddrs error\n");
        return -1;
    }

    /* Walk through linked list, maintaining head pointer so we
     *               can free list later */
    for (ifa = ifaddr; ifa != NULL; ifa = ifa->ifa_next)  // TODO: cnt: 2020.11.25
    {
        /*if (cnt > MAX_INTERFACE_SIZE) 
            break;*/
        // Check INTERFACE_NUM(1024) instead of MAX_INTERFACE_SIZE(128).
        // 2021.05.20 - jiaxh

        if (cnt >= INTERFACE_NUM) 
            break;

        if (ifa->ifa_addr == NULL)
            continue;

        int interface_length = strlen(ifa->ifa_name) > INTERFACE_LEN ? INTERFACE_LEN : strlen(ifa->ifa_name);
        strncpy(interfaces[cnt], ifa->ifa_name, interface_length);
        cnt++;
    }

    freeifaddrs(ifaddr);

    int i;
    printf("cnt = %d\n", cnt);
    for (i = 0; i < cnt; i++) {
        printf("%s\n", interfaces[i]);
    }
    return 0;
}

/*
 * netlink_msg_ctx_init
 */
static inline void
netlink_msg_ctx_init(netlink_msg_ctx_t *ctx)
{
    memset(ctx, 0, sizeof(*ctx));
}

/*
 * netlink_msg_ctx_set_err
 */
static inline void
netlink_msg_ctx_set_err(netlink_msg_ctx_t *ctx, const char *err_msg)
{
    if (ctx->err_msg)
    {
        return;
    }
    ctx->err_msg = err_msg;
}

/*
 * netlink_msg_ctx_cleanup
 */
static inline void
netlink_msg_ctx_cleanup(netlink_msg_ctx_t *ctx)
{
    return;
}

/*
 * parse_rtattrs_
 */
int parse_rtattrs_(struct rtattr *rta, size_t len, struct rtattr **rtas,
                   int num_rtas, const char **err_msg)
{
    print_system_time();
    printf("parse_rtattrs_()\n");
    memset(rtas, 0, num_rtas * sizeof(rtas[0]));

    for (; len > 0; rta = RTA_NEXT(rta, len))
    {
        if (!RTA_OK(rta, len))
        {
            *err_msg = "Malformed rta";
            return -1;
        }

        if (rta->rta_type >= num_rtas)
        {
            warn("Unknown rtattr type %d", rta->rta_type);
            continue;
        }

        rtas[rta->rta_type] = rta;
    }

    return 0;
}

/*
 * parse_rtattrs
 */
int parse_rtattrs(netlink_msg_ctx_t *ctx, struct rtattr *rta, size_t len)
{
    print_system_time();
    printf("parse_rtattrs()\n");
    const char *err_msg;

    err_msg = NULL;

    if (parse_rtattrs_(rta, len, ctx->rtattrs, NUM_OF(ctx->rtattrs),
                        &err_msg) < 0)
    {
        netlink_msg_ctx_set_err(ctx, err_msg);
        return -1;
    }

    return 0;
}

/*
 * netlink_msg_ctx_add_nh
 */
static int
netlink_msg_ctx_add_nh(netlink_msg_ctx_t *ctx, int if_index,
                       struct rtattr *gateway)
{
    print_system_time();
    printf("netlink_msg_ctx_add_nh()\n");
    netlink_nh_t *nh;

    if (ctx->num_nhs + 1 >= NUM_OF(ctx->nhs))
    {
        warn("Too many next hops");
        return -1;
    }
    nh = &ctx->nhs[ctx->num_nhs];
    ctx->num_nhs++;

    nh->gateway = gateway;
    nh->if_index = if_index;
    return 0;
}

/*
 * parse_multipath_attr
 */
int parse_multipath_attr(netlink_msg_ctx_t *ctx, struct rtattr *mpath_rtattr)
{
    print_system_time();
    printf("parse_multipath_attr()\n");
    size_t len, attr_len;
    struct rtnexthop *rtnh;
    struct rtattr *rtattrs[RTA_MAX + 1];
    struct rtattr *rtattr, *gateway;
    int if_index;
    const char *err_msg;

    rtnh = RTA_DATA(mpath_rtattr);
    len = RTA_PAYLOAD(mpath_rtattr);

    for (; len > 0;
         len -= NLMSG_ALIGN(rtnh->rtnh_len), rtnh = RTNH_NEXT(rtnh))
    {

        if (!RTNH_OK(rtnh, len))
        {
            netlink_msg_ctx_set_err(ctx, "Malformed nh");
            return -1;
        }

        if (rtnh->rtnh_len <= sizeof(*rtnh))
        {
            netlink_msg_ctx_set_err(ctx, "NH len too small");
            return -1;
        }

        /*
     * Parse attributes included in the nexthop.
     */
        err_msg = NULL;
        if (parse_rtattrs_(RTNH_DATA(rtnh), rtnh->rtnh_len - sizeof(*rtnh),
                            rtattrs, NUM_OF(rtattrs), &err_msg) < 0)
        {
            netlink_msg_ctx_set_err(ctx, err_msg);
            return -1;
        }

        gateway = rtattrs[RTA_GATEWAY];
        netlink_msg_ctx_add_nh(ctx, rtnh->rtnh_ifindex, gateway);
    }

    return 0;
}

/*
 * parse_route_msg
 */
int parse_route_msg(netlink_msg_ctx_t *ctx)
{
    print_system_time();
    printf("parse_route_msg()\n");
    int len;
    struct rtattr **rtattrs, *rtattr, *gateway, *oif;
    int if_index;

    ctx->rtmsg = NLMSG_DATA(ctx->hdr);

    len = ctx->hdr->nlmsg_len - NLMSG_LENGTH(sizeof(struct rtmsg));
    if (len < 0)
    {
        netlink_msg_ctx_set_err(ctx, "Bad message length");
        return -1;
    }

    if (parse_rtattrs(ctx, RTM_RTA(ctx->rtmsg), len) < 0)
    {
        return -1;
    }

    rtattrs = ctx->rtattrs;

    ctx->dest = rtattrs[RTA_DST];
    ctx->src = rtattrs[RTA_PREFSRC];

    rtattr = rtattrs[RTA_PRIORITY];
    if (rtattr)
    {
        ctx->metric = (int *)RTA_DATA(rtattr);
    }

    gateway = rtattrs[RTA_GATEWAY];
    oif = rtattrs[RTA_OIF];
    if (gateway || oif)
    {
        if_index = 0;
        if (oif)
        {
            if_index = *((int *)RTA_DATA(oif));
        }
        netlink_msg_ctx_add_nh(ctx, if_index, gateway);
    }

    rtattr = rtattrs[RTA_MULTIPATH];
    if (rtattr)
    {
        parse_multipath_attr(ctx, rtattr);
    }

    return 0;
}

/*
 * addr_to_s
 */
const char *
addr_to_s(unsigned char family, void *addr)
{
    print_system_time();
    printf("addr_to_s()\n");
    size_t buf_len;
    char *buf;

    buf = get_print_buf(&buf_len);

    return inet_ntop(family, addr, buf, buf_len);
}

/*
 * write_callback
 */
size_t write_callback(char* ptr, size_t size, size_t nmemb, void* userdata)
{
    print_system_time();
    printf("write_callback()\n");
    cJSON* root = cJSON_Parse(ptr);
#ifdef FPM_SERVER_PRINT_ROUTEMSG
    char* cjson_str = NULL;
    cjson_str = cJSON_Print(root);
    print_system_time();
    printf("show json:\n%s\n", cjson_str);
    cJSON_free(cjson_str);
#endif
    
    // TODO: 2020.11.25
    /*cJSON* status = cJSON_GetObjectItem(root, "status");
    cJSON* message = cJSON_GetObjectItem(root, "message");
    if (status < 0) {
        printf("error message: %s\n", message->valuestring);
        cJSON_Delete(root);
        //return -1;
        return 0;
    }*/
    cJSON_Delete(root);
    return size * nmemb;
}

/* 
 * curl_send_msg()
 */
int curl_send_msg()
{
    print_system_time();
    printf("curl_send_msg()\n");
    CURLcode code = curl_global_init(CURL_GLOBAL_ALL);
    if (code != CURLE_OK)
    {
        printf("global init err\n");
        return -1;
    }

    CURL* curl = curl_easy_init();
    if (curl == NULL)
    {
        printf("curl init error\n");
        return -1;
    }

    curl_easy_setopt(curl, CURLOPT_URL, "http://192.168.122.1:8181/onos/app/fib/routetable"); 
    curl_easy_setopt(curl, CURLOPT_WRITEFUNCTION, write_callback); 
    curl_easy_setopt(curl, CURLOPT_WRITEDATA, NULL);
	curl_easy_setopt (curl, CURLOPT_TIMEOUT, 20L);
    
    // post data as json style
    struct curl_slist *plist = curl_slist_append(NULL, "Content-Type:application/json");
    if (plist == NULL) 
    {
        printf("plist error.\n");
        return -1;
    }
    curl_easy_setopt(curl, CURLOPT_HTTPHEADER, plist);

    curl_easy_setopt(curl, CURLOPT_POST, 1);
    
    // transfer cjson to string
    char* cjson_str = NULL;
    cjson_str = cJSON_Print(route_table);
    if (!cjson_str) 
    {
        printf("curl transfer to string error.\n");
        return -1;
    }


    printf(">>>>>>>>>>>> %s\n strlen(cjson_str) = %d\n",cjson_str,strlen(cjson_str));
    //curl_easy_setopt(curl, CURLOPT_POSTFIELDS, cjson_str);
	curl_easy_setopt(curl, CURLOPT_COPYPOSTFIELDS, cjson_str);
	curl_easy_setopt(curl, CURLOPT_VERBOSE, 1L);
    //curl_easy_setopt(curl, CURLOPT_POSTFIELDSIZE, sizeof(cJsonData));

    // send
	printf("curl_easy_perform process begin.\n");
    code = curl_easy_perform(curl);
	if (code != CURLE_OK)
    {
        printf("curl_easy_perform error, error code: %d\n", code);
        //printf("perform err\n");
        //return -2;
    }
	printf("curl_easy_perform process end.\n");

    curl_slist_free_all(plist);
    curl_easy_cleanup(curl);
    curl_global_cleanup();
    cJSON_free(cjson_str);

    return 0;
}

/*
 * cjson_msg_init
 */
void cjson_msg_init()
{
    print_system_time();
    printf("cjson_msg_init()\n");
    route_table = cJSON_CreateObject();
    cJSON *ipv4_route_table = cJSON_CreateArray();
    cJSON *ipv6_route_table = cJSON_CreateArray();

    //cJSON_AddStringToObject(route_table, "deviceId", "pof:0000000000000003");
    cJSON_AddItemToObject(route_table, "ipv4RouteTable", ipv4_route_table);
    cJSON_AddItemToObject(route_table, "ipv6RouteTable", ipv6_route_table);
}


/* 
 * __add_item_to_array
 * Depracated
 * 2020.11.30 - jiaxh
 */
/*int __add_item_to_array(cJSON* array, cJSON* item, const char* add_ip, int add_mask)
{
    print_system_time();
    printf("__add_item_to_array()\n");

    if ((array == NULL) || (item == NULL) || (array == item) || (add_ip == NULL))
    {
        return -1;
    }

    if (array->child == NULL) 
    {
        array->child = item;
        item->prev = NULL;
        item->next = NULL;
    }
    else {
        cJSON* pJSON = array->child;
        while (pJSON != NULL)
        {
            char* cjson_ip = cJSON_GetObjectItem(pJSON, "destination")->valuestring;
            int cjson_mask = cJSON_GetObjectItem(pJSON, "mask")->valueint;
            if (strcmp(cjson_ip, add_ip) == 0 && cjson_mask == add_mask) 
            {
                return 1;
            }

            if (pJSON->next == NULL) break;
            pJSON = pJSON->next;
        }
            
        pJSON->next = item;
        item->prev = pJSON;
        item->next = NULL;
    }

    return 0;
}*/

/*
 * __remove_item_from_array
 * Depracated
 * 2020.11.30 - jiaxh
 */
/*cJSON* __remove_item_from_array(cJSON* array, cJSON* item) 
{
    print_system_time();
    printf("__remove_item_from_array()\n");

    if ((array == NULL) || (item == NULL) || (array == item)) 
    {
        return NULL;
    }

    cJSON* next = item->next;
    cJSON* prev = item->prev;

    if (item == array->child) 
    {
        array->child = next;
        if (next) next->prev = NULL;
    }
    else 
    {
        prev->next = next;
        if (next) next->prev = prev;
    }

    item->next = NULL;
    item->prev = NULL;
    cJSON_Delete(item);
    return next;
}*/

/*
 * add_cjson_msg
 */
void add_cjson_msg(netlink_msg_ctx_t *ctx)
{
    print_system_time();
    printf("add_cjson_msg()\n");
    struct nlmsghdr *hdr;
    struct rtmsg *rtmsg;
    netlink_nh_t *nh;
    int i, ret;

    hdr = ctx->hdr;
    rtmsg = ctx->rtmsg;
    print_system_time();
    printf("add route:%s\n", addr_to_s(rtmsg->rtm_family, RTA_DATA(ctx->dest)));

    for (i = 0; i < ctx->num_nhs; i++) {
        nh = &ctx->nhs[i];
        if (nh->if_index == 2) {
            printf("ip information of eth0, return.\n");
            return;
        }
    }

    printf("add_cjson_msg: enter\n");

    cJSON* ip_route_table = NULL;
    if (rtmsg->rtm_family == AF_INET)
    {
        ip_route_table = cJSON_GetObjectItem(route_table, "ipv4RouteTable");
    }
    else if (rtmsg->rtm_family == AF_INET6)
    {
        ip_route_table = cJSON_GetObjectItem(route_table, "ipv6RouteTable");
    }

    //printf("numbers of nexthops is: %d\n", ctx->num_nhs);
    for (i = 0; i < ctx->num_nhs; i++) 
    {
        nh = &ctx->nhs[i];

        const char* add_ip = addr_to_s(rtmsg->rtm_family, RTA_DATA(ctx->dest));
        int add_mask = rtmsg->rtm_dst_len;
        

        cJSON *ip_route_table_item = cJSON_CreateObject();
        //if (__add_item_to_array(ip_route_table, ip_route_table_item, add_ip, add_mask) == 0) 
        // from cJSON.c
        // No cJSON repitation is considered.
        // 2020.11.30 - jiaxh 
        if (cJSON_AddItemToArray(ip_route_table, ip_route_table_item) == 1)
        {
            cJSON_AddStringToObject(ip_route_table_item, "destination", add_ip);
            cJSON_AddNumberToObject(ip_route_table_item, "mask", add_mask);

            if (nh->gateway)
            {
                cJSON_AddStringToObject(ip_route_table_item, "nextHop", addr_to_s(rtmsg->rtm_family, RTA_DATA(nh->gateway)));
            }

            if (nh->if_index)
            {
                //cJSON_AddStringToObject(ip_route_table_item, "interface", interfaces[nh->if_index]);
                // Overflow when if_index >= INTERFACE_NUM.
                // Resolve the problem by checking the "if_index". Send "test" when overflow.
                // 2021.05.20 - jiaxh
                printf("if_index = %d\n", nh->if_index);

                if (nh->if_index >= INTERFACE_NUM) {
                    cJSON_AddStringToObject(ip_route_table_item, "interface", "test");
                }
                else {
                    cJSON_AddStringToObject(ip_route_table_item, "interface", interfaces[nh->if_index]);
                }
            }
        }
        else 
        {
            cJSON_Delete(ip_route_table_item);
        }
    }
}

/*
 * delete_cjson_msg
 */
void delete_cjson_msg(netlink_msg_ctx_t *ctx)
{
    print_system_time();
    printf("delete_cjson_msg()\n");
    struct nlmsghdr *hdr;
    struct rtmsg *rtmsg;
    netlink_nh_t *nh;
    const char* ip_addr;
    int mask;

    hdr = ctx->hdr;
    rtmsg = ctx->rtmsg;
    ip_addr = addr_to_s(rtmsg->rtm_family, RTA_DATA(ctx->dest));
    mask = rtmsg->rtm_dst_len;
    print_system_time();
    printf("delete item:%s\n", ip_addr);

    cJSON* ip_route_table = NULL;
    if (rtmsg->rtm_family == AF_INET)
    {
        ip_route_table = cJSON_GetObjectItem(route_table, "ipv4RouteTable");
    }
    else if (rtmsg->rtm_family == AF_INET6)
    {
        ip_route_table = cJSON_GetObjectItem(route_table, "ipv6RouteTable");
    }

    if (ip_route_table != NULL) 
    {
        cJSON* route_item_list = ip_route_table->child;

        while (route_item_list != NULL) {

            char* cjson_ip = cJSON_GetObjectItem(route_item_list, "destination")->valuestring;
            int cjson_mask = cJSON_GetObjectItem(route_item_list, "mask")->valueint;

            if (strcmp(cjson_ip, ip_addr) == 0 && cjson_mask == mask) 
            {
                // from cJSON.c - 2020.11.30 - jiaxh
                //route_item_list = __remove_item_from_array(ip_route_table, route_item_list);
                cJSON* cJSON_tmp = route_item_list->next;
                cJSON_DetachItemViaPointer(ip_route_table, route_item_list);
                route_item_list = cJSON_tmp;
            }
            else 
            {
                route_item_list = route_item_list->next;
            }
        }
    }
}

/*
 * parse_netlink_msg
 */
void parse_netlink_msg(char *buf, size_t buf_len)
{
    print_system_time();
    printf("parse netlink msg\n");
    netlink_msg_ctx_t ctx_space, *ctx;
    struct nlmsghdr *hdr;
    //int status;
    int len;

    ctx = &ctx_space;

    hdr = (struct nlmsghdr *)buf;
    len = buf_len;
    for (; NLMSG_OK(hdr, len); hdr = NLMSG_NEXT(hdr, len))
    {

        netlink_msg_ctx_init(ctx);
        ctx->hdr = (struct nlmsghdr *)buf;

        switch (hdr->nlmsg_type)
        {

        case RTM_NEWROUTE:

            printf("new route!\n");
            parse_route_msg(ctx);
            if (ctx->err_msg)
            {
                err_msg("Error parsing route message: %s", ctx->err_msg);
                printf("Error parsing route message: %s", ctx->err_msg);
            }

            add_cjson_msg(ctx);

            break;

        case RTM_DELROUTE:

            printf("delete route - ");
            parse_route_msg(ctx);
            if (ctx->err_msg)
            {
                err_msg("Error parsing route message: %s", ctx->err_msg);
                printf("Error parsing route message: %s", ctx->err_msg);
            }

            delete_cjson_msg(ctx);

            break;

        default:
            trace(1, "Ignoring unknown netlink message - Type: %d", hdr->nlmsg_type);
        }

        netlink_msg_ctx_cleanup(ctx);
    }
}

/*
 * process_fpm_msg
 */
void process_fpm_msg(fpm_msg_hdr_t *hdr)
{
    print_system_time();
    printf("process_fpm_msg()\n");
    //trace(1, "FPM message - Type: %d, Length %d", hdr->msg_type,
    //ntohs(hdr->msg_len));

    if (hdr->msg_type != FPM_MSG_TYPE_NETLINK)
    {
        warn("Unknown fpm message type %u", hdr->msg_type);
        printf("Unknown fpm message type %u\n", hdr->msg_type);
        return;
    }

    parse_netlink_msg(fpm_msg_data(hdr), fpm_msg_data_len(hdr));
}

/*
 * fpm_serve
 */
void fpm_serve()
{
    print_system_time();
    printf("fpm_serve()\n");
    char buf[FPM_MAX_MSG_LEN];
    fpm_msg_hdr_t *hdr;

    cjson_msg_init();

    while (1)
    {

        hdr = read_fpm_msg(buf, sizeof(buf));
        if (!hdr)
        {
            cJSON_Delete(route_table);
            return;
        }

        process_fpm_msg(hdr);

        // TODO: empty: 2020.11.25
        /*cJSON* ipv4_route_table = cJSON_GetObjectItem(route_table, "ipv4RouteTable");
        cJSON* ipv6_route_table = cJSON_GetObjectItem(route_table, "ipv6RouteTable");
        if ((cJSON_GetArraySize(ipv4_route_table) == 0) && (cJSON_GetArraySize(ipv6_route_table) == 0))
            continue;*/

#ifdef FPM_SERVER_PRINT_ROUTEMSG
        char* cjson_str = NULL;
        cjson_str = cJSON_Print(route_table);
        print_system_time();
        printf("show json:\n%s\n", cjson_str);
        cJSON_free(cjson_str);
		print_system_time();
		printf("cJSON_free end\n");
#endif

#ifdef FPM_SERVER_SEND_MSG
        int ret = curl_send_msg();
		print_system_time();
		printf("curl_send_msg() end\n");
        if (ret < 0) 
        {
            printf("curl send msg error.\n");
            //return;
        }
#endif

    }
}

/*int fpm_server_start() {
    int sock;

    memset(glob, 0, sizeof(*glob));

    if (load_interfaces() < 0) {
        printf("load_interfaces() error\n");
        //return 0;
    }

    if (!create_listen_sock(FPM_DEFAULT_PORT, &glob->server_sock))
    {
        return 0;
    }*/

  /*
   * Server forever.
   */
    /*while (1)
    {
        glob->sock = accept_conn(glob->server_sock);
        fpm_serve();
        trace(1, "Done serving client");
        cJSON_Delete(route_table);
    }
    return 1;
}*/

/*int main() {
    if (fpm_server_start() == 0)
        exit(1);

    return 0;
}*/

int main (void)
{
    printf("main()\n");
    //int sock;

    memset(glob, 0, sizeof(*glob));

    if (load_interfaces() < 0) 
    {
        printf("load_interfaces() error\n");
        //return 0;
    }

    // TODO: success - return 0; fail - return -1; 2020.11.25
    if (create_listen_sock(FPM_DEFAULT_PORT, &glob->server_sock) < 0) 
    {
        printf("create listen sock error\n");
        exit(1);
    }

    /*
    * Server forever.
    */
    while (1) {
        glob->sock = accept_conn(glob->server_sock);
        fpm_serve();
        trace(1, "Done serving client");
        //cJSON_Delete(route_table);
    }

    return 0;
}
