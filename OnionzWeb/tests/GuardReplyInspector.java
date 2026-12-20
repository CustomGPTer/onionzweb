// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
import java.io.File;
import org.jf.dexlib2.DexFileFactory;
import org.jf.dexlib2.iface.*;
import org.jf.dexlib2.iface.instruction.*;
/** Inspect the actual signed app, never the compile-only API headers. */
public final class GuardReplyInspector {
 public static void main(String[]args)throws Exception{
  var container=DexFileFactory.loadDexContainer(new File(args[0]),null);boolean found=false;
  for(String entry:container.getDexEntryNames())for(ClassDef cls:container.getEntry(entry).getDexFile().getClasses())if(cls.getType().equals("Lcom/onionzweb/app/BrowserEngine;"))for(Method m:cls.getMethods())if(m.getName().equals("config")){
   found=true;if(!m.getReturnType().equals("Lorg/mozilla/gecko/util/GeckoBundle;"))throw new AssertionError("Unsupported native reply class: "+m.getReturnType());
   boolean allocated=false,version=false,generation=false,online=false,origins=false;
   for(Instruction i:m.getImplementation().getInstructions())if(i instanceof ReferenceInstruction){String ref=((ReferenceInstruction)i).getReference().toString();
    if(ref.equals("Lorg/mozilla/gecko/util/GeckoBundle;"))allocated=true;
    if(ref.contains("GeckoBundle;->putInt(I"))version=true;
    if(ref.contains("GeckoBundle;->putLong(J"))generation=true;
    if(ref.contains("GeckoBundle;->putBoolean("))online=true;
    if(ref.contains("GeckoBundle;->putStringArray([Ljava/lang/String;"))origins=true;
    if(ref.contains("Lorg/json/JSONObject;"))throw new AssertionError("Reply still constructs a JSON object");
   }
   if(!(allocated&&version&&generation&&online&&origins))throw new AssertionError("Missing typed guard reply fields");
  }
  if(!found)throw new AssertionError("Reply method absent");
  System.out.println("PASS signed APK returns GeckoBundle with integer protocol, numeric generation, boolean online and string-array origins.");
 }
}
