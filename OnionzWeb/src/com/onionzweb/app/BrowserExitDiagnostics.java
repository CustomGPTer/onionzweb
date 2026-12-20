// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import android.app.*;import android.content.Context;import android.os.Build;import java.util.*;
/** Manual numeric/enum diagnostics only. Never reads trace streams/descriptions. */
final class BrowserExitDiagnostics {
 static String read(Context ctx,long since){
  if(Build.VERSION.SDK_INT<30)return "Android process exits: unavailable on Android 10";
  try{return Api30.read(ctx,since);}catch(Exception error){return "Android process exits: unavailable";}
 }
 static final class Api30 {
  static String read(Context ctx,long since){
   ActivityManager manager=(ActivityManager)ctx.getSystemService(Context.ACTIVITY_SERVICE);if(manager==null)return "Android process exits: service unavailable";
   StringBuilder out=new StringBuilder("Android API: ").append(Build.VERSION.SDK_INT);int count=0;
   for(ApplicationExitInfo item:manager.getHistoricalProcessExitReasons(ctx.getPackageName(),0,30)){
    String name=item.getProcessName(),prefix=ctx.getPackageName()+":";if(name==null||!name.startsWith(prefix)||item.getTimestamp()<since)continue;
    String suffix=name.substring(prefix.length()).toLowerCase(Locale.ROOT);String role=suffix.startsWith("isolatedtab")?"isolated content":suffix.startsWith("zygote")?"zygote content":suffix.startsWith("tab")?"content":suffix.startsWith("gpu")?"GPU":suffix.startsWith("socket")?"socket":null;
    if(role==null)continue;
    out.append("\nRecent ").append(role).append(" exit: ").append(reason(item.getReason())).append(" (").append(item.getReason()).append(") · status/signal ").append(item.getStatus()).append(" · PSS/RSS KB ").append(item.getPss()).append('/').append(item.getRss());
    if(++count==3)break;
   }
   if(count==0)out.append("\nAndroid process exits: no matching records for this runtime; isolated exits may not be reported");
   return out.toString();
  }
  static String reason(int value){switch(value){
   case ApplicationExitInfo.REASON_LOW_MEMORY:return "low memory";
   case ApplicationExitInfo.REASON_CRASH:return "Java crash";
   case ApplicationExitInfo.REASON_CRASH_NATIVE:return "native crash";
   case ApplicationExitInfo.REASON_SIGNALED:return "signaled (does not by itself identify the cause)";
   case ApplicationExitInfo.REASON_INITIALIZATION_FAILURE:return "initialization failure";
   case ApplicationExitInfo.REASON_ANR:return "unresponsive";
   case ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE:return "excessive resource use";
   case ApplicationExitInfo.REASON_EXIT_SELF:return "process exited";
   case ApplicationExitInfo.REASON_DEPENDENCY_DIED:return "dependency stopped";
   default:return "other/unknown";
  }}
 }
}
