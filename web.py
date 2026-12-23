"""يجمع ملفات الواجهة داخل التطبيق: خطوط محلية، وألوان تعمل على متصفحات أندرويد القديمة."""
import re, shutil, pathlib
root = pathlib.Path(__file__).resolve().parent; src = root/'web-src'; own = root/'app/src/main/web'; out = root/'app/build/web'
shutil.rmtree(out, ignore_errors=True); shutil.copytree(src, out)
for f in ('native.js', 'tex.js', 'install.js', 'update.html'): shutil.copy(own/f, out/f)
shutil.copytree(root/'fonts', out/'fonts'); shutil.move(out/'fonts/fonts.css', out/'fonts.css')
css = (out/'style.css').read_text(); m = re.search(r':root\{color-scheme:light dark;(.*?)\}', css, re.S); body = m[1]
pick = lambda i: re.sub(r'light-dark\(([^,()]+),([^()]+)\)', lambda k: k[i], body)
dark = ''.join(re.findall(r'--\w+:light-dark\([^()]+\);?', body)); dark = re.sub(r'light-dark\(([^,()]+),([^()]+)\)', r'\2', dark)
css = css.replace(m[0], ':root{color-scheme:light dark;'+pick(1)+'}\n@media(prefers-color-scheme:dark){:root:not([data-look=light]){'+dark+'}}\n:root[data-look=dark]{'+dark+'}')
assert 'light-dark(' not in css; (out/'style.css').write_text(css)
h = (out/'index.html').read_text(); h = re.sub(r'<link rel="preconnect".*?\n', '', h); h = re.sub(r'<link rel="stylesheet" href="https://fonts[^>]*>', '<link rel="stylesheet" href="fonts.css">', h)
csp = "<meta http-equiv=\"Content-Security-Policy\" content=\"default-src 'self';script-src 'self' 'unsafe-inline';style-src 'self' 'unsafe-inline';img-src 'self' blob: data:;connect-src 'none'\">"
h = h.replace('<title>', csp+'\n<title>').replace('<script src="core.js">', '<script src="install.js"></script><script src="tex.js"></script><script src="native.js"></script>\n<script src="core.js">')
# متصفح النظام قديم جدًا: نشرح الحل بدل شاشة فارغة
h = h.replace('</body>', '<script>if(!window.UI)document.getElementById("view").innerHTML="<p style=\\"padding:40px 24px;font-size:18px\\">يحتاج التطبيق إلى تحديث «Android System WebView» من متجر Google Play. حدّثه ثم افتح التطبيق من جديد.</p>"</script>\n</body>')
h = re.sub(r'<meta name="claude:search"[^>]*>\n', '', h)
assert 'googleapis' not in h and 'native.js' in h; (out/'index.html').write_text(h)
a = (out/'app.js').read_text().replace('<claude-share></claude-share>', ''); logo = re.search(r"const LOGO = `(.*?)`", a, re.S)[1]; (out/'app.js').write_text(a)
u = (out/'update.html').read_text().replace('__LOGO__', logo); (out/'update.html').write_text(u)
print('web ok', sum(f.stat().st_size for f in out.rglob('*') if f.is_file())//1024, 'KB')
