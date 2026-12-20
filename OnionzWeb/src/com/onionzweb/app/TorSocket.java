// SPDX-License-Identifier: GPL-3.0-only
// OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
// Forks must keep the torusapps.com credit. See NOTICE.
package com.onionzweb.app;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import javax.net.SocketFactory;
/**
 * A Socket that reaches the crawler's Tor through a private channel (on Android, a Unix socket file only this
 * app can open) and asks Tor for the destination by name over SOCKS5. Nothing is resolved locally, and there is
 * no network port for other apps to find or use.
 */
final class TorSocket extends Socket {
 interface Channel extends Closeable {
  InputStream input()throws IOException;OutputStream output()throws IOException;
  void readTimeout(int ms)throws IOException;void shutdownInput()throws IOException;void shutdownOutput()throws IOException;
 }
 interface Connector {Channel open()throws IOException;}

 /** Address handed to OkHttp in place of DNS. It carries the onion name; the loopback bytes are never dialled. */
 static InetAddress placeholder(String host)throws UnknownHostException{
  if(host==null||host.length()>255||!host.toLowerCase(Locale.ROOT).endsWith(".onion"))throw new UnknownHostException("Only onion addresses are allowed");
  return InetAddress.getByAddress(host,new byte[]{127,0,0,1});
 }

 static SocketFactory factory(Connector c){return new SocketFactory(){
  public Socket createSocket()throws IOException{return new TorSocket(c);}
  public Socket createSocket(String h,int p)throws IOException{throw new SocketException("Direct sockets are disabled");}
  public Socket createSocket(String h,int p,InetAddress l,int lp)throws IOException{throw new SocketException("Direct sockets are disabled");}
  public Socket createSocket(InetAddress h,int p)throws IOException{throw new SocketException("Direct sockets are disabled");}
  public Socket createSocket(InetAddress h,int p,InetAddress l,int lp)throws IOException{throw new SocketException("Direct sockets are disabled");}
 };}

 private final Connector connector;
 private Channel channel;private InputStream in;private OutputStream out;private InetSocketAddress remote;
 private int timeout=0;private volatile boolean connected=false,closed=false,inputShut=false,outputShut=false;

 // A null implementation: nothing can fall back to an ordinary network socket, and TLS layers over our streams.
 TorSocket(Connector c)throws SocketException{super((SocketImpl)null);connector=c;}

 @Override public void connect(SocketAddress endpoint)throws IOException{connect(endpoint,0);}
 @Override public synchronized void connect(SocketAddress endpoint,int connectTimeout)throws IOException{
  if(closed)throw new SocketException("Socket is closed");if(connected)throw new SocketException("Already connected");
  if(!(endpoint instanceof InetSocketAddress))throw new IllegalArgumentException("Unsupported address");
  InetSocketAddress a=(InetSocketAddress)endpoint;String host=a.getHostString();int port=a.getPort();
  if(host==null||host.length()>255||!host.toLowerCase(Locale.ROOT).endsWith(".onion")||port<1||port>65535)throw new SocketException("Only onion destinations may be opened through Tor");
  Channel ch=connector.open();
  try{
   ch.readTimeout(connectTimeout>0?connectTimeout:60000);
   OutputStream o=ch.output();InputStream i=ch.input();
   o.write(new byte[]{5,1,0});o.flush();
   if(read(i)!=5||read(i)!=0)throw new SocketException("Tor refused the SOCKS method");
   byte[] name=host.getBytes(StandardCharsets.US_ASCII);
   ByteArrayOutputStream req=new ByteArrayOutputStream();req.write(new byte[]{5,1,0,3,(byte)name.length});req.write(name);req.write(port>>8);req.write(port&255);
   o.write(req.toByteArray());o.flush();
   int version=read(i),reply=read(i);read(i);int type=read(i);
   int skip=type==1?4:type==4?16:type==3?read(i):-1;if(version!=5||skip<0)throw new SocketException("Unexpected reply from Tor");
   for(int n=0;n<skip+2;n++)read(i);
   if(reply!=0)throw new SocketException(reason(reply));
   ch.readTimeout(timeout);
   channel=ch;in=i;out=o;remote=a;connected=true;
  }catch(IOException|RuntimeException e){try{ch.close();}catch(IOException ignored){}throw e;}
 }
 private static int read(InputStream i)throws IOException{int b=i.read();if(b<0)throw new EOFException("Tor closed the connection");return b;}
 static String reason(int code){switch(code){
  case 1:return "Tor could not open the connection";case 2:return "Tor refused this destination";case 3:return "Network unreachable through Tor";
  case 4:return "Onion service unreachable";case 5:return "Onion service refused the connection";case 6:return "Onion connection timed out";
  case 7:return "Tor refused the request";case 8:return "Tor refused the address type";
  case 0xF0:return "Onion service descriptor not found";case 0xF1:return "Onion service descriptor invalid";case 0xF2:return "Onion service introduction failed";
  case 0xF3:return "Onion service rendezvous failed";case 0xF4:case 0xF5:return "Onion service requires client authorisation";case 0xF6:return "Invalid onion address";
  case 0xF7:return "Onion service introduction timed out";default:return "Tor connection failed (code "+code+")";}}

 @Override public InputStream getInputStream()throws IOException{if(closed)throw new SocketException("Socket is closed");if(!connected)throw new SocketException("Socket is not connected");if(inputShut)throw new SocketException("Socket input is shutdown");return in;}
 @Override public OutputStream getOutputStream()throws IOException{if(closed)throw new SocketException("Socket is closed");if(!connected)throw new SocketException("Socket is not connected");if(outputShut)throw new SocketException("Socket output is shutdown");return out;}
 @Override public synchronized void setSoTimeout(int ms)throws SocketException{if(closed)throw new SocketException("Socket is closed");if(ms<0)throw new IllegalArgumentException("timeout can't be negative");timeout=ms;if(channel!=null)try{channel.readTimeout(ms);}catch(IOException e){throw new SocketException(e.getMessage());}}
 @Override public synchronized int getSoTimeout()throws SocketException{if(closed)throw new SocketException("Socket is closed");return timeout;}
 @Override public synchronized void close()throws IOException{if(closed)return;closed=true;if(channel!=null)channel.close();}
 @Override public void shutdownInput()throws IOException{if(!connected||closed)throw new SocketException("Socket is not connected");inputShut=true;channel.shutdownInput();}
 @Override public void shutdownOutput()throws IOException{if(!connected||closed)throw new SocketException("Socket is not connected");outputShut=true;channel.shutdownOutput();}
 @Override public boolean isConnected(){return connected;}
 @Override public boolean isBound(){return connected;}
 @Override public boolean isClosed(){return closed;}
 @Override public boolean isInputShutdown(){return inputShut;}
 @Override public boolean isOutputShutdown(){return outputShut;}
 @Override public InetAddress getInetAddress(){return remote==null?null:remote.getAddress();}
 @Override public int getPort(){return remote==null?0:remote.getPort();}
 @Override public SocketAddress getRemoteSocketAddress(){return remote;}
 @Override public InetAddress getLocalAddress(){return InetAddress.getLoopbackAddress();}
 @Override public int getLocalPort(){return -1;}
 @Override public SocketAddress getLocalSocketAddress(){return null;}
 @Override public void bind(SocketAddress a)throws IOException{throw new SocketException("Binding is not supported");}
 @Override public void setTcpNoDelay(boolean on){}
 @Override public boolean getTcpNoDelay(){return true;}
 @Override public void setSoLinger(boolean on,int linger){}
 @Override public int getSoLinger(){return -1;}
 @Override public void sendUrgentData(int data)throws IOException{throw new SocketException("Urgent data is not supported");}
 @Override public void setOOBInline(boolean on){}
 @Override public boolean getOOBInline(){return false;}
 @Override public void setSendBufferSize(int size){}
 @Override public int getSendBufferSize(){return 65536;}
 @Override public void setReceiveBufferSize(int size){}
 @Override public int getReceiveBufferSize(){return 65536;}
 @Override public void setKeepAlive(boolean on){}
 @Override public boolean getKeepAlive(){return false;}
 @Override public void setTrafficClass(int tc){}
 @Override public int getTrafficClass(){return 0;}
 @Override public void setReuseAddress(boolean on){}
 @Override public boolean getReuseAddress(){return false;}
 @Override public String toString(){return "TorSocket["+(remote==null?"unconnected":"onion")+"]";}
}
