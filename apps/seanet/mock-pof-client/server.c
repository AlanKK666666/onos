#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/types.h>
#include <netinet/in.h>
#include <netinet/tcp.h>
#include <sys/socket.h>
#include <arpa/inet.h>
#include <signal.h>
#include <errno.h>
#include <unistd.h>
#include <time.h>

#define SERVPORT 6655
#define BUFFER_SIZE 1024 * 1024

int main()
{
    int reused = 1;
    int sockfd, client_fd;
    struct sockaddr_in my_addr;
    struct sockaddr_in remote_addr;
    //创建套接字
    if ((sockfd = socket(AF_INET, SOCK_STREAM, 0)) == -1)
    {
        perror("socket create failed!");
        exit(1);
    }
    setsockopt(sockfd, SOL_SOCKET, SO_REUSEADDR, (const char *)reused, sizeof(reused));
    int nodelay = 1;
    setsockopt(sockfd, IPPROTO_TCP, TCP_NODELAY, (const char *)nodelay, sizeof(nodelay));

    //绑定端口地址
    my_addr.sin_family = AF_INET;
    my_addr.sin_port = htons(SERVPORT);
    my_addr.sin_addr.s_addr = INADDR_ANY;
    bzero(&(my_addr.sin_zero), 8);
    if (bind(sockfd, (struct sockaddr *)&my_addr, sizeof(struct sockaddr)) == -1)
    {
        perror("bind error!");
        exit(1);
    }

    printf("server started, listening on %d\n", SERVPORT);
    if (listen(sockfd, 1) == -1)
    {
        perror("listen error");
        exit(1);
    }

    while (1)
    {
        int sin_size = sizeof(struct sockaddr_in);
        if ((client_fd = accept(sockfd, (struct sockaddr *)&remote_addr, &sin_size)) == -1)
        {
            perror("accept error!");
            continue;
        }
        printf("Received a connection from %s\n", (char *)inet_ntoa(remote_addr.sin_addr));

        char buf[BUFFER_SIZE];
        int offset = 0;
        int len = 0;
        int total_len = 0;
        int msg_len = 0;
        int send_len = 0;
        int copy = 1;
        printf("enter while\n");
        while (1)
        {
            if ((len = recv(client_fd, buf + offset + total_len, BUFFER_SIZE - offset - total_len, 0)) < 0)
            {
                perror("recv error!");
                close(client_fd);
                exit(0);
            }
            total_len += len;

            while (total_len >= 4)
            {
                msg_len = ((0x0FF & *(buf + offset + 2)) << 8) + (0x0FF & *(buf + offset + 3));

                if (msg_len > total_len)
                {
                    break;
                }

                if (copy)
                {
                    char* nbuf=malloc(msg_len);
                    memcpy(nbuf, buf + offset,msg_len);
                    send_len = 0;
                    do
                    {
                        len = send(client_fd, nbuf + send_len, msg_len - send_len, 0);
                        if (len < 0)
                        {
                            perror("send error!");
                            close(client_fd);
                            exit(0);
                        }
                        send_len += len;
                    } while (send_len < msg_len);

                    free(nbuf);
                }
                else
                {
                    send_len = 0;
                    do
                    {
                        len = send(client_fd, buf + offset + send_len, msg_len - send_len, 0);
                        if (len < 0)
                        {
                            perror("send error!");
                            close(client_fd);
                            exit(0);
                        }
                        send_len += len;
                    } while (send_len < msg_len);
                }

                offset += msg_len;
                total_len -= msg_len;
            }

            if (offset > BUFFER_SIZE / 2)
            {
                if (total_len > 0)
                {
                    memcpy(buf, buf + offset, total_len);
                }
                offset = 0;
            }
        }
    }
    return 0;
}
