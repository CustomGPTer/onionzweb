# SPDX-License-Identifier: GPL-3.0-only
# OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
# Forks must keep the torusapps.com credit. See NOTICE.
import struct,zipfile,json,sys
class Dex:
 def __init__(self,data):
  self.d=data;u=lambda p:struct.unpack_from('<I',data,p)[0];self.u=u
  self.strings=[]
  for i in range(u(56)):
   p=u(u(60)+i*4);_,p=self.uleb(p);end=data.index(0,p);self.strings.append(data[p:end].decode('utf8',errors='replace'))
  self.types=[self.strings[u(u(68)+i*4)] for i in range(u(64))]
  self.protos=[]
  for i in range(u(72)):
   p=u(76)+i*12;ret=self.types[u(p+4)];off=u(p+8);args=[] if not off else [self.types[struct.unpack_from('<H',data,off+4+j*2)[0]] for j in range(u(off))];self.protos.append((ret,args))
  self.methods=[]
  for i in range(u(88)):
   cls,proto,name=struct.unpack_from('<HHI',data,u(92)+i*8);self.methods.append((self.types[cls],self.strings[name],*self.protos[proto]))
  self.fields=[]
  for i in range(u(80)):
   cls,typ,name=struct.unpack_from('<HHI',data,u(84)+i*8);self.fields.append((self.types[cls],self.strings[name],self.types[typ]))
  self.classes={}
  for i in range(u(96)):
   p=u(100)+i*32;cls,access,sup,interfaces,source,annotations,cd,stat=struct.unpack_from('<8I',data,p);entry={'access':access,'super':self.types[sup] if sup!=0xffffffff else None,'fields':[],'methods':[]}
   if cd:
    p=cd;counts=[]
    for j in range(4):v,p=self.uleb(p);counts.append(v)
    for n in counts[:2]:
     idx=0
     for j in range(n):diff,p=self.uleb(p);flags,p=self.uleb(p);idx+=diff;entry['fields'].append((flags,self.fields[idx]))
    for n in counts[2:]:
     idx=0
     for j in range(n):diff,p=self.uleb(p);flags,p=self.uleb(p);code,p=self.uleb(p);idx+=diff;entry['methods'].append((flags,self.methods[idx]))
   self.classes[self.types[cls]]=entry
 def uleb(self,p):
  val=shift=0
  while True:
   b=self.d[p];p+=1;val|=(b&127)<<shift
   if b<128:return val,p
   shift+=7
if __name__=='__main__':
 z=zipfile.ZipFile(sys.argv[1]);all={}
 for n in z.namelist():
  if n.endswith('.dex'):all.update(Dex(z.read(n)).classes)
 if len(sys.argv)>2:
  for name,value in all.items():
   if any(q.lower() in name.lower() for q in sys.argv[2:]):print(name,json.dumps(value,indent=1))
 else:print('\n'.join(all))
