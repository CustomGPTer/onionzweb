# SPDX-License-Identifier: GPL-3.0-only
# OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
# Forks must keep the torusapps.com credit. See NOTICE.
from pathlib import Path
import zipfile,subprocess,struct,sys,hashlib,xml.etree.ElementTree as ET
r=Path(__file__).resolve().parents[1];apk=Path(sys.argv[1]) if len(sys.argv)>1 else r/'OnionzWeb_0_1_0_dev11_arm64.apk';z=zipfile.ZipFile(apk)
sys.path.insert(0,str(r));from scripts.apk_packaging import check_resource_table
print('PASS resource table stored and four-byte aligned:',check_resource_table(apk))
assert hashlib.sha256(z.read('res/0w.xml')).hexdigest()=='6ad9aeb71c73897c78e157d85d7e99ca68a4144d7e8bf962eef225064b565d6c';print('PASS exact compiled Onionz launcher icon retained')
assert hashlib.sha256(z.read('res/kr.xml')).hexdigest()=='e04cb1340d1c10e61211481d920ff84e2ea782dfea8533567a4dcc52fe02a423';print('PASS original backup and transfer exclusions retained')
sys.path.insert(0,str(r/'scripts'));from dexinspect import Dex
with zipfile.ZipFile(r/'vendor/tor-browser-arm64.apk') as source:
 for name in ['classes.dex','classes2.dex','classes3.dex']:assert z.read(name)[:8]==source.read(name)[:8],name+' DEX format changed'
print('PASS original browser DEX formats preserved')
cs=set();count=0
for n in z.namelist():
 if n.endswith('.dex'):
  d=Dex(z.read(n));assert not (cs&set(d.classes));cs.update(d.classes);count+=len(d.classes)
for n in ['Lcom/onionzweb/app/MainActivity;','Lorg/mozilla/geckoview/GeckoRuntime;','Lorg/mozilla/geckoview/TorAndroidIntegration;','Lorg/torproject/jni/TorService;']:assert n in cs
assert 'Lcom/onionz/app/MainActivity;' not in cs
print('PASS DEX classes unique; own app and both separate Tor implementations present:',count)
assert z.read('assets/onion-guard/manifest.json');assert z.read('assets/browser-prefs.json');print('PASS packaged content guard and engine configuration')
for n in z.namelist():
 if n.startswith('lib/'):
  assert n.startswith('lib/arm64-v8a/');d=z.read(n);assert d[:4]==b'\x7fELF' and d[4]==2
  phoff=struct.unpack_from('<Q',d,32)[0];entsize,num=struct.unpack_from('<HH',d,54)
  loads=[struct.unpack_from('<Q',d,phoff+i*entsize+48)[0] for i in range(num) if struct.unpack_from('<I',d,phoff+i*entsize)[0]==1]
  assert loads and min(loads)>=16384,(n,loads)
print('PASS all native libraries ARM64 with 16 KB-compatible ELF alignment')
manifest=subprocess.check_output([str(r/'toolchain/sdk/build-tools/37.0.0/aapt2'),'dump','xmltree',str(apk),'--file','AndroidManifest.xml'],text=True)
assert 'com.onionzweb.app' in manifest and 'OnionzWeb' in manifest
for bad in ['android.permission.CAMERA','android.permission.RECORD_AUDIO','android.permission.ACCESS_FINE_LOCATION','FirebaseInitProvider','GleanDebugActivity','ACTION_VIEW']:assert bad not in manifest,bad
assert 'androidx.lifecycle.ProcessLifecycleInitializer' in manifest
print('PASS package identity, minimal permissions and required lifecycle initializer')
# Every declared Android entry point is present in the final dex.
ns='{http://schemas.android.com/apk/res/android}'
for e in ET.parse(r/'AndroidManifest.xml').getroot().iter():
 if e.tag in ['application','provider','activity','service']:
  name=e.get(ns+'name');name=('com.onionzweb.app'+name) if name.startswith('.') else name
  assert 'L'+name.replace('.','/')+';' in cs,name
print('PASS all manifest component classes exist')
(r/'docs/package.txt').write_text(subprocess.check_output([str(r/'toolchain/sdk/build-tools/37.0.0/aapt2'),'dump','badging',str(apk)],text=True))
(r/'docs/manifest.txt').write_text(manifest)
print('Static APK checks passed; no Android installation or live traffic testing performed.')
