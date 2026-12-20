#!/usr/bin/env python3
# SPDX-License-Identifier: GPL-3.0-only
# OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
# Forks must keep the torusapps.com credit. See NOTICE.
"""Offline OnionzWeb development build. Linux x86_64 toolchain, ARM64 Android output.
The supplied signed Tor APK is a pinned binary engine dependency. One explicit
resource helper override points to its unchanged resources inside our APK.
API header stubs are compile-only and MUST NEVER become runtime bytecode.
"""
from pathlib import Path
import os,subprocess,zipfile,shutil,hashlib,json,sys
ROOT=Path(__file__).resolve().parent
TC=ROOT/'toolchain';BT=TC/'sdk/build-tools/37.0.0';JAVA=TC/'jdk/bin/java';JAVAC=TC/'jdk/bin/javac';PLATFORM=TC/'sdk/platforms/android-37.2/android.jar';OUT=ROOT/'build';OUT.mkdir(exist_ok=True)
ENGINE=ROOT/'vendor/tor-browser-arm64.apk'
assert hashlib.sha256(ENGINE.read_bytes()).hexdigest()=='e937a744fae08a34ea0bd22fa69f6007affe859c51f9ff1a6ba02d1dc0394108','Wrong engine APK'
for directory in [TC/'jdk/bin',BT]:
 for p in directory.iterdir():
  if p.is_file() and not p.suffix:p.chmod(p.stat().st_mode|0o111)
def run(*args):subprocess.run([str(x) for x in args],check=True,cwd=ROOT)
# Stable separate identity. Never regenerate a key for updates.
signing=ROOT/'signing';signing.mkdir(exist_ok=True);password=signing/'password.txt';key=signing/'OnionzWeb_Release.p12'
# The release key is kept privately and is never published. Without it the
# build makes an unsigned APK, which is enough to check that a published
# release was built from this source (see .github/verify_apk.py).
signed=key.exists()
# Build compile-only original-runtime API headers with correct nested class flags.
bcp=os.pathsep.join(str(TC/'browser-build'/n) for n in ['dexlib2.jar','guava.jar','asm.jar'])
run(JAVAC,'-cp',bcp,'-d',TC/'browser-build',ROOT/'scripts/TorEngineTools.java')
toolcp=bcp+os.pathsep+str(TC/'browser-build')
headers=ROOT/'vendor/tor-runtime-api-headers.jar'
if not headers.exists():run(JAVA,'-Xmx2g','-cp',toolcp,'TorEngineTools','headers',ENGINE,headers)
vendor=OUT/'vendor';vendor.mkdir(exist_ok=True)
with zipfile.ZipFile(ROOT/'deps/tor-sources.jar') as z:
 for n in z.namelist():
  if n.endswith('.java'):z.extract(n,vendor)
for n in ['tor','sqlcipher','localbroadcast','sqlite']:
 with zipfile.ZipFile(ROOT/f'deps/{n}.aar') as z:z.extractall(ROOT/f'deps/{n}')
libs=[ROOT/'deps'/n for n in ['jsoup.jar','okhttp.jar','okio.jar','jtorctl.jar','annotation.jar','sqlcipher/classes.jar','localbroadcast/classes.jar','sqlite/classes.jar']]
# The complete original engine resource table is retained; only two unused Fenix
# payloads are replaced with our exact original icon and backup-exclusion XML.
run(BT/'aapt2','link','-o',OUT/'manifest.apk','--manifest',ROOT/'AndroidManifest.xml','-I',PLATFORM,'-I',ENGINE,'--min-sdk-version','29','--target-sdk-version','36','--version-code','11','--version-name','0.1.0-dev11')
classes=OUT/'classes';shutil.rmtree(classes,ignore_errors=True);classes.mkdir()
sources=list((ROOT/'src').rglob('*.java'))+list(vendor.rglob('*.java'))
run(JAVAC,'-source','11','-target','11','-encoding','UTF-8','-Xlint:-options','-classpath',os.pathsep.join(map(str,[PLATFORM]+libs+[headers])),'-d',classes,*sources)
with zipfile.ZipFile(OUT/'app.jar','w') as z:
 for p in sorted(classes.rglob('*.class')):z.write(p,p.relative_to(classes))
dexlibs=[p for p in libs if p.name!='annotation.jar'];appdex=OUT/'app-dex';appdex.mkdir(exist_ok=True)
for p in appdex.glob('classes*.dex'):p.unlink()
run(JAVA,'-Xmx2g','-cp',BT/'lib/d8.jar','com.android.tools.r8.D8','--release','--min-api','29','--lib',PLATFORM,'--classpath',headers,'--output',appdex,OUT/'app.jar',*dexlibs)
exclude=set()
for jar in [OUT/'app.jar']+dexlibs:
 with zipfile.ZipFile(jar) as z:
  for n in z.namelist():
   if n.endswith('.class'):exclude.add('L'+n[:-6]+';')
exclusions=OUT/'engine-exclusions.txt';exclusions.write_text('\n'.join(sorted(exclude))+'\n')
enginedex=OUT/'engine-dex';enginedex.mkdir(exist_ok=True)
stamp=OUT/'engine-dex.sha256';cachekey=hashlib.sha256(exclusions.read_bytes()+(ROOT/'scripts/TorEngineTools.java').read_bytes()+hashlib.sha256(ENGINE.read_bytes()).digest()).hexdigest()
if not stamp.exists() or stamp.read_text()!=cachekey or len(list(enginedex.glob('classes*.dex')))!=3:
 run(JAVA,'-Xmx2g','-cp',toolcp,'TorEngineTools','filter',ENGINE,exclusions,enginedex);stamp.write_text(cachekey)
else:print('Reusing unchanged original engine DEX composition')
with zipfile.ZipFile(ENGINE) as original,zipfile.ZipFile(OUT/'manifest.apk') as manifest,zipfile.ZipFile(OUT/'unsigned.apk','w',compression=zipfile.ZIP_DEFLATED) as z:
 for n in original.namelist():
  if n=='AndroidManifest.xml' or n.endswith('.dex') or n.startswith('META-INF/') or n.startswith('assets/'):continue
  if n=='res/0w.xml':z.writestr(n,(ROOT/'vendor/onionz-icon.axml').read_bytes())
  elif n=='res/kr.xml':z.writestr(n,(ROOT/'vendor/data-extraction-rules.axml').read_bytes())
  else:z.writestr(n,original.read(n),compress_type=zipfile.ZIP_STORED if n=='resources.arsc' else zipfile.ZIP_DEFLATED)
 z.writestr('AndroidManifest.xml',manifest.read('AndroidManifest.xml'))
 # Only engine runtime assets, Tor bridge configuration and bundled NoScript.
 for n in original.namelist():
  if n.startswith('assets/') and (n.startswith('assets/common/') or n.startswith('assets/extensions/') or n.startswith('assets/geckoview')):z.writestr(n,original.read(n))
 from scripts.engine_resources import prepare
 omni=prepare(ENGINE,OUT/'engine-omni.ja')
 z.write(omni,'assets/omni.ja',compress_type=zipfile.ZIP_STORED)
 for p in (ROOT/'assets').rglob('*'):
  if p.is_file():z.write(p,'assets/'+str(p.relative_to(ROOT/'assets')))
 dexes=sorted(enginedex.glob('classes*.dex'))+sorted(appdex.glob('classes*.dex'))
 for i,p in enumerate(dexes,1):z.write(p,'classes.dex' if i==1 else f'classes{i}.dex')
 for name in ['tor','sqlcipher']:
  p=ROOT/f'deps/{name}/jni/arm64-v8a/lib{name}.so';z.write(p,f'lib/arm64-v8a/{p.name}')
run(BT/'zipalign','-f','-P','16','4',OUT/'unsigned.apk',OUT/'aligned.apk')
apk=ROOT/'OnionzWeb_0_1_0_dev11_arm64.apk'
if not signed:
 shutil.copyfile(OUT/'aligned.apk',ROOT/'OnionzWeb_0_1_0_dev11_arm64-unsigned.apk')
 print('Unsigned APK:',ROOT/'OnionzWeb_0_1_0_dev11_arm64-unsigned.apk');raise SystemExit(0)
run(JAVA,'-jar',BT/'lib/apksigner.jar','sign','--ks',key,'--ks-key-alias','onionzweb-release','--ks-pass','file:'+str(password),'--v1-signing-enabled','true','--v2-signing-enabled','true','--v3-signing-enabled','true','--out',apk,OUT/'aligned.apk')
(ROOT/'docs').mkdir(exist_ok=True)
with open(ROOT/'docs/apk-verification.txt','w') as f:subprocess.run([str(JAVA),'-jar',str(BT/'lib/apksigner.jar'),'verify','--verbose','--print-certs',str(apk)],check=True,stdout=f)
with open(ROOT/'docs/alignment.txt','w') as f:subprocess.run([str(BT/'zipalign'),'-c','-P','16','-v','4',apk.name],check=True,stdout=f,cwd=ROOT)
(ROOT/'docs/SHA256.txt').write_text(hashlib.sha256(apk.read_bytes()).hexdigest()+'  '+apk.name+'\n')
run(sys.executable,ROOT/'scripts/apk_packaging.py',apk)
with zipfile.ZipFile(ENGINE) as source,zipfile.ZipFile(apk) as result:
 for name in ['classes.dex','classes2.dex','classes3.dex']:
  if source.read(name)[:8]!=result.read(name)[:8]:raise RuntimeError('Browser DEX format was changed: '+name)
print('PASS original browser DEX versions preserved')
print('Signed development APK:',apk)
