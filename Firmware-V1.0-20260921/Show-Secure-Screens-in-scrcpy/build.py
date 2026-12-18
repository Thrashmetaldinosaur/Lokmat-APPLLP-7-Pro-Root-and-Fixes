import os, shutil, subprocess, sys, zipfile, glob
ROOT = os.path.dirname(os.path.abspath(__file__))
SDK = os.path.join(os.environ['LOCALAPPDATA'], 'Android', 'Sdk')
BT = os.path.join(SDK, 'build-tools', '35.0.0')
JAR = os.path.join(SDK, 'platforms', 'android-35', 'android.jar')
OUT = os.path.join(os.environ['TEMP'], 'nfs-build')
APK = os.path.join(ROOT, 'APPLLP5-No-Flag-Secure-v1.0.apk')
KS = os.path.join(os.environ['USERPROFILE'], '.android', 'debug.keystore')

def run(args):
    print('>', ' '.join(args[:3]), flush=True)
    r = subprocess.run(args, capture_output=True, text=True, shell=args[0].endswith('.bat'))
    print(r.stdout[-2000:], r.stderr[-2000:], flush=True)
    if r.returncode:
        sys.exit('FAILED: %s (%d)' % (args[0], r.returncode))

shutil.rmtree(OUT, ignore_errors=True)
shutil.copytree(os.path.join(ROOT, 'src'), os.path.join(OUT, 'src'))
SRC = os.path.join(OUT, 'src')
for d in ('stubs', 'cls', 'dex'):
    os.makedirs(os.path.join(OUT, d))
stubs = glob.glob(os.path.join(SRC, 'stubs', '**', '*.java'), recursive=True)
run(['javac', '--release', '17', '-cp', JAR, '-d', os.path.join(OUT, 'stubs')] + stubs)
app = glob.glob(os.path.join(SRC, 'app', 'src', 'main', 'java', '**', '*.java'), recursive=True)
run(['javac', '--release', '11', '-cp', JAR + ';' + os.path.join(OUT, 'stubs'), '-d', os.path.join(OUT, 'cls')] + app)
classes = glob.glob(os.path.join(OUT, 'cls', '**', '*.class'), recursive=True)
run([os.path.join(BT, 'd8.bat'), '--release', '--min-api', '26', '--lib', JAR, '--output', os.path.join(OUT, 'dex')] + classes)
main = os.path.join(SRC, 'app', 'src', 'main')
run([os.path.join(BT, 'aapt2.exe'), 'compile', '--dir', os.path.join(main, 'res'), '-o', os.path.join(OUT, 'res.zip')])
base = os.path.join(OUT, 'base.apk')
run([os.path.join(BT, 'aapt2.exe'), 'link', '-I', JAR, '--manifest', os.path.join(main, 'AndroidManifest.xml'),
     '-A', os.path.join(main, 'assets'), '-o', base, os.path.join(OUT, 'res.zip')])
with zipfile.ZipFile(base, 'a') as z:
    z.write(os.path.join(OUT, 'dex', 'classes.dex'), 'classes.dex')
aligned = os.path.join(OUT, 'aligned.apk')
run([os.path.join(BT, 'zipalign.exe'), '-f', '-p', '4', base, aligned])
run([os.path.join(BT, 'apksigner.bat'), 'sign', '--ks', KS, '--ks-pass', 'pass:android', '--key-pass', 'pass:android', '--out', APK, aligned])
run([os.path.join(BT, 'apksigner.bat'), 'verify', '-v', APK])
with zipfile.ZipFile(APK) as z:
    print(z.namelist())
print('BUILD OK', APK)
