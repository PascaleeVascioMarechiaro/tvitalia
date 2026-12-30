/* Prova sul PC: legge da stdin [u32 lungo][byte], scrive [RGBA] a ogni immagine. Stesso decoder della TV. */
#include "../nativo/immagine.h"
#include <stdio.h>
#include <stdlib.h>
int main(int c, char **v) { int w = atoi(v[1]), h = atoi(v[2]); uint8_t *o = malloc(w * h * 4), *d; uint32_t n; Immagine *m; img_prepara(); m = img_apri(w, h); if (!m) return 1;
  while (fread(&n, 4, 1, stdin) == 1) { d = malloc(n); if (fread(d, 1, n, stdin) != n) break; if (img_metti(m, d, n, o)) { fwrite(o, 1, w * h * 4, stdout); fflush(stdout); } free(d); } return 0; }
