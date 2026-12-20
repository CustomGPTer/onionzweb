# SPDX-License-Identifier: GPL-3.0-only
# OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
# Forks must keep the torusapps.com credit. See NOTICE.
from pathlib import Path
import subprocess
r=Path(__file__).resolve().parents[1];out=r/'build/browser-host-tests';out.mkdir(exist_ok=True)
subprocess.run([str(r/'toolchain/jdk/bin/javac'),'-d',str(out),str(r/'src/com/onionzweb/app/Core.java'),str(r/'src/com/onionzweb/app/BrowserPolicy.java'),str(r/'tests/BrowserPolicyTest.java'),str(r/'src/com/onionzweb/app/BrowserCrawlLease.java'),str(r/'src/com/onionzweb/app/ResumeDelay.java'),str(r/'tests/BrowserCrawlLeaseTest.java'),str(r/'src/com/onionzweb/app/BrowserLinks.java'),str(r/'tests/BrowserLinksTest.java')],check=True)
subprocess.run([str(r/'toolchain/jdk/bin/java'),'-cp',str(out),'com.onionzweb.app.BrowserLinksTest'],check=True)
subprocess.run([str(r/'toolchain/jdk/bin/java'),'-cp',str(out),'com.onionzweb.app.BrowserPolicyTest'],check=True)
subprocess.run([str(r/'toolchain/jdk/bin/java'),'-cp',str(out),'com.onionzweb.app.BrowserCrawlLeaseTest'],check=True)
subprocess.run(['node',str(r/'tests/guard-test.cjs')],check=True)
