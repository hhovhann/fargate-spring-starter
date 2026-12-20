// Drawn over every page of the video: a bar that names what is on the screen, the captions, a cursor, and a small console.
// visible() and problems() let the recorder prove that a viewer can read what the voice says.
// From an earlier project of the owner, fitted to this one.
(() => {
  if (window.__demo) return;
  const ICON = {
    bridge: '<path d="M2 17h20M4 17v-5M20 17v-5M2 12h20"/><path d="M4 12c2.5-4 13.5-4 16 0"/><path d="M9 12v5M15 12v5"/>',
    hotel: '<path d="M4 21V4a1 1 0 0 1 1-1h10a1 1 0 0 1 1 1v17"/><path d="M16 9h3a1 1 0 0 1 1 1v11M2 21h20"/><path d="M8 7h1M11 7h1M8 11h1M11 11h1M8 15h1M11 15h1"/>',
    card: '<rect x="2" y="5" width="20" height="14" rx="2.5"/><path d="M2 10h20M6 15h4"/>',
    check: '<circle cx="12" cy="12" r="9"/><path d="m8 12 3 3 5-6"/>',
    layers: '<path d="m12 3 9 5-9 5-9-5z"/><path d="m3 13 9 5 9-5"/>',
    code: '<path d="m8 7-5 5 5 5M16 7l5 5-5 5M14 4l-4 16"/>',
    shield: '<path d="M12 3 20 6v6c0 5-3.5 8-8 9-4.5-1-8-4-8-9V6z"/><path d="m9 12 2 2 4-4"/>',
    alert: '<path d="M12 3 2 20h20z"/><path d="M12 9v5M12 17h.01"/>',
    users: '<circle cx="9" cy="8" r="3.5"/><path d="M2.5 20c.8-3.6 3.4-5.5 6.5-5.5s5.7 1.9 6.5 5.5"/><path d="M16 4.6a3.5 3.5 0 0 1 0 6.8M18 14.8c2 .7 3.2 2.4 3.5 5.2"/>',
  };
  const COLOR = {bridge: '#2563eb', arch: '#4f46e5', pms: '#9f1239', psp: '#0f766e', tests: '#15803d', db: '#336791'};
  const icon = (name, size = 18) => `<svg viewBox="0 0 24 24" width="${size}" height="${size}" fill="none" stroke="currentColor" stroke-width="2"
    stroke-linecap="round" stroke-linejoin="round">${ICON[name]}</svg>`;
  // Which page is on the screen. The viewer always sees whether it is the real app or a drawing.
  const system = () => {
    if (location.hostname === 'github.com') return {k: 'arch', name: 'GitHub', tag: 'the public project', icon: 'code'};
    if (location.port === '8080') return {k: 'bridge', name: 'The app', tag: 'live, its API page', icon: 'bridge'};
    if (location.port === '3000') return {k: 'psp', name: 'Monitoring', tag: 'live, Grafana', icon: 'check'};
    const live = document.body && document.body.dataset.live;
    return live ? {k: 'tests', name: 'Console', tag: live, icon: 'code'} : {k: 'pms', name: 'Explained', tag: 'a drawing', icon: 'layers'};
  };
  const FONT = '-apple-system,BlinkMacSystemFont,"Segoe UI",Helvetica,Arial,sans-serif';
  const BAR = 46, BAND = 50; // the top bar and the caption band, in CSS pixels; demo/recorder.py uses the same numbers
  const CSS = `
html{padding-top:46px!important;padding-bottom:50px!important;scroll-padding-top:58px;scroll-padding-bottom:62px}
#demo-bar,#demo-caption,#demo-cursor,.demo-ripple,#demo-card{pointer-events:none;font-family:${FONT};box-sizing:border-box}
#demo-bar{position:fixed;top:0;left:0;right:0;height:46px;z-index:2147483600;display:flex;align-items:center;gap:14px;padding:0 14px 0 8px;
  background:linear-gradient(90deg,#0a0f1f,#121b36);color:#e5e9f5;font-size:14px;font-weight:600;line-height:1;box-shadow:0 2px 14px rgba(0,0,0,.28)}
#demo-bar .sys{display:flex;align-items:center;gap:9px;padding:5px 12px 5px 5px;border-radius:9px;background:var(--demo-c);color:#fff;white-space:nowrap}
#demo-bar .sys i{display:grid;place-items:center;width:28px;height:28px;border-radius:7px;background:rgba(255,255,255,.2)}
#demo-bar .sys small{font-weight:500;opacity:.88;font-size:12px}
#demo-bar .chap{display:flex;align-items:center;gap:10px;white-space:nowrap;overflow:hidden;min-width:0}
#demo-bar .chap b{color:#8f9dc2;font-size:11.5px;letter-spacing:.08em;font-weight:700}
#demo-bar .prog{margin-left:auto;display:flex;gap:3px}
#demo-bar .prog span{width:13px;height:5px;border-radius:3px;background:#28324f}
#demo-bar .prog span.done{background:#56648c}
#demo-bar .prog span.on{background:var(--demo-c);box-shadow:0 0 8px var(--demo-c)}
#demo-bar .brand{display:flex;align-items:center;gap:7px;margin-left:10px;color:#fff;font-weight:700;letter-spacing:.01em;white-space:nowrap}
#demo-bar .brand i{display:grid;place-items:center;width:24px;height:24px;border-radius:6px;background:linear-gradient(135deg,#2563eb,#7c3aed)}
#demo-caption{position:fixed;z-index:2147483601;left:0;right:0;bottom:0;height:50px;display:flex;align-items:center;justify-content:center;
  padding:0 24px;background:linear-gradient(90deg,#0a0f1f,#121b36);color:#fff;font-size:19.5px;font-weight:600;line-height:1;white-space:nowrap;
  border-top:2px solid var(--demo-c);box-shadow:0 -2px 14px rgba(0,0,0,.28)}
#demo-cursor{position:fixed;z-index:2147483605;width:24px;height:24px;margin:-12px 0 0 -12px;border-radius:50%;left:-60px;top:-60px;
  background:rgba(255,255,255,.35);border:3px solid var(--demo-c);box-shadow:0 0 0 2px rgba(255,255,255,.85),0 4px 14px rgba(0,0,0,.35);
  transition:left .45s cubic-bezier(.3,.7,.2,1),top .45s cubic-bezier(.3,.7,.2,1)}
.demo-ripple{position:fixed;z-index:2147483604;width:18px;height:18px;margin:-9px 0 0 -9px;border-radius:50%;border:3px solid var(--demo-c);
  animation:demo-ripple .75s ease-out forwards}
@keyframes demo-ripple{to{transform:scale(4.5);opacity:0}}
#demo-note{position:fixed;right:22px;bottom:68px;max-width:860px;z-index:2147483598;pointer-events:none;padding:12px 16px;border-radius:12px;display:none;
  background:rgba(9,13,26,.95);color:#e8ecf8;border:1px solid rgba(255,255,255,.18);box-shadow:0 16px 44px rgba(0,0,0,.45);font:600 14.5px/1.7 ui-monospace,Menlo,monospace}
#demo-note b{display:block;font:700 12px/1.6 ${FONT};letter-spacing:.06em;color:#8ea0d6}
#demo-card{position:fixed;top:46px;bottom:50px;left:0;right:0;z-index:2147483599;display:grid;place-items:center;opacity:0;transition:opacity .6s;color:#e8ecf8;
  background:radial-gradient(1100px 620px at 18% 8%,#1d2b62 0%,#0b1124 55%,#060912 100%)}
#demo-card.on{opacity:1}
#demo-card.panel{left:auto;right:18px;bottom:auto;top:64px;width:520px;border-radius:18px;padding:22px 24px;background:rgba(9,13,26,.94);
  box-shadow:0 20px 60px rgba(0,0,0,.45);border:1px solid rgba(255,255,255,.1);place-items:stretch}
#demo-card .kick{font-size:12.5px;letter-spacing:.16em;font-weight:700;color:#8ea0d6;margin-bottom:10px}
#demo-card h1{display:flex;align-items:center;gap:16px;margin:0;font-size:52px;font-weight:800;letter-spacing:-.02em;color:#fff}
#demo-card h1 i{display:grid;place-items:center;width:64px;height:64px;border-radius:16px;background:linear-gradient(135deg,#2563eb,#7c3aed);box-shadow:0 12px 30px -8px #4f46e5}
#demo-card h2{margin:0 0 14px;font-size:22px;color:#fff}
#demo-card .sub{margin:14px 0 30px;font-size:20px;color:#b8c3e2;max-width:900px;line-height:1.45}
#demo-card .topo{display:grid;grid-template-columns:250px 60px 250px 60px 250px;grid-template-rows:auto 34px auto;align-items:center}
#demo-card .n{display:flex;align-items:center;gap:12px;padding:14px 16px;border-radius:14px;background:rgba(255,255,255,.05);
  border:1px solid rgba(255,255,255,.12);opacity:.16;transform:translateY(10px) scale(.97);transition:all .7s cubic-bezier(.3,.7,.2,1)}
#demo-card .n.on{opacity:1;transform:none;border-color:var(--k);box-shadow:0 0 0 1px var(--k),0 14px 34px -12px var(--k)}
#demo-card .n i{flex:none;display:grid;place-items:center;width:46px;height:46px;border-radius:12px;background:var(--k);color:#fff}
#demo-card .n b{display:block;font-size:16.5px;color:#fff}#demo-card .n small{color:#a9b4d0;font-size:12.5px}
#demo-card .ln{height:3px;margin:0 6px;border-radius:2px;background:repeating-linear-gradient(90deg,#6d7fb3 0 8px,transparent 8px 14px);
  background-size:28px 3px;animation:demo-flow 1s linear infinite;opacity:.7}
#demo-card .lv{width:3px;height:100%;justify-self:center;background:repeating-linear-gradient(180deg,#6d7fb3 0 8px,transparent 8px 14px);
  background-size:3px 28px;animation:demo-flowv 1s linear infinite;opacity:.7}
@keyframes demo-flow{to{background-position:28px 0}}@keyframes demo-flowv{to{background-position:0 28px}}
#demo-card .foot{margin-top:30px;display:flex;gap:10px;flex-wrap:wrap}
#demo-card .chip{display:inline-flex;align-items:center;gap:7px;padding:7px 13px;border-radius:99px;background:rgba(255,255,255,.07);
  border:1px solid rgba(255,255,255,.14);font-size:14.5px;color:#dfe5f7;transition:all .5s;opacity:1}
#demo-card .chip[data-r]{opacity:.15;transform:translateY(6px)}#demo-card .chip.on{opacity:1;transform:none;border-color:#22c55e;background:rgba(34,197,94,.12)}
#demo-card .chip svg{color:#4ade80}
#demo-card .stats{display:grid;grid-template-columns:1fr 1fr;gap:12px}
#demo-card .st{padding:14px 16px;border-radius:14px;background:rgba(255,255,255,.05);border:1px solid rgba(255,255,255,.1);opacity:.15;transition:all .6s}
#demo-card .st.on{opacity:1;border-color:var(--k);box-shadow:0 10px 26px -14px var(--k)}
#demo-card .st b{display:block;font-size:34px;font-weight:800;color:#fff;letter-spacing:-.01em}
#demo-card .st span{display:block;font-size:14px;color:#dfe5f7;font-weight:600}#demo-card .st small{color:#94a3c7;font-size:12px}
#demo-card .bar{height:6px;border-radius:3px;background:rgba(255,255,255,.1);margin:8px 0 6px;overflow:hidden}
#demo-card .bar u{display:block;height:100%;width:0;background:var(--k);transition:width 1.4s cubic-bezier(.3,.7,.2,1)}
#demo-card .st.on .bar u{width:var(--w)}
#demo-card .proof{width:940px}#demo-card:not(.panel) .stats{gap:16px}#demo-card:not(.panel) .st{padding:20px 22px}
#demo-card:not(.panel) .st b{font-size:50px}#demo-card:not(.panel) .st span{font-size:17px}#demo-card:not(.panel) .st small{font-size:14px}
#demo-card:not(.panel) h2{font-size:34px;margin-bottom:22px}
#demo-card .note{margin-top:18px;font-size:15px;color:#9fb0d6;max-width:860px;line-height:1.5}
#demo-card .pr{display:grid;grid-template-columns:1fr 40px 1fr;gap:10px 0;align-items:center;width:1000px}
#demo-card .pr>div{display:flex;align-items:center;gap:12px;padding:12px 16px;border-radius:12px;font-size:16.5px;opacity:.12;transform:translateY(8px);transition:all .6s}
#demo-card .pr .p{background:rgba(239,68,68,.1);border:1px solid rgba(239,68,68,.4);color:#fecaca}
#demo-card .pr .s{background:rgba(34,197,94,.1);border:1px solid rgba(34,197,94,.4);color:#dcfce7}
#demo-card .pr .ar{justify-content:center;padding:0;border:0;background:none;color:#64748b;font-size:22px}
#demo-card .pr .on{opacity:1;transform:none}#demo-card .pr .p svg{color:#f87171}#demo-card .pr .s svg{color:#4ade80}
#demo-card .pr small{display:block;font-size:12.5px;opacity:.75}
#demo-card .repo{margin-top:22px;display:inline-flex;align-items:center;gap:10px;font:600 19px ui-monospace,Menlo,monospace;color:#fff;
  padding:10px 16px;border-radius:12px;background:rgba(255,255,255,.07);border:1px solid rgba(255,255,255,.14)}`;

  let state = {caption: '', chapter: null};
  const el = id => document.getElementById(id);
  const esc = v => String(v ?? '').replace(/[&<>"']/g, c => ({'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'}[c]));
  function render() {
    const bar = el('demo-bar');
    if (!bar) return;
    const s = system(), c = COLOR[s.k];
    for (const id of ['demo-bar', 'demo-caption', 'demo-cursor']) el(id).style.setProperty('--demo-c', c);
    const ch = state.chapter;
    const prog = ch ? Array.from({length: ch[1]}, (_, i) => `<span class="${i + 1 < ch[0] ? 'done' : i + 1 === ch[0] ? 'on' : ''}"></span>`).join('') : '';
    bar.innerHTML = `<div class="sys"><i>${icon(s.icon)}</i>${esc(s.name)} <small>${esc(s.tag)}</small></div>`
      + (ch ? `<div class="chap"><b>${String(ch[0]).padStart(2, '0')} / ${ch[1]}</b>${esc(ch[2])}</div>` : '<div class="chap"></div>')
      + `<div class="prog">${prog}</div><div class="brand"><i>${icon('bridge', 15)}</i>Hotel payments pilot</div>`;
    const cap = el('demo-caption');
    cap.textContent = state.caption; // the band stays when it is empty, so the page never moves under it
  }

  function mount() {
    if (el('demo-bar')) return;
    const style = document.createElement('style');
    style.id = 'demo-style';
    style.textContent = CSS;
    document.head.appendChild(style);
    for (const id of ['demo-bar', 'demo-caption', 'demo-cursor']) {
      const d = document.createElement('div');
      d.id = id;
      document.documentElement.appendChild(d);
    }
    render();
  }

  window.__demo = {
    set(s) { state = s; render(); },
    cursor(x, y) { const c = el('demo-cursor'); if (c) { c.style.left = x + 'px'; c.style.top = y + 'px'; } },
    ripple() {
      const c = el('demo-cursor');
      if (!c) return;
      const r = document.createElement('div');
      r.className = 'demo-ripple';
      r.style.cssText = `left:${c.style.left};top:${c.style.top}`;
      r.style.setProperty('--demo-c', getComputedStyle(c).getPropertyValue('--demo-c'));
      document.documentElement.appendChild(r);
      setTimeout(() => r.remove(), 900);
    },
    // A small console over a page: real output that belongs to what the page shows.
    note(title, lines) {
      let n = el('demo-note');
      if (!n) { n = document.createElement('div'); n.id = 'demo-note'; document.documentElement.appendChild(n); }
      n.innerHTML = `<b>${esc(title)}</b>` + lines.map(l => `<div>${esc(l)}</div>`).join('');
      n.style.display = lines.length || title ? 'block' : 'none';
    },
    fit() {
      document.body.style.zoom = '';
      const need = document.documentElement.scrollHeight - BAR - BAND, room = innerHeight - BAR - BAND;
      if (need > room) document.body.style.zoom = String(Math.floor(room / need * 1000) / 1000);
    },
    // '' when some occurrence of text inside the element sel can be read on screen; otherwise why not. The recorder's expect() waits on it.
    visible(sel, text) {
      const root = document.querySelector(sel);
      if (!root) return 'is not on the page';
      if (!root.textContent.includes(text)) return 'is not in it yet';
      let why = '';
      const walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
      for (let n = walker.nextNode(); n; n = walker.nextNode()) {
        for (let i = n.data.indexOf(text); i >= 0; i = n.data.indexOf(text, i + 1)) {
          const range = document.createRange();
          range.setStart(n, i);
          range.setEnd(n, i + text.length);
          const rects = [...range.getClientRects()].filter(r => r.width > 0);
          why = rects.length ? rects.map(r => hidden(r, n.parentElement)).find(x => x) || '' : 'has no size';
          if (!why) return '';
        }
      }
      if (why) return why;
      // the text runs across elements: judge the smallest element that holds all of it
      let e = root;
      for (let c = e; c; c = [...e.children].find(k => k.textContent.includes(text))) e = c;
      return hidden(e.getBoundingClientRect(), e);
    },
    // Scrolls the first occurrence of text inside sel to the middle of its scrolling box (a long log), then into the window's view.
    bring(sel, text) {
      const root = document.querySelector(sel);
      const walker = root ? document.createTreeWalker(root, NodeFilter.SHOW_TEXT) : null;
      for (let n = walker && walker.nextNode(); n; n = walker.nextNode()) {
        const i = n.data.indexOf(text);
        if (i < 0) continue;
        const range = document.createRange();
        range.setStart(n, i);
        range.setEnd(n, i + text.length);
        for (let a = n.parentElement; a && a !== document.body; a = a.parentElement) {
          if (!/auto|scroll/.test(getComputedStyle(a).overflowY)) continue;
          const r = range.getBoundingClientRect(), b = a.getBoundingClientRect();
          a.scrollTop += r.top - (b.top + b.height / 2);
          break;
        }
        const r = range.getBoundingClientRect();
        if (r.top < BAR || r.bottom > innerHeight - BAND) window.scrollBy(0, r.top - (BAR + innerHeight - BAND) / 2);
        return true;
      }
      return false;
    },
    // Text on screen that a viewer cannot read whole: spilling out of its box or its drawing, cut by its box, or a cut-off select.
    problems() {
      const out = [];
      const cap = el('demo-caption');
      if (cap && cap.scrollWidth > cap.clientWidth + 1) out.push(`the caption is wider than the screen: ${cap.textContent}`);
      const card = el('demo-card');
      if (card && card.classList.contains('on') && !card.classList.contains('panel')) return out; // a full card covers the page on purpose
      const shown = r => r.width > 0 && r.bottom > BAR && r.top < innerHeight - BAND;
      const walker = document.createTreeWalker(document.body, NodeFilter.SHOW_TEXT, {acceptNode: n => n.data.trim() ? 1 : 3});
      for (let n = walker.nextNode(); n; n = walker.nextNode()) {
        const p = n.parentElement;
        if (!p || p.closest('script,style,noscript,option') || faded(p)) continue;
        const range = document.createRange();
        range.selectNodeContents(n);
        const r = range.getBoundingClientRect();
        if (!shown(r)) continue;
        const box = p.closest('svg') ? drawing(p) : bordered(p);
        if (box && (r.right > box.right + 1 || r.left < box.left - 1)) out.push(`"${n.data.trim().slice(0, 48)}" runs out of its box`);
        const clip = clipper(p);
        if (clip && (r.right > clip.right + 1 || r.left < clip.left - 1)) out.push(`"${n.data.trim().slice(0, 48)}" is cut off by its box`);
      }
      const ctx = document.createElement('canvas').getContext('2d');
      for (const s of document.querySelectorAll('select')) {
        const st = getComputedStyle(s);
        if (!shown(s.getBoundingClientRect()) || faded(s)) continue;
        ctx.font = `${st.fontWeight} ${st.fontSize} ${st.fontFamily}`;
        const label = s.options[s.selectedIndex] ? s.options[s.selectedIndex].text : '';
        if (ctx.measureText(label).width > s.clientWidth - parseFloat(st.paddingLeft) - parseFloat(st.paddingRight) - 20) {
          out.push(`the choice "${label}" is cut off`);
        }
      }
      return [...new Set(out)];
    },
  };

  // Why a piece of text at rect r, inside element from, cannot be read; '' when it can.
  function hidden(r, from) {
    if (r.width < 1 || r.height < 1) return 'has no size';
    if (r.top < BAR - 1 || r.bottom > innerHeight - BAND + 1 || r.left < -1 || r.right > innerWidth + 1) {
      return `is at y ${Math.round(r.top)} to ${Math.round(r.bottom)}, not between the bar and the caption band (${BAR} to ${innerHeight - BAND})`;
    }
    if (faded(from)) return 'is hidden or faded';
    const clip = clipper(from, true);
    if (clip && (r.top < clip.top - 1 || r.bottom > clip.bottom + 1 || r.left < clip.left - 1 || r.right > clip.right + 1)) {
      return 'is scrolled or cut out of its box';
    }
    const card = el('demo-card');
    if (card && card.classList.contains('on') && !card.contains(from)) {
      const c = card.getBoundingClientRect();
      if (r.left < c.right && r.right > c.left && r.top < c.bottom && r.bottom > c.top) return 'is under a card';
    }
    return '';
  }
  // hidden, not displayed, or dimmed below half: the pages dim what the voice is not talking about
  function faded(e) {
    let opacity = 1;
    for (let a = e; a && a.nodeType === 1; a = a.parentElement) {
      const st = getComputedStyle(a);
      if (st.display === 'none' || st.visibility === 'hidden') return true;
      opacity *= parseFloat(st.opacity);
    }
    return opacity < 0.5;
  }
  // the nearest ancestor that clips its content (both axes, or only the horizontal one), as a rectangle
  function clipper(e, bothAxes) {
    for (let a = e; a && a !== document.documentElement; a = a.parentElement) {
      const st = getComputedStyle(a);
      if (st.overflowX !== 'visible' || (bothAxes && st.overflowY !== 'visible')) return a.getBoundingClientRect();
    }
    return null;
  }
  // the nearest ancestor with a border on both sides: the box the text is drawn in
  function bordered(e) {
    for (let a = e; a && a !== document.body; a = a.parentElement) {
      const st = getComputedStyle(a);
      if (parseFloat(st.borderLeftWidth) > 0 && parseFloat(st.borderRightWidth) > 0 && st.borderLeftStyle !== 'none') return a.getBoundingClientRect();
    }
    return null;
  }
  // in a drawing, the box a label belongs to: the first rect of the nearest group that has one
  function drawing(e) {
    for (let g = e.parentElement; g && g.tagName !== 'svg'; g = g.parentElement) {
      const rect = [...g.children].find(k => k.tagName === 'rect');
      if (rect) return rect.getBoundingClientRect();
    }
    return null;
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', mount); else mount();
})();
