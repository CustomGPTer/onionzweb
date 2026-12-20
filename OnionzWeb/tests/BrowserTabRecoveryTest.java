// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
final class BrowserTabRecoveryTest {
 static int checks=0;static void check(boolean value,String description){if(!value)throw new AssertionError(description);checks++;System.out.println("PASS "+description);}
 public static void main(String[]args){
  BrowserTabRecovery tab=new BrowserTabRecovery();int[] actions={0};
  check(tab.usable(true),"live session is usable");check(!tab.usable(false),"closed session is never usable");
  check(!tab.retry(true,true,()->actions[0]++),"live tab does not get a second open");
  tab.stopped(false);check(tab.waiting&&!tab.usable(true)&&!tab.usable(false),"crash prevents even stale open-state callbacks from activating tab");
  check(tab.cause.equals("content_crash"),"crash identified separately");
  for(int i=0;i<160;i++)checkBlockedHeartbeat(tab);
  check(actions[0]==0&&tab.retries==0,"repeated readiness heartbeats do not launch retry loops");
  check(!tab.retry(false,true,()->actions[0]++),"offline or unprotected session cannot retry");
  check(!tab.retry(true,false,()->actions[0]++),"invalid/non-onion destination cannot retry");
  check(tab.waiting&&tab.retries==0&&actions[0]==0,"blocked retry leaves tab waiting without consuming attempts");
  check(tab.retry(true,true,()->actions[0]++),"explicit guarded retry invokes reopen action");
  check(tab.usable(true)&&tab.retries==1&&actions[0]==1,"one user retry opens once and reuses tab state");
  tab.stopped(true);check(tab.cause.equals("system_kill")&&tab.message().startsWith("Android stopped"),"system kill is distinct from a native crash");
  check(!tab.retry(true,true,()->{throw new IllegalStateException();}),"reopen failure is contained");
  check(tab.waiting&&tab.cause.equals("reopen_failed"),"failed reopen stays actionable rather than becoming a blank live tab");
  check(!tab.retry(true,true,()->tab.stopped(false)),"new crash during reopen does not claim recovery succeeded");
  check(tab.waiting&&!tab.usable(false),"repeated process failure waits for another explicit action");
  check(tab.retry(true,true,()->{}),"later explicit retry can recover");
  check(tab.usable(true)&&tab.retries==4,"attempt counter records actual guarded retries only");
  System.out.println("TOTAL "+checks+" renderer recovery state checks passed; not Android renderer execution.");
 }
 static void checkBlockedHeartbeat(BrowserTabRecovery tab){if(tab.usable(false)||!tab.waiting)throw new AssertionError("stopped heartbeat resumed tab");}
}
