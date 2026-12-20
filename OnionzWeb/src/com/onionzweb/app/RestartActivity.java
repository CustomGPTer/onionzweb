// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import android.app.Activity;
import android.content.Intent;
import android.os.*;
/** Runs in its own short-lived process. Ends the main process (browser engine and its Tor), then reopens OnionzWeb fresh. */
public final class RestartActivity extends Activity {
 static final String EXTRA_PID="onionzweb.restart.pid",EXTRA_OPEN_BROWSER="onionzweb.open.browser";
 @Override protected void onCreate(Bundle b){super.onCreate(b);
  int pid=getIntent().getIntExtra(EXTRA_PID,-1);
  if(pid>0&&pid!=android.os.Process.myPid())android.os.Process.killProcess(pid);
  new Handler(Looper.getMainLooper()).postDelayed(()->{
   startActivity(new Intent(this,MainActivity.class).putExtra(EXTRA_OPEN_BROWSER,true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK));
   finish();
   android.os.Process.killProcess(android.os.Process.myPid());
  },400);
 }
}
