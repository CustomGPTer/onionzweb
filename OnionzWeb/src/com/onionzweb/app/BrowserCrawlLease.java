// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
/** Prevents a queued automatic resume from overriding a later manual pause, and keeps a delayed resume pending if the browser is reopened before it is due. */
final class BrowserCrawlLease {
 private boolean browsing=false,resume=false,pending=false;private long generation=0;
 synchronized boolean begin(boolean running){if(browsing)return false;browsing=true;resume=running||pending;pending=false;generation++;return true;}
 synchronized void manualStop(){resume=false;pending=false;generation++;}
 synchronized long end(){if(!browsing)return -1;browsing=false;boolean wanted=resume;resume=false;pending=wanted;return wanted?generation:-1;}
 synchronized boolean mayResume(long ticket){return ticket>=0&&pending&&!browsing&&generation==ticket;}
 /** Claims a due resume exactly once. */
 synchronized boolean consume(long ticket){if(!mayResume(ticket))return false;pending=false;return true;}
 synchronized boolean browsing(){return browsing;}
}
