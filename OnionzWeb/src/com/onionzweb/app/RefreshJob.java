// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import android.app.*;import android.app.job.*;import android.content.*;import android.content.pm.PackageManager;import android.os.Build;
/** Scheduled index refresh. Android gives a background job about ten minutes, so a refresh runs as a series of short
 *  jobs: each one carries on from the saved crawl queue, and a follow-up job is booked until the crawl is finished.
 *  Jobs are persisted, so the schedule survives a phone restart. */
public final class RefreshJob extends JobService {
 static final int PERIODIC=10,CONTINUE=11;
 public boolean onStartJob(JobParameters p){
  App a=App.app;if(a==null||a.crawler==null||a.store==null)return false;
  if(!a.store.prefs.getBoolean("background",false)||a.store.prefs.getString("schedule","off").equals("off")){a.store.prefs.edit().putBoolean("refreshPending",false).apply();return false;}
  if(a.crawler.running||a.crawler.browserLease.browsing()){continueLater(this);return false;}
  final boolean resume=a.store.prefs.getBoolean("refreshPending",false);
  if(!resume)a.store.prefs.edit().putBoolean("refreshPending",true).putLong("refreshStart",System.currentTimeMillis()).apply();
  a.crawler.start(!resume,()->{
   String st=a.crawler.state==null?"":a.crawler.state;
   boolean done=st.startsWith("Crawl complete")||st.startsWith("Page limit")||st.startsWith("Add or enable");
   if(done){a.store.prefs.edit().putBoolean("refreshPending",false).apply();finishedNotice(this,a.crawler.indexed);}
   else if(a.store.prefs.getBoolean("refreshPending",false))continueLater(this);
   if(!MainActivity.foreground&&!a.crawler.running)a.crawler.disconnect();
   jobFinished(p,false);
  });
  return true;
 }
 /** Android is ending this run. The crawl stops, progress is kept, and the start callback books the next run. */
 public boolean onStopJob(JobParameters p){App a=App.app;if(a!=null&&a.crawler!=null)a.crawler.stop();return false;}
 static JobInfo.Builder base(Context c,int id){return new JobInfo.Builder(id,new ComponentName(c,RefreshJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED).setRequiresCharging(true).setRequiresBatteryNotLow(true).setPersisted(true);}
 static void continueLater(Context c){JobScheduler j=c.getSystemService(JobScheduler.class);if(j==null)return;j.schedule(base(c,CONTINUE).setMinimumLatency(15*60000L).build());}
 public static void schedule(Context c,Store s){JobScheduler j=c.getSystemService(JobScheduler.class);if(j==null)return;String mode=s.prefs.getString("schedule","off");
  if(mode.equals("off")||!s.prefs.getBoolean("background",false)){j.cancel(PERIODIC);j.cancel(CONTINUE);s.prefs.edit().putBoolean("refreshPending",false).apply();return;}
  long days=mode.equals("daily")?1:7;long period=days*86400000L;JobInfo now=j.getPendingJob(PERIODIC);
  if(now!=null&&now.getIntervalMillis()==period&&now.isPersisted())return;
  j.schedule(base(c,PERIODIC).setPeriodic(period).build());
 }
 static void finishedNotice(Context c,int pages){try{
  if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)return;
  NotificationManager nm=c.getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("refresh","Scheduled refresh",NotificationManager.IMPORTANCE_LOW));
  PendingIntent open=PendingIntent.getActivity(c,2,new Intent(c,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  nm.notify(2,new Notification.Builder(c,"refresh").setSmallIcon(NotifyIcon.get(c)).setContentTitle("Scheduled refresh finished").setContentText(pages==1?"1 page added or updated":pages+" pages added or updated").setContentIntent(open).setAutoCancel(true).build());
 }catch(RuntimeException ignored){}}
}
