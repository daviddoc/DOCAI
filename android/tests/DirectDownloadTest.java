package es.doca.ia;
public class DirectDownloadTest{
 public static void main(String[] args){
  for(String u:new String[]{"https://github.com/org/repo/releases/download/v1/DOCFilesPlus.apk","https://github.com/org/repo/releases/latest/download/files.zip","https://release-assets.githubusercontent.com/github-production-release-asset/1?sig=a%2Bb%3D","https://example.org/a.APK?file=1&token=A%2Fb"})
   assert DirectDownload.automatic(u)&&DirectDownload.completeLink(u):u;
  for(String u:new String[]{"https://github.com/org/repo/blob/main/file.apk","https://github.com/org/repo/releases/latest","https://chatgpt.com/c/abc?name=file.apk","https://github.com.invalid/org/repo/releases/download/1/a.zip","https://example.org/file.pdf"})
   assert !DirectDownload.automatic(u):u;
  for(String u:new String[]{"blob:https://chatgpt.com/123","data:123","http://example.org/file.apk","https://name@host.test/test.apk","intent://example/file.apk","javascript:alert(1)",null})
   assert !DirectDownload.automatic(u)&&!DirectDownload.completeLink(u):u;
  for(String u:new String[]{"https://github.com/x/a.b/actions/runs/99/artifacts/21","https://github.com/x/y/suites/12/artifacts/42?token=redacted","https://github.com/x/y/actions/artifacts/35"})
   assert DirectDownload.artifact(u)&&!DirectDownload.release(u):u;
  for(String u:new String[]{"https://github.com.invalid/x/y/actions/runs/1/artifacts/2","http://github.com/x/y/actions/runs/1/artifacts/2","https://github.com/x/y/actions/runs/1#artifacts","https://github.com/x/y/actions/runs/1/artifacts/bad","https://github.com/x/y/actions/runs/1/artifacts/2/other"})
   assert !DirectDownload.artifact(u):u;
  String actual="https://github.com/daviddoc/DOCFiles-/releases/download/ultima/DOCFilesPlus.apk";
  assert DirectDownload.release(actual);
  assert actual.equals(DirectDownload.suggestedApk(actual+"apk"));
  assert DirectDownload.suggestedApk(actual)==null;
  assert DirectDownload.suggestedApk(actual+"apk?sig=keep.apkapk")==null;
  assert DirectDownload.suggestedApk(actual.replace("github.com","other.com")+"apk")==null;
  assert DirectDownload.suggestedApk(actual.replace("releases/download","blob")+"apk")==null;
  assert FileIdentity.fromUrl(actual).equals("DOCFilesPlus.apk");
  System.out.println("Direct download routing OK");
 }
}
