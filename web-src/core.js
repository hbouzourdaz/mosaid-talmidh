// المواد، قراءة المحتوى، الحفظ
const SUBJ = {
  arab:{n:'اللغة العربية',s:'عربية',c:'#c2410c',i:'<path d="M4 5h16M4 5v14h16V5M8 9h8M8 13h5"/>'},
  math:{n:'الرياضيات',s:'رياضيات',c:'#5b35d5',i:'<path d="M3 13h3l3 6 4-14h8"/>'},
  phys:{n:'العلوم الفيزيائية والتكنولوجيا',s:'فيزياء',c:'#1173c4',i:'<path d="M13 2 5 14h6l-1 8 9-13h-6z"/>'},
  sci:{n:'علوم الطبيعة والحياة',s:'علوم',c:'#1c7a54',i:'<path d="M5 19C4 9 10 4 20 4c0 10-5 16-15 15zM5 19c3-6 6-8 10-10"/>'},
  fr:{n:'اللغة الفرنسية',s:'فرنسية',c:'#3457c9',i:'<path d="M6 20V4h12M6 12h9"/>',l:1},
  en:{n:'اللغة الإنجليزية',s:'إنجليزية',c:'#b3263c',i:'<path d="M18 4H6v16h12M6 12h9"/>',l:1},
  isl:{n:'التربية الإسلامية',s:'إسلامية',c:'#0f766e',i:'<path d="M17 4a9 9 0 1 0 3 13A7 7 0 0 1 17 4z"/>'},
  hist:{n:'التاريخ',s:'تاريخ',c:'#92551a',i:'<path d="M4 9l8-5 8 5zM6 9v9M10 9v9M14 9v9M18 9v9M4 20h16"/>'},
  geo:{n:'الجغرافيا',s:'جغرافيا',c:'#0b7285',i:'<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3c4 5 4 13 0 18M12 3c-4 5-4 13 0 18"/>'},
  civ:{n:'التربية المدنية',s:'مدنية',c:'#a16207',i:'<path d="M5 21V4M5 5h13l-3 4 3 4H5"/>'},
  tam:{n:'اللغة الأمازيغية',s:'أمازيغية',c:'#a3338a',i:'<path d="M12 3v18M6 4c0 7 12 7 12 0M6 20c0-7 12-7 12 0"/>'},
  info:{n:'المعلوماتية',s:'معلوماتية',c:'#475569',i:'<rect x="3" y="5" width="18" height="12" rx="2"/><path d="M8 21h8M12 17v4"/>'},
  art:{n:'التربية الفنية',s:'فنية',c:'#be3a7a',i:'<path d="M9 18V6l10-2v12"/><circle cx="6.5" cy="18" r="2.5"/><circle cx="16.5" cy="16" r="2.5"/>'}
};
// مواد كشف النقاط. المعاملات قيم أولية يعدلها التلميذ حسب كشفه
const GSUB = [['arab','اللغة العربية',[2,3,3,5]],['math','الرياضيات',[2,3,3,4]],['phys','الفيزياء',[1,2,2,2]],['sci','العلوم',[1,2,2,2]],['fr','الفرنسية',[1,2,2,3]],['en','الإنجليزية',[1,1,1,2]],['hg','تاريخ وجغرافيا',[2,2,2,3]],['isl','التربية الإسلامية',[1,1,1,2]],['civ','التربية المدنية',[1,1,1,1]],['tam','الأمازيغية',[1,1,1,2]],['info','المعلوماتية',[1,1,1,1]],['art','التربية الفنية',[1,1,1,1]],['eps','التربية البدنية',[1,1,1,1]]];
const LV = ['','الأولى متوسط','الثانية متوسط','الثالثة متوسط','الرابعة متوسط'];
const TR = ['','الفصل الأول','الفصل الثاني','الفصل الثالث'];
const DAYS = ['الأحد','الاثنين','الثلاثاء','الأربعاء','الخميس'];
const HOURS = ['08:00','09:00','10:00','11:00','13:00','14:00','15:00','16:00'];

const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
function mathHtml(t, sub) {
  if (sub === 'math') {
    const tok = '(?:\\([^()/]*\\)|−?[A-Za-z0-9√]+(?:\\^(?:\\([^()]*\\)|\\w))?)';
    t = t.replace(new RegExp(`(${tok})/(${tok})`, 'g'), (m, a, b) => {
      const neg = a[0] === '−'; if (neg) a = a.slice(1);
      const st = x => x[0] === '(' ? x.slice(1, -1) : x;
      return `${neg ? '−' : ''}<span class="fr"><i>${st(a)}</i><i>${st(b)}</i></span>`;
    });
    t = t.replace(/([A-Z]{2}|0)\u20d7/g, '<span class="vec">$1</span>').replace(/\b([xy])([AB12])\b/g, '$1<sub>$2</sub>');
  }
  t = t.replace(/√\(((?:[^()]|\([^()]*\))*)\)/g, '<span class="rad">√<span>$1</span></span>').replace(/√([A-Za-z0-9]+)/g, '<span class="rad">√<span>$1</span></span>');
  return t.replace(/\^\(([^()]*)\)/g, '<sup>$1</sup>').replace(/\^(\w)/g, '<sup>$1</sup>');
}
const fmt = (s, sub) => esc(s).replace(/\{([^}]*)\}/g, (m, t) => `<bdi dir="ltr" class="m${t.length > 30 ? ' long' : ''}">${mathHtml(t, sub)}</bdi>`);
const plain = s => s.replace(/[{}]/g, '');

const L = {}; // L[مادة][سنة] = دروس
for (const k in SUBJ) {
  L[k] = {1:[],2:[],3:[],4:[]}; let lv = 1, le;
  for (const line of (C[k] || '').split('\n')) {
    const r = line.slice(1);
    switch (line[0]) {
      case '%': lv = +r; break;
      case '#': { const [t, title] = r.split('|'); le = {k, lv, t:+t, title, p:[], r:'', x:'', q:[], id:`${k}-${lv}-${L[k][lv].length + 1}`}; L[k][lv].push(le); break; }
      case '-': le.p.push(r); break;
      case '=': le.r = r; break;
      case '>': le.x = r; break;
      case '?': { const a = r.split('|'); le.q.push({id:`${le.id}-${le.q.length + 1}`, k, q:a[0], o:a.slice(1), le}); }
    }
  }
}
const lessonById = id => { const [k, lv, n] = id.split('-'); return L[k]?.[lv]?.[n - 1]; };
const qById = id => { const p = id.split('-'); return lessonById(p.slice(0, 3).join('-'))?.q[p[3] - 1]; };

const pad = n => String(n).padStart(2, '0');
const dkey = (d = new Date()) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
const dparse = s => { const [y, m, d] = s.split('-').map(Number); return new Date(y, m - 1, d); };
const addDays = (d, n) => { const x = new Date(d); x.setDate(x.getDate() + n); return x; };
const daysTo = s => Math.round((dparse(s) - dparse(dkey())) / 864e5);
const MON = ['جانفي','فيفري','مارس','أفريل','ماي','جوان','جويلية','أوت','سبتمبر','أكتوبر','نوفمبر','ديسمبر'];
const WD = ['الأحد','الاثنين','الثلاثاء','الأربعاء','الخميس','الجمعة','السبت'];
const dnice = s => { const n = daysTo(s), d = dparse(s); return n === 0 ? 'اليوم' : n === 1 ? 'غدًا' : n === -1 ? 'أمس' : `${WD[d.getDay()]} ${d.getDate()} ${MON[d.getMonth()]}`; };
const cnt = (n, one, two, few, many) => n === 1 ? one : n === 2 ? two : n >= 3 && n <= 10 ? `${n} ${few}` : `${n} ${many}`;
const inDays = n => n <= 0 ? 'اليوم' : n === 1 ? 'غدًا' : `بعد ${cnt(n,'يوم','يومين','أيام','يومًا')}`;

const fresh = () => ({
  prof:{name:'',level:0,look:'auto',formula:'a',coef:{},bemDate:''},
  learn:{done:{},wrong:{},hist:[],days:{},pts:0,notes:{}},
  grades:{},
  plan:{tt:{},tasks:[]}
});
let S = fresh(), T = {prof:0,learn:0,grades:0,plan:0}, KEY = 'mosaid-v1', cloud = null, cloudReady = false, dirty = new Set(), cloudT;
try { const o = JSON.parse(localStorage.getItem(KEY)); if (o) { for (const k in T) { S[k] = Object.assign(fresh()[k], o.S[k]); T[k] = o.T[k] || 0; } } } catch {}
function save(sec) {
  T[sec] = Date.now(); dirty.add(sec);
  try { localStorage.setItem(KEY, JSON.stringify({S, T})); } catch {}
  clearTimeout(cloudT); cloudT = setTimeout(push, 1500);
}
let pushing = false;
async function push() {
  if (!cloudReady || pushing) return; pushing = true;
  for (const k of [...dirty]) { dirty.delete(k); try { await cloud(k).set({t:T[k], v:JSON.stringify(S[k])}); } catch { dirty.add(k); } }
  pushing = false;
}
async function connect() { // نسخة خاصة بكل مستخدم على حسابه، إن توفرت
  try {
    const cl = window.claude; if (!cl?.use) return;
    const [db, user] = await Promise.all([cl.use('db'), cl.use('user')]); if (!db || !user) return;
    const id = await user.id(); if (!id) return;
    cloud = k => db.doc(`data/users/${id}/${k}`); let changed = false;
    for (const k in T) {
      const snap = await cloud(k).get();
      if (snap.metadata?.fromCache) return;
      const d = snap.exists ? snap.data() : null;
      if (d && d.t > T[k]) { S[k] = Object.assign(fresh()[k], JSON.parse(d.v)); T[k] = d.t; changed = true; }
      else if (T[k] && (!d || d.t < T[k])) dirty.add(k);
    }
    cloudReady = true;
    try { localStorage.setItem(KEY, JSON.stringify({S, T})); } catch {}
    if (changed) onCloud(); push();
  } catch {}
}
// تعلّم
const lev = () => S.prof.level || 1;
const lessons = (k, lv = lev()) => L[k][lv];
const doneCount = (k, lv = lev()) => lessons(k, lv).filter(l => S.learn.done[l.id]).length;
const allLessons = (lv = lev()) => Object.keys(SUBJ).flatMap(k => lessons(k, lv));
const pct = (a, b) => b ? Math.round(a / b * 100) : 0;
const active = () => { S.learn.days[dkey()] = (S.learn.days[dkey()] || 0) + 1; };
function streak() { let n = 0, d = new Date(); if (!S.learn.days[dkey(d)]) d = addDays(d, -1); while (S.learn.days[dkey(d)]) { n++; d = addDays(d, -1); } return n; }
const GAP = [1, 3, 7];
function answer(q, ok) { // تكرار متباعد: الخطأ يعود بعد 1 ثم 3 ثم 7 أيام
  active(); if (ok) S.learn.pts += 10;
  if (!qById(q.id)) return;
  const w = S.learn.wrong[q.id];
  if (!ok) S.learn.wrong[q.id] = {b:0, d:dkey()};
  else if (w && w.d <= dkey()) { if (w.b >= GAP.length) delete S.learn.wrong[q.id]; else { w.d = dkey(addDays(new Date(), GAP[w.b])); w.b++; } }
}
const wrongList = () => Object.keys(S.learn.wrong).map(qById).filter(q => q && q.le.lv === lev());
const dueWrong = () => wrongList().filter(q => S.learn.wrong[q.id].d <= dkey());
// نقاط
const G = (lv = lev()) => (S.grades[lv] ||= {1:{},2:{},3:{},bem:{}});
const coef = (k, lv = lev()) => S.prof.coef[lv]?.[k] ?? GSUB.find(g => g[0] === k)[2][lv - 1];
const isN = v => typeof v === 'number' && !isNaN(v);
const W = () => S.prof.formula === 'b' ? [2, 3] : [1, 2]; // وزن المستمر، وزن الاختبار
function subAvg(m) {
  if (!m) return null;
  const cc = [m.c, m.f].filter(isN), C1 = cc.length ? cc.reduce((a, b) => a + b) / cc.length : null, [w1, w2] = W();
  if (C1 === null && !isN(m.e)) return null;
  if (C1 === null) return m.e; if (!isN(m.e)) return C1;
  return (C1 * w1 + m.e * w2) / (w1 + w2);
}
function termAvg(t, lv = lev()) { let s = 0, w = 0; for (const [k] of GSUB) { const a = subAvg(G(lv)[t][k]), c = coef(k, lv); if (a !== null && c) { s += a * c; w += c; } } return w ? s / w : null; }
function yearAvg(lv = lev()) { const a = [1, 2, 3].map(t => termAvg(t, lv)).filter(x => x !== null); return a.length ? {v:a.reduce((x, y) => x + y) / a.length, n:a.length} : null; }
function needed(t, target) { // العلامة الموحدة اللازمة في الاختبارات الناقصة
  let base = 0, slope = 0, w = 0, n = 0; const [w1, w2] = W();
  for (const [k] of GSUB) {
    const m = G()[t][k], c = coef(k), a = subAvg(m); if (!c || a === null) continue; w += c;
    if (isN(m.e)) base += a * c; else { base += a * w1 / (w1 + w2) * c; slope += w2 / (w1 + w2) * c; n++; }
  }
  return n ? {x:(target * w - base) / slope, n} : null;
}
const f2 = v => v === null || v === undefined ? '—' : (Math.floor(v * 100 + 1e-6) / 100).toFixed(2);
const parseMark = s => { s = s.trim().replace(',', '.').replace(/[٠-٩]/g, d => '٠١٢٣٤٥٦٧٨٩'.indexOf(d)); if (!s) return null; const n = Number(s); return n >= 0 && n <= 20 ? n : NaN; };
