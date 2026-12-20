// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
/** Main-thread address/queue state, independent of asynchronous browser startup. */
final class BrowserAddressState {
 static final class Request {final String url;final boolean newTab;Request(String u,boolean n){url=u;newTab=n;}}
 private Request pending;private String draft="";private boolean editing=false;
 void queue(String raw,boolean newTab){String u=BrowserPolicy.url(raw);if(u==null)throw new IllegalArgumentException("Use a valid v3 onion address");pending=new Request(u,newTab);draft=u;editing=false;}
 void edited(String value){draft=value==null?"":value;editing=true;pending=null;}
 String display(String current){if(pending!=null)return pending.url;if(!editing)draft=current==null?"":current;return draft;}
 Request take(){Request r=pending;pending=null;return r;}
 Request pending(){return pending;}
 void selected(String current){pending=null;editing=false;draft=current==null?"":current;}
 void reset(){pending=null;draft="";editing=false;}
}
