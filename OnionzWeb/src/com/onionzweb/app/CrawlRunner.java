// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import java.util.*;import java.util.concurrent.*;import java.util.concurrent.atomic.*;import java.util.function.*;
/** Bounded, host-fair dispatcher. Claims and counters are owned by one coordinator. */
public final class CrawlRunner {
 public static final int MAX_PARALLEL=6,DEFAULT_PARALLEL=4;
 public static final class Work {
  public final long id;public final String url,service;public final int depth;
  public Work(long id,String url,int depth){this.id=id;this.url=url;this.depth=depth;String host=Core.host(url);service=host.substring(Math.max(0,host.length()-62));}
 }
 public interface Queue {Work take(Set<String> busyServices)throws Exception;boolean pending()throws Exception;void requeue(Work work)throws Exception;}
 public interface Processor {boolean process(Work work)throws Exception;}
 public enum End {COMPLETE,LIMIT,STORAGE,PAUSED,FAILED}
 public final AtomicInteger processed=new AtomicInteger(),saved=new AtomicInteger(),active=new AtomicInteger();
 private final AtomicBoolean stop=new AtomicBoolean();
 public volatile String error="";
 public boolean stopped(){return stop.get()||Thread.currentThread().isInterrupted();}
 public void cancel(){stop.set(true);}
 public End run(Queue queue,Processor processor,IntSupplier parallel,LongSupplier budget,BooleanSupplier space,Runnable abort)throws Exception{
  ExecutorService pool=Executors.newFixedThreadPool(MAX_PARALLEL);
  CompletionService<Boolean> completed=new ExecutorCompletionService<>(pool);
  Map<Future<Boolean>,Work> flying=new HashMap<>();Set<String> busy=new HashSet<>();End end=End.COMPLETE;boolean queueDry=false;
  try{
   outer:while(!stopped()){
    int slots=Math.max(1,Math.min(MAX_PARALLEL,parallel.getAsInt()));long limit=budget.getAsLong();
    while(!stopped()&&!queueDry&&flying.size()<slots&&(limit==0||processed.get()+flying.size()<limit)){
     Work w=queue.take(Collections.unmodifiableSet(busy));if(w==null){queueDry=true;break;}
     if(!space.getAsBoolean()){queue.requeue(w);end=End.STORAGE;break outer;}
     if(stopped()){queue.requeue(w);break;}
     busy.add(w.service);Future<Boolean> f=completed.submit(()->{if(stopped())return false;return processor.process(w);});flying.put(f,w);active.set(flying.size());
    }
    if(flying.isEmpty()){
     if(stopped()){end=End.PAUSED;break;}
     end=(limit>0&&processed.get()>=limit)?End.LIMIT:End.COMPLETE;break;
    }
    Future<Boolean> f=completed.poll(100,TimeUnit.MILLISECONDS);if(f==null)continue;
    queueDry=false;Work w=flying.remove(f);busy.remove(w.service);active.set(flying.size());
    try{boolean wrote=f.get();if(stopped())queue.requeue(w);else{processed.incrementAndGet();if(wrote)saved.incrementAndGet();}}
    catch(ExecutionException failure){queue.requeue(w);Throwable cause=failure.getCause();error=cause==null?"Worker failed":cause.getClass().getSimpleName();end=stop.get()?End.PAUSED:End.FAILED;break;}
   }
   if(stop.get()&&end==End.COMPLETE)end=End.PAUSED;
   return end;
  }finally{
   stop.set(true);abort.run();pool.shutdownNow();boolean interrupted=false;
   while(!pool.isTerminated()){try{pool.awaitTermination(200,TimeUnit.MILLISECONDS);}catch(InterruptedException e){interrupted=true;}}
   // A worker may have committed just before pause: the queue adapter only resets state=1.
   for(Work w:flying.values())queue.requeue(w);active.set(0);if(interrupted)Thread.currentThread().interrupt();
  }
 }
}
