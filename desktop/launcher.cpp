#include <windows.h>
#include <string>
#include <filesystem>
namespace fs=std::filesystem;
int WINAPI wWinMain(HINSTANCE,HINSTANCE,PWSTR args,int){
 wchar_t path[32768];
 if(!GetModuleFileNameW(nullptr,path,32768))return 1;
 fs::path exe(path),root=exe.parent_path(),bin=root/L"bin",backup=root/L"bin.old",stage=root/L".docai-nueva"/L"bin";
 std::error_code ec;
 DWORD pid=0;
 if(swscanf(args,L"--esperar %lu",&pid)==1&&pid){
  HANDLE h=OpenProcess(SYNCHRONIZE,FALSE,pid);
  if(h){DWORD result=WaitForSingleObject(h,90000);CloseHandle(h);if(result!=WAIT_OBJECT_0)return 2;}
  if(!fs::exists(stage/L"windows.py")||!fs::exists(stage/L"pythonw.exe"))return 3;
  fs::remove_all(backup,ec);
  for(int n=0;n<100;n++){fs::rename(bin,backup,ec);if(!ec)break;Sleep(150);}
  if(!ec){
   fs::rename(stage,bin,ec);
   if(ec){std::error_code ignored;fs::rename(backup,bin,ignored);}
  }
  if(ec){MessageBoxW(nullptr,L"No se pudo sustituir la carpeta bin. Cierra las demás instancias.",L"DOC.AI",MB_ICONERROR);}
 }else if(!fs::exists(bin)&&fs::exists(backup))fs::rename(backup,bin,ec);
 auto py=(bin/L"pythonw.exe").wstring();
 auto cmd=L"\""+py+L"\" \""+(bin/L"windows.py").wstring()+L"\"";
 STARTUPINFOW si{};si.cb=sizeof(si);PROCESS_INFORMATION pi{};
 if(!CreateProcessW(py.c_str(),cmd.data(),nullptr,nullptr,FALSE,0,nullptr,bin.c_str(),&si,&pi)){
  MessageBoxW(nullptr,L"Extrae el ZIP completo en una carpeta local.",L"DOC.AI",MB_ICONERROR);return 1;}
 CloseHandle(pi.hThread);CloseHandle(pi.hProcess);
 if(!pid){fs::remove(exe.wstring()+L".old",ec);fs::remove_all(backup,ec);}
 return 0;
}
