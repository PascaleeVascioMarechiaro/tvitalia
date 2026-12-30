#include "immagine.h"
#include <stdlib.h>
#include <string.h>
#include <libavcodec/avcodec.h>

struct Immagine { AVCodecContext *c; AVFrame *f; AVPacket *p; uint8_t *b; size_t cap; int w, h, *xs, xw; };
static uint8_t taglia[1024];                 /* valori fra -384 e 639 portati fra 0 e 255 */

void img_prepara(void) {
    int i;
    av_log_set_level(AV_LOG_QUIET);
    for (i = 0; i < 1024; i++) { int v = i - 384; taglia[i] = v < 0 ? 0 : v > 255 ? 255 : v; }
}
void img_chiudi(Immagine *m) {
    if (!m) return;
    avcodec_free_context(&m->c); av_frame_free(&m->f); av_packet_free(&m->p); free(m->b); free(m->xs); free(m);
}
Immagine *img_apri(int w, int h) {
    const AVCodec *k = avcodec_find_decoder(AV_CODEC_ID_H264);
    Immagine *m;
    if (!k || w < 16 || h < 16 || w > 1920 || h > 1080 || !(m = (Immagine *)calloc(1, sizeof *m))) return NULL;
    m->w = w; m->h = h; m->xs = (int *)malloc(w * sizeof(int)); m->f = av_frame_alloc(); m->p = av_packet_alloc(); m->c = avcodec_alloc_context3(k);
    if (!m->xs || !m->f || !m->p || !m->c) { img_chiudi(m); return NULL; }
    m->c->thread_count = 1; m->c->flags |= AV_CODEC_FLAG_LOW_DELAY; m->c->flags2 |= AV_CODEC_FLAG2_FAST;
    m->c->skip_loop_filter = AVDISCARD_NONREF;
    if (avcodec_open2(m->c, k, NULL) < 0) { img_chiudi(m); return NULL; }
    return m;
}
static void dipingi(Immagine *m, uint8_t *o) {
    const AVFrame *f = m->f; int x, y, pieno = f->format == AV_PIX_FMT_YUVJ420P || f->color_range == AVCOL_RANGE_JPEG;
    int ky = pieno ? 256 : 298, kr = pieno ? 359 : 409, kgu = pieno ? 88 : 100, kgv = pieno ? 183 : 208, kb = pieno ? 454 : 516, base = pieno ? 0 : 16;
    if (m->xw != f->width) { for (x = 0; x < m->w; x++) m->xs[x] = (int)((int64_t)x * f->width / m->w); m->xw = f->width; }
    for (y = 0; y < m->h; y++) {
        int s = (int)((int64_t)y * f->height / m->h);
        const uint8_t *Y = f->data[0] + s * f->linesize[0], *U = f->data[1] + (s >> 1) * f->linesize[1], *V = f->data[2] + (s >> 1) * f->linesize[2];
        for (x = 0; x < m->w; x++, o += 4) {
            int i = m->xs[x], l = (Y[i] - base) * ky + 128, u = U[i >> 1] - 128, v = V[i >> 1] - 128;
            o[0] = taglia[((l + kr * v) >> 8) + 384]; o[1] = taglia[((l - kgu * u - kgv * v) >> 8) + 384]; o[2] = taglia[((l + kb * u) >> 8) + 384]; o[3] = 255;
        }
    }
}
int img_metti(Immagine *m, const uint8_t *d, size_t n, uint8_t *o) {
    int si = 0;
    if (!n || n > (8u << 20)) return 0;
    if (m->cap < n + AV_INPUT_BUFFER_PADDING_SIZE) {
        size_t c = n + n / 2 + AV_INPUT_BUFFER_PADDING_SIZE; uint8_t *b = (uint8_t *)realloc(m->b, c);
        if (!b) return 0;
        m->b = b; m->cap = c;
    }
    memcpy(m->b, d, n); memset(m->b + n, 0, AV_INPUT_BUFFER_PADDING_SIZE);
    m->p->data = m->b; m->p->size = (int)n;
    if (avcodec_send_packet(m->c, m->p) < 0) return 0;
    while (avcodec_receive_frame(m->c, m->f) >= 0) {
        if (o && (m->f->format == AV_PIX_FMT_YUV420P || m->f->format == AV_PIX_FMT_YUVJ420P)) { dipingi(m, o); si = 1; }
        av_frame_unref(m->f);
    }
    return si;
}
