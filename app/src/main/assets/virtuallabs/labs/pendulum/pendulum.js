(function () {
  'use strict';

  const state = {
    length: 1.0,
    mass: 1.0,
    angleDeg: 20,
    gravity: 9.81,
    theta: (20 * Math.PI) / 180,
    omega: 0,
    running: true,
    dragging: false,
    simTime: 0,
    lastPositiveCrossing: null,
    measuredPeriod: null,
    trail: [],
    waveHistory: []
  };

  const canvas = document.getElementById('pendulum-canvas');
  const sliderL = document.getElementById('slider-length');
  const sliderM = document.getElementById('slider-mass');
  const sliderA = document.getElementById('slider-angle');
  const sliderG = document.getElementById('slider-gravity');
  const valL = document.getElementById('val-length');
  const valM = document.getElementById('val-mass');
  const valA = document.getElementById('val-angle');
  const valG = document.getElementById('val-gravity');
  const readoutT = document.getElementById('readout-period');
  const readoutMeas = document.getElementById('readout-measured');
  const readoutAng = document.getElementById('readout-angle');
  const btnPlayPause = document.getElementById('btn-play-pause');
  const btnRelease = document.getElementById('btn-release');

  function theoreticalPeriod() {
    // Include small-angle formula + 2nd order correction notice if needed; primary textbook T = 2*pi*sqrt(L/g)
    return 2 * Math.PI * Math.sqrt(state.length / state.gravity);
  }

  function releaseFromAngle() {
    state.theta = (state.angleDeg * Math.PI) / 180;
    state.omega = 0;
    state.lastPositiveCrossing = null;
    state.measuredPeriod = null;
    state.trail = [];
    state.waveHistory = [];
    state.running = true;
    btnPlayPause.textContent = 'Pause';
  }

  function syncUi(notify) {
    const T = theoreticalPeriod();
    sliderL.value = state.length.toFixed(2);
    sliderM.value = state.mass.toFixed(1);
    sliderA.value = String(Math.round(state.angleDeg));
    sliderG.value = state.gravity.toFixed(2);

    valL.textContent = state.length.toFixed(2) + ' m';
    valM.textContent = state.mass.toFixed(1) + ' kg';
    valA.textContent = Math.round(state.angleDeg) + '°';
    valG.textContent = state.gravity.toFixed(2) + ' m/s²';

    readoutT.textContent = T.toFixed(2) + ' s';
    readoutMeas.textContent = state.measuredPeriod ? state.measuredPeriod.toFixed(2) + ' s' : T.toFixed(2) + ' s';
    readoutAng.textContent = ((state.theta * 180) / Math.PI).toFixed(1) + '°';

    document.querySelectorAll('[data-g]').forEach(function (b) {
      const gVal = parseFloat(b.getAttribute('data-g'));
      b.classList.toggle('active', Math.abs(gVal - state.gravity) < 0.05);
    });

    if (notify) {
      window.VirtualLab.updateState(
        {
          length: state.length.toFixed(2),
          mass: state.mass.toFixed(1),
          angle: String(Math.round(state.angleDeg)),
          gravity: state.gravity.toFixed(2)
        },
        {
          period: T.toFixed(2)
        }
      );
    }
  }

  function stepPhysics(dt) {
    if (!state.running || state.dragging || window.VirtualLab.isPaused()) return;
    // Sub-step RK4 for clean energy conservation
    const subSteps = 4;
    const h = dt / subSteps;
    const gOverL = state.gravity / state.length;
    for (let i = 0; i < subSteps; i++) {
      const prevTheta = state.theta;
      const k1t = state.omega;
      const k1w = -gOverL * Math.sin(state.theta);
      const k2t = state.omega + 0.5 * h * k1w;
      const k2w = -gOverL * Math.sin(state.theta + 0.5 * h * k1t);
      const k3t = state.omega + 0.5 * h * k2w;
      const k3w = -gOverL * Math.sin(state.theta + 0.5 * h * k2t);
      const k4t = state.omega + h * k3w;
      const k4w = -gOverL * Math.sin(state.theta + h * k3t);

      state.theta += (h / 6) * (k1t + 2 * k2t + 2 * k3t + k4t);
      state.omega += (h / 6) * (k1w + 2 * k2w + 2 * k3w + k4w);
      state.simTime += h;

      if (prevTheta < 0 && state.theta >= 0 && state.omega > 0) {
        if (state.lastPositiveCrossing !== null) {
          const p = state.simTime - state.lastPositiveCrossing;
          if (p > 0.2 && p < 15) state.measuredPeriod = p;
        }
        state.lastPositiveCrossing = state.simTime;
      }
    }
    state.waveHistory.push((state.theta * 180) / Math.PI);
    if (state.waveHistory.length > 180) state.waveHistory.shift();
  }

  function getGeometry(width, height) {
    const pivotX = width * 0.5;
    const pivotY = 44;
    const maxRopePx = Math.max(110, height - 150);
    const ropePx = (state.length / 2.5) * maxRopePx;
    const bobX = pivotX + ropePx * Math.sin(state.theta);
    const bobY = pivotY + ropePx * Math.cos(state.theta);
    const bobRadius = 14 + Math.sqrt(state.mass) * 9;
    return { pivotX, pivotY, ropePx, bobX, bobY, bobRadius };
  }

  function drawScene() {
    const { ctx, width, height } = window.VirtualLab.setupHiDpiCanvas(canvas);
    ctx.clearRect(0, 0, width, height);

    const g = getGeometry(width, height);
    state.trail.push({ x: g.bobX, y: g.bobY });
    if (state.trail.length > 28) state.trail.shift();

    // Subtle vertical equilibrium axis + protractor arc
    ctx.save();
    ctx.strokeStyle = 'rgba(148, 163, 184, 0.22)';
    ctx.setLineDash([5, 5]);
    ctx.lineWidth = 1.5;
    ctx.beginPath();
    ctx.moveTo(g.pivotX, g.pivotY);
    ctx.lineTo(g.pivotX, g.pivotY + g.ropePx + 30);
    ctx.stroke();
    ctx.setLineDash([]);

    // Protractor arc around pivot
    const arcR = Math.min(72, g.ropePx * 0.65);
    ctx.strokeStyle = 'rgba(56, 189, 248, 0.28)';
    ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.arc(g.pivotX, g.pivotY, arcR, Math.PI / 2 - Math.PI / 4, Math.PI / 2 + Math.PI / 4);
    ctx.stroke();

    // Filled angle sector
    ctx.fillStyle = 'rgba(56, 189, 248, 0.14)';
    ctx.beginPath();
    ctx.moveTo(g.pivotX, g.pivotY);
    const aStart = Math.PI / 2;
    const aEnd = Math.PI / 2 - state.theta;
    ctx.arc(g.pivotX, g.pivotY, arcR, Math.min(aStart, aEnd), Math.max(aStart, aEnd));
    ctx.closePath();
    ctx.fill();

    // Support beam
    ctx.fillStyle = '#334155';
    ctx.fillRect(g.pivotX - 90, g.pivotY - 12, 180, 12);
    ctx.fillStyle = '#94a3b8';
    ctx.beginPath();
    ctx.arc(g.pivotX, g.pivotY, 6, 0, Math.PI * 2);
    ctx.fill();

    // Motion trail
    for (let i = 1; i < state.trail.length; i++) {
      const alpha = (i / state.trail.length) * 0.35;
      ctx.strokeStyle = 'rgba(56, 189, 248, ' + alpha.toFixed(2) + ')';
      ctx.lineWidth = 3;
      ctx.beginPath();
      ctx.moveTo(state.trail[i - 1].x, state.trail[i - 1].y);
      ctx.lineTo(state.trail[i].x, state.trail[i].y);
      ctx.stroke();
    }

    // String
    ctx.strokeStyle = '#e2e8f0';
    ctx.lineWidth = window.VirtualLab.isTeacherMode() ? 3.5 : 2.5;
    ctx.beginPath();
    ctx.moveTo(g.pivotX, g.pivotY);
    ctx.lineTo(g.bobX, g.bobY);
    ctx.stroke();

    // Length label on string
    const midStrX = (g.pivotX + g.bobX) / 2 + 14;
    const midStrY = (g.pivotY + g.bobY) / 2;
    ctx.fillStyle = '#cbd5e1';
    ctx.font = 'bold 12px sans-serif';
    ctx.fillText('L=' + state.length.toFixed(2) + 'm', midStrX, midStrY);

    // Metallic Bob
    const bobGrad = ctx.createRadialGradient(
      g.bobX - g.bobRadius * 0.32,
      g.bobY - g.bobRadius * 0.32,
      2,
      g.bobX,
      g.bobY,
      g.bobRadius
    );
    bobGrad.addColorStop(0, '#bae6fd');
    bobGrad.addColorStop(0.45, '#0284c7');
    bobGrad.addColorStop(1, '#1e3a8a');
    ctx.fillStyle = bobGrad;
    ctx.beginPath();
    ctx.arc(g.bobX, g.bobY, g.bobRadius, 0, Math.PI * 2);
    ctx.fill();
    ctx.strokeStyle = '#7dd3fc';
    ctx.lineWidth = 2;
    ctx.stroke();

    ctx.fillStyle = '#ffffff';
    ctx.font = 'bold 11px sans-serif';
    ctx.textAlign = 'center';
    ctx.fillText(state.mass.toFixed(1) + ' kg', g.bobX, g.bobY + 4);

    // Live Angle-Time Waveform strip at bottom
    const stripH = 54;
    const stripY = height - stripH - 12;
    const stripX = 16;
    const stripW = width - 32;
    ctx.fillStyle = 'rgba(15, 23, 42, 0.78)';
    ctx.strokeStyle = 'rgba(148, 163, 184, 0.24)';
    ctx.lineWidth = 1;
    ctx.beginPath();
    ctx.roundRect(stripX, stripY, stripW, stripH, 10);
    ctx.fill();
    ctx.stroke();

    ctx.strokeStyle = 'rgba(148, 163, 184, 0.25)';
    ctx.beginPath();
    ctx.moveTo(stripX, stripY + stripH / 2);
    ctx.lineTo(stripX + stripW, stripY + stripH / 2);
    ctx.stroke();

    if (state.waveHistory.length > 1) {
      ctx.strokeStyle = '#38bdf8';
      ctx.lineWidth = 2;
      ctx.beginPath();
      state.waveHistory.forEach(function (deg, idx) {
        const wx = stripX + 10 + ((stripW - 20) * idx) / 180;
        const wy = stripY + stripH / 2 - (deg / 50) * (stripH * 0.42);
        if (idx === 0) ctx.moveTo(wx, wy); else ctx.lineTo(wx, wy);
      });
      ctx.stroke();
    }

    ctx.fillStyle = '#94a3b8';
    ctx.font = '10px sans-serif';
    ctx.textAlign = 'left';
    ctx.fillText('θ(t) live waveform', stripX + 10, stripY + 14);
    ctx.restore();
  }

  // Interactive drag of bob
  canvas.addEventListener('pointerdown', function (e) {
    const rect = canvas.getBoundingClientRect();
    const px = e.clientX - rect.left;
    const py = e.clientY - rect.top;
    const g = getGeometry(rect.width, rect.height);
    const dist = Math.hypot(px - g.bobX, py - g.bobY);
    if (dist <= g.bobRadius + 28) {
      state.dragging = true;
      canvas.setPointerCapture(e.pointerId);
    }
  });

  canvas.addEventListener('pointermove', function (e) {
    if (!state.dragging) return;
    const rect = canvas.getBoundingClientRect();
    const px = e.clientX - rect.left;
    const py = e.clientY - rect.top;
    const g = getGeometry(rect.width, rect.height);
    const ang = Math.atan2(px - g.pivotX, Math.max(20, py - g.pivotY));
    const maxRad = (45 * Math.PI) / 180;
    state.theta = Math.max(-maxRad, Math.min(maxRad, ang));
    state.angleDeg = Math.max(5, Math.min(45, Math.round(Math.abs((state.theta * 180) / Math.PI))));
    state.omega = 0;
    syncUi(false);
  });

  function endDrag() {
    if (state.dragging) {
      state.dragging = false;
      state.lastPositiveCrossing = null;
      state.measuredPeriod = null;
      syncUi(true);
    }
  }
  canvas.addEventListener('pointerup', endDrag);
  canvas.addEventListener('pointercancel', endDrag);

  sliderL.addEventListener('input', function () {
    state.length = parseFloat(sliderL.value);
    state.lastPositiveCrossing = null;
    state.measuredPeriod = null;
    syncUi(true);
  });
  sliderM.addEventListener('input', function () {
    state.mass = parseFloat(sliderM.value);
    syncUi(true);
  });
  sliderA.addEventListener('input', function () {
    state.angleDeg = parseFloat(sliderA.value);
    releaseFromAngle();
    syncUi(true);
  });
  sliderG.addEventListener('input', function () {
    state.gravity = parseFloat(sliderG.value);
    state.lastPositiveCrossing = null;
    state.measuredPeriod = null;
    syncUi(true);
  });

  document.querySelectorAll('[data-g]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      state.gravity = parseFloat(btn.getAttribute('data-g'));
      state.lastPositiveCrossing = null;
      state.measuredPeriod = null;
      syncUi(true);
    });
  });

  btnPlayPause.addEventListener('click', function () {
    state.running = !state.running;
    btnPlayPause.textContent = state.running ? 'Pause' : 'Play';
  });

  btnRelease.addEventListener('click', function () {
    releaseFromAngle();
    syncUi(true);
  });

  let lastTs = performance.now();
  function frame(now) {
    const dt = Math.min(0.04, (now - lastTs) / 1000);
    lastTs = now;
    stepPhysics(dt);
    drawScene();
    readoutAng.textContent = ((state.theta * 180) / Math.PI).toFixed(1) + '°';
    if (state.measuredPeriod) {
      readoutMeas.textContent = state.measuredPeriod.toFixed(2) + ' s';
    }
    requestAnimationFrame(frame);
  }

  window.VirtualLab.init({
    labId: 'pendulum',
    title: 'Simple Pendulum',
    version: '1.0',
    onVariableChange: function (key, value) {
      const n = Number(value);
      if (isNaN(n)) return;
      if (key === 'length') state.length = Math.max(0.2, Math.min(2.5, n));
      else if (key === 'mass') state.mass = Math.max(0.2, Math.min(5.0, n));
      else if (key === 'angle') {
        state.angleDeg = Math.max(5, Math.min(45, n));
        releaseFromAngle();
      } else if (key === 'gravity') state.gravity = Math.max(1.6, Math.min(25.0, n));
      syncUi(true);
    },
    onReset: function () {
      state.length = 1.0;
      state.mass = 1.0;
      state.angleDeg = 20;
      state.gravity = 9.81;
      releaseFromAngle();
      syncUi(true);
    },
    getSnapshot: function () {
      const T = theoreticalPeriod();
      return {
        variables: {
          length: state.length.toFixed(2),
          mass: state.mass.toFixed(1),
          angle: String(Math.round(state.angleDeg)),
          gravity: state.gravity.toFixed(2)
        },
        measurements: {
          period: (state.measuredPeriod || T).toFixed(2)
        },
        summary: 'L=' + state.length.toFixed(2) + 'm, m=' + state.mass.toFixed(1) + 'kg, T=' + T.toFixed(2) + 's'
      };
    }
  });

  syncUi(false);
  requestAnimationFrame(frame);
})();
