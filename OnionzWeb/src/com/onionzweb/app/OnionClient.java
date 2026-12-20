// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import java.io.*;import java.net.*;import java.util.*;import java.util.concurrent.TimeUnit;import java.util.function.*;import okhttp3.*;
/** Only network boundary for website fetching. Tor's own relay connections are upstream. */
public final class OnionClient {
 /** Tor Browser for Android's identity under its fingerprinting protection (engine 153 ESR), so crawled sites cannot single this app out by name. Keep in step with the pinned engine. */
 static final String BROWSER_USER_AGENT="Mozilla/5.0 (Android 10; Mobile; rv:153.0) Gecko/153.0 Firefox/153.0";
 static final String BROWSER_ACCEPT="text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",BROWSER_LANGUAGE="en-US,en;q=0.5";
 public static final class Fetch {public int code;public String url,text,type,robot;}
 public interface RequestGate {void before(String url)throws Exception;default void after(String url){}}
 private final RequestGate gate;
 private final OkHttpClient client;private final BooleanSupplier cancelled;private final BiConsumer<Call,Boolean> callObserver;
 public OnionClient(TorSocket.Connector tor,BooleanSupplier cancel,Consumer<Call> observer){this(tor,cancel,observer,url->{});}
 public OnionClient(TorSocket.Connector tor,BooleanSupplier cancel,Consumer<Call> observer,RequestGate requestGate){
  this(tor,cancel,requestGate,(call,start)->observer.accept(start?call:null));
 }
 public OnionClient(TorSocket.Connector tor,BooleanSupplier cancel,RequestGate requestGate,BiConsumer<Call,Boolean> observer){
  gate=requestGate;
  if(tor==null)throw new IllegalArgumentException("Tor connection unavailable");cancelled=cancel;callObserver=observer;
  client=new OkHttpClient.Builder().proxy(Proxy.NO_PROXY).socketFactory(TorSocket.factory(tor)).dns(h->Collections.singletonList(TorSocket.placeholder(h))).followRedirects(false).followSslRedirects(false).connectTimeout(35,TimeUnit.SECONDS).readTimeout(40,TimeUnit.SECONDS).callTimeout(80,TimeUnit.SECONDS).connectionPool(new ConnectionPool(4,2,TimeUnit.MINUTES)).cookieJar(CookieJar.NO_COOKIES).build();
 }
 public Fetch fetch(String raw,int max)throws Exception{
  String url=Core.onion(raw,null);if(url==null)throw new IOException("Blocked non-onion address");
  for(int i=0;i<6;i++){if(cancelled.getAsBoolean())throw new InterruptedIOException("Stopped");String checked=Core.onion(url,null);if(checked==null)throw new IOException("Blocked non-onion redirect");
   gate.before(checked);try{if(cancelled.getAsBoolean())throw new InterruptedIOException("Stopped");
   Call call=client.newCall(new Request.Builder().url(checked).header("User-Agent",BROWSER_USER_AGENT).header("Accept",BROWSER_ACCEPT).header("Accept-Language",BROWSER_LANGUAGE).build());callObserver.accept(call,true);
   try(Response r=call.execute()){int code=r.code();if(code>=300&&code<400){String dest=r.header("Location");if(dest==null)throw new IOException("Redirect has no destination");url=Core.onion(dest,checked);if(url==null)throw new IOException("Blocked non-onion redirect");continue;}
    Fetch f=new Fetch();f.code=code;f.url=checked;f.type=r.header("Content-Type","");f.robot=String.join(",",r.headers("X-Robots-Tag"));ResponseBody b=r.body();String mime=f.type.toLowerCase(Locale.ROOT);
    if(b==null||!(mime.startsWith("text/")||mime.startsWith("application/xhtml+xml"))){f.text="";return f;}
    if(b.contentLength()>max)throw new IOException("Page exceeds size limit");ByteArrayOutputStream out=new ByteArrayOutputStream();try(InputStream in=b.byteStream()){byte[]buf=new byte[8192];int n;while((n=in.read(buf))!=-1){if(cancelled.getAsBoolean())throw new InterruptedIOException("Stopped");if(out.size()+n>max)throw new IOException("Page exceeds size limit");out.write(buf,0,n);}}
    java.nio.charset.Charset charset=b.contentType()==null?java.nio.charset.StandardCharsets.UTF_8:b.contentType().charset(java.nio.charset.StandardCharsets.UTF_8);f.text=new String(out.toByteArray(),charset);return f;
   }finally{callObserver.accept(call,false);}
   }finally{gate.after(checked);}
  }throw new IOException("Too many redirects");
 }
 public void close(){client.dispatcher().cancelAll();client.connectionPool().evictAll();}

}
