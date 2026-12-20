// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import android.content.*;
import android.database.Cursor;
import android.security.keystore.*;
import android.util.Base64;
import java.io.*;
import java.security.*;
import java.util.*;
import javax.crypto.*;
import javax.crypto.spec.GCMParameterSpec;
import org.json.*;
import net.zetetic.database.sqlcipher.SQLiteDatabase;
public final class Store {
 public static volatile String startupStage="Preparing local storage";
 final Context ctx; final SQLiteDatabase db; final File file; public final SharedPreferences prefs;
 Store(Context c)throws Exception{
  ctx=c;prefs=c.getSharedPreferences("settings",0);startupStage="Loading encrypted database library";System.loadLibrary("sqlcipher");file=new File(c.getNoBackupFilesDir(),"onionz.db");
  startupStage="Opening encrypted database";
  db=SQLiteDatabase.openOrCreateDatabase(file,key(),null,(broken,error)->{throw error;});
  try {
  startupStage="Configuring database journal";
  // These PRAGMA setters return a row. Android's execSQL rejects SQLITE_ROW.
  try(net.zetetic.database.sqlcipher.SQLiteStatement journal=db.compileStatement("PRAGMA journal_mode=DELETE")){
   if(!"delete".equalsIgnoreCase(journal.simpleQueryForString()))throw new IllegalStateException("Could not enable the database rollback journal");
  }
  startupStage="Configuring private temporary storage";
  db.execSQL("PRAGMA temp_store=MEMORY");
  startupStage="Configuring secure deletion";
  try(net.zetetic.database.sqlcipher.SQLiteStatement secure=db.compileStatement("PRAGMA secure_delete=ON")){
   if(secure.simpleQueryForLong()!=1L)throw new IllegalStateException("Could not enable secure deletion");
  }
  startupStage="Preparing encrypted search tables";
  db.execSQL("CREATE TABLE IF NOT EXISTS seeds(url TEXT PRIMARY KEY,label TEXT,enabled INTEGER DEFAULT 1)");
  db.execSQL("CREATE TABLE IF NOT EXISTS pages(id INTEGER PRIMARY KEY,url TEXT UNIQUE,host TEXT,title TEXT,body TEXT,hash TEXT,updated INTEGER,star INTEGER DEFAULT 0)");
  db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS unique_body ON pages(hash)");
  db.execSQL("CREATE INDEX IF NOT EXISTS hosts ON pages(host)");
  db.execSQL("CREATE VIRTUAL TABLE IF NOT EXISTS search USING fts5(title,body,content='pages',content_rowid='id',tokenize='unicode61')");
  db.execSQL("CREATE TRIGGER IF NOT EXISTS pa AFTER INSERT ON pages BEGIN INSERT INTO search(rowid,title,body) VALUES(new.id,new.title,new.body); END");
  db.execSQL("CREATE TRIGGER IF NOT EXISTS pd AFTER DELETE ON pages BEGIN INSERT INTO search(search,rowid,title,body) VALUES('delete',old.id,old.title,old.body); END");
  db.execSQL("CREATE TRIGGER IF NOT EXISTS pu AFTER UPDATE ON pages BEGIN INSERT INTO search(search,rowid,title,body) VALUES('delete',old.id,old.title,old.body); INSERT INTO search(rowid,title,body) VALUES(new.id,new.title,new.body); END");
  db.execSQL("CREATE TABLE IF NOT EXISTS queue(id INTEGER PRIMARY KEY,url TEXT UNIQUE,depth INTEGER,state INTEGER DEFAULT 0,reason TEXT DEFAULT '')");
  db.execSQL("CREATE INDEX IF NOT EXISTS qstate ON queue(state,id)");
  db.execSQL("UPDATE queue SET state=0 WHERE state=1");
  db.execSQL("CREATE TABLE IF NOT EXISTS history(q TEXT PRIMARY KEY,t INTEGER)");
  if(!prefs.getBoolean("seeded",false)){addSeed("http://xao2lxsmia2edq2n5zxg6uahx6xox2t7bfjw6b5vdzsxi7ezmqob6qid.onion/","Tor Project directory");addSeed("http://juhanurmihxlp77nkq76byazcldy2hlmovfu2epvl5ankdibsot4csyd.onion/onions/","Ahmia discovery list");addSeed("http://sdolvtfhatvsysc6l34d65ymdwxcujausv7k5jk4cy5ttzhjoi6fzvyd.onion/directory/","SecureDrop directory");prefs.edit().putBoolean("seeded",true).apply();}
  prefs.edit().putBoolean("wasRunning",false).apply();
  db.execSQL("CREATE TABLE IF NOT EXISTS browser_bookmarks(url TEXT PRIMARY KEY,title TEXT,t INTEGER)");
  db.execSQL("CREATE TABLE IF NOT EXISTS browser_history(url TEXT PRIMARY KEY,title TEXT,t INTEGER)");
  db.execSQL("CREATE TABLE IF NOT EXISTS browser_scripts(origin TEXT PRIMARY KEY,t INTEGER)");
  if(!prefs.getBoolean("browserHistory",false))db.execSQL("DELETE FROM browser_history");
  startupStage="Ready";
  }catch(RuntimeException|Error failure){try{db.close();}catch(RuntimeException ignored){}throw failure;}
 }
 public synchronized void browserRemember(String url,String title,boolean bookmark){
  if(Core.onion(url,null)==null)return;if(!bookmark&&!prefs.getBoolean("browserHistory",false))return;
  ContentValues v=new ContentValues();v.put("url",url);v.put("title",title==null?"":title.substring(0,Math.min(title.length(),500)));v.put("t",System.currentTimeMillis());db.insertWithOnConflict(bookmark?"browser_bookmarks":"browser_history",null,v,SQLiteDatabase.CONFLICT_REPLACE);
  if(!bookmark)db.execSQL("DELETE FROM browser_history WHERE url NOT IN (SELECT url FROM browser_history ORDER BY t DESC LIMIT 1000)");
 }
 /** True when a browser bookmark or a saved index page belongs to this onion service (including its subdomains). */
 public synchronized boolean bookmarkedService(String service)throws Exception{
  if(service==null||!service.matches("[a-z2-7]{56}\\.onion"))return false;String like="%"+service+"%";
  JSONArray r=rows("SELECT url FROM browser_bookmarks WHERE url LIKE ? UNION SELECT url FROM pages WHERE star=1 AND url LIKE ?",new String[]{like,like});
  for(int i=0;i<r.length();i++)if(BrowserPolicy.sameService(r.getJSONObject(i).optString("url"),service))return true;return false;
 }
 public synchronized JSONArray browserSaved(boolean bookmarks)throws Exception{return rows("SELECT url,title FROM "+(bookmarks?"browser_bookmarks":"browser_history")+" ORDER BY t DESC LIMIT 1000",null);}
 /** Sites the user chose to always allow JavaScript on. Exact origins only, kept inside the encrypted index. */
 public synchronized List<String> scriptSites(){List<String> a=new ArrayList<>();try(Cursor c=db.rawQuery("SELECT origin FROM browser_scripts ORDER BY t DESC LIMIT 500",null)){while(c.moveToNext())a.add(c.getString(0));}return a;}
 public synchronized void scriptSite(String origin,boolean allow){if(origin==null){db.execSQL("DELETE FROM browser_scripts");return;}if(allow){ContentValues v=new ContentValues();v.put("origin",origin);v.put("t",System.currentTimeMillis());db.insertWithOnConflict("browser_scripts",null,v,SQLiteDatabase.CONFLICT_REPLACE);}else db.execSQL("DELETE FROM browser_scripts WHERE origin=?",new Object[]{origin});}
 public synchronized void browserForget(boolean bookmarks,String url){String table=bookmarks?"browser_bookmarks":"browser_history";if(url==null)db.execSQL("DELETE FROM "+table);else db.execSQL("DELETE FROM "+table+" WHERE url=?",new Object[]{url});}
 private byte[] key()throws Exception{
  KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
  if(!ks.containsAlias("onionzweb-index")){if(file.exists()&&file.length()>0)throw new GeneralSecurityException("Encryption key unavailable");KeyGenerator g=KeyGenerator.getInstance("AES","AndroidKeyStore");g.init(new KeyGenParameterSpec.Builder("onionzweb-index",KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT).setBlockModes("GCM").setEncryptionPaddings("NoPadding").build());g.generateKey();}
  SecretKey k=(SecretKey)ks.getKey("onionzweb-index",null);String wrapped=prefs.getString("wrapped","");
  Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
  if(wrapped.isEmpty()){byte[]raw=new byte[32];new SecureRandom().nextBytes(raw);cipher.init(Cipher.ENCRYPT_MODE,k);byte[]b=cipher.doFinal(raw);prefs.edit().putString("wrapped",Base64.encodeToString(b,2)).putString("iv",Base64.encodeToString(cipher.getIV(),2)).commit();return raw;}
  cipher.init(Cipher.DECRYPT_MODE,k,new GCMParameterSpec(128,Base64.decode(prefs.getString("iv",""),2)));return cipher.doFinal(Base64.decode(wrapped,2));
 }
 synchronized long count(String sql){try(Cursor c=db.rawQuery(sql,null)){return c.moveToFirst()?c.getLong(0):0;}}
 synchronized JSONArray rows(String sql,String[] args)throws Exception{
  JSONArray a=new JSONArray();try(Cursor c=db.rawQuery(sql,args)){while(c.moveToNext()){JSONObject o=new JSONObject();for(int i=0;i<c.getColumnCount();i++){if(c.getType(i)==Cursor.FIELD_TYPE_INTEGER)o.put(c.getColumnName(i),c.getLong(i));else if(c.getType(i)==Cursor.FIELD_TYPE_FLOAT)o.put(c.getColumnName(i),c.getDouble(i));else o.put(c.getColumnName(i),c.isNull(i)?"":c.getString(i));}a.put(o);}}return a;
 }
 public synchronized JSONArray seeds()throws Exception{return rows("SELECT * FROM seeds ORDER BY rowid",null);}
 public synchronized int addSeed(String u,String label){u=Core.onion(u,null);if(u==null)throw new IllegalArgumentException("Use a valid v3 .onion HTTP or HTTPS address. Normal websites are blocked.");ContentValues v=new ContentValues();v.put("url",u);v.put("label",label.trim().isEmpty()?Core.host(u):label.substring(0,Math.min(100,label.length())));return db.insertWithOnConflict("seeds",null,v,SQLiteDatabase.CONFLICT_IGNORE)==-1?0:1;}
 public synchronized void seedAction(String url,boolean remove,boolean enabled){if(remove)db.execSQL("DELETE FROM seeds WHERE url=?",new Object[]{url});else db.execSQL("UPDATE seeds SET enabled=? WHERE url=?",new Object[]{enabled?1:0,url});}
 public synchronized void seedQueue(boolean refresh)throws Exception{
  if(refresh)db.execSQL("DELETE FROM queue WHERE state>=2");
  if(refresh){db.execSQL("INSERT OR IGNORE INTO queue(url,depth) SELECT url,0 FROM pages");}
  db.execSQL("INSERT OR IGNORE INTO queue(url,depth) SELECT url,0 FROM seeds WHERE enabled=1");
 }
 public synchronized void enqueue(String url,int depth){if(depth>20||count("SELECT count(*) FROM queue WHERE state=0")>=50000)return;db.execSQL("INSERT OR IGNORE INTO queue(url,depth) VALUES(?,?)",new Object[]{url,depth});}
 public synchronized void enqueueMany(java.util.Set<String> urls,int depth){
  if(depth>20)return;long room=50000-count("SELECT count(*) FROM queue WHERE state=0");if(room<=0)return;
  db.beginTransaction();try(net.zetetic.database.sqlcipher.SQLiteStatement stmt=db.compileStatement("INSERT OR IGNORE INTO queue(url,depth) VALUES(?,?)")){
   for(String url:urls){if(room<=0)break;stmt.clearBindings();stmt.bindString(1,url);stmt.bindLong(2,depth);if(stmt.executeInsert()!=-1)room--;}
   db.setTransactionSuccessful();
  }finally{db.endTransaction();}
 }
 public synchronized JSONObject next()throws Exception {JSONArray a=rows("SELECT id,url,depth FROM queue WHERE state=0 ORDER BY depth,id LIMIT 1",null);if(a.length()==0)return null;JSONObject o=a.getJSONObject(0);db.execSQL("UPDATE queue SET state=1 WHERE id=?",new Object[]{o.getLong("id")});return o;}
 public synchronized CrawlRunner.Work claim(java.util.Set<String> busy)throws Exception{
  String authority="substr(url,instr(url,'://')+3,instr(substr(url,instr(url,'://')+3),'/')-1)";
  StringBuilder sql=new StringBuilder("SELECT id,url,depth FROM queue WHERE state=0");java.util.List<String> args=new java.util.ArrayList<>();
  for(String service:busy){sql.append(" AND ").append(authority).append(" NOT LIKE ? AND ").append(authority).append(" NOT LIKE ?");args.add("%"+service);args.add("%"+service+":%");}
  sql.append(" ORDER BY depth,id LIMIT 1");JSONArray found=rows(sql.toString(),args.toArray(new String[0]));if(found.length()==0)return null;
  JSONObject o=found.getJSONObject(0);long id=o.getLong("id");db.execSQL("UPDATE queue SET state=1 WHERE id=? AND state=0",new Object[]{id});return new CrawlRunner.Work(id,o.getString("url"),o.getInt("depth"));
 }
 public synchronized void requeue(long id){db.execSQL("UPDATE queue SET state=0 WHERE id=? AND state=1",new Object[]{id});}
 public synchronized void done(long id,int state,String reason){db.execSQL("UPDATE queue SET state=?,reason=? WHERE id=?",new Object[]{state,reason,id});}
 public synchronized void resetActive(){db.execSQL("UPDATE queue SET state=0 WHERE state=1");}
 public synchronized boolean save(String url,String title,String body)throws Exception {
  String hash=hex(MessageDigest.getInstance("SHA-256").digest(body.getBytes("UTF-8")));
  if(body.trim().length()<30)return false;
  try(Cursor c=db.rawQuery("SELECT url FROM pages WHERE hash=? AND url!=? LIMIT 1",new String[]{hash,url})){if(c.moveToFirst())return false;}
  ContentValues v=new ContentValues();v.put("url",url);v.put("host",Core.host(url));v.put("title",title.isEmpty()?Core.host(url):title);v.put("body",body);v.put("hash",hash);v.put("updated",System.currentTimeMillis());
  if(db.update("pages",v,"url=?",new String[]{url})==0)db.insertOrThrow("pages",null,v);return true;
 }
 public static String hex(byte[]a){StringBuilder s=new StringBuilder();for(byte b:a)s.append(String.format(Locale.ROOT,"%02x",b&255));return s.toString();}
 public synchronized JSONObject search(String q,String sort,boolean stars,int offset)throws Exception{
  q=q.substring(0,Math.min(500,q.length()));Core.Query p=new Core.Query(q);List<String> args=new ArrayList<>();String join="",where=" WHERE 1=1",order="p.updated DESC",snippet="substr(p.body,1,260)";
  if(!p.fts().isEmpty()){join=" JOIN search ON search.rowid=p.id";where+=" AND search MATCH ?";args.add(p.fts());order="bm25(search,5.0,1.0)";snippet="snippet(search,1,'','',' … ',36)";}
  if(!p.site.isEmpty()){where+=" AND p.host=?";args.add(p.site);}
  for(String e:p.excluded){where+=" AND instr(lower(p.title||' '||p.body),?)=0";args.add(e);}
  if(stars)where+=" AND p.star=1";
  if(sort.equals("newest"))order="p.updated DESC";if(sort.equals("title"))order="p.title COLLATE NOCASE";
  String[]a=args.toArray(new String[0]);long n;try(Cursor c=db.rawQuery("SELECT count(*) FROM pages p"+join+where,a)){c.moveToFirst();n=c.getLong(0);}
  JSONArray items=rows("SELECT p.id,p.url,p.host,p.title,p.updated,p.star,"+snippet+" AS snippet FROM pages p"+join+where+" ORDER BY "+order+" LIMIT 30 OFFSET "+Math.max(0,Math.min(offset,100000)),a);
  if(prefs.getBoolean("history",false)&&!q.trim().isEmpty()){db.execSQL("INSERT OR REPLACE INTO history(q,t) VALUES(?,?)",new Object[]{q,System.currentTimeMillis()});db.execSQL("DELETE FROM history WHERE q NOT IN (SELECT q FROM history ORDER BY t DESC LIMIT 100)");}
  return new JSONObject().put("items",items).put("total",n).put("offset",offset);
 }
 public synchronized JSONArray page(long id)throws Exception{return rows("SELECT id,url,host,title,body,updated,star FROM pages WHERE id=?",new String[]{""+id});}
 public synchronized void removePage(String url){db.execSQL("DELETE FROM pages WHERE url=?",new Object[]{url});}
 public synchronized void bookmark(long id){db.execSQL("UPDATE pages SET star=1-star WHERE id=?",new Object[]{id});}
 public synchronized JSONArray sites()throws Exception{return rows("SELECT host,count(*) AS pages,max(updated) AS updated FROM pages GROUP BY host ORDER BY pages DESC LIMIT 500",null);}
 public synchronized JSONArray failures()throws Exception{return rows("SELECT url,reason FROM queue WHERE state=3 ORDER BY id DESC LIMIT 30",null);}
 public synchronized void retryFailures(){db.execSQL("UPDATE queue SET state=0,reason='' WHERE state=3");}
 public synchronized void deleteSite(String host){db.execSQL("DELETE FROM pages WHERE host=?",new Object[]{host});db.execSQL("DELETE FROM queue WHERE url LIKE ?",new Object[]{"%://"+host+"/%"});db.execSQL("VACUUM");}
 public synchronized void clear(){db.execSQL("DELETE FROM pages");db.execSQL("DELETE FROM queue");db.execSQL("DELETE FROM history");db.execSQL("VACUUM");}
 public synchronized void clearHistory(){db.execSQL("DELETE FROM history");}
 public synchronized JSONObject stats()throws Exception{
  return new JSONObject().put("pages",count("SELECT count(*) FROM pages")).put("sites",count("SELECT count(DISTINCT host) FROM pages")).put("queued",count("SELECT count(*) FROM queue WHERE state=0")).put("failed",count("SELECT count(*) FROM queue WHERE state=3")).put("bookmarks",count("SELECT count(*) FROM pages WHERE star=1")).put("bytes",bytes()).put("capMB",prefs.getLong("capMB",3000)).put("pageLimit",prefs.getLong("pageLimit",1000));
 }
 public long bytes(){long n=file.length();for(String s:new String[]{"-journal","-wal","-shm"})n+=new File(file+s).length();return n;}
 public synchronized boolean capacity(){long cap=prefs.getLong("capMB",3000)*1000000L;db.setMaximumSize(Math.max(file.length(),cap-16*Core.MIB));return bytes()+16*Core.MIB<cap&&file.getParentFile().getUsableSpace()>100*Core.MIB;}
 public synchronized void integrity(){try(Cursor c=db.rawQuery("PRAGMA integrity_check",null)){if(!c.moveToFirst()||!c.getString(0).equals("ok"))throw new IllegalStateException("Database integrity check failed");}}
}
