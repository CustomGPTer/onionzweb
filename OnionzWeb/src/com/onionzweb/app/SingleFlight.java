// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import java.io.InterruptedIOException;import java.util.concurrent.*;import java.util.function.BooleanSupplier;
/** One robots lookup per hostname per run. Failures are shared rather than repeatedly retried. */
public final class SingleFlight<T> {
 private final ConcurrentMap<String,FutureTask<T>> tasks=new ConcurrentHashMap<>();
 public T get(String key,Callable<T> loader,BooleanSupplier stopped)throws Exception{
  FutureTask<T> fresh=new FutureTask<>(loader);FutureTask<T> task=tasks.putIfAbsent(key,fresh);
  if(task==null){task=fresh;task.run();}
  while(true){if(stopped.getAsBoolean())throw new InterruptedIOException("Stopped");try{
   T result=task.get(100,TimeUnit.MILLISECONDS);
   if(tasks.size()>2000)for(String old:tasks.keySet()){FutureTask<T> f=tasks.get(old);if(!old.equals(key)&&f!=null&&f.isDone()){tasks.remove(old,f);break;}}
   return result;
  }catch(TimeoutException waiting){}catch(ExecutionException e){Throwable cause=e.getCause();if(cause instanceof Exception)throw (Exception)cause;throw new IllegalStateException("Robots lookup failed",cause);}}
 }
}
