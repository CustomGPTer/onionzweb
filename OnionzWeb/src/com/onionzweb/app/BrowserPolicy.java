// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import java.net.URI;import java.util.*;
/** Content policy shared by UI, navigation, permissions and downloads. */
final class BrowserPolicy {
 static final int MAX_TABS=8;
 static String url(String input){return Core.onion(input,null);}
 static String origin(String input){try{String u=url(input);if(u==null)return "";URI p=new URI(u);return p.getScheme()+"://"+p.getHost()+(p.getPort()<0||(p.getPort()==80&&"http".equals(p.getScheme()))||(p.getPort()==443&&"https".equals(p.getScheme()))?"":":"+p.getPort());}catch(Exception e){return "";}}
 static String service(String input){String h=host(input);if(h==null||!h.endsWith(".onion"))return "";String[] p=h.split("\\.");return p.length<2?"":p[p.length-2]+".onion";}
 static boolean sameService(String input,String service){String h=host(input);return h!=null&&(h.equals(service)||h.endsWith("."+service));}
 static String host(String input){try{return new URI(input).getHost();}catch(Exception e){return "";}}
 /** scripts: this visit only (cleared with the session). always: remembered sites from the encrypted index. */
 final Set<String> scripts=new HashSet<>(),always=new HashSet<>();
 boolean allowScripts(String u){String o=origin(u);return !o.isEmpty()&&(scripts.contains(o)||always.contains(o));}
 boolean alwaysAllowed(String u){String o=origin(u);return !o.isEmpty()&&always.contains(o);}
 void permitScripts(String u,boolean allow){String o=origin(u);if(o.isEmpty())throw new IllegalArgumentException("Open an onion page first");if(allow)scripts.add(o);else{scripts.remove(o);always.remove(o);}}
 void remember(String u,boolean allow){String o=origin(u);if(o.isEmpty())throw new IllegalArgumentException("Open an onion page first");if(allow){always.add(o);scripts.remove(o);}else{always.remove(o);scripts.remove(o);}}
 void loadAlways(Collection<String> origins){always.clear();for(String u:origins){String o=origin(u);if(!o.isEmpty())always.add(o);}}
 List<String> allowed(){Set<String> all=new TreeSet<>(scripts);all.addAll(always);return new ArrayList<>(all);}
 void reset(){scripts.clear();}
}
