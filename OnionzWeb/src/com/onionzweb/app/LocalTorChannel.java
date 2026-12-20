// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import android.net.LocalSocket;
import android.net.LocalSocketAddress;
import java.io.*;
/** The crawler's private path to its Tor: a Unix socket file in this app's no-backup storage. */
final class LocalTorChannel implements TorSocket.Channel {
 static TorSocket.Connector to(File socket){final String path=socket.getAbsolutePath();return ()->new LocalTorChannel(path);}
 private final LocalSocket socket=new LocalSocket();
 private LocalTorChannel(String path)throws IOException{try{socket.connect(new LocalSocketAddress(path,LocalSocketAddress.Namespace.FILESYSTEM));}catch(IOException e){try{socket.close();}catch(IOException ignored){}throw new IOException("Crawler Tor is unavailable",e);}}
 public InputStream input()throws IOException{return socket.getInputStream();}
 public OutputStream output()throws IOException{return socket.getOutputStream();}
 public void readTimeout(int ms)throws IOException{socket.setSoTimeout(ms);}
 public void shutdownInput()throws IOException{socket.shutdownInput();}
 public void shutdownOutput()throws IOException{socket.shutdownOutput();}
 public void close()throws IOException{socket.close();}
}
