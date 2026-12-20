// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
/** A stopped renderer stays stopped until an explicit, guarded retry. */
final class BrowserTabRecovery {
 interface Action {void run()throws Exception;}
 boolean waiting=false;String cause="none";int retries=0;
 void stopped(boolean killed){waiting=true;cause=killed?"system_kill":"content_crash";}
 boolean usable(boolean open){return open&&!waiting;}
 boolean retry(boolean protectedSession,boolean validAddress,Action action){
  if(!waiting||!protectedSession||!validAddress)return false;
  waiting=false;retries++;
  try{action.run();return !waiting;}catch(Exception error){waiting=true;cause="reopen_failed";return false;}
 }
 String message(){return "system_kill".equals(cause)?"Android stopped this tab's content process. Tap Retry to reopen it.":"reopen_failed".equals(cause)?"This tab could not restart. Open Connection details for the process report.":"This tab's content process crashed. Tap Retry to reopen it.";}
}
