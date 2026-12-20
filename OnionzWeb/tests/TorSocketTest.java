// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import java.io.*;
import java.net.*;
import java.nio.channels.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.KeyStore;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.*;
/** Host checks for the crawler's private Tor socket: Unix-socket transport, SOCKS5 by name, TLS layered on top, fail-closed errors. */
class TorSocketTest {
 static int count;static void check(boolean v,String s){if(!v)throw new AssertionError(s);count++;System.out.println("PASS "+s);}
 static final String HOST="xao2lxsmia2edq2n5zxg6uahx6xox2t7bfjw6b5vdzsxi7ezmqob6qid.onion";

 /** JDK Unix-domain transport standing in for Android's LocalSocket. */
 static final class UnixChannel implements TorSocket.Channel {
  final SocketChannel ch;final InputStream in;final OutputStream out;
  UnixChannel(Path p)throws IOException{ch=SocketChannel.open(UnixDomainSocketAddress.of(p));in=Channels.newInputStream(ch);out=Channels.newOutputStream(ch);}
  public InputStream input(){return in;}public OutputStream output(){return out;}public void readTimeout(int ms){}
  public void shutdownInput()throws IOException{ch.shutdownInput();}public void shutdownOutput()throws IOException{ch.shutdownOutput();}public void close()throws IOException{ch.close();}
 }

 /** Fake Tor listening on a Unix socket file: SOCKS5 no-auth, records the requested name, then pipes to a target. */
 static final class FakeTor implements AutoCloseable {
  final Path path;final ServerSocketChannel server;final List<String> names=new CopyOnWriteArrayList<>();final ExecutorService pool=Executors.newCachedThreadPool();volatile int reply=0;volatile int targetPort;volatile boolean closed;
  FakeTor(Path p)throws IOException{path=p;Files.deleteIfExists(p);server=ServerSocketChannel.open(StandardProtocolFamily.UNIX);server.bind(UnixDomainSocketAddress.of(p));pool.submit(()->{while(!closed)try{SocketChannel c=server.accept();pool.submit(()->serve(c));}catch(IOException e){return;}});}
  void serve(SocketChannel c){try(c){DataInputStream in=new DataInputStream(Channels.newInputStream(c));OutputStream out=Channels.newOutputStream(c);
    if(in.readUnsignedByte()!=5)return;in.readNBytes(in.readUnsignedByte());out.write(new byte[]{5,0});out.flush();
    in.readNBytes(3);if(in.readUnsignedByte()!=3){names.add("RESOLVED-LOCALLY");return;}String name=new String(in.readNBytes(in.readUnsignedByte()),StandardCharsets.US_ASCII);in.readUnsignedShort();names.add(name);
    out.write(new byte[]{5,(byte)reply,0,1,0,0,0,0,0,0});out.flush();if(reply!=0)return;
    try(Socket target=new Socket(InetAddress.getLoopbackAddress(),targetPort)){Thread up=new Thread(()->{try{in.transferTo(target.getOutputStream());target.shutdownOutput();}catch(IOException ignored){}});up.start();target.getInputStream().transferTo(out);up.join(2000);}
   }catch(Exception ignored){}}
  public void close()throws Exception{closed=true;server.close();pool.shutdownNow();Files.deleteIfExists(path);}
 }

 public static void main(String[] a)throws Exception{
  Path dir=Paths.get(a[0]);Files.createDirectories(dir);Path sock=dir.resolve("socks");
  // 1. Plain HTTP fetch through OkHttp + TorSocket over a Unix socket file.
  try(ServerSocket http=new ServerSocket(0,50,InetAddress.getLoopbackAddress());FakeTor tor=new FakeTor(sock)){
   tor.targetPort=http.getLocalPort();List<String> requests=new CopyOnWriteArrayList<>();
   Thread t=new Thread(()->{try(Socket s=http.accept()){BufferedReader r=new BufferedReader(new InputStreamReader(s.getInputStream(),StandardCharsets.UTF_8));StringBuilder b=new StringBuilder();String line;while((line=r.readLine())!=null&&!line.isEmpty())b.append(line).append('\n');requests.add(b.toString());OutputStream o=s.getOutputStream();o.write("HTTP/1.1 200 OK\r\nContent-Type: text/html\r\nContent-Length: 13\r\nConnection: close\r\n\r\n<p>onion</p>\n".getBytes(StandardCharsets.UTF_8));o.flush();}catch(IOException ignored){}});t.start();
   OnionClient.Fetch f=new OnionClient(()->new UnixChannel(sock),()->false,c->{}).fetch("http://"+HOST+"/page",1000);t.join(3000);
   check(f.code==200&&f.text.contains("onion"),"crawler fetch works over the private Unix socket");
   check(tor.names.equals(List.of(HOST)),"onion name sent to Tor unresolved over the Unix socket");
   String req=requests.isEmpty()?"":requests.get(0);
   check(req.contains("User-Agent: "+OnionClient.BROWSER_USER_AGENT),"crawler presents the Tor Browser for Android identity");
   check(!req.toLowerCase(Locale.ROOT).contains("onionz")&&!req.toLowerCase(Locale.ROOT).contains("bot"),"no app or bot name in crawler request headers");
   check(req.contains("Accept-Language: en-US,en;q=0.5"),"crawler uses the spoofed browser language");
  }
  // 2. TLS layered over TorSocket (as OkHttp does for HTTPS onions).
  Path ks=dir.resolve("tls.p12");char[] pw="testpass".toCharArray();
  KeyStore store=KeyStore.getInstance("PKCS12");try(InputStream in=Files.newInputStream(ks)){store.load(in,pw);}
  KeyManagerFactory kmf=KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());kmf.init(store,pw);TrustManagerFactory tmf=TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());tmf.init(store);
  SSLContext server=SSLContext.getInstance("TLS");server.init(kmf.getKeyManagers(),null,null);SSLContext client=SSLContext.getInstance("TLS");client.init(null,tmf.getTrustManagers(),null);
  try(SSLServerSocket tls=(SSLServerSocket)server.getServerSocketFactory().createServerSocket(0,50,InetAddress.getLoopbackAddress());FakeTor tor=new FakeTor(sock)){
   tor.targetPort=tls.getLocalPort();
   Thread t=new Thread(()->{try(Socket s=tls.accept()){DataInputStream in=new DataInputStream(s.getInputStream());byte[] b=in.readNBytes(4);s.getOutputStream().write(("pong:"+new String(b,StandardCharsets.US_ASCII)).getBytes(StandardCharsets.US_ASCII));s.getOutputStream().flush();}catch(IOException ignored){}});t.start();
   Socket raw=TorSocket.factory(()->new UnixChannel(sock)).createSocket();raw.connect(new InetSocketAddress(TorSocket.placeholder(HOST),443),5000);
   SSLSocket s=(SSLSocket)client.getSocketFactory().createSocket(raw,HOST,443,true);s.startHandshake();s.getOutputStream().write("ping".getBytes(StandardCharsets.US_ASCII));s.getOutputStream().flush();
   String got=new String(new DataInputStream(s.getInputStream()).readNBytes(9),StandardCharsets.US_ASCII);s.close();t.join(3000);
   check("pong:ping".equals(got),"TLS handshake and data layered over the Tor socket");
   check(raw.isClosed(),"closing TLS closes the underlying Tor channel");
  }
  // 3. Fail-closed behaviour.
  try(FakeTor tor=new FakeTor(sock)){tor.reply=0xF0;Socket raw=TorSocket.factory(()->new UnixChannel(sock)).createSocket();boolean refused=false;try{raw.connect(new InetSocketAddress(TorSocket.placeholder(HOST),80),3000);}catch(SocketException e){refused=e.getMessage().contains("descriptor not found");}
   check(refused&&!raw.isConnected(),"Tor onion errors surface as clear failures");}
  boolean opened[]={false};Socket bad=TorSocket.factory(()->{opened[0]=true;throw new IOException();}).createSocket();boolean blocked=false;
  try{bad.connect(new InetSocketAddress(InetAddress.getByAddress("example.com",new byte[]{93,(byte)184,(byte)216,34}),80),1000);}catch(SocketException e){blocked=true;}
  check(blocked&&!opened[0],"non-onion destinations refused before Tor is contacted");
  boolean direct=false;try{TorSocket.factory(()->null).createSocket("example.com",80);}catch(SocketException e){direct=true;}check(direct,"direct socket creation is disabled");
  boolean dns=false;try{TorSocket.placeholder("example.com");}catch(UnknownHostException e){dns=true;}check(dns,"no address is produced for non-onion names");
  check(TorSocket.placeholder(HOST).getHostName().equals(HOST),"placeholder carries the onion name without any lookup");
  Files.deleteIfExists(sock);boolean unavailable=false;try{new OnionClient(()->new UnixChannel(sock),()->false,c->{}).fetch("http://"+HOST+"/",100);}catch(IOException e){unavailable=true;}check(unavailable,"missing Tor socket fails closed with no direct fallback");
  System.out.println("TOTAL "+count+" crawler Tor-socket checks passed; host JDK transport, not Android LocalSocket/Conscrypt.");
 }
}
