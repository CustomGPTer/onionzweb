// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
/* Pure destination rules; used by the live extension and host regression tests. */
(function(scope){
 const valid=(raw)=>{try{const u=new URL(raw);const h=u.hostname.toLowerCase();return ['http:','https:'].includes(u.protocol)&&!u.username&&!u.password&&(!u.port||['80','443'].includes(u.port))&&/^(?:[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?\.)*[a-z2-7]{56}\.onion$/.test(h)&&!/[\x00-\x20\\]/.test(raw);}catch{return false;}};
 const origin=raw=>{try{return valid(raw)?new URL(raw).origin:'';}catch{return '';}};
 // Only directives that matter while scripts may run. Directives that change
 // script-free page loading would make OnionzWeb recognisable to websites; the
 // onion-only network rule is enforced invisibly by the request listener.
 const csp=(raw,allowed)=>"script-src "+(allowed.has(origin(raw))?origin(raw)+" 'unsafe-inline'":"'none'")+"; worker-src 'none'; object-src 'none'";
 scope.OnionGuard={valid,origin,csp};
})(globalThis);
