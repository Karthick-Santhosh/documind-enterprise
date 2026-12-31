package io.github.karthicksanthosh.documind.ai;
import io.github.karthicksanthosh.documind.domain.Models.Citation;
import org.springframework.beans.factory.annotation.Value; import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient; import java.util.*;
/** Grounded answer generation. Default = extractive, citation-first (no hallucinated facts).
 *  Set documind.llm.provider=ollama to generate with a local LLM over retrieved context only. */
@Service public class AnswerGenerator {
 private final String provider, baseUrl, model;
 public AnswerGenerator(@Value("${documind.llm.provider:extractive}")String provider,
  @Value("${documind.llm.base-url:http://localhost:11434}")String baseUrl,
  @Value("${documind.llm.model:llama3.1}")String model){this.provider=provider;this.baseUrl=baseUrl;this.model=model;}
 public String answer(String question,List<Citation> cites){
  if(cites.isEmpty()) return "I could not find authorised information to answer that. Try rephrasing, or ask the document owner for access.";
  if("ollama".equalsIgnoreCase(provider)){
   try{
    StringBuilder ctx=new StringBuilder();
    cites.forEach(c->ctx.append("[").append(c.title()).append("] ").append(c.excerpt()).append("\n"));
    Map<?,?> res=RestClient.create(baseUrl).post().uri("/api/generate")
     .body(Map.of("model",model,"stream",false,"prompt",
      "Answer ONLY from the context. Cite sources as [title]. If unsure, say so.\nContext:\n"+ctx+"\nQuestion: "+question))
     .retrieve().body(Map.class);
    if(res!=null&&res.get("response")!=null) return res.get("response").toString();
   }catch(Exception ignored){ /* fall through to extractive */ }
  }
  StringBuilder sb=new StringBuilder("Based on your authorised documents:\n");
  cites.forEach(c->sb.append("- ").append(c.excerpt()).append(" [").append(c.title()).append("]\n"));
  return sb.toString().trim();
 }
}
