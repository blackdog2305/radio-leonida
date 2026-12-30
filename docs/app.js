(() => {
  const el = (id) => document.getElementById(id);
  const MIN_MHZ = 88.0;
  const MAX_MHZ = 108.0;

  let stations = [];
  let idx = 14;
  let powered = false;
  let volume = 78;
  let curTrack = null;
  let posSec = 0;
  let durSec = 210;
  let timer = null;
  let audioCtx = null;

  const fmt = (s) => `${Math.floor(s / 60)}:${String(Math.floor(s % 60)).padStart(2, '0')}`;

  function playStaticBurst() {
    try {
      audioCtx = audioCtx || new (window.AudioContext || window.webkitAudioContext)();
      if (audioCtx.state === 'suspended') audioCtx.resume();
      const len = Math.floor(audioCtx.sampleRate * 0.28);
      const buf = audioCtx.createBuffer(1, len, audioCtx.sampleRate);
      const data = buf.getChannelData(0);
      let p0 = 0, p1 = 0;
      for (let i = 0; i < len; i++) {
        const t = i / len;
        const env = t < 0.05 ? t / 0.05 : t > 0.72 ? (1 - t) / 0.28 : 1;
        const w = Math.random() * 2 - 1;
        p0 = 0.99 * p0 + w * 0.05;
        p1 = 0.94 * p1 + w * 0.09;
        data[i] = (p0 + p1 + w * 0.14) * env * 0.22 * (volume / 100);
      }
      const src = audioCtx.createBufferSource();
      src.buffer = buf;
      src.connect(audioCtx.destination);
      src.start();
    } catch {}
  }

  function pickRandomTrack(st) {
    if (!st.tracks.length) return;
    curTrack = st.tracks[Math.floor(Math.random() * st.tracks.length)];
    durSec = curTrack.durationSec || 210;
    posSec = Math.floor(durSec * (0.18 + Math.random() * 0.48));
  }

  function setNeedle(mhz) {
    const pct = Math.max(0, Math.min(100, ((mhz - MIN_MHZ) / (MAX_MHZ - MIN_MHZ)) * 100));
    el('dialNeedle').style.left = `${pct}%`;
  }

  function renderSegments() {
    const wrap = el('segments');
    if (!wrap.children.length) {
      for (let i = 0; i < 24; i++) {
        const d = document.createElement('div');
        d.className = 'seg';
        wrap.appendChild(d);
      }
    }
    const lit = Math.round((posSec / Math.max(1, durSec)) * 24);
    Array.from(wrap.children).forEach((d, i) => {
      const on = powered && i < lit;
      d.className = `seg${on ? ' on' : ''}${on && i >= 20 ? ' red' : ''}`;
    });
  }

  function render() {
    const st = stations[idx];
    if (!st) return;
    el('visor').classList.toggle('powered', powered);
    el('headerLed').classList.toggle('on', powered);
    el('powerKeyLed').classList.toggle('on', powered);
    el('powerKeyText').textContent = powered ? 'DESL.' : 'LIGAR';
    el('statusLine').textContent = powered ? 'NO AR' : 'DESLIGADO';
    el('stereoTag').textContent = powered ? 'ESTÉREO' : 'MHz';
    el('stationLogo').src = `./assets/logos/${st.id}.svg`;
    el('stationLogo').alt = st.name;
    el('freqNum').textContent = st.frequency.replace(' FM', '');
    el('stationName').textContent = st.name.toUpperCase();
    el('trackTitle').textContent = curTrack ? curTrack.title : st.name;
    el('trackArtist').textContent = curTrack ? `${curTrack.artist} · ${st.genre}` : st.genre;
    el('timeNow').textContent = fmt(posSec);
    el('timeDur').textContent = fmt(durSec);
    el('btnPlaylist').href = st.playlistUrl || 'https://open.spotify.com';
    const q = curTrack ? `${curTrack.artist} ${curTrack.title}` : st.name;
    el('btnYtSearch').href = `https://music.youtube.com/search?q=${encodeURIComponent(q)}`;
    setNeedle(st.frequencyMhz);
    renderSegments();
    document.querySelectorAll('.st-tile').forEach((node, i) => node.classList.toggle('active', i === idx));
  }

  function selectStation(nextIdx, withSound = true) {
    if (!stations.length) return;
    idx = ((nextIdx % stations.length) + stations.length) % stations.length;
    pickRandomTrack(stations[idx]);
    if (powered && withSound) playStaticBurst();
    render();
  }

  function togglePower() {
    powered = !powered;
    clearInterval(timer);
    if (powered) {
      playStaticBurst();
      pickRandomTrack(stations[idx]);
      timer = setInterval(() => {
        posSec += 1;
        if (posSec >= durSec) pickRandomTrack(stations[idx]);
        render();
      }, 1000);
    }
    render();
  }

  function updateKnob(val) {
    volume = Math.max(0, Math.min(100, val));
    const deg = -135 + (volume / 100) * 270;
    el('knobCap').style.transform = `rotate(${deg}deg)`;
    el('volValue').textContent = `${String(volume).padStart(2, '0')}%`;
    el('volumeKnob').setAttribute('aria-valuenow', String(volume));
  }

  function bindKnob() {
    const knob = el('volumeKnob');
    let dragging = false, startY = 0, startVal = volume;
    knob.addEventListener('pointerdown', (e) => {
      dragging = true; startY = e.clientY; startVal = volume;
      knob.setPointerCapture(e.pointerId);
    });
    knob.addEventListener('pointermove', (e) => {
      if (!dragging) return;
      updateKnob(Math.round(startVal + (startY - e.clientY) * 0.7));
    });
    const end = () => { dragging = false; };
    knob.addEventListener('pointerup', end);
    knob.addEventListener('pointercancel', end);
  }

  function bindSwipe() {
    const visor = el('visor');
    let down = false, sx = 0, dx = 0;
    visor.addEventListener('pointerdown', (e) => {
      if (e.target.closest('#logoPowerBtn')) return;
      down = true; sx = e.clientX; dx = 0;
      el('dialNeedle').classList.add('dragging');
      visor.setPointerCapture(e.pointerId);
    });
    visor.addEventListener('pointermove', (e) => {
      if (!down || !stations.length) return;
      dx = e.clientX - sx;
      const frac = Math.max(-1, Math.min(1, -dx / 180));
      const base = stations[idx].frequencyMhz;
      const neighbor = stations[Math.max(0, Math.min(stations.length - 1, idx + (frac >= 0 ? 1 : -1)))].frequencyMhz;
      setNeedle(base + (neighbor - base) * Math.abs(frac));
    });
    const end = () => {
      if (!down) return;
      down = false;
      el('dialNeedle').classList.remove('dragging');
      if (dx <= -42) selectStation(idx + 1);
      else if (dx >= 42) selectStation(idx - 1);
      else setNeedle(stations[idx].frequencyMhz);
      dx = 0;
    };
    visor.addEventListener('pointerup', end);
    visor.addEventListener('pointercancel', end);
  }

  async function init() {
    const resp = await fetch('./data/stations.json');
    const data = await resp.json();
    stations = data.stations || [];
    idx = Math.max(0, stations.findIndex((s) => s.id === 'flash_fm'));

    const dots = el('dialDots');
    const grid = el('stationsGrid');
    stations.forEach((s, i) => {
      const dot = document.createElement('span');
      dot.className = 'dial-dot';
      dot.style.left = `${((s.frequencyMhz - MIN_MHZ) / (MAX_MHZ - MIN_MHZ)) * 100}%`;
      dots.appendChild(dot);

      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'st-tile';
      btn.innerHTML = `<img src="./assets/logos/${s.id}.svg" alt="${s.name}" loading="lazy" /><strong>${s.name}</strong><span>${s.frequency} · ${s.tracks.length} faixas</span>`;
      btn.addEventListener('click', () => {
        selectStation(i);
        window.scrollTo({ top: 0, behavior: 'smooth' });
      });
      grid.appendChild(btn);
    });

    pickRandomTrack(stations[idx]);
    updateKnob(volume);
    render();
    bindKnob();
    bindSwipe();

    el('btnPrev').addEventListener('click', () => selectStation(idx - 1));
    el('btnNext').addEventListener('click', () => selectStation(idx + 1));
    el('btnSkip').addEventListener('click', () => { pickRandomTrack(stations[idx]); render(); });
    el('btnPower').addEventListener('click', togglePower);
    el('logoPowerBtn').addEventListener('click', togglePower);
  }

  init();
})();
