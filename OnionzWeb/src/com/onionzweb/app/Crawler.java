// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import android.content.*;import android.os.*;import android.net.Uri;
import java.io.*;import java.net.*;import java.util.*;import java.util.concurrent.*;
import okhttp3.*;import org.json.*;import org.jsoup.Jsoup;import org.jsoup.nodes.*;import org.torproject.jni.TorService;
public final class Crawler {
 final Context ctx;final Store store;final ExecutorService worker=Executors.newSingleThreadExecutor();
 volatile TorService tor;volatile boolean bound=false,connecting=false,running=false,cancel=false,connected=false;
 volatile String state="Offline · local search ready",last="";volatile int progress=0,attempted=0,indexed=0;
 volatile Session session;volatile boolean socksReady=false;
 /** Private Unix socket the crawler's Tor listens on. No TCP port exists for other apps to find. */
 File socksFile(){return new File(new File(ctx.getNoBackupFilesDir(),"crawler-tor"),"socks");}
 final android.os.Handler main=new android.os.Handler(android.os.Looper.getMainLooper());final java.security.SecureRandom random=new java.security.SecureRandom();
 volatile long resumeTicket=-1,resumeAt=0;volatile boolean resumeWhenVisible=false;Runnable resumeTask;
 final BrowserCrawlLease browserLease=new BrowserCrawlLease();
 public synchronized void pauseForBrowser(Runnable drained){cancelDelayedResume();if(browserLease.begin(running))stopInternal();worker.execute(()->ctx.getMainExecutor().execute(drained));}
 /** After browsing, wait a random 10–30 minutes before resuming so the crawl gap does not line up with the visit. */
 public synchronized void leaveBrowser(){long ticket=browserLease.end();if(ticket<0)return;long delay=ResumeDelay.pick(random);resumeTicket=ticket;resumeAt=System.currentTimeMillis()+delay;state="Paused for browsing · resumes in about "+Math.max(1,Math.round(delay/60000.0))+" min";
  Runnable task=()->resumeIfStillWanted(ticket);resumeTask=task;main.postDelayed(task,delay);}
 private void resumeIfStillWanted(long ticket){synchronized(this){if(ticket!=resumeTicket||!browserLease.mayResume(ticket))return;MainActivity a=MainActivity.current;if(a==null||!a.visible){resumeWhenVisible=true;state="Paused · resumes when OnionzWeb is next open";return;}
   if(!browserLease.consume(ticket))return;resumeTicket=-1;resumeWhenVisible=false;}start(false,null);}
 /** The app returned to the foreground after a delayed resume came due while it was in the background. */
 public void foregrounded(){long ticket;synchronized(this){if(!resumeWhenVisible)return;ticket=resumeTicket;}resumeIfStillWanted(ticket);}
 private synchronized void cancelDelayedResume(){if(resumeTask!=null)main.removeCallbacks(resumeTask);resumeTask=null;resumeTicket=-1;resumeWhenVisible=false;}
 final ServiceConnection link=new ServiceConnection(){public void onServiceConnected(ComponentName n,IBinder b){tor=((TorService.LocalBinder)b).getService();}public void onServiceDisconnected(ComponentName n){tor=null;connected=false;state="Tor disconnected";stop();}};
 Crawler(Context c,Store s){ctx=c;store=s;}
 public void connect(){if(connected||connecting||running)return;cancel=false;worker.execute(()->{try{ensureTor();}catch(Exception e){state="Connection failed · try again";last=message(e);release();}finally{connecting=false;}});}
 private void ensureTor()throws Exception{
  if(tor!=null&&connected)return;connecting=true;state="Connecting to Tor";
  // SOCKSPort 0 at start-up: the library's own port probe cannot parse a Unix socket. The private socket is added
  // through the control socket once Tor has a circuit (see privateSocks).
  if(!bound){socksReady=false;File cfg=TorService.getTorrc(ctx);try(FileWriter w=new FileWriter(cfg)){w.write("ClientOnly 1\nSOCKSPort 0\nHTTPTunnelPort 0\nDNSPort 0\nSafeSocks 1\nAvoidDiskWrites 1\nSafeLogging 1\n");}bound=ctx.bindService(new Intent(ctx,TorService.class),link,Context.BIND_AUTO_CREATE);if(!bound)throw new IOException("Tor could not start");}
  long until=System.currentTimeMillis()+180000;
  while(System.currentTimeMillis()<until){if(cancel)throw new InterruptedIOException("Stopped");TorService t=tor;
   if(t!=null&&t.getSocksPort()==0&&t.getTorControlConnection()!=null){String boot=t.getInfo("status/bootstrap-phase");if(boot!=null){java.util.regex.Matcher m=java.util.regex.Pattern.compile("PROGRESS=(\\d+)").matcher(boot);if(m.find())progress=Integer.parseInt(m.group(1));}
    if("1".equals(t.getInfo("status/circuit-established"))&&privateSocks(t)){connected=true;connecting=false;progress=100;state="Connected through Tor";return;}}
   Thread.sleep(500);
  }
  throw new IOException("Tor connection timed out. Check your internet connection; this build does not include censorship bridges.");
 }

 public void start(boolean refresh,Runnable finished){synchronized(this){if(running||browserLease.browsing()){if(finished!=null)finished.run();return;}running=true;cancel=false;attempted=0;indexed=0;session=null;}
  worker.execute(()->{try{
   store.seedQueue(refresh);if(store.count("SELECT count(*) FROM queue WHERE state=0")==0){state="Add or enable a starting address";return;}
   ensureTor();if(cancel){state="Paused · progress saved";return;}TorService t=tor;if(t==null||!socksReady)throw new IOException("Tor is unavailable");
   Session s=new Session(LocalTorChannel.to(socksFile()));session=s;state="Crawling";
   CrawlRunner.End end=s.runner.run(new CrawlRunner.Queue(){
    public CrawlRunner.Work take(Set<String> busy)throws Exception{return store.claim(busy);}
    public boolean pending(){return store.count("SELECT count(*) FROM queue WHERE state=0")>0;}
    public void requeue(CrawlRunner.Work w){store.requeue(w.id);}
   },w->process(s,w),()->parallelism(),()->store.prefs.getLong("pageLimit",1000),()->!cancel&&store.capacity(),s::abort);
   attempted=s.runner.processed.get();indexed=s.runner.saved.get();
   switch(end){case LIMIT:state="Page limit reached";break;case STORAGE:state=cancel?"Paused · progress saved":"Paused · storage limit or low device space";break;case PAUSED:state="Paused · progress saved";break;case FAILED:state="Paused · worker error ("+s.runner.error+")";break;default:state="Crawl complete";}
  }catch(Exception e){state="Paused · "+message(e);if(!connected)release();}finally{
   Session s=session;if(s!=null){s.abort();attempted=s.runner.processed.get();indexed=s.runner.saved.get();}
   store.resetActive();connecting=false;running=false;store.prefs.edit().putLong("lastCrawl",System.currentTimeMillis()).apply();if(finished!=null)finished.run();
  }});
 }
 /** Opens Tor's onion-only SOCKS listener on a Unix socket file in a 0700 directory, readable by this app only. */
 private boolean privateSocks(TorService t)throws Exception{
  File f=socksFile();String path=f.getAbsolutePath();String listeners=t.getInfo("net/listeners/socks");
  if(listeners!=null&&listeners.contains(path)&&f.exists()){socksReady=true;return true;}
  File dir=f.getParentFile();if(!dir.isDirectory()&&!dir.mkdirs())throw new IOException("Could not prepare the crawler's Tor socket");android.system.Os.chmod(dir.getAbsolutePath(),0700);
  if(f.exists()&&!f.delete())throw new IOException("Could not replace a stale crawler Tor socket");
  t.getTorControlConnection().setConf("SocksPort","unix:"+path+" OnionTrafficOnly");
  listeners=t.getInfo("net/listeners/socks");socksReady=listeners!=null&&listeners.contains(path)&&!listeners.contains("127.0.0.1")&&!listeners.contains("[::1]");
  if(!socksReady)throw new IOException("Tor did not open the private crawler socket");return true;
 }
 private int parallelism(){return Math.max(1,Math.min(CrawlRunner.MAX_PARALLEL,store.prefs.getInt("parallelism",CrawlRunner.DEFAULT_PARALLEL)));}
 private boolean process(Session s,CrawlRunner.Work item){
  long id=item.id;String url=item.url;int depth=item.depth;s.urls.add(url);last=Core.host(url);
  try{if(s.stopped()){store.requeue(id);return false;}OnionClient.Fetch f=s.pages.fetch(url,1048576);
     if(f.code<200||f.code>=300)throw new IOException("HTTP "+f.code);
     String type=f.type.toLowerCase(Locale.ROOT);if(!(type.contains("text/html")||type.contains("application/xhtml+xml")||type.contains("text/plain"))){store.done(id,4,"Non-text content skipped");return false;}
     synchronized(s.parseLock){if(s.stopped()){store.requeue(id);return false;}
     Document doc=Jsoup.parse(f.text,f.url);StringBuilder metaTags=new StringBuilder(f.robot.toLowerCase(Locale.ROOT));for(Element tag:doc.select("meta[name]")){if(tag.attr("name").equalsIgnoreCase("robots")||tag.attr("name").equalsIgnoreCase("onionzbot"))metaTags.append(",").append(tag.attr("content").toLowerCase(Locale.ROOT));}String meta=metaTags.toString();
     boolean noindex=meta.contains("noindex")||meta.matches(".*\\bnone\\b.*"),nofollow=meta.contains("nofollow")||meta.matches(".*\\bnone\\b.*");
     if(!nofollow){java.util.Set<String> discovered=new java.util.LinkedHashSet<>();int n=0;for(Element el:doc.select("a[href]")){String next=Core.onion(el.attr("href"),f.url);if(next!=null&&!binary(next)){discovered.add(next);if(++n>=5000)break;}}
      java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?:https?://)?(?:[a-z0-9-]+\\.)*[a-z2-7]{56}\\.onion(?:/[^\\s<>\"']*)?").matcher(doc.text());while(m.find()&&n++<5000){String next=Core.onion(m.group(),null);if(next!=null)discovered.add(next);}if(!s.stopped())store.enqueueMany(discovered,depth+1);}
     String title=doc.title();if(title.length()>500)title=title.substring(0,500);doc.select("script,style,noscript,svg,iframe,object,embed,form,nav,footer").remove();String body=doc.body()==null?doc.text():doc.body().text();if(body.length()>250000)body=body.substring(0,250000);
     if(s.stopped()){store.requeue(id);return false;}boolean saved=false;if(noindex)store.removePage(f.url);else saved=store.save(f.url,title,body);store.done(id,2,noindex?"Page requests no indexing":"");return saved;}

  }catch(Exception e){if(s.stopped()){store.requeue(id);return false;}store.done(id,message(e).equals("Excluded by robots.txt")?4:3,message(e));return false;}
  finally{s.urls.remove(url);}
 }
 private boolean binary(String u){String p=Uri.parse(u).getPath();return p!=null&&p.toLowerCase(Locale.ROOT).matches(".*\\.(?:jpg|jpeg|gif|png|webp|svg|mp4|mkv|mp3|wav|pdf|zip|exe|apk|7z|rar|woff2?|css|js)$");}
 final class Session {
  final Object parseLock=new Object();final CrawlRunner runner=new CrawlRunner();final HostLimiter limiter=new HostLimiter();final SingleFlight<Core.Robots> rules=new SingleFlight<>();
  final Set<Call> calls=ConcurrentHashMap.newKeySet();final Set<String> urls=ConcurrentHashMap.newKeySet();final OnionClient pages,policies;
  Session(TorSocket.Connector tor){pages=new OnionClient(tor,this::stopped,gate(false),this::track);policies=new OnionClient(tor,this::stopped,gate(true),this::track);}
  boolean stopped(){return cancel||runner.stopped();}
  void track(Call call,boolean start){if(start){calls.add(call);if(stopped())call.cancel();}else calls.remove(call);}
  void abort(){runner.cancel();for(Call c:calls)c.cancel();pages.close();policies.close();}
  Core.Robots rulesFor(String url)throws Exception{
   String host=Core.host(url);return rules.get(host,()->{
    OnionClient.Fetch f=policies.fetch(new URI(url).resolve("/robots.txt").toString(),262144);
    if(f.code==404||f.code==410)return new Core.Robots("");if(f.code==401||f.code==403)return new Core.Robots("User-agent: *\nDisallow: /");
    if(f.code>=200&&f.code<300)return new Core.Robots(f.text);throw new IOException("robots.txt unavailable ("+f.code+")");
   },this::stopped);
  }
  OnionClient.RequestGate gate(boolean policy){return new OnionClient.RequestGate(){
   final ThreadLocal<HostLimiter.Lease> leases=new ThreadLocal<>();
   public void before(String url)throws Exception{
    int seconds=2;if(!policy){Core.Robots rule=rulesFor(url);URI uri=new URI(url);String path=uri.getRawPath()+(uri.getRawQuery()==null?"":"?"+uri.getRawQuery());if(!rule.permits(path))throw new IOException("Excluded by robots.txt");seconds=rule.delay;}
    leases.set(limiter.acquire(Core.host(url),seconds*1000L,Session.this::stopped));
   }
   public void after(String url){HostLimiter.Lease lease=leases.get();leases.remove();if(lease!=null)lease.close();}
  };}
 }
 public synchronized void stop(){browserLease.manualStop();cancelDelayedResume();stopInternal();}
 private void stopInternal(){cancel=true;Session s=session;if(s!=null)s.abort();}
 private void release(){if(bound){try{ctx.unbindService(link);}catch(Exception e){}bound=false;}tor=null;connected=false;connecting=false;socksReady=false;progress=0;}
 public void releaseBrowserTransport(){worker.execute(()->{release();});}
 public void disconnect(){stop();worker.execute(()->{release();state="Offline · local search ready";});}
 public JSONObject status()throws Exception{
  Session s=session;JSONArray urls=new JSONArray();if(s!=null)for(String u:s.urls)urls.put(u);
  return new JSONObject().put("running",running).put("connecting",connecting).put("connected",connected).put("progress",progress).put("state",state).put("last",last)
   .put("attempted",s==null?attempted:s.runner.processed.get()).put("indexed",s==null?indexed:s.runner.saved.get()).put("parallelism",parallelism())
   .put("activeWorkers",s==null?0:s.runner.active.get()).put("activeRequests",s==null?0:s.calls.size()).put("activeUrls",urls);
 }
 static String message(Exception e){String s=e.getMessage();if(s==null)s=e.getClass().getSimpleName();return s.substring(0,Math.min(200,s.length()));}
}
