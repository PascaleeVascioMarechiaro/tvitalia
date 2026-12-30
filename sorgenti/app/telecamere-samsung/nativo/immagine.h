/* Decoder H.264 software per le miniature: da Annex B a RGBA della misura chiesta. Si prova anche sul PC. */
#ifndef IMMAGINE_H
#define IMMAGINE_H
#include <stddef.h>
#include <stdint.h>
#ifdef __cplusplus
extern "C" {
#endif
typedef struct Immagine Immagine;
void img_prepara(void);                      /* una volta sola, prima di tutto */
Immagine *img_apri(int largo, int alto);
void img_chiudi(Immagine *m);
/* fuori = largo*alto*4 byte, oppure NULL se serve solo decodificare. Torna 1 se c'e' un'immagine. */
int img_metti(Immagine *m, const uint8_t *d, size_t n, uint8_t *fuori);
#ifdef __cplusplus
}
#endif
#endif
