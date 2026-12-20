// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
const fs=require('fs'),path=require('path'),vm=require('vm'),assert=require('assert');
const root=path.resolve(__dirname,'..'),url='http://xao2lxsmia2edq2n5zxg6uahx6xox2t7bfjw6b5vdzsxi7ezmqob6qid.onion/';
let count=0;function check(ok,msg){assert(ok,msg);count++;console.log('PASS '+msg)}
const flush=()=>new Promise(setImmediate);
function setup({broken=false,send}={}){
 let before,heartbeat,deadlines=new Map(),next=0,messages=[];
 const context={URL,Set,Promise,Date,setInterval:f=>heartbeat=f,setTimeout:(f,ms)=>{assert.equal(ms,4000);deadlines.set(++next,f);return next},clearTimeout:id=>deadlines.delete(id),browser:{webRequest:{onBeforeRequest:{addListener:f=>before=f},onHeadersReceived:{addListener:()=>{if(broken)throw Error('registration failed')}}},runtime:{sendNativeMessage:(channel,msg)=>{assert.equal(channel,'onionz_guard');messages.push(msg);return send?send(msg):Promise.resolve({version:2,online:true,generation:9,jsOrigins:[]})}}}};
 vm.createContext(context);for(const f of ['policy.js','background.js'])vm.runInContext(fs.readFileSync(root+'/assets/onion-guard/'+f,'utf8'),context);
 return {before:()=>before({url,type:'main_frame'}),tick:()=>heartbeat(),expire:()=>{for(const [id,f]of [...deadlines]){deadlines.delete(id);f()}},messages,deadlines};
}
(async()=>{
 let resolveHung,mode='hung';const c=setup({send:m=>mode==='hung'?new Promise(resolve=>resolveHung=resolve):Promise.resolve({version:2,online:true,generation:9,jsOrigins:[]})});
 await flush();check(c.before().cancel,'hung native hello keeps pages blocked');check(c.messages.length===1,'one hello outstanding');
 await c.tick();check(c.messages.length===1,'overlapping heartbeats do not duplicate outstanding RPC');
 c.expire();await flush();check(c.before().cancel,'deadline closes the outstanding handshake');
 resolveHung({version:2,online:true,generation:8,jsOrigins:[]});await flush();check(c.before().cancel,'late response cannot enable content');
 mode='ready';await c.tick();check(!c.before().cancel,'next heartbeat recovers after deadline');
 check(c.messages.at(-1).type==='ack'&&c.messages.at(-1).version===2&&c.messages.at(-1).generation===9&&c.messages.at(-1).registered===true,'ack identifies current protocol, generation and registered blockers');
 check(c.deadlines.size===0,'successful replies clear RPC deadlines');
 const bad=setup({broken:true});await flush();check(bad.before().cancel,'partially registered guard remains closed');check(bad.messages.length===1&&bad.messages[0].type==='failure','blocker registration failure is reported without an acknowledgement');await bad.tick();check(bad.messages.every(m=>m.type==='failure'),'failed guard never claims registered blockers');
 const stale=setup({send:()=>Promise.resolve({version:1,online:true,generation:1,jsOrigins:[]})});await flush();check(stale.before().cancel,'obsolete native configuration cannot enable content');check(stale.messages.every(m=>m.type==='hello'),'obsolete configuration receives no ack');
 const denied=setup({send:m=>m.type==='ack'?Promise.reject(Error('rejected')):Promise.resolve({version:2,online:true,generation:9,jsOrigins:[]})});await flush();check(denied.before().cancel,'rejected acknowledgement leaves content blocked');
 const sync=setup({send:()=>{throw Error('native unavailable')}});await flush();check(sync.before().cancel,'synchronous native error is contained');await sync.tick();check(sync.messages.length===2,'synchronous native error releases retry state');
 const engine=fs.readFileSync(root+'/src/com/onionzweb/app/BrowserEngine.java','utf8');
 check(engine.indexOf('startupWindow.open(runtime)')<engine.indexOf('.ensureBuiltIn('),'private startup window opens before guard installation');
 check(engine.includes('usePrivateMode(true).allowJavascript(false)')&&engine.includes('"about:blank".equals(request.uri)?AllowOrDeny.ALLOW:AllowOrDeny.DENY'),'startup document is private, script-disabled and blank-only');
 check(engine.includes('extension=(WebExtension)updated;privateAllowed=true;generation++;guardReady=false;bindGuard(extension)'),'private-permission reload rebinds returned SDK extension');
 check(engine.includes('guardAcks==0')&&engine.includes('content guard did not acknowledge startup'),'missing acknowledgement produces actionable timeout');
 console.log('TOTAL '+count+' guard startup host/contract checks passed; not Android engine execution.');
})().catch(e=>{console.error(e);process.exitCode=1});
