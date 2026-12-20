# SPDX-License-Identifier: GPL-3.0-only
# OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
# Forks must keep the torusapps.com credit. See NOTICE.
from pathlib import Path
import subprocess,os
r=Path(__file__).resolve().parents[1];out=r/'build/host-tests';out.mkdir(parents=True,exist_ok=True)
cp=os.pathsep.join(str(r/'deps'/x) for x in ['okhttp.jar','okio.jar'])
subprocess.run([str(r/'toolchain/jdk/bin/javac'),'-encoding','UTF-8','-cp',cp,'-d',str(out),str(r/'src/com/onionzweb/app/Core.java'),str(r/'src/com/onionzweb/app/OnionClient.java'),str(r/'src/com/onionzweb/app/TorSocket.java'),str(r/'tests/TcpTorChannel.java'),str(r/'tests/CoreTest.java'),*[str(r/'src/com/onionzweb/app'/n) for n in ['CrawlRunner.java','HostLimiter.java','SingleFlight.java']],str(r/'tests/ParallelTest.java')],check=True)
subprocess.run([str(r/'toolchain/jdk/bin/java'),'-cp',str(out)+os.pathsep+cp,'com.onionzweb.app.CoreTest'],check=True)

subprocess.run([str(r/'toolchain/jdk/bin/java'),'-cp',str(out)+os.pathsep+cp,'com.onionzweb.app.ParallelTest'],check=True)
