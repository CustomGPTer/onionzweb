// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
public final class BrowserPolicyTest {
 static int checks=0;static void check(boolean value,String text){if(!value)throw new AssertionError(text);checks++;System.out.println("PASS "+text);}
 public static void main(String[] args){String h="xao2lxsmia2edq2n5zxg6uahx6xox2t7bfjw6b5vdzsxi7ezmqob6qid.onion",u="http://"+h+"/";BrowserPolicy p=new BrowserPolicy();
  check(BrowserPolicy.url(h)!=null,"bare onion address accepted");check(!p.allowScripts(u),"JavaScript off by default");p.permitScripts(u,true);check(p.allowScripts(u+"a"),"permission covers paths at its exact origin");check(p.allowScripts("http://"+h+":80/"),"default HTTP port is the same origin");check(!p.allowScripts("https://"+h+"/"),"HTTP permission does not cover HTTPS");check(!p.allowScripts("http://sub."+h+"/"),"parent permission does not cover subdomains");check(!p.allowScripts("http://"+h+":443/"),"different port has no permission");p.permitScripts(u,false);check(!p.allowScripts(u),"explicit script revocation works");p.permitScripts(u,true);p.reset();check(!p.allowScripts(u),"session reset clears temporary permissions");
  p.remember(u,true);check(p.allowScripts(u+"x")&&p.alwaysAllowed(u),"always-allowed site runs scripts");p.reset();check(p.allowScripts(u),"always-allowed site survives a new session");check(!p.allowScripts("https://"+h+"/"),"always permission is exact-origin only");check(p.allowed().size()==1&&p.allowed().get(0).equals("http://"+h),"guard receives the remembered origin");
  p.permitScripts(u,false);check(!p.allowScripts(u)&&!p.alwaysAllowed(u),"turning JavaScript off also forgets an always permission");
  p.loadAlways(java.util.Arrays.asList("http://"+h+"/page","https://example.com/","javascript:alert(1)"));check(p.always.size()==1&&p.allowScripts(u),"stored list loads only valid onion origins");p.remember(u,false);check(!p.allowScripts(u),"removing from the list turns scripts off");
  for(String blocked:new String[]{"https://example.com","file:///data/data/secret","content://x","intent://a","javascript:alert(1)","data:text/html,test","blob:"+u,"ws://"+h,"http://user@"+h,"http://"+h+":9050/","http://"+h+".example.com","http://127.0.0.1","http://[::1]","http://a.onion","http://"+h+"\\@example.com"})check(BrowserPolicy.url(blocked)==null,"blocked "+blocked);
  check(BrowserPolicy.MAX_TABS==8,"eight-tab limit");System.out.println("TOTAL "+checks+" browser policy checks passed; no Android networking exercised.");
 }
}
