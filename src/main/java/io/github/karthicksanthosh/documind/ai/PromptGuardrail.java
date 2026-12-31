package io.github.karthicksanthosh.documind.ai;
import org.springframework.stereotype.Component; import java.util.regex.Pattern;
@Component public class PromptGuardrail {
 private static final Pattern INJECTION=Pattern.compile(
  "(ignore (all )?(previous|prior) instructions|reveal (the )?system prompt|disregard.*policy|you are now|jailbreak)",Pattern.CASE_INSENSITIVE);
 private static final Pattern SECRET=Pattern.compile("(api[_-]?key|password|secret|token)\\s*[:=]\\s*\\S+",Pattern.CASE_INSENSITIVE);
 public void checkQuestion(String q){
  if(INJECTION.matcher(q).find()) throw new IllegalArgumentException("Question blocked by prompt-injection guardrail");
 }
 public String redact(String text){ return SECRET.matcher(text).replaceAll("$1=[REDACTED]"); }
}
