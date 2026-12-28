package es.doca.ia;
import java.util.regex.Pattern;
final class GenerationCheck {
 private static final Pattern LOOP=Pattern.compile("^(?:[-*•]\\s*)?([\\p{L}\\p{N}]{1,14})(?:\\s+\\1){10,}[.!…]?\\s*$");
 static boolean unusable(String text){
  return text!=null&&LOOP.matcher(text.trim()).matches();
 }
}
