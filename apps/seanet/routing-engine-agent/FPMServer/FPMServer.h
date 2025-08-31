#ifndef FPM_SERVER_H
#define FPM_SERVER_H

#include <linux/rtnetlink.h>

#define FPM_SERVER_PRINT_ROUTEMSG

#define FPM_SERVER_SEND_MSG

#define CONVERSETO32(x) (((uint32_t)((*(x + 0)) & 0x0ff)) + \
						(((uint32_t)((*(x + 1)) & 0x0ff)) << 8) + \
						(((uint32_t)((*(x + 2)) & 0x0ff)) << 16) + \
						(((uint32_t)((*(x + 3)) & 0x0ff)) << 24))

#define log(level, format...)        \
    do                               \
    {                                \
        if (level <= log_level)      \
        {                            \
            fprintf(stderr, format); \
            fprintf(stderr, "\n");   \
        }                            \
    } while (0);

#define NUM_OF(x) (sizeof(x) / sizeof(x[0]))

#define warn_msg(format...) log(0, format)
#define err_msg(format...) log(-1, format)
#define trace log

#define MAX_NHS 16

typedef struct glob_t_
{
    int server_sock;
    int sock;
} glob_t;

typedef struct netlink_nh_t
{
    struct rtattr *gateway;
    int if_index;
} netlink_nh_t;

typedef struct netlink_msg_ctx_t_
{
    struct nlmsghdr *hdr;

    /*
   * Stuff pertaining to route messages.
   */
    struct rtmsg *rtmsg;
    struct rtattr *rtattrs[RTA_MAX + 1];

    /*
   * Nexthops.
   */
    struct netlink_nh_t nhs[MAX_NHS];
    int num_nhs;

    struct rtattr *dest;
    struct rtattr *src;
    int *metric;

    const char *err_msg;
} netlink_msg_ctx_t;

#endif