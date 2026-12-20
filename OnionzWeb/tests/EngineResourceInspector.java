// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
import java.io.*;import java.nio.file.*;import java.security.*;import java.util.*;import java.util.zip.*;
import org.jf.dexlib2.*;import org.jf.dexlib2.iface.*;import org.jf.dexlib2.iface.instruction.*;
import org.jf.dexlib2.iface.instruction.formats.ArrayPayload;
/** Compares retained engine method bodies with the pinned input by resolved values. */
public final class EngineResourceInspector {
 static String key(Method m){return m.getDefiningClass()+"->"+m.getName()+m.getParameterTypes()+m.getReturnType();}
 static String sha(byte[] bytes)throws Exception{return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));}
 static String body(Method m)throws Exception{
  StringBuilder s=new StringBuilder().append(m.getAccessFlags());var impl=m.getImplementation();if(impl==null)return s.toString();s.append('/').append(impl.getRegisterCount());
  for(Instruction i:impl.getInstructions()){
   String op=i.getOpcode().toString().replace("CONST_STRING_JUMBO","CONST_STRING");s.append('|').append(op);
   if(i instanceof ReferenceInstruction)s.append(':').append(((ReferenceInstruction)i).getReference());
   if(i instanceof DualReferenceInstruction)s.append(':').append(((DualReferenceInstruction)i).getReference2());
   if(i instanceof OneRegisterInstruction)s.append(':').append(((OneRegisterInstruction)i).getRegisterA());
   if(i instanceof TwoRegisterInstruction)s.append(':').append(((TwoRegisterInstruction)i).getRegisterB());
   if(i instanceof ThreeRegisterInstruction)s.append(':').append(((ThreeRegisterInstruction)i).getRegisterC());
   if(i instanceof FiveRegisterInstruction){var x=(FiveRegisterInstruction)i;s.append(':').append(x.getRegisterC()).append(',').append(x.getRegisterD()).append(',').append(x.getRegisterE()).append(',').append(x.getRegisterF()).append(',').append(x.getRegisterG());}
   if(i instanceof RegisterRangeInstruction)s.append(':').append(((RegisterRangeInstruction)i).getStartRegister());
   if(i instanceof VariableRegisterInstruction)s.append(':').append(((VariableRegisterInstruction)i).getRegisterCount());
   if(i instanceof WideLiteralInstruction)s.append(':').append(((WideLiteralInstruction)i).getWideLiteral());
   if(i instanceof OffsetInstruction)s.append(':').append(((OffsetInstruction)i).getCodeOffset());
   if(i instanceof SwitchPayload)for(var x:((SwitchPayload)i).getSwitchElements())s.append(':').append(x.getKey()).append(',').append(x.getOffset());
   if(i instanceof ArrayPayload){var x=(ArrayPayload)i;s.append(':').append(x.getElementWidth()).append(':').append(x.getArrayElements());}
  }
  for(var t:impl.getTryBlocks()){s.append("/try").append(t.getStartCodeAddress()).append(':').append(t.getCodeUnitCount());for(var h:t.getExceptionHandlers())s.append(':').append(h.getExceptionType()).append(':').append(h.getHandlerCodeAddress());}
  return sha(s.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
 }
 public static void main(String[]args)throws Exception{
  File engine=new File(args[0]),apk=new File(args[1]);
  try(ZipFile a=new ZipFile(apk);ZipFile b=new ZipFile(engine)){
   ZipEntry entry=a.getEntry("assets/omni.ja");if(entry==null)throw new AssertionError("Missing isolation-readable APK resources");
   if(entry.getMethod()!=ZipEntry.STORED)throw new AssertionError("Omnijar must be stored");
   if(!sha(a.getInputStream(entry).readAllBytes()).equals("5182c02222015c8ae93cf2b5a01a13ca53ba5d8ce8f5f911963db0cd053b62e4"))throw new AssertionError("Resource bytes changed");
   for(var e:Collections.list(b.entries()))if(e.getName().startsWith("lib/")&&!Arrays.equals(a.getInputStream(a.getEntry(e.getName())).readAllBytes(),b.getInputStream(e).readAllBytes()))throw new AssertionError("Native library changed: "+e.getName());
  }
  var original=DexFileFactory.loadDexContainer(engine,null);Map<String,String> hashes=new HashMap<>();
  for(String entry:original.getDexEntryNames())for(ClassDef c:original.getEntry(entry).getDexFile().getClasses())for(Method m:c.getMethods())hashes.put(key(m),body(m));
  var output=DexFileFactory.loadDexContainer(apk,null);int checked=0,changes=0;String expected="Lorg/mozilla/gecko/GeckoThread;->extractOmnijar[Landroid/content/Context;]Ljava/io/File;";
  for(String entry:Arrays.asList("classes.dex","classes2.dex","classes3.dex"))for(ClassDef c:output.getEntry(entry).getDexFile().getClasses())for(Method m:c.getMethods()){
   String name=key(m),old=hashes.get(name);if(old==null)throw new AssertionError("Unexpected engine method "+name);checked++;
   if(!old.equals(body(m))){
    if(!name.equals(expected))throw new AssertionError("Unexpected engine body change "+name);changes++;
    List<String> ops=new ArrayList<>();List<String> refs=new ArrayList<>();
    for(Instruction i:m.getImplementation().getInstructions()){ops.add(i.getOpcode().toString());if(i instanceof ReferenceInstruction)refs.add(((ReferenceInstruction)i).getReference().toString());}
    if(!ops.equals(Arrays.asList("NEW_INSTANCE","INVOKE_VIRTUAL","MOVE_RESULT_OBJECT","INVOKE_DIRECT","RETURN_OBJECT"))||!refs.equals(Arrays.asList("Ljava/io/File;","Landroid/content/Context;->getPackageResourcePath()Ljava/lang/String;","Ljava/io/File;-><init>(Ljava/lang/String;)V")))throw new AssertionError("Resource helper differs from reviewed APK-only locator");
   }
  }
  if(changes!=1)throw new AssertionError("Expected one explicit resource helper change, got "+changes);
  System.out.println("PASS "+checked+" retained engine methods compared; only the reviewed APK resource locator differs.");
  System.out.println("PASS all original native libraries and omnijar bytes unchanged; uncompressed resources packaged inside APK.");
 }
}
