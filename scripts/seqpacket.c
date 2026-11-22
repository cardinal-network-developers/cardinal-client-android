/* Asks a service on a SOCK_SEQPACKET socket, for a drive on a phone, where
 * no tool there speaks one (its nc speaks streams):
 *
 *     ask PATH HEX [SECONDS]
 *
 * sends the one message HEX spells, and prints the reply in hex. Built by
 * scripts/drive.py with the NDK, for the emulator. */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/socket.h>
#include <sys/time.h>
#include <sys/un.h>
#include <unistd.h>

#define MAX (256 * 1024)

static unsigned char buf[MAX + 1];

int main(int argc, char **argv) {
    if (argc < 3) {
        fprintf(stderr, "usage: ask PATH HEX [SECONDS]\n");
        return 2;
    }
    size_t n = strlen(argv[2]) / 2;
    if (n > MAX)
        return 2;
    for (size_t i = 0; i < n; i++) {
        unsigned v;
        if (sscanf(argv[2] + 2 * i, "%2x", &v) != 1)
            return 2;
        buf[i] = (unsigned char)v;
    }
    int s = socket(AF_UNIX, SOCK_SEQPACKET, 0);
    struct sockaddr_un a;
    memset(&a, 0, sizeof a);
    a.sun_family = AF_UNIX;
    strncpy(a.sun_path, argv[1], sizeof a.sun_path - 1);
    if (connect(s, (struct sockaddr *)&a, sizeof a) < 0) {
        perror("connect");
        return 1;
    }
    int size = 2 * MAX;
    setsockopt(s, SOL_SOCKET, SO_SNDBUF, &size, sizeof size);
    struct timeval tv = {argc > 3 ? atoi(argv[3]) : 30, 0};
    setsockopt(s, SOL_SOCKET, SO_RCVTIMEO, &tv, sizeof tv);
    if (send(s, buf, n, 0) < 0) {
        perror("send");
        return 1;
    }
    ssize_t r = recv(s, buf, sizeof buf, 0);
    if (r <= 0) {
        fprintf(stderr, r < 0 ? "no answer\n" : "closed\n");
        return 1;
    }
    for (ssize_t i = 0; i < r; i++)
        printf("%02x", buf[i]);
    printf("\n");
    return 0;
}
