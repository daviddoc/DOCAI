#pragma once
#include <string>
#include <cctype>
// Reject runaways such as " 2 2 2 ..." without treating Markdown table borders as text.
class LoopGuard {
 std::string tail;
 public:
 bool push(const char *p,int n){
  tail.append(p,n);
  if(tail.size()>512)tail.erase(0,tail.size()-512);
  const size_t end=tail.size();
  for(size_t size=1;size<=32;size++){
   size_t copies=size==1?24:size<=4?12:9;
   if(size*copies>end)break;
   size_t start=end-size;
   if(tail.compare(start-size,size,tail,start,size))continue;
   bool word=false;
   for(size_t k=start;k<end;k++){unsigned char c=tail[k];if(std::isalnum(c)||c>=128)word=true;}
   if(!word)continue;
   size_t i=2;while(i<copies&&!tail.compare(start-i*size,size,tail,start,size))++i;
   if(i==copies)return true;
  }
  return false;
 }
};
