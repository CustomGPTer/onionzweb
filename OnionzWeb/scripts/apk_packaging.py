# SPDX-License-Identifier: GPL-3.0-only
# OnionzWeb – Copyright (C) 2026 Jonathan Jackson – torusapps.com
# Forks must keep the torusapps.com credit. See NOTICE.
"""APK resource mmap requirements enforced by Android's package parser.
AOSP INSTALL_PARSE_FAILED_RESOURCES_ARSC_COMPRESSED (-124) applies to
compressed or non-four-byte-aligned resources.arsc in target-R+ APKs.
"""
from pathlib import Path
import struct,sys,zipfile

def check_resource_table(apk):
 apk=Path(apk)
 with zipfile.ZipFile(apk) as archive:
  entries=[i for i in archive.infolist() if i.filename=='resources.arsc']
  if len(entries)!=1:raise ValueError('Expected exactly one resources.arsc entry')
  info=entries[0]
  if info.compress_type!=zipfile.ZIP_STORED:raise ValueError('resources.arsc must be stored uncompressed (Android install error -124)')
  if info.flag_bits&1:raise ValueError('resources.arsc must not be encrypted')
  with apk.open('rb') as stream:
   stream.seek(info.header_offset);header=stream.read(30)
  if len(header)!=30 or header[:4]!=b'PK\x03\x04':raise ValueError('Invalid resource local ZIP header')
  method=struct.unpack_from('<H',header,8)[0]
  if method!=zipfile.ZIP_STORED:raise ValueError('Resource local ZIP header must also be uncompressed')
  name_len,extra_len=struct.unpack_from('<HH',header,26)
  offset=info.header_offset+30+name_len+extra_len
  if offset%4:raise ValueError('resources.arsc must be aligned on a 4-byte boundary (Android install error -124)')
  return {'compression':'stored','data_offset':offset,'alignment':4,'size':info.file_size}

if __name__=='__main__':
 try:
  result=check_resource_table(sys.argv[1]);print('PASS Android resource-table install requirements:',result)
 except (ValueError,zipfile.BadZipFile,KeyError,OSError) as error:
  print('FAIL Android resource-table install requirements:',error,file=sys.stderr);sys.exit(1)
