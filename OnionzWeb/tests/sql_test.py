# SPDX-License-Identifier: GPL-3.0-only
# OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
# Forks must keep the torusapps.com credit. See NOTICE.
from pathlib import Path
import re,sqlite3
root=Path(__file__).resolve().parents[1]
s=(root/'src/com/onionzweb/app/Store.java').read_text();db=sqlite3.connect(':memory:')
for stmt in re.findall(r'db.execSQL\("([^"\n]+)"\);',s):
 if stmt.startswith(('CREATE TABLE','CREATE VIRTUAL','CREATE INDEX','CREATE UNIQUE','CREATE TRIGGER')):db.execute(stmt)
for i,(title,body) in enumerate([('Privacy resources','An open source guide to privacy and secure communication.'),('Garden news','Gardening without technology.'),('Privacy spam','Spam spam spam open source.')]):
 db.execute('INSERT INTO pages(url,host,title,body,hash,updated) VALUES(?,?,?,?,?,?)',(f'http://host.onion/{i}','host.onion',title,body,str(i),i+1))
q="SELECT p.id,p.title,snippet(search,1,'','',' … ',36) FROM pages p JOIN search ON search.rowid=p.id WHERE search MATCH ? AND instr(lower(p.title||' '||p.body),?)=0 ORDER BY bm25(search,5.0,1.0)"
r=db.execute(q,('"privacy" AND "open source"','spam')).fetchall();assert len(r)==1 and r[0][1]=='Privacy resources';print('PASS FTS5 phrases, relevance, exclusion and snippets')
db.execute('UPDATE pages SET star=1 WHERE id=1');assert db.execute('SELECT count(*) FROM search WHERE search MATCH ?',('privacy',)).fetchone()[0]==2;print('PASS bookmark trigger preserves index')
db.execute('DELETE FROM pages WHERE id=1');assert db.execute('SELECT count(*) FROM search WHERE search MATCH ?',('privacy',)).fetchone()[0]==1;print('PASS deletion trigger removes indexed content')
db.execute('UPDATE pages SET title=?,body=? WHERE id=3',('Changed','No old terms'));assert db.execute('SELECT count(*) FROM search WHERE search MATCH ?',('privacy',)).fetchone()[0]==0;print('PASS update trigger replaces old text')
print('TOTAL 4 host SQLite checks passed; not an Android SQLCipher encryption test.')
