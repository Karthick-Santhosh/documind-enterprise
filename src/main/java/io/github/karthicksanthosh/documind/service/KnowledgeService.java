package io.github.karthicksanthosh.documind.service;
import io.github.karthicksanthosh.documind.ai.*; import io.github.karthicksanthosh.documind.domain.Models.*;
import org.springframework.stereotype.Service; import java.time.Instant; import java.util.*; import java.util.concurrent.*;
@Service public class KnowledgeService {
 private final Map<String,DocumentRecord> docs=new ConcurrentHashMap<>();
 private final List<Chunk> chunks=new CopyOnWriteArrayList<>();
 private final List<AuditEvent> audit=new CopyOnWriteArrayList<>();
 private final TextChunker chunker; private final HashingEmbeddingService embeddings;
 private final PromptGuardrail guardrail; private final AnswerGenerator generator;
 public KnowledgeService(TextChunker c,HashingEmbeddingService e,PromptGuardrail g,AnswerGenerator a){
  chunker=c;embeddings=e;guardrail=g;generator=a;}
 public DocumentRecord ingest(String title,String content,String dept,Set<Role> roles,String actor){
  String id=UUID.randomUUID().toString();
  List<String> parts=chunker.chunk(guardrail.redact(content),180,40);
  parts.forEach(p->chunks.add(new Chunk(UUID.randomUUID().toString(),id,title,p,embeddings.embed(p),roles,dept)));
  DocumentRecord d=new DocumentRecord(id,title,dept,roles,actor,Instant.now(),parts.size());
  docs.put(id,d); log(actor,"DOCUMENT_INGESTED",title+" ("+parts.size()+" chunks)"); return d;
 }
 public List<DocumentRecord> visibleDocuments(Set<Role> roles){
  return docs.values().stream().filter(d->canAccess(roles,d.allowedRoles())).toList();
 }
 public boolean delete(String id,Set<Role> roles,String actor){
  DocumentRecord d=docs.get(id);
  if(d==null||!roles.contains(Role.ADMIN)) return false;
  docs.remove(id); chunks.removeIf(c->c.documentId().equals(id)); log(actor,"DOCUMENT_DELETED",d.title()); return true;
 }
 public record ChatResult(String answer,List<Citation> citations,long latencyMs){}
 public ChatResult chat(String question,Set<Role> roles,String actor,int topK){
  long t0=System.currentTimeMillis(); guardrail.checkQuestion(question);
  double[] q=embeddings.embed(question);
  // IAM-aware retrieval: ACL filter BEFORE ranking, so unauthorised chunks never reach the LLM.
  List<Citation> cites=chunks.stream().filter(c->canAccess(roles,c.allowedRoles()))
   .map(c->new Citation(c.documentId(),c.title(),excerpt(c.text()),HashingEmbeddingService.cosine(q,c.embedding())))
   .filter(c->c.score()>0.05).sorted(Comparator.comparingDouble(Citation::score).reversed())
   .limit(Math.max(1,Math.min(topK,10))).toList();
  String ans=generator.answer(question,cites);
  log(actor,"CHAT_QUERY","citations="+cites.size());
  return new ChatResult(ans,cites,System.currentTimeMillis()-t0);
 }
 static boolean canAccess(Set<Role> user,Set<Role> allowed){
  return user.contains(Role.ADMIN)||!Collections.disjoint(user,allowed);
 }
 private String excerpt(String s){return s.length()<=320?s:s.substring(0,320)+"...";}
 public void log(String actor,String action,String detail){audit.add(new AuditEvent(Instant.now(),actor,action,detail));}
 public List<AuditEvent> audit(){return List.copyOf(audit);}
 /** Built-in RAG evaluation: retrieval hit-rate on a golden question set. */
 public Map<String,Object> evaluate(Set<Role> roles){
  List<String[]> golden=List.of(
   new String[]{"What is the remote work policy?","remote"},
   new String[]{"How many annual leave days?","leave"},
   new String[]{"What is the incident escalation process?","incident"});
  int hits=0;
  for(String[] g:golden){
   ChatResult r=chat(g[0],roles,"evaluation",5);
   if(r.citations().stream().anyMatch(c->c.excerpt().toLowerCase().contains(g[1]))) hits++;
  }
  return Map.of("goldenQuestions",golden.size(),"retrievalHits",hits,
   "hitRate",golden.isEmpty()?0:(double)hits/golden.size());
 }
}
