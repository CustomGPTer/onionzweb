# SPDX-License-Identifier: GPL-3.0-only
# OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
# Forks must keep the torusapps.com credit. See NOTICE.
"""Checks that every engine preference OnionzWeb sets is real in the pinned engine, that the runtime-verified list
covers the important ones, that the Safest values match Tor Browser's own table, and that the crawler identity
matches the engine version. Static inspection only; no Android execution."""
from pathlib import Path
import json,re,zipfile,io,sys,xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1];n=0
def check(v,m):
 global n
 assert v,m;n+=1;print('PASS',m)
prefs=json.loads((r/'assets/browser-prefs.json').read_text())
engine_src=(r/'src/com/onionzweb/app/BrowserEngine.java').read_text()
critical=re.findall(r'"([a-z0-9_.\-]+)"',re.search(r'final String\[\] critical=\{(.*?)\};',engine_src,re.S).group(1))
check(all(k in prefs for k in critical),'every runtime-verified preference has a required value ('+str(len(critical))+' verified)')
with zipfile.ZipFile(r/'vendor/tor-browser-arm64.apk') as apk:
 import lzma
 xul=apk.read('lib/arm64-v8a/libxul.so');omni=zipfile.ZipFile(io.BytesIO(lzma.decompress(apk.read('assets/omni.ja.xz'))))
names=set(m.decode() for m in re.findall(rb'[a-zA-Z0-9_.\-]{6,}',xul))
js=''.join(omni.read(x).decode('utf-8','replace') for x in omni.namelist() if x.endswith(('.js','.mjs')))
missing=[k for k in prefs if k not in names and ('"'+k+'"') not in js]
check(not missing,'every preference OnionzWeb sets exists in the pinned engine (none inert): '+(', '.join(missing) or 'all present'))
check('network.websocket.enabled' not in critical and 'network.websocket.enabled' not in prefs,'removed preference no longer gives false assurance')
sec=omni.read('moz-src/toolkit/components/securitylevel/SecurityLevel.sys.mjs').decode()
table=re.search(r'kSecuritySettings=\{(.*?)\};',sec).group(1)
safest={}
for k,vals in re.findall(r'"([a-z0-9_.]+)":\[,([^\]]*)\]',table):
 v=vals.split(',')[0].strip();safest[k]={'!0':True,'!1':False}[v]
check(prefs.get('browser.security_level.security_slider')==1,'engine set to Tor Browser Safest level')
for k,v in safest.items():
 if k in prefs or v is not True:check(prefs.get(k)==v,'Safest value for '+k+' matches Tor Browser')
check(all(k in critical for k in ['svg.disabled','mathml.disabled','javascript.options.ion','browser.security_level.security_slider']),'Safest preferences verified at runtime')
for k in ['dom.webnotifications.enabled','dom.gamepad.enabled','media.navigator.enabled','dom.security.https_only_mode','network.dns.echconfig.enabled']:
 check(k not in prefs,'Tor Browser default kept for '+k+' (no recognisable deviation)')
ver=re.search(rb'(\d{3})\.\d+\.\d+esr',xul).group(1).decode()
client=(r/'src/com/onionzweb/app/OnionClient.java').read_text()
check(f'rv:{ver}.0) Gecko/{ver}.0 Firefox/{ver}.0' in client and 'Android 10; Mobile' in client,'crawler identity matches the engine version ('+ver+' ESR)')
check('OnionzWebBot/' not in client,'crawler no longer sends its own bot name')
crawler=(r/'src/com/onionzweb/app/Crawler.java').read_text()
check('SOCKSPort 0' in crawler and 'SOCKSPort auto' not in crawler and 'unix:' in crawler and 'OnionTrafficOnly' in crawler,'crawler Tor has no TCP SOCKS port; onion-only Unix socket instead')
check('Proxy.NO_PROXY' in client and 'TorSocket.factory' in client and 'Proxy.Type.SOCKS' not in client,'crawler HTTP client can only reach Tor through the private socket')
panel=(r/'src/com/onionzweb/app/BrowserPanel.java').read_text()
check('setSelectionActionDelegate(new SafeSelection' in panel,'page text selection cannot hand text to other apps')
check('TARGET_WINDOW_NEW' in panel and 'BrowserLinks.newWindow' in panel,'new-window links handled by the onion-only tab rules')
check('setAllowJavascript(t==selected&&foreground&&engine.ready()&&engine.policy.allowScripts(uri))' in panel,'script permission re-applied on history navigation')
main=(r/'src/com/onionzweb/app/MainActivity.java').read_text()
check('registerOnBackInvokedCallback' in main and 'WindowInsets.Type.systemBars()' in main and 'new PrivateWebView' in main,'Android 16 back, edge-to-edge insets and no-learning keyboard wired')
ns='{http://schemas.android.com/apk/res/android}';m=ET.parse(r/'AndroidManifest.xml').getroot();app=m.find('application')
check(app.get(ns+'enableOnBackInvokedCallback')=='true','manifest opts in to the Android 13+ back callback')
ra=[a for a in app.findall('activity') if a.get(ns+'name')=='.RestartActivity']
check(ra and ra[0].get(ns+'process')==':restart' and ra[0].get(ns+'exported')=='false','fresh-session restart runs in its own private process')
built=r/'OnionzWeb_0_1_0_dev11_arm64.apk'
if built.exists():
 with zipfile.ZipFile(built) as z:
  check(json.loads(z.read('assets/browser-prefs.json'))==prefs,'signed APK carries exactly these engine preferences')
  pol=z.read('assets/onion-guard/policy.js').decode()
  check('default-src' not in pol and "worker-src 'none'" in pol,'signed APK guard uses the minimal script-only page policy')
print('TOTAL',n,'engine configuration and source-contract checks passed; static inspection, not Android execution.')
