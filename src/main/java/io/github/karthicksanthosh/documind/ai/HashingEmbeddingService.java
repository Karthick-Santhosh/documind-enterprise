package io.github.karthicksanthosh.documind.ai;
import org.springframework.stereotype.Service; import java.util.*;
/** Deterministic local embeddings: zero-cost default so the project runs anywhere.
 *  Swap this bean for Ollama/OpenAI/Bedrock embeddings in production (same interface shape). */
@Service public class HashingEmbeddingService {
 public static final int DIM=256;
 public double[] embed(String text){
  double[] v=new double[DIM];
  for(String tok: tokenize(text)){ int h=Math.floorMod(tok.hashCode(),DIM); v[h]+=1.0; }
  double n=Math.sqrt(Arrays.stream(v).map(x->x*x).sum());
  if(n>0) for(int i=0;i<DIM;i++) v[i]/=n;
  return v;
 }
 public static List<String> tokenize(String s){
  return Arrays.stream(s.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")).filter(t->t.length()>2).toList();
 }
 public static double cosine(double[] a,double[] b){
  double d=0; for(int i=0;i<a.length;i++) d+=a[i]*b[i]; return d;
 }
}
