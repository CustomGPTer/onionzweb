// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import android.app.*;import android.content.*;import android.os.*;
public final class CrawlService extends Service {
 volatile boolean ownsCrawl=false;int generation=0,lastStartId=0;
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent i,int f,int id){lastStartId=id;
  if(i!=null&&"pause".equals(i.getAction())){if(App.app.crawler!=null)App.app.crawler.stop();stopSelf();return START_NOT_STICKY;}
  NotificationManager nm=getSystemService(NotificationManager.class);nm.createNotificationChannel(new NotificationChannel("crawl","Crawl progress",NotificationManager.IMPORTANCE_LOW));
  PendingIntent open=PendingIntent.getActivity(this,0,new Intent(this,MainActivity.class),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  PendingIntent pause=PendingIntent.getService(this,1,new Intent(this,CrawlService.class).setAction("pause"),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
  Notification n=new Notification.Builder(this,"crawl").setSmallIcon(NotifyIcon.get(this)).setContentTitle("OnionzWeb is crawling through Tor").setContentText("Onion-only • text-only • encrypted local index").setContentIntent(open).setOngoing(true).addAction(new Notification.Action.Builder(null,"Pause",pause).build()).build();startForeground(1,n);
  if(App.app.crawler==null){stopSelf();return START_NOT_STICKY;}if(App.app.crawler.running){if(!ownsCrawl){stopForeground(STOP_FOREGROUND_REMOVE);stopSelf(id);}return START_NOT_STICKY;}ownsCrawl=true;final int ticket=++generation;App.app.crawler.start(i!=null&&i.getBooleanExtra("refresh",false),()->getMainExecutor().execute(()->{if(ticket!=generation)return;ownsCrawl=false;stopForeground(STOP_FOREGROUND_REMOVE);stopSelf(lastStartId);}));return START_NOT_STICKY;
 }
 @Override public void onDestroy(){if(ownsCrawl&&App.app.crawler!=null)App.app.crawler.stop();super.onDestroy();}
 @Override public void onTimeout(int startId,int fgsType){if(App.app.crawler!=null)App.app.crawler.stop();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();}
}
