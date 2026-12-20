# SPDX-License-Identifier: GPL-3.0-only
# OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
# Forks must keep the torusapps.com credit. See NOTICE.
"""Native SQLite regression for Android SQLCipher's SQLITE_DONE/SQLITE_ROW contract.
This is not an Android runtime test and does not test encryption or the Keystore.
"""
from pathlib import Path
import ctypes as C,ctypes.util,json,re,tempfile
root=Path(__file__).resolve().parents[1]
lib=C.CDLL(ctypes.util.find_library('sqlite3'))
ptr=C.c_void_p
for name,args,result in [('sqlite3_open',[C.c_char_p,C.POINTER(ptr)],C.c_int),('sqlite3_close',[ptr],C.c_int),('sqlite3_prepare_v2',[ptr,C.c_char_p,C.c_int,C.POINTER(ptr),C.POINTER(C.c_char_p)],C.c_int),('sqlite3_step',[ptr],C.c_int),('sqlite3_finalize',[ptr],C.c_int),('sqlite3_column_count',[ptr],C.c_int),('sqlite3_column_text',[ptr,C.c_int],C.c_char_p),('sqlite3_errmsg',[ptr],C.c_char_p)]:
 f=getattr(lib,name);f.argtypes=args;f.restype=result
checks=0
class RowReturned(RuntimeError):pass
class Database:
 def __init__(self,path):
  self.db=ptr();assert lib.sqlite3_open(str(path).encode(),C.byref(self.db))==0
 def close(self):assert lib.sqlite3_close(self.db)==0
 def run(self,sql,api='execSQL'):
  stmt=ptr();tail=C.c_char_p();rc=lib.sqlite3_prepare_v2(self.db,sql.encode(),-1,C.byref(stmt),C.byref(tail))
  if rc:raise AssertionError(lib.sqlite3_errmsg(self.db).decode()+': '+sql)
  try:
   rc=lib.sqlite3_step(stmt)
   if api=='execSQL':
    if rc==100:raise RowReturned('Queries can be performed using query/rawQuery methods only: '+sql)
    if rc!=101:raise AssertionError(lib.sqlite3_errmsg(self.db).decode())
    return None
   if rc!=100:raise AssertionError('Expected a result row: '+sql)
   result=lib.sqlite3_column_text(stmt,0);result=result.decode() if result is not None else ''
   if api=='simpleQueryForLong':return int(result)
   return result
  finally:lib.sqlite3_finalize(stmt)
def check(value,label):
 global checks
 assert value,label;checks+=1;print('PASS '+label)
src=(root/'src/com/onionzweb/app/Store.java').read_text();ctor=src.split(' Store(Context c)throws Exception{',1)[1].split(' private byte[] key()',1)[0]
ops=[]
for m in re.finditer(r'db\.execSQL\("((?:\\.|[^"\\])*)"\)',ctor):ops.append((m.start(),json.loads('"'+m.group(1)+'"'),'execSQL'))
for m in re.finditer(r'try\([^)]*SQLiteStatement (\w+)=db\.compileStatement\("([^"]+)"\)\)\{(.*?)\n  \}',ctor,re.S):
 name,sql,body=m.groups();api='simpleQueryForString' if name+'.simpleQueryForString()' in body else 'simpleQueryForLong' if name+'.simpleQueryForLong()' in body else None
 check(api is not None,'startup PRAGMA consumes a scalar result: '+sql);ops.append((m.start(),sql,api))
ops.sort();check(any(sql=='PRAGMA journal_mode=DELETE' and api=='simpleQueryForString' for _,sql,api in ops),'journal uses scalar string API');check(any(sql=='PRAGMA secure_delete=ON' and api=='simpleQueryForLong' for _,sql,api in ops),'secure deletion uses scalar numeric API')
with tempfile.TemporaryDirectory() as tmp:
 db=Database(Path(tmp)/'partial.db')
 for pragma in ['PRAGMA journal_mode=DELETE','PRAGMA secure_delete=ON']:
  try:db.run(pragma)
  except RowReturned:check(True,'reproduced original execSQL failure: '+pragma)
  else:raise AssertionError('Original path should fail under the Android native contract')
 db.close()
 for run in range(2):
  db=Database(Path(tmp)/'partial.db')
  for _,sql,api in ops:db.run(sql,api)
  check(db.run('PRAGMA journal_mode','simpleQueryForString')=='delete','journal applied on '+('first repaired open' if run==0 else 'repeat open'))
  check(db.run('PRAGMA secure_delete','simpleQueryForLong')==1,'secure deletion remains enabled')
  check(db.run('PRAGMA temp_store','simpleQueryForLong')==2,'temporary storage remains in memory')
  if run==0:db.run("INSERT INTO pages(url,host,title,body,hash,updated,star) VALUES('http://test.onion/','test.onion','Privacy resources','A searchable saved page','unique',1,1)")
  check(db.run('SELECT count(*) FROM pages','simpleQueryForLong')==1,'existing page survives repeat initialization')
  check(db.run("SELECT count(*) FROM search WHERE search MATCH 'privacy'",'simpleQueryForLong')==1,'FTS index works after initialization')
  check(db.run('SELECT star FROM pages','simpleQueryForLong')==1,'bookmark survives repeat initialization')
  check(db.run('PRAGMA integrity_check','simpleQueryForString')=='ok','database integrity after initialization')
  db.close()
print(f'TOTAL {checks} native SQLite startup checks passed. Android runtime/encryption not exercised.')
