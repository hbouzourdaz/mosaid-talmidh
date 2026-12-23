/* يصل واجهة التطبيق بأندرويد: المساعد، النسخ، زر الرجوع، التحديث */
(() => {
  const wait = new Map(); let n = 0;
  const SAY = {
    offline:'لا يوجد اتصال بالإنترنت. دروسك وتمارينك تعمل دونه، أما المساعد فيحتاج إليه.',
    rate_limited:'المساعد مشغول الآن لكثرة الأسئلة. حاول بعد دقائق.',
    blocked:'لا يستطيع المساعد الإجابة عن هذا السؤال. اسأل عن تمرين من دروسك.',
    update:'حدّث التطبيق أولًا لاستعمال المساعد.',
    unavailable:'تعذّر الحصول على جواب الآن. أعد المحاولة بعد قليل.'
  };
  window.onAi = (id, text, end) => {
    const w = wait.get(id); if (!w) return;
    if (!end) return w.on?.({text:tidyTex(text)});
    wait.delete(id);
    end.code ? w.no(Object.assign(new Error(end.code), {code:end.code, say:SAY[end.code] || SAY.unavailable})) : w.ok({text:w.raw ? end.text : tidyTex(end.text), truncated:!!end.truncated});
  };
  const b64 = blob => new Promise((ok, no) => { const r = new FileReader(); r.onload = () => ok(r.result.split(',')[1]); r.onerror = no; r.readAsDataURL(blob); });
  const sample = async (input, o = {}) => {
    const msgs = typeof input === 'string' ? [{role:'user', content:input}] : input, img = o.images?.[0] ? await b64(o.images[0]) : null;
    return new Promise((ok, no) => { const id = ++n; wait.set(id, {ok, no, on:o.onText, raw:o.raw}); Native.ask(id, JSON.stringify({msgs, img})); });
  };
  sample.json = async (t, o) => { const s = (await sample(t, {...o, raw:true})).text, a = s.search(/[[{]/), z = Math.max(s.lastIndexOf(']'), s.lastIndexOf('}')); return JSON.parse(s.slice(a, z + 1)); };
  sample.limits = async () => ({images:true});
  window.claude = {use:async k => k === 'sample' ? sample : null};
  try { Object.defineProperty(navigator, 'clipboard', {configurable:true, value:{writeText:async t => Native.copy(t)}}); } catch { }

  window.onBack = () => {
    const s = document.getElementById('sheet'), h = location.hash.replace('#', '');
    if (s?.open) { s.close(); return true; }
    if (!h || h === 'home' || !document.getElementById('nav').childElementCount) return false;
    history.back(); return true;
  };
  window.NativeMe = () => `<section class="card stack"><h3>التطبيق</h3><p class="mute">الإصدار <bdi>${UI.esc(Native.version())}</bdi></p>${UI.btn('shr', 'شارك التطبيق مع زملائك', 'send', 'p')}<div class="two">${UI.btn('site', 'موقع التطبيق', 'book')}${UI.btn('chk', 'ابحث عن تحديث', 'redo')}</div></section>`;
  window.onUpdate = (u, asked) => {
    if (u.name) UI.sheetOpen(`<h2>إصدار جديد: <bdi>${UI.esc(u.name)}</bdi></h2>${u.notes ? `<p style="white-space:pre-line">${UI.esc(u.notes)}</p>` : ''}<p class="mute" id="ust">تبقى دروسك ونقاطك محفوظة.</p>${UI.btn('inst', 'حمّل وثبّت', 'redo', 'p')}`);
    else if (asked) UI.toast(u.ok ? 'لديك آخر إصدار' : 'تعذّر الاتصال. تحقق من الإنترنت.');
  };
  window.onInstall = (s, p) => { const e = document.getElementById('ust'); if (e) e.textContent = INSTALL[s](p); };
  document.addEventListener('click', e => { const a = e.target.closest?.('[data-a]')?.dataset.a; if (a === 'chk') Native.check(); if (a === 'site') Native.site(); if (a === 'shr') Native.share('مساعد التلميذ: دروس وتمارين المتوسط في هاتفك\nhttps://hbouzourdaz.github.io/mosaid-talmidh/'); if (a === 'inst') Native.install(); });
})();
