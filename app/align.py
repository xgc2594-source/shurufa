import zipfile,struct
with zipfile.ZipFile('raw.apk') as src,zipfile.ZipFile('aligned.apk','w') as dst:
 for i in src.infolist():
  data=src.read(i);i.extra=b''
  if not i.compress_type:
   align=4096 if i.filename.endswith('.so') else 4
   rem=(dst.fp.tell()+30+len(i.filename.encode()))%align
   if rem:
    pad=(align-rem-4)%align
    i.extra=struct.pack('<HH',0xcafe,pad)+bytes(pad)
  dst.writestr(i,data)
with zipfile.ZipFile('aligned.apk') as z:
 assert z.testzip() is None
 for i in z.infolist():
  if not i.compress_type:
   align=4096 if i.filename.endswith('.so') else 4
   assert (i.header_offset+30+len(i.filename.encode())+len(i.extra))%align==0

