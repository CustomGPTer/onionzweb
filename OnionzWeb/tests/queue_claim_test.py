# SPDX-License-Identifier: GPL-3.0-only
# OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
# Forks must keep the torusapps.com credit. See NOTICE.
"""Exercise the production queue-claim SQL against host SQLite, including ports/subdomains."""
from pathlib import Path
import sqlite3,re
r=Path(__file__).resolve().parents[1];src=(r/'src/com/onionzweb/app/Store.java').read_text();claim=src.split('public synchronized CrawlRunner.Work claim(',1)[1].split('public synchronized void requeue',1)[0]
authority=re.search(r'String authority="([^"]+)"',claim).group(1)
base=re.search(r'StringBuilder\("([^"]+)"\)',claim).group(1);order=re.search(r'sql.append\("( ORDER BY [^"]+)"\)',claim).group(1)
fragment=claim.split('for(String service:busy){',1)[1].split('args.add',1)[0]
parts=re.findall(r'\.append\(("[^"]*"|authority)\)',fragment);filter_sql=''.join(authority if x=='authority' else x[1:-1] for x in parts)
root='a'*56+'.onion';other='b'*56+'.onion';db=sqlite3.connect(':memory:');db.execute('CREATE TABLE queue(id INTEGER PRIMARY KEY,url TEXT,depth INTEGER,state INTEGER DEFAULT 0)')
for i,url in enumerate(['http://'+root+'/one','https://sub.'+root+'/two','http://'+root+':80/three','https://sub.'+root+':443/four','http://'+other+'/five']):db.execute('INSERT INTO queue(id,url,depth) VALUES(?,?,0)',(i,url))
args=['%'+root,'%'+root+':%'];row=db.execute(base+filter_sql+order,args).fetchone();assert row[0]==4;print('PASS busy onion service excludes its hostname, subdomains and explicit web ports')
row=db.execute(base+order).fetchone();assert row[0]==0;print('PASS empty busy set preserves queue priority')
# A conditional requeue must not overwrite a completed worker's commit during pause.
requeue=re.search(r'requeue\(long id\)\{db.execSQL\("([^"]+)"',src).group(1)
db.execute('UPDATE queue SET state=2 WHERE id=0');db.execute('UPDATE queue SET state=1 WHERE id=1');db.execute(requeue,(0,));db.execute(requeue,(1,));assert db.execute('SELECT state FROM queue WHERE id=0').fetchone()[0]==2;assert db.execute('SELECT state FROM queue WHERE id=1').fetchone()[0]==0;print('PASS pause resets in-flight claims without resetting completed URLs')
print('TOTAL 3 queue SQL checks passed; not an Android SQLCipher runtime test.')
