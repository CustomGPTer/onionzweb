// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
final class GuardIdentityTest {
 public static void main(String[]args){
  String channel="onionz_guard",id="onion-guard@onionzweb.local";int count=0;
  for(boolean builtin:new boolean[]{false,true})for(boolean env:new boolean[]{false,true})for(String ch:new String[]{null,"other",channel})for(String ext:new String[]{null,"other",id}){
   boolean expected=builtin&&env&&channel.equals(ch)&&id.equals(ext);
   if(GuardIdentity.trusted(ch,ext,builtin,env)!=expected)throw new AssertionError("SDK identity/environment truth table");count++;
  }
  System.out.println("PASS "+count+" guard identity combinations: exact native channel and packaged extension required; content environment denied.");
 }
}
