// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import android.content.Context;import android.os.*;import java.io.*;import java.util.*;import org.json.*;import org.mozilla.geckoview.*;import org.mozilla.gecko.util.GeckoBundle;
/** Tor-patched Gecko runtime. API headers are compile-only; one explicit helper locates APK-packaged resources. */
final class BrowserEngine {
 interface Listener {void status(String text);void ready();void failed(String text);}
 static BrowserEngine instance;final long startedAt=System.currentTimeMillis();
 final Context ctx;final BrowserPolicy policy=new BrowserPolicy();final Handler main=new Handler(Looper.getMainLooper());
 GeckoRuntime runtime;TorAndroidIntegration tor;Listener listener;boolean active=false,torReady=false,guardReady=false,prefsReady=false,privateAllowed=false,clearing=false,broken=false;long generation=1,lastAck=0;final BrowserStatusState messages=new BrowserStatusState();long announcedReadyGeneration=-1;TorConnectStageName torStage;boolean wantBootstrap=false;WebExtension extension;GeckoSession startupWindow;boolean startupDocumentReady=false;long guardHellos=0,guardAcks=0,guardRejects=0;String lastGuardReject="none";
 static BrowserEngine get(Context ctx)throws Exception{if(instance==null)instance=new BrowserEngine(ctx.getApplicationContext());return instance;}
 private BrowserEngine(Context c)throws Exception{
  ctx=c;File profile=new File(BrowserFiles.parent(c),UUID.randomUUID().toString());if(!profile.mkdirs())throw new IOException("Could not create private browser profile");
  JSONObject prefs;try(InputStream in=c.getAssets().open("browser-prefs.json")){ByteArrayOutputStream out=new ByteArrayOutputStream();byte[]b=new byte[8192];int n;while((n=in.read(b))>0)out.write(b,0,n);prefs=new JSONObject(out.toString("UTF-8"));}
  File config=new File(profile,"engine-config.yaml");try(Writer out=new OutputStreamWriter(new FileOutputStream(config),"UTF-8")){out.write("prefs:\n");Iterator<String> keys=prefs.keys();while(keys.hasNext()){String k=keys.next();out.write("  "+JSONObject.quote(k)+": "+(prefs.get(k) instanceof String?JSONObject.quote(prefs.getString(k)):String.valueOf(prefs.get(k)))+"\n");}}
  ContentBlocking.Settings cb=(ContentBlocking.Settings)new ContentBlocking.Settings.Builder().cookieBehavior(ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY).cookieBehaviorPrivateMode(ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY).safeBrowsing(0).contentBlockingDatabase(false).build();
  GeckoRuntimeSettings settings=(GeckoRuntimeSettings)new GeckoRuntimeSettings.Builder().arguments(new String[]{"-profile",profile.getAbsolutePath()}).configFilePath(config.getAbsolutePath()).remoteDebuggingEnabled(false).debugLogging(false).consoleOutput(false).javaScriptEnabled(true).loginAutofillEnabled(false).aboutConfigEnabled(false).appZygoteProcessEnabled(false).isolatedProcessEnabled(true).contentBlocking(cb).build();
  runtime=GeckoRuntime.create(c,settings);
  // Gecko emits extension late-startup/paint notifications from its first
  // window. Open only an inert private document before waiting for the guard.
  startupWindow=new GeckoSession(new GeckoSessionSettings.Builder().usePrivateMode(true).allowJavascript(false).suspendMediaWhenInactive(true).build());
  startupWindow.setNavigationDelegate(new GeckoSession.NavigationDelegate(){
   public GeckoResult onLoadRequest(GeckoSession session,GeckoSession.NavigationDelegate.LoadRequest request){return GeckoResult.fromValue("about:blank".equals(request.uri)?AllowOrDeny.ALLOW:AllowOrDeny.DENY);}
   public GeckoResult onSubframeLoadRequest(GeckoSession session,GeckoSession.NavigationDelegate.LoadRequest request){return GeckoResult.fromValue(AllowOrDeny.DENY);}
   public GeckoResult onNewSession(GeckoSession session,String uri){return GeckoResult.fromValue(null);}
  });
  startupWindow.setProgressDelegate(new GeckoSession.ProgressDelegate(){public void onPageStop(GeckoSession session,boolean success){startupDocumentReady=success;}});
  startupWindow.open(runtime);startupWindow.setActive(true);startupWindow.loadUri("about:blank");
  final String[] critical={"network.proxy.failover_direct","network.proxy.no_proxies_on","network.proxy.socks_remote_dns","network.trr.mode","media.peerconnection.enabled","network.http.http3.enable","network.webtransport.enabled","network.proxy.type","network.dns.disabled","network.http.speculative-parallel-limit","network.http.altsvc.enabled","media.eme.enabled","dom.webshare.enabled","device.sensors.enabled","browser.sessionhistory.max_total_viewers","browser.security_level.security_slider","svg.disabled","mathml.disabled","javascript.options.ion","javascript.options.baselinejit","javascript.options.native_regexp","javascript.options.asmjs","dom.serviceWorkers.enabled","geo.enabled","privacy.resistFingerprinting","privacy.firstparty.isolate","browser.cache.disk.enable","network.cookie.cookieBehavior","network.cookie.cookieBehavior.pbmode","toolkit.telemetry.enabled","datareporting.healthreport.uploadEnabled","extensions.update.enabled","media.autoplay.default","media.hls.enabled","gfx.downloadable_fonts.enabled"};
  GeckoPreferenceController.getGeckoPrefs(Arrays.asList(critical)).accept(value->main.post(()->{try{
   List values=(List)value;if(values.size()!=critical.length){fail("Browser startup blocked: the privacy-setting check returned incomplete results.");return;}for(Object item:values){GeckoPreferenceController.GeckoPreference pref=(GeckoPreferenceController.GeckoPreference)item;Object expected=prefs.get(pref.pref);if(!String.valueOf(expected).equals(String.valueOf(pref.getValue()))){fail("Browser startup blocked: privacy setting "+pref.pref+" did not match the required value.");return;}}
   prefsReady=true;generation++;guardReady=false;update("Browser privacy settings verified · connecting to Tor");maybeReady();
  }catch(Exception error){fail("Browser startup blocked: privacy settings could not be verified ("+error.getClass().getSimpleName()+").");}}),error->main.post(()->fail("Browser startup blocked: the engine privacy query failed ("+error.getClass().getSimpleName()+").")));
  main.postDelayed(()->{if(!prefsReady||extension==null||!privateAllowed)fail("Browser protection startup timed out. Live browsing remains blocked.");},45000);
  tor=runtime.getTorIntegrationController();
  tor.registerBootstrapStateChangeListener(new TorAndroidIntegration.BootstrapStateChangeListener(){
   public void onBootstrapProgress(double progress,boolean warnings){update("Connecting through Tor · "+(int)progress+"%"+(warnings?" · network warning":""));}
   public void onBootstrapStageChange(TorConnectStage stage){torStage=stage.name;if(torStage==TorConnectStageName.Bootstrapping||torStage==TorConnectStageName.Bootstrapped)wantBootstrap=false;boolean before=torReady;torReady=Boolean.TRUE.equals(stage.isBootstrapped());if(before!=torReady){generation++;guardReady=false;}if(torReady){update("Tor connected · enforcing onion policy");maybeReady();}else{update("Tor · "+stage.name.toString());if(before&&listener!=null)listener.failed("Tor connection lost. Browsing is stopped; reconnect to continue.");if(active&&wantBootstrap&&(torStage==TorConnectStageName.Start||torStage==TorConnectStageName.Offline))connect();}}
  });
  runtime.getWebExtensionController().ensureBuiltIn("resource://android/assets/onion-guard/","onion-guard@onionzweb.local").accept(value->{
   extension=(WebExtension)value;bindGuard(extension);
   runtime.getWebExtensionController().setAllowedInPrivateBrowsing(extension,true).accept(updated->{
    // The SDK returns the reloaded/updated extension. Bind that instance too.
    extension=(WebExtension)updated;privateAllowed=true;generation++;guardReady=false;bindGuard(extension);update("Privacy guard installed · connecting to Tor");
   },error->fail("Could not enable the private browsing guard"));
  },error->fail("Could not install the onion-only browser guard"));
  main.postDelayed(()->{if(!broken&&active&&guardAcks==0)fail("The content guard did not acknowledge startup. Open Connection details and copy the report.");},75000);
  main.postDelayed(watchdog,1000);
 }
 void bindGuard(WebExtension guard){guard.setMessageDelegate(new WebExtension.MessageDelegate(){
  public void onConnect(WebExtension.Port port){port.disconnect();}
  public GeckoResult onMessage(String nativeApp,Object message,WebExtension.MessageSender sender){
   if(sender==null||sender.webExtension==null||!GuardIdentity.trusted(nativeApp,sender.webExtension.id,sender.webExtension.isBuiltIn,sender.environmentType==WebExtension.MessageSender.ENV_TYPE_EXTENSION))return rejectGuard("sender_identity");
   JSONObject m=message instanceof JSONObject?(JSONObject)message:null;if(m==null||m.optInt("version")!=2)return rejectGuard("protocol_version");
   String type=m.optString("type");
   if("failure".equals(type)){fail("The content guard could not register its request blockers. Browsing remains blocked.");return GeckoResult.fromValue(config());}
   if(!m.optBoolean("registered",false))return rejectGuard("request_blockers_not_registered");
   if("hello".equals(type)){guardHellos++;return GeckoResult.fromValue(config());}
   if(!"ack".equals(type))return rejectGuard("message_type");
   if(m.optLong("generation",-1)!=generation)return rejectGuard("stale_configuration");
   guardAcks++;lastGuardReject="none";if(!ready())announcedReadyGeneration=-1;guardReady=true;lastAck=SystemClock.elapsedRealtime();maybeReady();return GeckoResult.fromValue(config());
  }
 },"onionz_guard");}
 GeckoResult rejectGuard(String code){guardRejects++;lastGuardReject=code;return GeckoResult.fromException(new SecurityException("Guard message rejected: "+code));}
 void releaseStartupWindow(){GeckoSession session=startupWindow;if(session!=null){startupWindow=null;session.stop();session.close();}}
 // EventDispatcher's JNI callback unboxes GeckoBundle, not JSONObject. The
 // inbound message uses JSONObject, but that is not a supported reply type.
 GeckoBundle config(){GeckoBundle o=new GeckoBundle(4);o.putInt(2,"version");o.putLong(generation,"generation");o.putBoolean("online",active&&torReady&&prefsReady&&privateAllowed&&!clearing&&!broken);o.putStringArray(policy.allowed().toArray(new String[0]),"jsOrigins");return o;}
 final Runnable watchdog=new Runnable(){public void run(){if(guardReady&&SystemClock.elapsedRealtime()-lastAck>4000){guardReady=false;announcedReadyGeneration=-1;update("The content guard stopped responding. Browsing has been suspended.");if(listener!=null)listener.failed(messages.text());}main.postDelayed(this,1000);}};
 boolean ready(){return active&&torReady&&prefsReady&&privateAllowed&&guardReady&&!clearing&&!broken&&SystemClock.elapsedRealtime()-lastAck<3500;}
 void update(String s){messages.update(s);if(listener!=null)listener.status(messages.text());}
 void fail(String reason){messages.fail(reason);broken=true;active=false;guardReady=false;generation++;update(reason);if(listener!=null)listener.failed(messages.failure());}
 void maybeReady(){if(ready()&&listener!=null){if(announcedReadyGeneration!=generation){announcedReadyGeneration=generation;update("Private session · onion content only");}listener.ready();}}
 void activate(boolean value){if(active!=value){active=value;guardReady=false;generation++;}if(value&&!torReady&&!broken)connect();}
 void connect(){
  if(broken||torReady)return;wantBootstrap=true;update("Connecting through Tor");
  if(torStage==TorConnectStageName.Loading)return;
  if(torStage==TorConnectStageName.Bootstrapping){wantBootstrap=false;return;}
  if(torStage==TorConnectStageName.ProviderStopped){tor.restartProvider().accept(value->{},error->fail("Tor could not restart. Force stop and reopen OnionzWeb."));return;}
  if(torStage!=null&&torStage!=TorConnectStageName.Start&&torStage!=TorConnectStageName.Offline){tor.startAgain().accept(value->{},error->fail("Tor could not reset. Force stop and reopen OnionzWeb."));return;}
  // A premature beginBootstrap is silently ignored by upstream while its
  // provider is loading. Keep the intent until the Start stage is observed.
  if(torStage!=null)wantBootstrap=false;
  tor.beginBootstrap().accept(value->{},error->fail("Tor could not start. Force stop and reopen OnionzWeb."));
 }
 String startupStatus(){if(broken)return messages.failure();if(clearing)return "Clearing private browser data…";if(!prefsReady)return "Checking browser privacy settings…";if(extension==null||!privateAllowed)return "Starting the onion-only content guard…";if(!torReady)return messages.text();if(!guardReady||SystemClock.elapsedRealtime()-lastAck>=3500)return "Tor connected · waiting for the content guard";return active?"Private session · onion content only":"Private browser paused";}
 String diagnostics(){String version="unknown";try{version=ctx.getPackageManager().getPackageInfo(ctx.getPackageName(),0).versionName;}catch(Exception ignored){}long age=lastAck==0?-1:SystemClock.elapsedRealtime()-lastAck;return "OnionzWeb browser startup\nVersion: "+version+"\nTor stage: "+(torStage==null?"not reported":torStage.toString())+"\nTor ready: "+torReady+"\nPrivacy settings verified: "+prefsReady+"\nGuard installed: "+(extension!=null)+"\nGuard allowed in private tabs: "+privateAllowed+"\nEngine resources: installed APK\nPrivate startup window open: "+(startupWindow!=null)+"\nStartup blank document ready: "+startupDocumentReady+"\nGuard hello messages: "+guardHellos+"\nGuard acknowledgements: "+guardAcks+"\nGuard rejected messages: "+guardRejects+"\nLast rejection: "+lastGuardReject+"\nGuard acknowledgement: "+guardReady+"\nGuard heartbeat age (ms): "+age+"\nBrowser active: "+active+"\nCleanup running: "+clearing+"\nStartup blocked: "+broken+"\nStatus: "+messages.text();}
 void policyChanged(){guardReady=false;generation++;}
 void clear(Runnable done){if(clearing)return;clearing=true;guardReady=false;generation++;policy.reset();runtime.getStorageController().clearData(StorageController.ClearFlags.ALL).accept(value->{clearing=false;generation++;update("Temporary browser data cleared");done.run();},error->fail("Browser cleanup failed. Close and restart OnionzWeb before browsing again."));}
 void clearSite(String host,Runnable done){guardReady=false;generation++;runtime.getStorageController().clearDataFromBaseDomain(host,StorageController.ClearFlags.ALL).accept(value->{done.run();},error->fail("Could not clear this site's data; restart the private session."));}
}
