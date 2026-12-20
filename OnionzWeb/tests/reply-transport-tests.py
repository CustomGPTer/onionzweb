# SPDX-License-Identifier: GPL-3.0-only
# OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
# Forks must keep the torusapps.com credit. See NOTICE.
from pathlib import Path
import subprocess,hashlib,shutil,sys
r=Path(__file__).resolve().parents[1];out=r/'build/reply-transport-tests';out.mkdir(parents=True,exist_ok=True)
source=r/'docs/upstream/EventDispatcher-153.7.cpp';s=source.read_text()
assert hashlib.sha256(source.read_bytes()).hexdigest()=='009dcdd099785ab3c568ed5174e53689b97a15ae343182d67afd94f262e3fc59'
start=s.index('nsresult UnboxValue(JSContext*',s.index('nsresult UnboxArrayObject('))
end=s.index('\nnsresult UnboxData(',start)
native=s[start:end]
assert 'JSONObject' not in native and 'IsInstanceOf<java::GeckoBundle>()' in native and 'return NS_ERROR_INVALID_ARG' in native
assert 'NS_ENSURE_SUCCESS_VOID(rv);' in s[s.index('class NativeCallbackDelegateSupport'):s.index('void SendSuccess(')]
harness=(r/'tests/native-unbox-harness.cpp').read_text().replace('/* UPSTREAM_FUNCTION */',native)
(out/'unbox.cpp').write_text(harness)
compiler=shutil.which('g++')
if compiler:
 subprocess.run([compiler,'-std=c++17','-o',str(out/'unbox'),str(out/'unbox.cpp')],check=True)
 subprocess.run([str(out/'unbox')],check=True)
else:print('SKIP native host harness: g++ required; this compiler is not part of the Android build toolchain.')
cp=':'.join(str(r/'toolchain/browser-build'/n) for n in ['dexlib2.jar','guava.jar'])
subprocess.run([str(r/'toolchain/jdk/bin/javac'),'-cp',cp,'-d',str(out),str(r/'tests/GuardReplyInspector.java')],check=True)
command=[str(r/'toolchain/jdk/bin/java'),'-cp',cp+':'+str(out),'GuardReplyInspector']
old=r/'OnionzWeb_0_1_0_dev4_arm64.apk'
if old.exists():
 result=subprocess.run(command+[str(old)],capture_output=True,text=True)
 assert result.returncode!=0 and 'Unsupported native reply class: Lorg/json/JSONObject;' in result.stderr
 print('PASS transport regression rejects the actual delivered dev4 JSONObject reply.')
else:print('SKIP historical dev4 negative fixture: earlier APK not bundled.')
apk=Path(sys.argv[1]) if len(sys.argv)>1 else r/'OnionzWeb_0_1_0_dev11_arm64.apk'
subprocess.run(command+[str(apk)],check=True)
print('PASS native reply contract checks; no Android or live Tor execution claimed.')
