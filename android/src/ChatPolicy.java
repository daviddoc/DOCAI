package es.doca.ia;
final class ChatPolicy {
 static int prepareTokens(int context,int output,int cap){
  int room=context-output;
  return room<=128?0:Math.min(cap,room-64);
 }
 static boolean follow(boolean previous,int dy,int remaining,int upThreshold,int downThreshold){
  if(dy<0&&remaining>upThreshold)return false;
  if(dy>0&&remaining<=downThreshold)return true;
  return previous;
 }
}
