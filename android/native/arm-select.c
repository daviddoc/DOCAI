#include <sys/auxv.h>
#include <asm/hwcap.h>
#include <stdatomic.h>
#include <stddef.h>
// A single mapped library. The baseline path stays valid on older ARM64 devices.
static atomic_int enabled;
int docai_dot_select(int allow){
 int active=allow && (getauxval(AT_HWCAP)&HWCAP_ASIMDDP);
 atomic_store_explicit(&enabled,active,memory_order_relaxed);
 return active;
}
#define ARGS int n,float*s,size_t bs,const void*x,size_t bx,const void*y,size_t by,int nr
#define WRAP(fn) \
 extern void __real_##fn(ARGS); \
 extern void docdot_##fn(ARGS); \
 void __wrap_##fn(ARGS){ \
  if(atomic_load_explicit(&enabled,memory_order_relaxed))docdot_##fn(n,s,bs,x,bx,y,by,nr); \
  else __real_##fn(n,s,bs,x,bx,y,by,nr); \
 }
WRAP(ggml_vec_dot_q4_K_q8_K)
WRAP(ggml_vec_dot_q5_K_q8_K)
WRAP(ggml_vec_dot_q6_K_q8_K)
WRAP(ggml_vec_dot_q4_0_q8_0)
WRAP(ggml_vec_dot_q8_0_q8_0)
