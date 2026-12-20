# SPDX-License-Identifier: GPL-3.0-only
# OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
# Forks must keep the torusapps.com credit. See NOTICE.
from pathlib import Path
import subprocess
r=Path(__file__).resolve().parents[1];out=r/'build/address-state-tests';out.mkdir(parents=True,exist_ok=True)
files=['Core','BrowserPolicy','BrowserAddressState','BrowserStatusState']
subprocess.run([str(r/'toolchain/jdk/bin/javac'),'-encoding','UTF-8','-d',str(out),*[str(r/'src/com/onionzweb/app'/(f+'.java')) for f in files],str(r/'tests/BrowserAddressStateTest.java')],check=True)
subprocess.run([str(r/'toolchain/jdk/bin/java'),'-cp',str(out),'com.onionzweb.app.BrowserAddressStateTest'],check=True)
