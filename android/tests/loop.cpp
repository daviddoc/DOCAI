#include "../native/loop.h"
#include <cassert>
#include <string>
int main(){
 LoopGuard a,b; bool loop=false;
 for(int i=0;i<50;i++){if(a.push(" ",1)||a.push("2",1)){loop=true;break;}}
 assert(loop);
 for(char c:std::string("| País | Capital |\n|-------------------------|-----------------------|\n| España | Madrid |"))assert(!b.push(&c,1));
}
