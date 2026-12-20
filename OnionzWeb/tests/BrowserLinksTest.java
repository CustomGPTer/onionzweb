// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
class BrowserLinksTest {
 static int count;static void check(boolean v,String s){if(!v)throw new AssertionError(s);count++;System.out.println("PASS "+s);}
 public static void main(String[] a){
  String A="xao2lxsmia2edq2n5zxg6uahx6xox2t7bfjw6b5vdzsxi7ezmqob6qid.onion",B="duckduckgogg42xjoc72x3sjasowoarfbgcmvfimaftt6twagswzczad.onion";
  check(BrowserLinks.newWindow(true,false,"http://"+B+"/")==BrowserLinks.NewWindow.OPEN_TAB,"tapped new-window link on a script-free page opens a new tab");
  check(BrowserLinks.newWindow(true,true,"http://"+B+"/")==BrowserLinks.NewWindow.ASK,"new window from a page running scripts must be confirmed");
  check(BrowserLinks.newWindow(false,false,"http://"+B+"/")==BrowserLinks.NewWindow.BLOCK&&BrowserLinks.newWindow(false,true,"http://"+B+"/")==BrowserLinks.NewWindow.BLOCK,"popups without a tap are blocked");
  check(BrowserLinks.newWindow(true,false,"https://example.com/")==BrowserLinks.NewWindow.BLOCK&&BrowserLinks.newWindow(true,false,"http://"+B+":8080/")==BrowserLinks.NewWindow.BLOCK,"new windows to non-onion or odd ports are blocked");
  check(BrowserLinks.crossSite(A,"http://"+B+"/x"),"link to another onion service is flagged");
  check(!BrowserLinks.crossSite(A,"http://forum."+A+"/x")&&!BrowserLinks.crossSite(A,"https://"+A+"/y"),"same service and its subdomains are not flagged");
  check(!BrowserLinks.crossSite("","http://"+B+"/")&&!BrowserLinks.crossSite(A,"https://example.com/"),"no warning without a previous onion site or for blocked addresses");
  String c=BrowserLinks.chunked(A);check(c.equals("xao2 lxsm ia2e dq2n 5zxg 6uah x6xo x2t7 bfjw 6b5v dzsx i7ez mqob 6qid.onion"),"address shown in four-character groups");
  check(BrowserLinks.hasCode("http://"+A+"/t?id=9")&&!BrowserLinks.hasCode("http://"+A+"/t")&&!BrowserLinks.hasCode("http://"+A+"/t?"),"link codes detected only when present");
  check(("http://"+A+"/t").equals(BrowserLinks.withoutCode("http://"+A+"/t?u=abc#frag"))&&BrowserLinks.withoutCode("https://example.com/?a")==null,"open-without-code strips query and fragment, onion only");
  check(BrowserLinks.downloadName("attachment; filename=\"report 1.pdf\"","http://"+A+"/dl?id=1").equals("report 1.pdf"),"server filename used for downloads");
  check(BrowserLinks.downloadName("attachment; filename*=UTF-8''caf%C3%A9%20menu.txt; filename=\"cafe.txt\"","http://"+A+"/x").equals("café menu.txt"),"RFC 6266 UTF-8 filename preferred");
  check(BrowserLinks.downloadName("attachment; filename=\"../../etc/passwd\"","http://"+A+"/x").equals("passwd")&&BrowserLinks.downloadName("attachment; filename=\"..hidden\"","http://"+A+"/x").equals("hidden"),"path tricks and hidden names stripped");
  check(BrowserLinks.downloadName(null,"http://"+A+"/files/archive.zip").equals("archive.zip")&&BrowserLinks.downloadName(null,"http://"+A+"/").equals("download"),"falls back to the address or 'download'");
  String longName="a".repeat(200)+".tar.gz";check(BrowserLinks.downloadName("inline; filename="+longName,"http://"+A+"/").length()<=100&&BrowserLinks.downloadName("inline; filename="+longName,"http://"+A+"/").endsWith(".gz"),"long names shortened keeping the extension");
  check(BrowserLinks.downloadName("attachment; filename=\"a<b>|c.txt\"","http://"+A+"/").equals("a_b__c.txt"),"unsafe characters replaced");
  System.out.println("TOTAL "+count+" link, new-tab, site-warning and download-name checks passed; not Android UI testing.");
 }
}
