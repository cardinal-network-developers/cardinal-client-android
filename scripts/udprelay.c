/* Carries UDP datagrams into the emulator, whose network is behind NAT and
 * whose console's `redir` reaches no address the phone listens on (the
 * phone is 10.0.2.16 on its Wi-Fi, not 10.0.2.15):
 *
 *     udprelay TCP-PORT UDP-PORT
 *
 * takes one TCP connection on 127.0.0.1:TCP-PORT (an adb forward from the
 * computer), sends each datagram it carries (a 2-byte big-endian length,
 * then the bytes) to 127.0.0.1:UDP-PORT, and carries each datagram that
 * comes back the same way. Built by scripts/drive.py with the NDK, for the
 * emulator; ends when the connection does. */
#include <arpa/inet.h>
#include <netinet/in.h>
#include <poll.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/socket.h>
#include <unistd.h>

static unsigned char buf[65536 + 2];

static int all(int fd, unsigned char *p, size_t n, int writing) {
    while (n > 0) {
        ssize_t k = writing ? write(fd, p, n) : read(fd, p, n);
        if (k <= 0)
            return -1;
        p += k;
        n -= (size_t)k;
    }
    return 0;
}

int main(int argc, char **argv) {
    if (argc < 3) {
        fprintf(stderr, "usage: udprelay TCP-PORT UDP-PORT\n");
        return 2;
    }
    struct sockaddr_in a = {0};
    a.sin_family = AF_INET;
    a.sin_addr.s_addr = htonl(INADDR_LOOPBACK);
    int l = socket(AF_INET, SOCK_STREAM, 0), one = 1;
    setsockopt(l, SOL_SOCKET, SO_REUSEADDR, &one, sizeof one);
    a.sin_port = htons((unsigned short)atoi(argv[1]));
    if (bind(l, (struct sockaddr *)&a, sizeof a) || listen(l, 1)) {
        perror("tcp");
        return 1;
    }
    printf("listening\n");
    fflush(stdout);
    int s = accept(l, NULL, NULL);
    int u = socket(AF_INET, SOCK_DGRAM, 0);
    a.sin_port = htons((unsigned short)atoi(argv[2]));
    if (s < 0 || connect(u, (struct sockaddr *)&a, sizeof a)) {
        perror("udp");
        return 1;
    }
    struct pollfd p[2] = {{s, POLLIN, 0}, {u, POLLIN, 0}};
    for (;;) {
        if (poll(p, 2, -1) < 0)
            return 1;
        if (p[0].revents) {
            if (all(s, buf, 2, 0))
                return 0;
            size_t n = ((size_t)buf[0] << 8) | buf[1];
            if (all(s, buf + 2, n, 0))
                return 0;
            send(u, buf + 2, n, 0);
        }
        if (p[1].revents) {
            ssize_t n = recv(u, buf + 2, 65535, 0);
            if (n < 0)
                continue;
            buf[0] = (unsigned char)(n >> 8);
            buf[1] = (unsigned char)n;
            if (all(s, buf, (size_t)n + 2, 1))
                return 0;
        }
    }
}
