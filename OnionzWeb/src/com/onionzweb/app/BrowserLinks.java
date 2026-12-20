// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import java.net.URI;
import java.net.URLDecoder;
import java.util.Locale;
/** Pure, host-testable rules for links, new tabs, site-change warnings and download names. */
final class BrowserLinks {
 enum NewWindow { OPEN_TAB, ASK, BLOCK }
 private BrowserLinks(){}

 /** A page asked for a new window. Taps on script-free pages are links; pages running scripts must be confirmed. */
 static NewWindow newWindow(boolean userGesture,boolean scriptsAllowed,String uri){
  if(!userGesture||BrowserPolicy.url(uri)==null)return NewWindow.BLOCK;
  return scriptsAllowed?NewWindow.ASK:NewWindow.OPEN_TAB;
 }

 /** True only when both addresses are onion pages on different onion services. */
 static boolean crossSite(String fromService,String toUrl){
  if(fromService==null||fromService.isEmpty()||BrowserPolicy.url(toUrl)==null)return false;
  String to=BrowserPolicy.service(toUrl);
  return !to.isEmpty()&&!to.equals(fromService);
 }

 /** "abcd efgh … .onion" so a 56-character address can be checked in small pieces. */
 static String chunked(String service){
  if(service==null||!service.endsWith(".onion"))return "";
  String name=service.substring(0,service.length()-6);
  StringBuilder b=new StringBuilder();
  for(int i=0;i<name.length();i+=4){if(b.length()>0)b.append(' ');b.append(name,i,Math.min(name.length(),i+4));}
  return b.append(".onion").toString();
 }

 static boolean hasCode(String url){try{URI u=new URI(url);return u.getRawQuery()!=null&&!u.getRawQuery().isEmpty();}catch(Exception e){return false;}}

 /** Removes the query and fragment; returns null for anything that is not a permitted onion address. */
 static String withoutCode(String url){
  String u=BrowserPolicy.url(url);if(u==null)return null;
  int q=u.indexOf('?');return q<0?u:u.substring(0,q);
 }

 /** Filename from Content-Disposition (RFC 6266 filename* preferred), else the last path segment. */
 static String downloadName(String contentDisposition,String url){
  String name=null;
  if(contentDisposition!=null){
   String star=parameter(contentDisposition,"filename*");
   if(star!=null){int tick=star.indexOf("''");String enc=tick>0?star.substring(0,tick):"UTF-8";String value=tick>=0?star.substring(tick+2):star;
    try{name=URLDecoder.decode(value.replace("+","%2B"),enc.isEmpty()?"UTF-8":enc);}catch(Exception e){name=null;}}
   if(name==null)name=parameter(contentDisposition,"filename");
  }
  if(name==null||name.trim().isEmpty()){
   try{String path=new URI(url).getPath();if(path!=null){int s=path.lastIndexOf('/');name=s>=0?path.substring(s+1):path;}}catch(Exception e){name=null;}
  }
  return safeName(name);
 }

 static String safeName(String raw){
  if(raw==null)return "download";
  String n=raw.replace('\\','/');int s=n.lastIndexOf('/');if(s>=0)n=n.substring(s+1);
  n=n.replaceAll("[^\\p{L}\\p{N}._ -]","_").trim();
  while(n.startsWith("."))n=n.substring(1);
  if(n.length()>100){int dot=n.lastIndexOf('.');String ext=dot>0&&n.length()-dot<=10?n.substring(dot):"";n=n.substring(0,100-ext.length())+ext;}
  return n.isEmpty()?"download":n;
 }

 private static String parameter(String header,String key){
  String lower=header.toLowerCase(Locale.ROOT),k=key.toLowerCase(Locale.ROOT);
  int from=0;
  while(true){
   int i=lower.indexOf(k,from);if(i<0)return null;
   boolean boundary=i==0||lower.charAt(i-1)==';'||lower.charAt(i-1)==' '||lower.charAt(i-1)=='\t';
   int j=i+k.length();while(j<header.length()&&header.charAt(j)==' ')j++;
   if(!boundary||j>=header.length()||header.charAt(j)!='='){from=i+k.length();continue;}
   j++;while(j<header.length()&&header.charAt(j)==' ')j++;
   if(j<header.length()&&header.charAt(j)=='"'){
    StringBuilder b=new StringBuilder();
    for(int x=j+1;x<header.length();x++){char c=header.charAt(x);if(c=='\\'&&x+1<header.length()){b.append(header.charAt(++x));continue;}if(c=='"')return b.toString();b.append(c);}
    return b.toString();
   }
   int end=header.indexOf(';',j);return header.substring(j,end<0?header.length():end).trim();
  }
 }
}
