// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import java.net.URI;
import java.util.*;
import java.util.regex.*;
/** Pure, host-testable policy and query parsing. No network operations. */
public final class Core {
 public static final long MIB=1024L*1024L;
 public static String onion(String raw,String base) {
  try {
   if(raw==null||raw.length()>4096)return null;
   raw=raw.trim(); if(raw.isEmpty()||raw.matches("(?s).*[\\x00-\\x20\\\\].*"))return null;
   URI u=base==null?new URI(raw.contains("://")?raw:"http://"+raw):new URI(base).resolve(raw);
   String s=u.getScheme(),h=u.getHost();
   if(s==null||h==null||u.getRawUserInfo()!=null||!(s.equalsIgnoreCase("http")||s.equalsIgnoreCase("https")))return null;
   h=h.toLowerCase(Locale.ROOT);if(!h.endsWith(".onion"))return null;String[] labels=h.split("\\.");
   if(labels.length<2||!labels[labels.length-1].equals("onion"))return null;
   if(!labels[labels.length-2].matches("[a-z2-7]{56}"))return null;
   for(int i=0;i<labels.length-2;i++)if(!labels[i].matches("[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?"))return null;
   int p=u.getPort();if(p!=-1&&p!=80&&p!=443)return null;
   String path=u.getRawPath();if(path==null||path.isEmpty())path="/";
   return (s.toLowerCase(Locale.ROOT)+"://"+h+(p==-1?"":":"+p)+path+(u.getRawQuery()==null?"":"?"+u.getRawQuery())).replaceAll("#.*$","");
  }catch(Exception e){return null;}
 }
 public static String host(String url){return URI.create(url).getHost();}
 public static long pageLimit(int progress){return progress>=1000?0:Math.max(10,Math.round(10*Math.pow(10000,Math.max(0,progress)/999.0)));}
 public static int pageProgress(long pages){return pages==0?1000:Math.max(0,Math.min(999,(int)Math.round(Math.log(Math.max(10,pages)/10.0)/Math.log(10000)*999)));}
 public static long storageMB(int progress){return 200+Math.max(0,Math.min(980,progress))*10L;}
 public static class Query {
  public final List<String> terms=new ArrayList<>(), excluded=new ArrayList<>();public String site="";
  public Query(String raw){
   Matcher m=Pattern.compile("(-?)(?:\"([^\"]+)\"|(\\S+))").matcher(raw==null?"":raw.substring(0,Math.min(500,raw.length())));
   while(m.find()){
    String v=(m.group(2)!=null?m.group(2):m.group(3)).toLowerCase(Locale.ROOT);
    if(v.startsWith("site:")&&m.group(1).isEmpty()){String h=v.substring(5);if(h.matches("[a-z2-7]{56}\\.onion"))site=h;continue;}
    v=v.replaceAll("[^\\p{L}\\p{N} ]"," ").trim().replaceAll("\\s+"," "); if(v.isEmpty())continue;
    (m.group(1).isEmpty()?terms:excluded).add(v);if(terms.size()+excluded.size()>=20)break;
   }
  }
  public String fts(){List<String>a=new ArrayList<>();for(String t:terms)a.add("\""+t+"\"");return String.join(" AND ",a);}
 }
 public static class Robots {
  final List<String> allow=new ArrayList<>(),deny=new ArrayList<>(); public int delay=2;
  public Robots(String text){
   List<String> general=new ArrayList<>(),specific=new ArrayList<>();List<String> agents=new ArrayList<>(),rules=new ArrayList<>();boolean started=false;
   for(String line:(text+"\nUser-agent: END\n").split("\\r?\\n")){
    line=line.split("#",2)[0].trim();int c=line.indexOf(':');if(c<0)continue;
    String k=line.substring(0,c).trim().toLowerCase(Locale.ROOT),v=line.substring(c+1).trim();
    if(k.equals("user-agent")){if(started){collect(agents,rules,general,specific);agents.clear();rules.clear();started=false;}agents.add(v.toLowerCase(Locale.ROOT));}
    else if(!agents.isEmpty()){rules.add(k+":"+v);started=true;}
   }
   for(String r:(specific.isEmpty()?general:specific)){int c=r.indexOf(':');String k=r.substring(0,c),v=r.substring(c+1);
    if(k.equals("allow")&&!v.isEmpty())allow.add(v);if(k.equals("disallow")&&!v.isEmpty())deny.add(v);
    if(k.equals("crawl-delay"))try{delay=Math.max(delay,Math.min(120,(int)Math.ceil(Double.parseDouble(v))));}catch(Exception e){}
   }
  }
  static void collect(List<String>a,List<String>r,List<String>g,List<String>s){if((a.contains("onionzbot")||a.contains("onionzwebbot")))s.addAll(r);else if(a.contains("*"))g.addAll(r);}
  private int match(String path,String rule){StringBuilder p=new StringBuilder("^");boolean end=rule.endsWith("$");String r=end?rule.substring(0,rule.length()-1):rule;for(String bit:r.split("\\*",-1)){if(p.length()>1)p.append(".*");p.append(Pattern.quote(bit));}if(end)p.append('$');return Pattern.compile(p.toString()).matcher(path).find()?r.replace("*","").length():-1;}
  public boolean permits(String path){int a=-1,d=-1;for(String r:allow)a=Math.max(a,match(path,r));for(String r:deny)d=Math.max(d,match(path,r));return d<0||a>=d;}
 }
}
