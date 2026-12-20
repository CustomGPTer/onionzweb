// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import android.app.Application;
public class App extends Application {
 public static App app;public Store store;public Crawler crawler;public volatile String fatal="";
 @Override public void onCreate(){super.onCreate();app=this;if(!getPackageName().equals(Application.getProcessName()))return;try{BrowserFiles.cleanStale(this);store=new Store(this);crawler=new Crawler(this,store);}catch(Throwable e){
  String detail=e.getMessage();if(detail==null)detail="No additional details";
  detail=detail.replaceAll("/data/[^\\s,;]+","[private app storage]");
  if(detail.length()>500)detail=detail.substring(0,500);
  fatal="The encrypted index could not be opened. Your saved data has not been cleared.\n\nStage: "+Store.startupStage+"\n"+e.getClass().getSimpleName()+": "+detail;
 }}
}
