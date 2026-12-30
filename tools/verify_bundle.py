"""Check the release metadata, APK and ELF alignment, and included assets (Python 3)."""
import json
import hashlib
import pathlib
import struct
import sys
import zipfile
import xml.etree.ElementTree as ET

root = pathlib.Path(__file__).resolve().parents[1]
original = root / 'app/build/outputs/bundle/release/app-release.aab'
bundle = pathlib.Path(sys.argv[2]) if len(sys.argv) > 2 else original
apk = root / 'app/build/outputs/apk/release/app-release.apk'
manifest = ET.parse(sys.argv[1]).getroot()
android = '{http://schemas.android.com/apk/res/android}'
package = 'io.github.yeiner00.testudio'
assert manifest.get('package') == package
sdk = manifest.find('uses-sdk')
assert int(sdk.get(android+'targetSdkVersion')) >= 36
assert manifest.find('application').get(android+'debuggable','false') == 'false'
permissions = {p.get(android+'name') for p in manifest.findall('uses-permission')}
assert permissions <= {package+'.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION'}, permissions
print(package, manifest.get(android+'versionName'), manifest.get(android+'versionCode'))
print('Permisos:', permissions)
# A matching label or version alone does not prove that the wizard was packaged.
markers = ('import_json_fab', 'open_ai_wizard_button', 'wizard_topic_input',
           'wizard_review_button', 'wizard_import_button', 'open_paste_button')
def check_wizard(archive, variant):
    dex = [archive.read(p) for p in archive.namelist() if p.endswith('.dex')]
    for marker in markers:
        assert any(marker.encode() in d for d in dex), (variant, marker)
    print('Asistente incluido en', variant)

for variant, suffix in (('release', ''), ('prueba', '.prueba')):
    folder = apk.parent.parent / variant
    info = json.loads((folder / 'output-metadata.json').read_text(encoding='utf-8'))
    assert info['applicationId'] == package + suffix, variant
    item = info['elements'][0]
    for field in ('versionName', 'versionCode'):
        assert str(item[field]) == manifest.get(android+field), (variant, field)
    with zipfile.ZipFile(folder / item['outputFile']) as archive:
        check_wizard(archive, variant)
with zipfile.ZipFile(bundle) as archive:
    check_wizard(archive, 'AAB')
    paths = archive.namelist()
    assert len(set(paths)) == len(paths)
    if bundle != original:
        def payload(z):
            return {p: hashlib.sha256(z.read(p)).digest() for p in z.namelist()
                    if not p.startswith('META-INF/')}
        with zipfile.ZipFile(original) as source:
            assert payload(source) == payload(archive), 'Payload changed'
        print('Contenido idéntico al AAB de Gradle excepto archivos de firma.')
    assert not any(p.lower().endswith(('.jks','.p12','.keystore','.env','.dpapi')) for p in paths)
    for font in ('inter', 'jetbrainsmono', 'plusjakartasans'):
        assert b'SIL OPEN FONT LICENSE' in archive.read('base/assets/licenses/'+font+'-OFL.txt')
    for path in paths:
        if not path.endswith('.so'):
            continue
        data = archive.read(path)
        assert data[:4] == b'\x7fELF' and data[5] == 1
        if data[4] == 2:
            off = struct.unpack_from('<Q',data,32)[0]
            size,count = struct.unpack_from('<HH',data,54)
            layout = '<IIQQQQQQ'
        else:
            off = struct.unpack_from('<I',data,28)[0]
            size,count = struct.unpack_from('<HH',data,42)
            layout = '<IIIIIIII'
        entries = [struct.unpack_from(layout,data,off+i*size) for i in range(count)]
        alignment = [entry[-1] for entry in entries if entry[0] == 1]
        assert alignment and min(alignment) >= 16384, (path, alignment)
        print(path, alignment)
with zipfile.ZipFile(apk) as archive, apk.open('rb') as stream:
    for item in archive.infolist():
        if item.filename.endswith('.so') and item.compress_type == zipfile.ZIP_STORED:
            stream.seek(item.header_offset+26)
            name,extra = struct.unpack('<HH',stream.read(4))
            assert (item.header_offset+30+name+extra) % 16384 == 0, item.filename
print('AAB SHA-256', hashlib.sha256(bundle.read_bytes()).hexdigest())
