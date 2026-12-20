// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import java.io.*;import java.net.*;
/** Test transport: the same TorSocket SOCKS5 path, carried over a loopback TCP socket to a fake Tor. */
final class TcpTorChannel implements TorSocket.Channel {
 static TorSocket.Connector to(int port){return ()->new TcpTorChannel(port);}
 final Socket s;TcpTorChannel(int port)throws IOException{s=new Socket();s.connect(new InetSocketAddress(InetAddress.getLoopbackAddress(),port),2000);}
 public InputStream input()throws IOException{return s.getInputStream();}public OutputStream output()throws IOException{return s.getOutputStream();}
 public void readTimeout(int ms)throws IOException{s.setSoTimeout(ms);}public void shutdownInput()throws IOException{s.shutdownInput();}public void shutdownOutput()throws IOException{s.shutdownOutput();}
 public void close()throws IOException{s.close();}
}
