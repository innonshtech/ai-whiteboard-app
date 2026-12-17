(function () {
  'use strict';

  const state = {
    voltage: 6.0,
    resistance: 100,
    chargePhase: 0,
    plottedPoints: []
  };

  const canvas = document.getElementById('ohms-canvas');
  const sliderV = document.getElementById('slider-voltage');
  const sliderR = document.getElementById('slider-resistance');
  const valV = document.getElementById('val-voltage');
  const valR = document.getElementById('val-resistance');
  const valRatio = document.getElementById('val-ratio');
  const readoutI = document.getElementById('readout-current');
  const readoutP = document.getElementById('readout-power');

  function calc() {
    const I_amps = state.voltage / state.resistance;
    const I_ma = I_amps * 1000;
    const P_watts = state.voltage * I_amps;
    const P_mw = P_watts * 1000;
    return { I_amps, I_ma, P_watts, P_mw };
  }

  function syncUi(notify) {
    const { I_amps, I_ma, P_watts, P_mw } = calc();
    sliderV.value = String(state.voltage);
    sliderR.value = String(state.resistance);
    valV.textContent = state.voltage.toFixed(1) + ' V';
    valR.textContent = state.resistance + ' Ω';
    valRatio.textContent = I_amps.toFixed(3) + ' A';
    readoutI.textContent = I_ma >= 1000 ? I_amps.toFixed(2) + ' A' : I_ma.toFixed(1) + ' mA';
    readoutP.textContent = P_mw >= 1000 ? P_watts.toFixed(2) + ' W' : P_mw.toFixed(0) + ' mW';

    if (notify) {
      window.VirtualLab.updateState(
        { voltage: state.voltage.toFixed(1), resistance: String(state.resistance) },
        { currentMa: I_ma.toFixed(1), powerMw: P_mw.toFixed(1) }
      );
    }
  }

  function resistorBandColors(ohms) {
    const digits = [
      '#0f172a', '#78350f', '#dc2626', '#ea580c', '#eab308',
      '#16a34a', '#2563eb', '#9333ea', '#64748b', '#f8fafc'
    ];
    const mult = ['#d97706', '#0f172a', '#78350f', '#dc2626', '#ea580c'];
    let v = Math.max(10, Math.round(ohms));
    let exp = 0;
    while (v >= 100 && exp < 4) {
      v = Math.round(v / 10);
      exp++;
    }
    const d1 = Math.floor(v / 10) % 10;
    const d2 = v % 10;
    return [digits[d1], digits[d2], mult[Math.min(exp, mult.length - 1)], '#fbbf24'];
  }

  function drawCircuitAndGraph(dt) {
    const { ctx, width, height } = window.VirtualLab.setupHiDpiCanvas(canvas);
    ctx.clearRect(0, 0, width, height);

    const { I_amps, I_ma, P_watts } = calc();
    if (!window.VirtualLab.isPaused()) {
      const speed = Math.min(3.5, I_amps * 4.5);
      state.chargePhase = (state.chargePhase + dt * speed) % 1;
    }

    const split = width > 560;
    const circuitW = split ? width * 0.56 : width;
    const circuitH = split ? height : height * 0.54;
    const graphX = split ? circuitW + 8 : 16;
    const graphY = split ? 18 : circuitH + 8;
    const graphW = split ? width - circuitW - 24 : width - 32;
    const graphH = split ? height - 36 : height - circuitH - 22;

    // --- Circuit Loop ---
    const padX = Math.max(36, circuitW * 0.12);
    const padY = Math.max(38, circuitH * 0.16);
    const left = padX;
    const right = circuitW - padX;
    const top = padY;
    const bottom = circuitH - padY;
    const midX = (left + right) / 2;
    const midY = (top + bottom) / 2;

    // Wire loop
    ctx.save();
    ctx.strokeStyle = state.voltage > 0 ? '#38bdf8' : '#475569';
    ctx.lineWidth = window.VirtualLab.isTeacherMode() ? 5 : 4;
    ctx.lineJoin = 'round';
    ctx.beginPath();
    ctx.roundRect(left, top, right - left, bottom - top, 14);
    ctx.stroke();

    // Animated charge carrier dots around perimeter
    if (state.voltage > 0.05) {
      const w = right - left;
      const h = bottom - top;
      const perim = 2 * (w + h);
      const count = 18;
      ctx.fillStyle = '#fef08a';
      for (let i = 0; i < count; i++) {
        const d = ((i / count + state.chargePhase) % 1) * perim;
        let px = left, py = top;
        if (d < w) {
          px = left + d; py = top;
        } else if (d < w + h) {
          px = right; py = top + (d - w);
        } else if (d < 2 * w + h) {
          px = right - (d - w - h); py = bottom;
        } else {
          px = left; py = bottom - (d - 2 * w - h);
        }
        ctx.beginPath();
        ctx.arc(px, py, window.VirtualLab.isTeacherMode() ? 4.5 : 3.5, 0, Math.PI * 2);
        ctx.fill();
      }
    }

    // Battery pack on left branch
    ctx.fillStyle = '#0f172a';
    ctx.fillRect(left - 24, midY - 36, 48, 72);
    ctx.strokeStyle = '#64748b';
    ctx.lineWidth = 2;
    ctx.strokeRect(left - 24, midY - 36, 48, 72);
    // Battery plates
    ctx.strokeStyle = '#f8fafc';
    ctx.lineWidth = 4;
    ctx.beginPath();
    ctx.moveTo(left - 14, midY - 12);
    ctx.lineTo(left + 14, midY - 12);
    ctx.stroke();
    ctx.strokeStyle = '#38bdf8';
    ctx.lineWidth = 2.5;
    ctx.beginPath();
    ctx.moveTo(left - 8, midY + 10);
    ctx.lineTo(left + 8, midY + 10);
    ctx.stroke();

    ctx.fillStyle = '#f8fafc';
    ctx.font = 'bold 12px sans-serif';
    ctx.textAlign = 'center';
    ctx.fillText(state.voltage.toFixed(1) + ' V', left, midY + 52);
    ctx.fillStyle = '#94a3b8';
    ctx.font = '11px sans-serif';
    ctx.fillText('DC Source', left, midY - 44);

    // Ammeter in top branch
    ctx.fillStyle = '#0f172a';
    ctx.beginPath();
    ctx.arc(midX, top, 24, 0, Math.PI * 2);
    ctx.fill();
    ctx.strokeStyle = '#38bdf8';
    ctx.lineWidth = 2.5;
    ctx.stroke();
    ctx.fillStyle = '#38bdf8';
    ctx.font = 'bold 15px sans-serif';
    ctx.fillText('A', midX, top + 5);
    ctx.fillStyle = '#cbd5e1';
    ctx.font = 'bold 12px sans-serif';
    ctx.fillText(I_ma.toFixed(1) + ' mA', midX, top - 30);

    // Resistor on bottom branch
    const resW = Math.min(130, (right - left) * 0.45);
    const resH = 30;
    const resX = midX - resW / 2;
    const resY = bottom - resH / 2;
    const heatAlpha = Math.min(0.65, P_watts / 5.0);
    if (heatAlpha > 0.03) {
      ctx.fillStyle = 'rgba(249, 115, 22, ' + heatAlpha.toFixed(2) + ')';
      ctx.beginPath();
      ctx.roundRect(resX - 10, resY - 10, resW + 20, resH + 20, 14);
      ctx.fill();
    }
    ctx.fillStyle = '#e7d5b8';
    ctx.strokeStyle = '#94a3b8';
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.roundRect(resX, resY, resW, resH, 10);
    ctx.fill();
    ctx.stroke();

    const bands = resistorBandColors(state.resistance);
    bands.forEach(function (col, idx) {
      const bx = resX + 18 + idx * (resW - 44) / 3;
      ctx.fillStyle = col;
      ctx.fillRect(bx, resY + 2, 8, resH - 4);
    });

    ctx.fillStyle = '#f8fafc';
    ctx.font = 'bold 12px sans-serif';
    ctx.fillText('R = ' + state.resistance + ' Ω', midX, bottom + 32);

    // Parallel Voltmeter across resistor
    const vmY = bottom - 68;
    ctx.strokeStyle = '#94a3b8';
    ctx.lineWidth = 1.8;
    ctx.setLineDash([4, 4]);
    ctx.beginPath();
    ctx.moveTo(resX - 18, bottom);
    ctx.lineTo(resX - 18, vmY);
    ctx.lineTo(resX + resW + 18, vmY);
    ctx.lineTo(resX + resW + 18, bottom);
    ctx.stroke();
    ctx.setLineDash([]);

    ctx.fillStyle = '#0f172a';
    ctx.beginPath();
    ctx.arc(midX, vmY, 20, 0, Math.PI * 2);
    ctx.fill();
    ctx.strokeStyle = '#fbbf24';
    ctx.lineWidth = 2.5;
    ctx.stroke();
    ctx.fillStyle = '#fbbf24';
    ctx.font = 'bold 14px sans-serif';
    ctx.fillText('V', midX, vmY + 5);
    ctx.restore();

    // --- V-I Graph ---
    ctx.save();
    ctx.fillStyle = 'rgba(15, 23, 42, 0.85)';
    ctx.strokeStyle = '#334155';
    ctx.lineWidth = 1.5;
    ctx.beginPath();
    ctx.roundRect(graphX, graphY, graphW, graphH, 12);
    ctx.fill();
    ctx.stroke();

    const gPadL = 48, gPadR = 18, gPadT = 32, gPadB = 38;
    const plotX = graphX + gPadL;
    const plotY = graphY + gPadT;
    const plotW = Math.max(40, graphW - gPadL - gPadR);
    const plotH = Math.max(40, graphH - gPadT - gPadB);

    ctx.fillStyle = '#f8fafc';
    ctx.font = 'bold 13px sans-serif';
    ctx.textAlign = 'left';
    ctx.fillText('V–I Characteristic Curve', graphX + 14, graphY + 20);

    // Grid lines (V: 0..24V on X, I: 0..500mA on Y)
    const maxV = 24;
    const maxMa = Math.max(250, Math.ceil((24 / state.resistance) * 1000 / 100) * 100);
    ctx.strokeStyle = 'rgba(148, 163, 184, 0.16)';
    ctx.lineWidth = 1;
    for (let i = 0; i <= 4; i++) {
      const gx = plotX + (plotW * i) / 4;
      const gy = plotY + plotH - (plotH * i) / 4;
      ctx.beginPath();
      ctx.moveTo(gx, plotY);
      ctx.lineTo(gx, plotY + plotH);
      ctx.stroke();
      ctx.beginPath();
      ctx.moveTo(plotX, gy);
      ctx.lineTo(plotX + plotW, gy);
      ctx.stroke();

      ctx.fillStyle = '#94a3b8';
      ctx.font = '10px sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText(String((maxV * i) / 4) + 'V', gx, plotY + plotH + 15);
      ctx.textAlign = 'right';
      ctx.fillText(String(Math.round((maxMa * i) / 4)), plotX - 6, gy + 3);
    }

    // Axes
    ctx.strokeStyle = '#64748b';
    ctx.lineWidth = 1.5;
    ctx.beginPath();
    ctx.moveTo(plotX, plotY);
    ctx.lineTo(plotX, plotY + plotH);
    ctx.lineTo(plotX + plotW, plotY + plotH);
    ctx.stroke();

    ctx.fillStyle = '#94a3b8';
    ctx.font = '11px sans-serif';
    ctx.textAlign = 'center';
    ctx.fillText('Voltage (V)', plotX + plotW / 2, graphY + graphH - 6);

    // Theoretical line for current R
    const lineEndMa = (maxV / state.resistance) * 1000;
    const clampedEndV = lineEndMa > maxMa ? (maxMa / 1000) * state.resistance : maxV;
    const clampedEndMa = Math.min(maxMa, lineEndMa);
    const lx2 = plotX + (clampedEndV / maxV) * plotW;
    const ly2 = plotY + plotH - (clampedEndMa / maxMa) * plotH;
    ctx.strokeStyle = 'rgba(56, 189, 248, 0.55)';
    ctx.lineWidth = 2;
    ctx.setLineDash([5, 4]);
    ctx.beginPath();
    ctx.moveTo(plotX, plotY + plotH);
    ctx.lineTo(lx2, ly2);
    ctx.stroke();
    ctx.setLineDash([]);

    // Plotted recorded points
    state.plottedPoints.forEach(function (pt) {
      const px = plotX + (Math.min(maxV, pt.v) / maxV) * plotW;
      const py = plotY + plotH - (Math.min(maxMa, pt.ma) / maxMa) * plotH;
      ctx.fillStyle = '#22c55e';
      ctx.beginPath();
      ctx.arc(px, py, 5, 0, Math.PI * 2);
      ctx.fill();
    });

    // Live operating point
    const curX = plotX + (state.voltage / maxV) * plotW;
    const curY = plotY + plotH - (Math.min(maxMa, I_ma) / maxMa) * plotH;
    ctx.fillStyle = '#38bdf8';
    ctx.beginPath();
    ctx.arc(curX, curY, 6.5, 0, Math.PI * 2);
    ctx.fill();
    ctx.strokeStyle = '#ffffff';
    ctx.lineWidth = 2;
    ctx.stroke();
    ctx.restore();
  }

  let lastTs = performance.now();
  function frame(now) {
    const dt = Math.min(0.05, (now - lastTs) / 1000);
    lastTs = now;
    drawCircuitAndGraph(dt);
    requestAnimationFrame(frame);
  }

  sliderV.addEventListener('input', function () {
    state.voltage = parseFloat(sliderV.value);
    syncUi(true);
  });

  sliderR.addEventListener('input', function () {
    state.resistance = parseInt(sliderR.value, 10);
    syncUi(true);
  });

  document.querySelectorAll('[data-preset-v]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      state.voltage = parseFloat(btn.getAttribute('data-preset-v'));
      syncUi(true);
    });
  });

  document.querySelectorAll('[data-preset-r]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      state.resistance = parseInt(btn.getAttribute('data-preset-r'), 10);
      syncUi(true);
    });
  });

  document.getElementById('btn-clear-points').addEventListener('click', function () {
    state.plottedPoints = [];
  });

  window.VirtualLab.init({
    labId: 'ohms_law',
    title: "Ohm's Law Circuit",
    version: '1.0',
    onVariableChange: function (key, value) {
      if (key === 'voltage') {
        const v = Number(value);
        if (!isNaN(v)) state.voltage = Math.max(0, Math.min(24, v));
      } else if (key === 'resistance') {
        const r = Number(value);
        if (!isNaN(r)) state.resistance = Math.max(10, Math.min(1000, Math.round(r)));
      }
      syncUi(true);
    },
    onReset: function () {
      state.voltage = 6.0;
      state.resistance = 100;
      state.plottedPoints = [];
      syncUi(true);
    },
    getSnapshot: function () {
      const { I_ma, P_mw } = calc();
      state.plottedPoints.push({ v: state.voltage, ma: I_ma });
      return {
        variables: {
          voltage: state.voltage.toFixed(1),
          resistance: String(state.resistance)
        },
        measurements: {
          currentMa: I_ma.toFixed(1),
          powerMw: P_mw.toFixed(1)
        },
        summary: state.voltage.toFixed(1) + ' V across ' + state.resistance + ' Ω = ' + I_ma.toFixed(1) + ' mA'
      };
    }
  });

  syncUi(false);
  requestAnimationFrame(frame);
})();
