"""Restore only the Linux aarch64 JNI and upstream test clips used by speech-test.sh."""
from pathlib import Path
import hashlib, subprocess, tarfile

root = Path(__file__).resolve().parent / 'deps'
root.mkdir(exist_ok=True)
base = 'https://github.com/k2-fsa/sherpa-onnx/releases/download/'
for path, dest, digest in [
    ('v2.0.4/sherpa-onnx-v2.0.4-linux-aarch64-jni.tar.bz2', 'linux', '8ed0262c00573dc6a9cc52fcded9f68141e4a8a14fb70a5fb5e4c310152f3130'),
    ('asr-models/sherpa-onnx-streaming-zipformer-small-ctc-zh-int8-2025-04-01.tar.bz2', 'samples', 'b3b309f7ce4a737195fcc6963ea19b0653a7d3401580af5ae0d3e284cbb71f0b')]:
    archive = root / Path(path).name
    if not archive.exists():
        subprocess.run(['curl', '-fLsS', base+path, '-o', str(archive)], check=True)
    if hashlib.sha256(archive.read_bytes()).hexdigest() != digest:
        raise ValueError('unexpected digest: ' + path)
    with tarfile.open(archive) as source:
        files = [f for f in source if f.isfile() and f.name.endswith(('.so','.wav'))]
        source.extractall(root / dest, members=files, filter='data')
