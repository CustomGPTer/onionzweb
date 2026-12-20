# SPDX-License-Identifier: GPL-3.0-only
# OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
# Forks must keep the torusapps.com credit. See NOTICE.
from pathlib import Path
import subprocess,os,shutil,tempfile
r=Path(__file__).resolve().parents[1];out=r/'build/tor-socket-tests';shutil.rmtree(out,ignore_errors=True);out.mkdir(parents=True)
work=Path(tempfile.mkdtemp(prefix='onionzweb-socket-'))
cp=os.pathsep.join(str(r/'deps'/x) for x in ['okhttp.jar','okio.jar'])
j=r/'toolchain/jdk/bin'
subprocess.run([str(j/'javac'),'-encoding','UTF-8','-cp',cp,'-d',str(out),*[str(r/'src/com/onionzweb/app'/n) for n in ['Core.java','OnionClient.java','TorSocket.java']],str(r/'tests/TorSocketTest.java')],check=True)
host='xao2lxsmia2edq2n5zxg6uahx6xox2t7bfjw6b5vdzsxi7ezmqob6qid.onion'
subprocess.run([str(j/'keytool'),'-genkeypair','-storetype','PKCS12','-keystore',str(work/'tls.p12'),'-storepass','testpass','-keypass','testpass','-alias','onion','-keyalg','EC','-groupname','secp256r1','-dname','CN='+host,'-ext','SAN=dns:'+host,'-validity','2'],check=True,stdout=subprocess.DEVNULL,stderr=subprocess.DEVNULL)
subprocess.run([str(j/'java'),'-cp',str(out)+os.pathsep+cp,'com.onionzweb.app.TorSocketTest',str(work)],check=True)
shutil.rmtree(work,ignore_errors=True)
