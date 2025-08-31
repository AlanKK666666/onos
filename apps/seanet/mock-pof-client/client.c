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

#define BUFFER_SIZE 4096

static int stop_send = 0;
static int stop_recv = 0;

int fd = 0;

int msg_len;
int burst = 1;

long send_bytes;
long recv_bytes;

long recv_count;
long recv_count_10ms;
long recv_count_1ms;

uint64_t freq = 0;

uint64_t total_delay = 0;
uint64_t max_delay = 0;
uint64_t min_delay = 2000000000;

uint64_t last=0;
uint64_t start=0;

uint64_t rdtsc()
{
	unsigned int lo, hi;
	__asm__ __volatile__("rdtsc"
						 : "=a"(lo), "=d"(hi));
	return ((uint64_t)hi << 32) | lo;
}

void kill_sig_func(int signo)
{
	stop_send = 1;
	sleep(1);
	printf("closing @%llu cycles\n", rdtsc());

	sleep(1);
	stop_recv = 1;
	sleep(10);

	printf("send_msgs = %d recv_msgs = %d\n", send_bytes / msg_len, recv_bytes / msg_len);

	printf("avg_delay = %llu cycles %llu us\n", total_delay / recv_count, total_delay / recv_count * 1000000ULL / freq);
	printf("max_delay = %llu cycles %llu us\n", max_delay, max_delay * 1000000ULL / freq);
	printf("min_delay = %llu cycles %llu us\n", min_delay, min_delay * 1000000ULL / freq);
	printf("freq = %llu\n", freq);
	printf("qps = %llu\n", recv_count*freq/(last-start));
	printf("recv_count = %d\n", recv_count);
	printf("recv_count_1ms = %d (%f < 1ms)\n", recv_count_1ms,(recv_count-recv_count_1ms)*1.0d/recv_count);
	printf("recv_count_10ms = %d (%f < 10ms)\n", recv_count_10ms,(recv_count-recv_count_10ms)*1.0d/recv_count);
}

void *recv_thread(void *arg)
{
	char buf[BUFFER_SIZE];
	long len = 0;
	long total_len = 0;

	uint64_t cycles = 0;
	uint64_t delay = 0;
	total_delay = 0;
	max_delay = 0;
	min_delay = 2000000000;
	recv_count = 0;
	recv_count_10ms = 0;
	recv_count_1ms = 0;

	recv_bytes = 0;

	printf("enter recv_thread\n");

	start = rdtsc();
	last = start;

	while (!stop_recv)
	{
		if ((len = recv(fd, buf + total_len, msg_len - total_len, 0)) < 0)
		{
			if (errno == EAGAIN)
			{
				printf("recv timeout\n");
				continue;
			}
			else
			{
				printf("recv fail.\n");
				break;
			}
		}
		total_len += len;
		if (total_len == msg_len)
		{
			cycles = 0;
			cycles += (buf[8] & 0x0FFULL) << 56;
			cycles += (buf[9] & 0x0FFULL) << 48;
			cycles += (buf[10] & 0x0FFULL) << 40;
			cycles += (buf[11] & 0x0FFULL) << 32;
			cycles += (buf[12] & 0x0FFULL) << 24;
			cycles += (buf[13] & 0x0FFULL) << 16;
			cycles += (buf[14] & 0x0FFULL) << 8;
			cycles += (buf[15] & 0x0FFULL) << 0;

			last=rdtsc();
			delay = last - cycles;
			total_delay += delay;
			if (max_delay < delay)
			{
				max_delay = delay;
			}
			if (min_delay > delay)
			{
				min_delay = delay;
			}

			recv_count++;
			if (delay * 1000000ULL / freq >= 10000ULL)
			{
				recv_count_10ms++;
			}
			if (delay * 1000000ULL / freq >= 1000ULL)
			{
				recv_count_1ms++;
			}

			total_len = 0;
		}

		recv_bytes += len;
	}
	printf("exit recv_thread\n");
}

int time_substract(struct timeval *t1, struct timeval *t2)
{
	int result = 0;
	result = t1->tv_sec - t2->tv_sec;
	result = 1000000 * result + (t1->tv_usec - t2->tv_usec);
	return result;
}

int main(int argc, char *argv[])
{
	struct timeval last, current;
	unsigned int addrLen;
	char msg_buf[BUFFER_SIZE];
	unsigned int count;
	int total_len = 0;
	int len = 0;
	pthread_t tid;
	int i;
	char *ip;
	struct sockaddr_in server_addr, client_addr;
	struct timeval timeout = {3, 0};

	unsigned int sin_size, port;
	int rate = 1;

	if (argc < 4)
	{
		printf("usage: ./client ip port rate burst\r\n\n");
		return 0;
	}
	ip = argv[1];
	port = atoi(argv[2]);
	rate = atoi(argv[3]);

	msg_len = 8;
	if (argc >= 5)
	{
		msg_len = atoi(argv[4]);
		if (msg_len <= 16)
		{
			msg_len = 16;
		}
	}
	burst = 1;
	if (argc >= 6)
	{
		burst = atoi(argv[5]);
	}


	signal(SIGTERM, kill_sig_func);
	signal(SIGINT, kill_sig_func);
	signal(SIGPIPE, SIG_IGN);

	if ((fd = socket(AF_INET, SOCK_STREAM, 0)) == -1)
	{
		perror("socket");
		exit(1);
	}

	printf("socket ok\n");

	//set recv timeout
	setsockopt(fd, SOL_SOCKET, SO_RCVTIMEO, (char *)&timeout, sizeof(struct timeval));
	int nodelay=1;
    setsockopt(fd,IPPROTO_TCP,TCP_NODELAY,(const char *)nodelay,sizeof(nodelay));

	bzero(&client_addr, sizeof(client_addr));
	client_addr.sin_family = AF_INET;
	client_addr.sin_addr.s_addr = htons(INADDR_ANY);

	server_addr.sin_family = PF_INET;
	inet_aton(ip, &server_addr.sin_addr);
	server_addr.sin_port = htons(port);
	bzero(&(server_addr.sin_zero), 0);

	if (connect(fd, (struct sockaddr *)&server_addr, sizeof(struct sockaddr)) == -1)
	{
		perror("connect");
		exit(1);
	}
	printf("connect ok\n");



	if (pthread_create(&tid, NULL, &recv_thread, NULL) == -1)
	{
		perror("pthread_create fail! \n");
		exit(1);
	}

	count = 0;

	memset(&last, 0, sizeof(struct timeval));
	memset(&current, 0, sizeof(struct timeval));
	gettimeofday(&last, 0);

	send_bytes = 0;

	printf("enter main loop @%llu cycles\n", rdtsc());

	uint64_t cycles = rdtsc();
	sleep(1);
	freq = rdtsc() - cycles;

	while (!stop_send)
	{

		for (i = 0; i < burst; i++)
		{
			msg_buf[0] = 0x04;
			msg_buf[1] = 0x02; //0x00 hello, 0x02 echo
			msg_buf[2] = msg_len >> 8;
			msg_buf[3] = msg_len;
			msg_buf[4] = (count >> 24) & 0x0FF;
			msg_buf[5] = (count >> 16) & 0x0FF;
			msg_buf[6] = (count >> 8) & 0x0FF;
			msg_buf[7] = (count >> 0) & 0x0FF;

			cycles = rdtsc();
			msg_buf[8] = (cycles >> 56) & 0x0FF;
			msg_buf[9] = (cycles >> 48) & 0x0FF;
			msg_buf[10] = (cycles >> 40) & 0x0FF;
			msg_buf[11] = (cycles >> 32) & 0x0FF;
			msg_buf[12] = (cycles >> 24) & 0x0FF;
			msg_buf[13] = (cycles >> 16) & 0x0FF;
			msg_buf[14] = (cycles >> 8) & 0x0FF;
			msg_buf[15] = (cycles >> 0) & 0x0FF;

			total_len = 0;
			while (!stop_send && (total_len < msg_len))
			{
				len = send(fd, msg_buf + total_len, msg_len - total_len, 0);
				if (len > 0)
				{
					total_len += len;
				}
			}

			send_bytes += msg_len;
			count++;
		}

		while (!stop_send)
		{
			gettimeofday(&current, 0);
			if (time_substract(&current, &last) > 1000000 / rate)
			{
				//printf("%d\n",time_substract(&current,&start));
				break;
			}
		}
		last = current;
	}

	if (pthread_join(tid, NULL))
	{
		perror("pthread_join fail!\n");
		exit(1);
	}

	printf("exit main loop\n");

	if (fd > 0)
	{
		close(fd);
		fd = 0;
	}

	return 0;
}
