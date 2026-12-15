(function () {
  'use strict';

  const ANALYTE_VOL_ML = 25.0;

  const state = {
    acidConc: 0.10,
    baseConc: 0.10,
    volumeAdded: 0.0,
    indicator: 'Phenolphthalein',
    autoDrip: false,
    drops: [],
    swirlPhase: 0,
    swirlAmp: 0
  };

  const canvas = document.getElementById('titration-canvas');
  const sliderVol = document.getElementById('slider-vol');
  const sliderAcid = document.getElementById('slider-acid');
  const sliderBase = document.getElementById('slider-base');
  const valVol = document.getElementById('val-vol');
  const valAcid = document.getElementById('val-acid');
  const valBase = document.getElementById('val-base');
  const readoutVol = document.getElementById('readout-vol');
  const readoutPh = document.getElementById('readout-ph');
  const readoutState = document.getElementById('readout-state');
  const btnDrip = document.getElementById('btn-drip');

  function computePh(vb) {
    const molesH = state.acidConc * ANALYTE_VOL_ML;
    const molesOH = state.baseConc * vb;
    const totalVol = ANALYTE_VOL_ML + vb;
    const diff = molesH - molesOH;
    if (Math.abs(diff) < 1e-7) return 7.0;
    if (diff > 0) {
      const hConc = diff / totalVol;
      // Include water auto-ionization at ultra-dilute points
      const hTotal = 0.5 * (hConc + Math.sqrt(hConc * hConc + 4e-14));
      return Math.max(0, Math.min(14, -Math.log10(hTotal)));
    } else {
      const ohConc = -diff / totalVol;
      const ohTotal = 0.5 * (ohConc + Math.sqrt(ohConc * ohConc + 4e-14));
      return Math.max(0, Math.min(14, 14 + Math.log10(ohTotal)));
    }
  }

  function lerpColor(c1, c2, t) {
    const clamped = Math.max(0, Math.min(1, t));
    const r = Math.round(c1[0] + (c2[0] - c1[0]) * clamped);
    const g = Math.round(c1[1] + (c2[1] - c1[1]) * clamped);
    const b = Math.round(c1[2] + (c2[2] - c1[2]) * clamped);
    const a = c1[3] + (c2[3] - c1[3]) * clamped;
    return 'rgba(' + r + ',' + g + ',' + b + ',' + a.toFixed(2) + ')';
  }

  function indicatorRgba(ph) {
    if (state.indicator === 'Phenolphthalein') {
      if (ph < 8.0) return 'rgba(226, 232, 240, 0.28)';
      if (ph < 9.8) return lerpColor([226, 232, 240, 0.28], [236, 72, 153, 0.78], (ph - 8.0) / 1.8);
      return 'rgba(219, 39, 119, 0.85)';
    }
    if (state.indicator === 'Methyl Orange') {
      if (ph < 3.1) return 'rgba(239, 68, 68, 0.82)';
      if (ph < 4.4) return lerpColor([239, 68, 68, 0.82], [250, 204, 21, 0.82], (ph - 3.1) / 1.3);
      return 'rgba(250, 204, 21, 0.82)';
    }
    // Bromothymol Blue
    if (ph < 6.0) return 'rgba(250, 204, 21, 0.80)';
    if (ph <= 7.6) return lerpColor([250, 204, 21, 0.80], [37, 99, 235, 0.82], (ph - 6.0) / 1.6);
    return 'rgba(37, 99, 235, 0.84)';
  }

  function solutionStateLabel(ph) {
    const eqVol = (state.acidConc * ANALYTE_VOL_ML) / state.baseConc;
    if (Math.abs(state.volumeAdded - eqVol) <= 0.15) return 'Equivalence';
    if (ph < 6.5) return 'Acidic';
    if (ph <= 7.5) return 'Neutral';
    return 'Basic';
  }

  function spawnDrop() {
    state.drops.push({ y: 0, active: true });
    state.swirlAmp = Math.min(6, state.swirlAmp + 2.5);
  }

  function addVolume(delta) {
    state.volumeAdded = Math.max(0, Math.min(50, Math.round((state.volumeAdded + delta) * 10) / 10));
    spawnDrop();
    syncUi(true);
  }

  function syncUi(notify) {
    const ph = computePh(state.volumeAdded);
    const st = solutionStateLabel(ph);
    sliderVol.value = state.volumeAdded.toFixed(1);
    sliderAcid.value = state.acidConc.toFixed(2);
    sliderBase.value = state.baseConc.toFixed(2);

    valVol.textContent = state.volumeAdded.toFixed(1) + ' mL';
    valAcid.textContent = state.acidConc.toFixed(2) + ' M';
    valBase.textContent = state.baseConc.toFixed(2) + ' M';

    readoutVol.textContent = state.volumeAdded.toFixed(1) + ' mL';
    readoutPh.textContent = ph.toFixed(2);
    readoutPh.style.color = ph < 6.5 ? '#f87171' : (ph > 7.5 ? '#60a5fa' : '#4ade80');
    readoutState.textContent = st;

    document.querySelectorAll('#indicator-btns [data-ind]').forEach(function (b) {
      b.classList.toggle('active', b.getAttribute('data-ind') === state.indicator);
    });
    btnDrip.classList.toggle('active', state.autoDrip);
    btnDrip.textContent = state.autoDrip ? 'Stop Drip' : 'Auto-Drip';

    if (notify) {
      window.VirtualLab.updateState(
        {
          acidConc: state.acidConc.toFixed(2),
          baseConc: state.baseConc.toFixed(2),
          volumeAdded: state.volumeAdded.toFixed(1),
          indicator: state.indicator
        },
        {
          pH: ph.toFixed(2),
          state: st
        }
      );
    }
  }

  function drawScene(dt) {
    const { ctx, width, height } = window.VirtualLab.setupHiDpiCanvas(canvas);
    ctx.clearRect(0, 0, width, height);

    state.swirlPhase += dt * 7;
    state.swirlAmp = Math.max(0.4, state.swirlAmp - dt * 1.8);

    const split = width > 540;
    const appW = split ? width * 0.48 : width;
    const appH = split ? height : height * 0.56;

    const cx = appW * 0.5;
    const ph = computePh(state.volumeAdded);

    // --- Lab Stand & Burette ---
    ctx.save();
    // Stand rod
    ctx.fillStyle = '#475569';
    ctx.fillRect(cx - 88, 22, 8, appH - 42);
    ctx.fillStyle = '#334155';
    ctx.beginPath();
    ctx.roundRect(cx - 105, appH - 26, 210, 14, 6);
    ctx.fill();

    // Clamp arm
    ctx.fillStyle = '#64748b';
    ctx.fillRect(cx - 80, 96, 68, 8);

    // Burette tube
    const burX = cx - 12;
    const burW = 24;
    const burTop = 24;
    const burH = Math.min(180, appH * 0.42);
    const tipY = burTop + burH + 22;

    // Liquid remaining inside burette (50 - volumeAdded)
    const fillRatio = (50 - state.volumeAdded) / 50;
    const liqH = burH * fillRatio;
    ctx.fillStyle = 'rgba(186, 230, 253, 0.38)';
    ctx.fillRect(burX + 2, burTop + (burH - liqH), burW - 4, liqH);

    // Glass tube outline & graduation marks
    ctx.strokeStyle = '#cbd5e1';
    ctx.lineWidth = 2;
    ctx.strokeRect(burX, burTop, burW, burH);
    for (let m = 0; m <= 5; m++) {
      const gy = burTop + (burH * m) / 5;
      ctx.beginPath();
      ctx.moveTo(burX + burW - 7, gy);
      ctx.lineTo(burX + burW, gy);
      ctx.stroke();
    }

    // Burette nozzle & stopcock
    ctx.beginPath();
    ctx.moveTo(burX + 6, burTop + burH);
    ctx.lineTo(cx, tipY);
    ctx.lineTo(burX + burW - 6, burTop + burH);
    ctx.stroke();

    ctx.fillStyle = state.autoDrip ? '#22c55e' : '#38bdf8';
    ctx.beginPath();
    ctx.roundRect(cx - 16, burTop + burH + 4, 32, 8, 4);
    ctx.fill();

    // --- Erlenmeyer Flask ---
    const flaskBottom = appH - 30;
    const flaskTop = tipY + 26;
    const flaskH = Math.max(90, flaskBottom - flaskTop);
    const neckW = 36;
    const baseW = Math.min(144, appW * 0.44);

    // Animated drops falling into flask
    ctx.fillStyle = 'rgba(186, 230, 253, 0.9)';
    state.drops.forEach(function (d) {
      d.y += dt * 260;
      const absY = tipY + d.y;
      if (absY < flaskBottom - 26) {
        ctx.beginPath();
        ctx.arc(cx, absY, 3.5, 0, Math.PI * 2);
        ctx.fill();
      } else {
        d.active = false;
      }
    });
    state.drops = state.drops.filter(function (d) { return d.active; });

    // Clip to flask interior for solution fill
    ctx.save();
    ctx.beginPath();
    ctx.moveTo(cx - neckW / 2, flaskTop);
    ctx.lineTo(cx - neckW / 2, flaskTop + flaskH * 0.25);
    ctx.lineTo(cx - baseW / 2, flaskBottom - 10);
    ctx.quadraticCurveTo(cx - baseW / 2, flaskBottom, cx - baseW / 2 + 12, flaskBottom);
    ctx.lineTo(cx + baseW / 2 - 12, flaskBottom);
    ctx.quadraticCurveTo(cx + baseW / 2, flaskBottom, cx + baseW / 2, flaskBottom - 10);
    ctx.lineTo(cx + neckW / 2, flaskTop + flaskH * 0.25);
    ctx.lineTo(cx + neckW / 2, flaskTop);
    ctx.closePath();
    ctx.clip();

    const solRatio = Math.min(0.72, 0.28 + (state.volumeAdded / 50) * 0.42);
    const solTop = flaskBottom - flaskH * solRatio;
    ctx.fillStyle = indicatorRgba(ph);
    ctx.beginPath();
    ctx.moveTo(cx - baseW, flaskBottom + 5);
    ctx.lineTo(cx - baseW, solTop);
    for (let x = -baseW / 2; x <= baseW / 2; x += 8) {
      const wave = Math.sin(x * 0.08 + state.swirlPhase) * state.swirlAmp;
      ctx.lineTo(cx + x, solTop + wave);
    }
    ctx.lineTo(cx + baseW, flaskBottom + 5);
    ctx.closePath();
    ctx.fill();
    ctx.restore();

    // Flask glass outline
    ctx.strokeStyle = '#e2e8f0';
    ctx.lineWidth = 2.5;
    ctx.beginPath();
    ctx.moveTo(cx - neckW / 2 - 4, flaskTop);
    ctx.lineTo(cx - neckW / 2, flaskTop + 4);
    ctx.lineTo(cx - neckW / 2, flaskTop + flaskH * 0.25);
    ctx.lineTo(cx - baseW / 2, flaskBottom - 10);
    ctx.quadraticCurveTo(cx - baseW / 2, flaskBottom, cx - baseW / 2 + 12, flaskBottom);
    ctx.lineTo(cx + baseW / 2 - 12, flaskBottom);
    ctx.quadraticCurveTo(cx + baseW / 2, flaskBottom, cx + baseW / 2, flaskBottom - 10);
    ctx.lineTo(cx + neckW / 2, flaskTop + flaskH * 0.25);
    ctx.lineTo(cx + neckW / 2, flaskTop + 4);
    ctx.lineTo(cx + neckW / 2 + 4, flaskTop);
    ctx.stroke();
    ctx.restore();

    // --- Live Titration Curve (pH vs Volume Added) ---
    const graphX = split ? appW + 6 : 14;
    const graphY = split ? 16 : appH + 4;
    const graphW = split ? width - appW - 22 : width - 28;
    const graphH = split ? height - 32 : height - appH - 18;

    ctx.save();
    ctx.fillStyle = 'rgba(15, 23, 42, 0.85)';
    ctx.strokeStyle = '#334155';
    ctx.lineWidth = 1.5;
    ctx.beginPath();
    ctx.roundRect(graphX, graphY, graphW, graphH, 12);
    ctx.fill();
    ctx.stroke();

    const pL = 40, pR = 16, pT = 30, pB = 34;
    const px = graphX + pL;
    const py = graphY + pT;
    const pw = Math.max(40, graphW - pL - pR);
    const phH = Math.max(40, graphH - pT - pB);

    ctx.fillStyle = '#f8fafc';
    ctx.font = 'bold 13px sans-serif';
    ctx.fillText('Live Titration Curve (pH vs mL)', graphX + 12, graphY + 20);

    // Grid
    ctx.strokeStyle = 'rgba(148, 163, 184, 0.16)';
    ctx.lineWidth = 1;
    [0, 3.5, 7, 10.5, 14].forEach(function (phTick) {
      const y = py + phH - (phTick / 14) * phH;
      ctx.beginPath();
      ctx.moveTo(px, y);
      ctx.lineTo(px + pw, y);
      ctx.stroke();
      ctx.fillStyle = '#94a3b8';
      ctx.font = '10px sans-serif';
      ctx.textAlign = 'right';
      ctx.fillText(String(Math.round(phTick)), px - 5, y + 3);
    });
    [0, 10, 20, 30, 40, 50].forEach(function (vTick) {
      const x = px + (vTick / 50) * pw;
      ctx.beginPath();
      ctx.moveTo(x, py);
      ctx.lineTo(x, py + phH);
      ctx.stroke();
      ctx.fillStyle = '#94a3b8';
      ctx.font = '10px sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText(String(vTick), x, py + phH + 14);
    });

    // Equivalence line at pH 7
    const y7 = py + phH - (7 / 14) * phH;
    ctx.strokeStyle = 'rgba(74, 222, 128, 0.35)';
    ctx.setLineDash([4, 4]);
    ctx.beginPath();
    ctx.moveTo(px, y7);
    ctx.lineTo(px + pw, y7);
    ctx.stroke();
    ctx.setLineDash([]);

    // Full theoretical curve up to current volume (bright) and preview (dim)
    ctx.strokeStyle = 'rgba(148, 163, 184, 0.25)';
    ctx.lineWidth = 1.8;
    ctx.beginPath();
    for (let v = 0; v <= 50; v += 0.5) {
      const x = px + (v / 50) * pw;
      const y = py + phH - (computePh(v) / 14) * phH;
      if (v === 0) ctx.moveTo(x, y); else ctx.lineTo(x, y);
    }
    ctx.stroke();

    ctx.strokeStyle = '#38bdf8';
    ctx.lineWidth = 3;
    ctx.beginPath();
    for (let v = 0; v <= state.volumeAdded; v += 0.25) {
      const x = px + (v / 50) * pw;
      const y = py + phH - (computePh(v) / 14) * phH;
      if (v === 0) ctx.moveTo(x, y); else ctx.lineTo(x, y);
    }
    const curX = px + (state.volumeAdded / 50) * pw;
    const curY = py + phH - (ph / 14) * phH;
    ctx.lineTo(curX, curY);
    ctx.stroke();

    ctx.fillStyle = '#4ade80';
    ctx.beginPath();
    ctx.arc(curX, curY, 6, 0, Math.PI * 2);
    ctx.fill();
    ctx.strokeStyle = '#ffffff';
    ctx.lineWidth = 2;
    ctx.stroke();

    ctx.fillStyle = '#94a3b8';
    ctx.font = '11px sans-serif';
    ctx.textAlign = 'center';
    ctx.fillText('NaOH Added (mL)', px + pw / 2, graphY + graphH - 6);
    ctx.restore();
  }

  let dripTimer = 0;
  let lastTs = performance.now();
  function frame(now) {
    const dt = Math.min(0.05, (now - lastTs) / 1000);
    lastTs = now;
    if (state.autoDrip && !window.VirtualLab.isPaused()) {
      dripTimer += dt;
      if (dripTimer >= 0.28) {
        dripTimer = 0;
        if (state.volumeAdded < 50) {
          addVolume(0.2);
        } else {
          state.autoDrip = false;
          syncUi(false);
        }
      }
    }
    drawScene(dt);
    requestAnimationFrame(frame);
  }

  sliderVol.addEventListener('input', function () {
    state.volumeAdded = parseFloat(sliderVol.value);
    state.swirlAmp = 3.5;
    syncUi(true);
  });
  sliderAcid.addEventListener('input', function () {
    state.acidConc = parseFloat(sliderAcid.value);
    syncUi(true);
  });
  sliderBase.addEventListener('input', function () {
    state.baseConc = parseFloat(sliderBase.value);
    syncUi(true);
  });

  document.getElementById('btn-drop').addEventListener('click', function () { addVolume(0.1); });
  document.getElementById('btn-step1').addEventListener('click', function () { addVolume(1.0); });
  btnDrip.addEventListener('click', function () {
    state.autoDrip = !state.autoDrip;
    syncUi(false);
  });

  document.querySelectorAll('#indicator-btns [data-ind]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      state.indicator = btn.getAttribute('data-ind');
      syncUi(true);
    });
  });

  window.VirtualLab.init({
    labId: 'titration',
    title: 'Acid-Base Titration',
    version: '1.0',
    onVariableChange: function (key, value) {
      if (key === 'volumeAdded') {
        const n = Number(value);
        if (!isNaN(n)) state.volumeAdded = Math.max(0, Math.min(50, n));
      } else if (key === 'acidConc') {
        const n = Number(value);
        if (!isNaN(n)) state.acidConc = Math.max(0.05, Math.min(0.30, n));
      } else if (key === 'baseConc') {
        const n = Number(value);
        if (!isNaN(n)) state.baseConc = Math.max(0.05, Math.min(0.30, n));
      } else if (key === 'indicator') {
        state.indicator = String(value);
      }
      syncUi(true);
    },
    onReset: function () {
      state.acidConc = 0.10;
      state.baseConc = 0.10;
      state.volumeAdded = 0.0;
      state.indicator = 'Phenolphthalein';
      state.autoDrip = false;
      state.drops = [];
      syncUi(true);
    },
    getSnapshot: function () {
      const ph = computePh(state.volumeAdded);
      const st = solutionStateLabel(ph);
      return {
        variables: {
          acidConc: state.acidConc.toFixed(2),
          baseConc: state.baseConc.toFixed(2),
          volumeAdded: state.volumeAdded.toFixed(1),
          indicator: state.indicator
        },
        measurements: {
          pH: ph.toFixed(2),
          state: st
        },
        summary: state.volumeAdded.toFixed(1) + ' mL NaOH -> pH ' + ph.toFixed(2) + ' (' + st + ')'
      };
    }
  });

  syncUi(false);
  requestAnimationFrame(frame);
})();
