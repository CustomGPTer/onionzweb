# SPDX-License-Identifier: GPL-3.0-only
# OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
# Forks must keep the torusapps.com credit. See NOTICE.
"""Read the pinned engine's own startup code; execute its promise setup on a host.
This checks source dependencies with simulated observer events, not Gecko on Android.
"""
from pathlib import Path
import io,zipfile,subprocess,json,hashlib,lzma
r=Path(__file__).resolve().parents[1]
engine=r/'vendor/tor-browser-arm64.apk'
assert hashlib.sha256(engine.read_bytes()).hexdigest()=='e937a744fae08a34ea0bd22fa69f6007affe859c51f9ff1a6ba02d1dc0394108'
with zipfile.ZipFile(engine) as apk:
 omni=next(n for n in apk.namelist() if n.endswith('omni.ja.xz'))
 with zipfile.ZipFile(io.BytesIO(lzma.decompress(apk.read(omni)))) as z:
  def text(suffix):return z.read(next(n for n in z.namelist() if n.endswith(suffix))).decode()
  parent=text('ExtensionParent.sys.mjs');background=text('parent/ext-backgroundPage.js');window=text('geckoview.js');extension=text('GeckoViewWebExtension.sys.mjs')
start=parent.index('ExtensionParent._resetStartupPromises=()=>{')
end=parent.index('},ExtensionParent._resetStartupPromises()',start)+1
setup=parent[start:end]
assert 'await ExtensionParent.browserPaintedPromise' in background
assert 'ExtensionParent.browserStartupPromise.then(' in background
for topic in ['browser-delayed-startup-finished','extensions-late-startup']:assert topic in window
assert 'await s.reload(),exportExtension(s,null)' in extension
assert 'isBuiltIn:x' in extension and 'isBuiltin:x' in extension
script='''
const vm=require('vm'),assert=require('assert');
(async()=>{const events=new Map(),ExtensionParent={};const c={ExtensionParent,Promise,promiseObserved:topic=>new Promise(resolve=>events.set(topic,resolve))};
vm.runInNewContext(SETUP,c);ExtensionParent._resetStartupPromises();let paint=false,start=false;
ExtensionParent.browserPaintedPromise.then(()=>paint=true);ExtensionParent.browserStartupPromise.then(()=>start=true);
await new Promise(setImmediate);assert(!paint&&!start);
events.get('extensions-late-startup')();await new Promise(setImmediate);assert(start&&!paint);
events.get('browser-delayed-startup-finished')();await new Promise(setImmediate);assert(start&&paint);
console.log('PASS pinned engine startup promises wait for the browser-window observer events (host simulation).');
})().catch(e=>{console.error(e);process.exitCode=1});
'''.replace('SETUP',json.dumps(setup))
subprocess.run(['node','-e',script],check=True)
print('PASS pinned background deferral, Gecko window startup signals, private-grant reload and SDK builtin export inspected.')
