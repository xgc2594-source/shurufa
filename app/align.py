import zipfile,struct
with zipfile.ZipFile('raw.apk') as src,zipfile.ZipFile('aligned.apk','w') as dst:
 for i in src.infolist():
  data=src.read(i);i.extra=b''
  if not i.compress_type:
   n=-(dst.fp.tell()+30+len(i.filename.encode()))%4
   if n:i.extra=struct.pack('<HH',0xcafe,n)+bytes(n)
  dst.writestr(i,data)
with zipfile.ZipFile('aligned.apk') as z:
 assert z.testzip() is None
 for i in z.infolist():
  if not i.compress_type:assert (i.header_offset+30+len(i.filename.encode())+len(i.extra))%4==0
