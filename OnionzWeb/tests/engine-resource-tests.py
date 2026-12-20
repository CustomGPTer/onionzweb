# SPDX-License-Identifier: GPL-3.0-only
# OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
# Forks must keep the torusapps.com credit. See NOTICE.
from pathlib import Path
import subprocess,zipfile,struct,sys
r=Path(__file__).resolve().parents[1];out=r/'build/engine-resource-tests';out.mkdir(parents=True,exist_ok=True)
cp=':'.join(str(r/'toolchain/browser-build'/n) for n in ['dexlib2.jar','guava.jar'])
subprocess.run([str(r/'toolchain/jdk/bin/javac'),'-cp',cp,'-d',str(out),str(r/'tests/EngineResourceInspector.java')],check=True)
command=[str(r/'toolchain/jdk/bin/java'),'-Xmx2g','-cp',cp+':'+str(out),'EngineResourceInspector',str(r/'vendor/tor-browser-arm64.apk')]
old=r/'OnionzWeb_0_1_0_dev6_arm64.apk'
if old.exists():
 result=subprocess.run(command+[str(old)],capture_output=True,text=True)
 assert result.returncode!=0 and 'Missing isolation-readable APK resources' in result.stderr
 print('PASS actual delivered dev6 is rejected by the isolated-resource packaging regression.')
else:print('SKIP dev6 negative fixture: earlier APK not bundled.')
apk=Path(sys.argv[1]) if len(sys.argv)>1 else r/'OnionzWeb_0_1_0_dev11_arm64.apk'
subprocess.run(command+[str(apk)],check=True)
with zipfile.ZipFile(apk) as z,apk.open('rb') as f:
 e=z.getinfo('assets/omni.ja');f.seek(e.header_offset);h=f.read(30);name,extra=struct.unpack_from('<HH',h,26);offset=e.header_offset+30+name+extra
 assert offset%4==0
 assert 'assets/omni.ja.xz' not in z.namelist()
 print('PASS installed resource asset is four-byte aligned and the obsolete private-extraction input is absent.')
engine=(r/'src/com/onionzweb/app/BrowserEngine.java').read_text()
assert '.isolatedProcessEnabled(true)' in engine and '.appZygoteProcessEnabled(false)' in engine
print('PASS process isolation remains required; this test does not execute Android content processes.')
