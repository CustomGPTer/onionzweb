// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
'use strict';
let config={version:2,online:false,generation:0,jsOrigins:[]}, permitted=new Set(), lastContact=0, registered=false;
const live=()=>registered&&config.online&&Date.now()-lastContact<3500;
try {
 browser.webRequest.onBeforeRequest.addListener(d=>({cancel:!live()||!OnionGuard.valid(d.url)||d.type==='font'||d.type==='websocket'||(d.type==='script'&&!permitted.has(OnionGuard.origin(d.documentUrl||d.originUrl||'')))}),{urls:['<all_urls>']},['blocking']);
 browser.webRequest.onHeadersReceived.addListener(d=>{
  if(!live()||!OnionGuard.valid(d.url))return {cancel:true};
  let headers=d.responseHeaders||[];
  if(d.type==='main_frame'||d.type==='sub_frame')headers.push({name:'Content-Security-Policy',value:OnionGuard.csp(d.url,permitted)});
  return {responseHeaders:headers};
 },{urls:['<all_urls>']},['blocking','responseHeaders']);
 registered=true;
}catch{config.online=false;}
// Only the packaged extension background can use the native policy channel.
// A missing native delegate must not leave polling permanently wedged.
function nativeRequest(message){return new Promise((resolve,reject)=>{
 let settled=false;const timeout=setTimeout(()=>{if(!settled){settled=true;reject(new Error('Native guard response timed out'));}},4000);
 Promise.resolve().then(()=>browser.runtime.sendNativeMessage('onionz_guard',message)).then(value=>{if(!settled){settled=true;clearTimeout(timeout);resolve(value);}},error=>{if(!settled){settled=true;clearTimeout(timeout);reject(error);}});
});}
let polling=false;
async function heartbeat(){if(polling)return;polling=true;try{
 if(!registered){await nativeRequest({type:'failure',version:2,code:'listener_registration'});return;}
 const value=await nativeRequest({type:'hello',version:2,registered:true});
 if(!value||value.version!==2)throw new Error('Policy unavailable');
 config=value;permitted=new Set(value.jsOrigins||[]);lastContact=Date.now();
 await nativeRequest({type:'ack',version:2,registered:true,generation:value.generation});
}catch{config.online=false;lastContact=0;}finally{polling=false;}}
heartbeat();setInterval(heartbeat,700);
