// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import java.io.InterruptedIOException;import java.util.concurrent.*;import java.util.concurrent.locks.*;import java.util.function.BooleanSupplier;
/** One HTTP request at a time per onion service, including redirects and robots requests. */
public final class HostLimiter {
 static final class State {final ReentrantLock lock=new ReentrantLock(true);long lastStart;}
 private final ConcurrentMap<String,State> hosts=new ConcurrentHashMap<>();
 public final class Lease implements AutoCloseable {private State state;Lease(State s){state=s;}public void close(){if(state!=null){state.lock.unlock();state=null;}}}
 public Lease acquire(String host,long delayMs,BooleanSupplier cancelled)throws Exception {
  String service=host.substring(Math.max(0,host.length()-62));State s=hosts.computeIfAbsent(service,h->new State());
  while(!s.lock.tryLock(100,TimeUnit.MILLISECONDS)){if(cancelled.getAsBoolean())throw new InterruptedIOException("Stopped");}
  boolean owned=true;try{
   long now=System.nanoTime();long until=s.lastStart+Math.max(0,delayMs)*1000000L;
   while(s.lastStart!=0&&now<until){if(cancelled.getAsBoolean())throw new InterruptedIOException("Stopped");long wait=Math.min(100,Math.max(1,(until-now)/1000000L));Thread.sleep(wait);now=System.nanoTime();}
   if(cancelled.getAsBoolean())throw new InterruptedIOException("Stopped");s.lastStart=System.nanoTime();Lease lease=new Lease(s);owned=false;return lease;
  }finally{if(owned)s.lock.unlock();}
 }
}
