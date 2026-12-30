// Il pezzo nativo di Telecamere per TV Samsung (NaCl, 2016-2019): collegamenti TCP e miniature H.264.
// Non contiene indirizzi ne' password: glieli passa la pagina. Messaggi: array, vedi ponte.js.
#include <pthread.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>
#include <deque>
#include <map>
#include <string>
#include <vector>
#include "ppapi/c/pp_errors.h"
#include "ppapi/c/ppb_net_address.h"
#include "ppapi/cpp/completion_callback.h"
#include "ppapi/cpp/core.h"
#include "ppapi/cpp/host_resolver.h"
#include "ppapi/cpp/instance.h"
#include "ppapi/cpp/module.h"
#include "ppapi/cpp/net_address.h"
#include "ppapi/cpp/tcp_socket.h"
#include "ppapi/cpp/var.h"
#include "ppapi/cpp/var_array.h"
#include "ppapi/cpp/var_array_buffer.h"
#include "ppapi/utility/completion_callback_factory.h"
#include "immagine.h"

typedef std::vector<char> Byte;
static const int32_t PEZZO = 65536, CREDITO = 1 << 20;

class Ponte;
struct Presa {
  Presa(Ponte* p, int32_t i) : fab(this), ponte(p), id(i), sospeso(0), legge(false), scrive(false), aperta(false), in(PEZZO) {}
  ~Presa() { if (!s.is_null()) s.Close(); }
  pp::CompletionCallbackFactory<Presa> fab;
  Ponte* ponte; int32_t id, sospeso; bool legge, scrive, aperta;
  Byte in; std::deque<Byte> out;
  pp::TCPSocket s; pp::HostResolver r; uint16_t porta;
  void Apri(const std::string& host, int32_t p);
  void Risolto(int32_t e);
  void Collega(const pp::NetAddress& a);
  void Collegato(int32_t e);
  void Leggi();
  void Letto(int32_t n);
  void Scrivi();
  void Scritto(int32_t n);
  void Rotto(int32_t e);
};

// Una miniatura. I byte arrivano dalla pagina, un filo di lavoro li decodifica.
struct Foto { bool chiave; Byte d; };
struct Vetro {
  int32_t id, w, h; std::deque<Foto> coda; bool aspettaChiave, via, occupato, inViaggio; Immagine* m; std::vector<uint8_t> rgba;
};

class Ponte : public pp::Instance {
 public:
  explicit Ponte(PP_Instance i) : pp::Instance(i), fab_(this), fine_(false) {
    pthread_mutex_init(&mu_, NULL); pthread_cond_init(&cv_, NULL); img_prepara();
    for (int k = 0; k < FILI; k++) vivo_[k] = pthread_create(&filo_[k], NULL, &Ponte::Gira, this) == 0;
  }
  virtual ~Ponte() {
    pthread_mutex_lock(&mu_); fine_ = true; pthread_cond_broadcast(&cv_); pthread_mutex_unlock(&mu_);
    for (int k = 0; k < FILI; k++) if (vivo_[k]) pthread_join(filo_[k], NULL);
    for (std::map<int32_t, Presa*>::iterator i = prese_.begin(); i != prese_.end(); ++i) delete i->second;
    for (std::map<int32_t, Vetro*>::iterator i = vetri_.begin(); i != vetri_.end(); ++i) { img_chiudi(i->second->m); delete i->second; }
  }
  virtual bool Init(uint32_t, const char*[], const char*[]) { pp::VarArray a; a.Set(0, "pronto"); PostMessage(a); return true; }

  virtual void HandleMessage(const pp::Var& v) {
    if (!v.is_array()) return;
    pp::VarArray a(v); if (a.GetLength() < 2 || !a.Get(0).is_string()) return;
    std::string c = a.Get(0).AsString(); int32_t id = Num(a, 1);
    if (c == "apri") { if (prese_.count(id)) return; Presa* p = new Presa(this, id); prese_[id] = p; p->Apri(a.Get(2).is_string() ? a.Get(2).AsString() : "", Num(a, 3)); return; }
    if (c == "dec+") { Nuovo(id, Num(a, 2), Num(a, 3)); return; }
    if (c == "dec-") { Togli(id); return; }
    if (c == "dec") { Foto f; f.chiave = Num(a, 2) != 0; if (Dati(a.Get(3), &f.d)) Metti(id, &f); return; }
    std::map<int32_t, Presa*>::iterator i = prese_.find(id); if (i == prese_.end()) return;
    Presa* p = i->second;
    if (c == "manda") { Byte b; if (Dati(a.Get(2), &b)) { p->out.push_back(Byte()); p->out.back().swap(b); p->Scrivi(); } }
    else if (c == "letto") { p->sospeso -= Num(a, 2); p->Leggi(); }
    else if (c == "chiudi") { prese_.erase(i); delete p; }
  }
  void Di(const char* c, int32_t id) { pp::VarArray a; a.Set(0, c); a.Set(1, id); PostMessage(a); }
  void Dai(int32_t id, const char* b, int32_t n) { pp::VarArrayBuffer x(n); memcpy(x.Map(), b, n); x.Unmap(); pp::VarArray a; a.Set(0, "dati"); a.Set(1, id); a.Set(2, x); PostMessage(a); }
  // Non si distrugge la presa dentro una sua funzione: lo fa il giro dopo.
  void Chiusa(int32_t id, int32_t e) { pp::Module::Get()->core()->CallOnMainThread(0, fab_.NewCallback(&Ponte::Butta, id), e); }

 private:
  enum { FILI = 3 };
  static int32_t Num(const pp::VarArray& a, uint32_t i) { pp::Var v = a.Get(i); return v.is_number() ? v.AsInt() : 0; }
  static bool Dati(const pp::Var& v, Byte* o) { if (!v.is_array_buffer()) return false; pp::VarArrayBuffer b(v); uint32_t n = b.ByteLength(); if (!n) return false; const char* p = static_cast<const char*>(b.Map()); if (!p) return false; o->assign(p, p + n); b.Unmap(); return true; }
  void Butta(int32_t e, int32_t id) {
    std::map<int32_t, Presa*>::iterator i = prese_.find(id); if (i == prese_.end()) return;
    delete i->second; prese_.erase(i); pp::VarArray a; a.Set(0, "chiuso"); a.Set(1, id); a.Set(2, e); PostMessage(a);
  }

  void Nuovo(int32_t id, int32_t w, int32_t h) {
    Immagine* m = img_apri(w, h); if (!m) return;
    Vetro* v = new Vetro; v->id = id; v->w = w; v->h = h; v->aspettaChiave = true; v->via = v->occupato = v->inViaggio = false; v->m = m; v->rgba.resize(w * h * 4);
    pthread_mutex_lock(&mu_); if (vetri_.count(id)) { pthread_mutex_unlock(&mu_); img_chiudi(m); delete v; return; } vetri_[id] = v; pthread_mutex_unlock(&mu_);
  }
  void Togli(int32_t id) {
    Vetro* v = NULL; pthread_mutex_lock(&mu_);
    std::map<int32_t, Vetro*>::iterator i = vetri_.find(id);
    if (i != vetri_.end()) { v = i->second; vetri_.erase(i); if (v->occupato) { v->via = true; v = NULL; } }   // lo butta il filo che lo sta usando
    pthread_mutex_unlock(&mu_); if (v) { img_chiudi(v->m); delete v; }
  }
  void Metti(int32_t id, Foto* f) {
    pthread_mutex_lock(&mu_); std::map<int32_t, Vetro*>::iterator i = vetri_.find(id);
    if (i != vetri_.end()) {
      Vetro* v = i->second;
      // se la TV resta indietro si riparte dalla prossima immagine intera
      if (f->chiave && v->coda.size() > 6) v->coda.clear();
      if (v->coda.size() > 40) { v->coda.clear(); v->aspettaChiave = true; }
      if (f->chiave) v->aspettaChiave = false;
      if (!v->aspettaChiave) { v->coda.push_back(Foto()); v->coda.back().chiave = f->chiave; v->coda.back().d.swap(f->d); pthread_cond_signal(&cv_); }
    }
    pthread_mutex_unlock(&mu_);
  }
  static void* Gira(void* x) { static_cast<Ponte*>(x)->Lavora(); return NULL; }
  void Lavora() {
    int32_t ultimo = 0; pthread_mutex_lock(&mu_);
    while (!fine_) {
      // a turno: la prima miniatura con lavoro dopo l'ultima servita
      Vetro* v = NULL; std::map<int32_t, Vetro*>::iterator i = vetri_.upper_bound(ultimo);
      for (size_t k = 0; k < vetri_.size(); k++, ++i) { if (i == vetri_.end()) i = vetri_.begin(); if (!i->second->occupato && !i->second->coda.empty()) { v = i->second; break; } }
      if (!v) { pthread_cond_wait(&cv_, &mu_); continue; }
      ultimo = v->id; v->occupato = true; Foto f; f.d.swap(v->coda.front().d); v->coda.pop_front(); bool mostra = !v->inViaggio;
      pthread_mutex_unlock(&mu_);
      int si = img_metti(v->m, reinterpret_cast<const uint8_t*>(&f.d[0]), f.d.size(), mostra ? &v->rgba[0] : NULL);
      pthread_mutex_lock(&mu_); v->occupato = false;
      if (v->via) { pthread_mutex_unlock(&mu_); img_chiudi(v->m); delete v; pthread_mutex_lock(&mu_); continue; }
      if (si) { v->inViaggio = true; pp::Module::Get()->core()->CallOnMainThread(0, pp::CompletionCallback(&Ponte::Pronta, new Viaggio(this, v->id)), 0); }
      if (!v->coda.empty()) pthread_cond_signal(&cv_);
    }
    pthread_mutex_unlock(&mu_);
  }
  struct Viaggio { Viaggio(Ponte* p, int32_t i) : ponte(p), id(i) {} Ponte* ponte; int32_t id; };
  static void Pronta(void* x, int32_t) { Viaggio* g = static_cast<Viaggio*>(x); g->ponte->Consegna(g->id); delete g; }
  // rgba e' libera finche' inViaggio resta vero: i fili non ci scrivono
  void Consegna(int32_t id) {
    pthread_mutex_lock(&mu_); std::map<int32_t, Vetro*>::iterator i = vetri_.find(id); Vetro* v = i == vetri_.end() ? NULL : i->second; pthread_mutex_unlock(&mu_);
    if (!v) return;                                   // Togli() gira solo qui, sul filo principale
    pp::VarArrayBuffer x(v->rgba.size()); memcpy(x.Map(), &v->rgba[0], v->rgba.size()); x.Unmap();
    pthread_mutex_lock(&mu_); v->inViaggio = false; pthread_mutex_unlock(&mu_);
    pp::VarArray a; a.Set(0, "img"); a.Set(1, id); a.Set(2, v->w); a.Set(3, v->h); a.Set(4, x); PostMessage(a);
  }

  pp::CompletionCallbackFactory<Ponte> fab_;
  std::map<int32_t, Presa*> prese_; std::map<int32_t, Vetro*> vetri_;
  pthread_mutex_t mu_; pthread_cond_t cv_; pthread_t filo_[FILI]; bool vivo_[FILI]; bool fine_;
};

void Presa::Rotto(int32_t e) { ponte->Chiusa(id, e); }
void Presa::Apri(const std::string& host, int32_t p) {
  int a, b, c, d; char x; porta = static_cast<uint16_t>(p);
  if (p < 1 || p > 65535 || host.empty()) { Rotto(PP_ERROR_BADARGUMENT); return; }
  if (sscanf(host.c_str(), "%d.%d.%d.%d%c", &a, &b, &c, &d, &x) == 4 && (a | b | c | d) >= 0 && a < 256 && b < 256 && c < 256 && d < 256) {
    PP_NetAddress_IPv4 v; v.port = static_cast<uint16_t>(porta >> 8 | porta << 8);    // ordine di rete
    v.addr[0] = a; v.addr[1] = b; v.addr[2] = c; v.addr[3] = d; Collega(pp::NetAddress(pp::InstanceHandle(ponte), v)); return;
  }
  PP_HostResolver_Hint h = {PP_NETADDRESS_FAMILY_IPV4, 0}; r = pp::HostResolver(pp::InstanceHandle(ponte));
  int32_t e = r.Resolve(host.c_str(), porta, h, fab.NewCallback(&Presa::Risolto)); if (e != PP_OK_COMPLETIONPENDING) Rotto(e);
}
void Presa::Risolto(int32_t e) { if (e != PP_OK || !r.GetNetAddressCount()) { Rotto(e ? e : PP_ERROR_NAME_NOT_RESOLVED); return; } Collega(r.GetNetAddress(0)); }
void Presa::Collega(const pp::NetAddress& a) {
  if (!pp::TCPSocket::IsAvailable()) { Rotto(PP_ERROR_NOTSUPPORTED); return; }
  s = pp::TCPSocket(pp::InstanceHandle(ponte)); int32_t e = s.Connect(a, fab.NewCallback(&Presa::Collegato)); if (e != PP_OK_COMPLETIONPENDING) Rotto(e);
}
void Presa::Collegato(int32_t e) { if (e != PP_OK) { Rotto(e); return; } aperta = true; ponte->Di("aperto", id); Scrivi(); Leggi(); }
void Presa::Leggi() {
  if (!aperta || legge || sospeso >= CREDITO) return;
  legge = true; int32_t e = s.Read(&in[0], PEZZO, fab.NewCallback(&Presa::Letto)); if (e != PP_OK_COMPLETIONPENDING) { legge = false; aperta = false; Rotto(e); }
}
void Presa::Letto(int32_t n) { legge = false; if (n <= 0) { aperta = false; Rotto(n); return; } sospeso += n; ponte->Dai(id, &in[0], n); Leggi(); }
void Presa::Scrivi() {
  if (!aperta || scrive || out.empty()) return;
  scrive = true; int32_t e = s.Write(&out.front()[0], out.front().size(), fab.NewCallback(&Presa::Scritto)); if (e != PP_OK_COMPLETIONPENDING) { scrive = false; aperta = false; Rotto(e); }
}
void Presa::Scritto(int32_t n) {
  scrive = false; if (n <= 0) { aperta = false; Rotto(n); return; }
  Byte& b = out.front(); if (static_cast<size_t>(n) >= b.size()) out.pop_front(); else b.erase(b.begin(), b.begin() + n);
  Scrivi();
}

class Modulo : public pp::Module { public: virtual pp::Instance* CreateInstance(PP_Instance i) { return new Ponte(i); } };
namespace pp { Module* CreateModule() { return new Modulo(); } }
