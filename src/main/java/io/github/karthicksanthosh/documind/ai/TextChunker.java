package io.github.karthicksanthosh.documind.ai;
import org.springframework.stereotype.Component; import java.util.*;
@Component public class TextChunker {
 /** Overlapping word-window chunking: keeps context at chunk boundaries for retrieval. */
 public List<String> chunk(String text,int size,int overlap){
  String[] words=text.trim().split("\\s+"); List<String> out=new ArrayList<>();
  if(words.length==0||words[0].isBlank()) return out;
  int step=Math.max(1,size-overlap);
  for(int i=0;i<words.length;i+=step){
   out.add(String.join(" ",Arrays.copyOfRange(words,i,Math.min(words.length,i+size))));
   if(i+size>=words.length) break;
  } return out;
 }
}
