(function () {
  'use strict';

  const OPTIMAL_FOCUS = { '40x': 52, '100x': 64, '400x': 78 };
  const MAG_SCALE = { '40x': 0.58, '100x': 1.0, '400x': 2.05 };

  const STAINS = {
    Unstained: {
      bg: '#e5e7eb',
      cyto: 'rgba(229, 231, 235, 0.4)',
      wall: '#64748b',
      vacuole: 'rgba(248, 250, 252, 0.55)',
      nucleus: 'rgba(148, 163, 184, 0.48)',
      nucleolus: 'rgba(100, 116, 139, 0.55)',
      nucleusContrast: 0.35
    },
    Iodine: {
      bg: '#fef3c7',
      cyto: 'rgba(253, 230, 138, 0.55)',
      wall: '#92400e',
      vacuole: 'rgba(254, 249, 195, 0.65)',
      nucleus: 'rgba(180, 83, 9, 0.88)',
      nucleolus: '#451a03',
      nucleusContrast: 0.92
    },
    'Methylene Blue': {
      bg: '#dbeafe',
      cyto: 'rgba(191, 219, 254, 0.45)',
      wall: '#1e40af',
      vacuole: 'rgba(239, 246, 255, 0.65)',
      nucleus: 'rgba(29, 78, 216, 0.92)',
      nucleolus: '#172554',
      nucleusContrast: 0.96
    },
    Safranin: {
      bg: '#fce7f3',
      cyto: 'rgba(251, 207, 232, 0.45)',
      wall: '#9d174d',
      vacuole: 'rgba(253, 242, 248, 0.65)',
      nucleus: 'rgba(190, 24, 93, 0.9)',
      nucleolus: '#500724',
      nucleusContrast: 0.94
    }
  };

  const state = {
    magnification: '100x',
    stain: 'Unstained',
    focus: 55,
    brightness: 80,
    showLabels: true,
    panX: 0,
    panY: 0,
    dragging: false,
    lastPointer: { x: 0, y: 0 }
  };

  const canvas = document.getElementById('microscope-canvas');
  const sliderFocus = document.getElementById('slider-focus');
  const sliderBright = document.getElementById('slider-bright');
  const valFocus = document.getElementById('val-focus');
  const valBright = document.getElementById('val-bright');
  const readoutMag = document.getElementById('readout-mag');
  const readoutClarity = document.getElementById('readout-clarity');
  const readoutStain = document.getElementById('readout-stain');
  const btnLabels = document.getElementById('btn-labels');

  function focusError() {
    const target = OPTIMAL_FOCUS[state.magnification] || 60;
    return Math.abs(state.focus - target);
  }

  function clarityPercent() {
    const err = focusError();
    return Math.max(8, Math.round(100 - err * 2.2));
  }

  function clarityLabel(pct) {
    if (pct >= 88) return 'Sharp (' + pct + '%)';
    if (pct >= 62) return 'Moderate (' + pct + '%)';
    return 'Blurry (' + pct + '%)';
  }

  function visibleStructuresSummary() {
    const pct = clarityPercent();
    if (pct < 45) return 'Out of focus — outlines only';
    if (state.stain === 'Unstained') {
      return state.magnification === '40x'
        ? 'Cell walls (low contrast)'
        : 'Cell walls, faint vacuoles';
    }
    if (state.magnification === '40x') return 'Epidermal tissue grid, stained nuclei';
    if (state.magnification === '100x') return 'Cell wall, cytoplasm, vacuole, nucleus';
    return 'Cell wall, cytoplasm, vacuole, nucleus & nucleolus';
  }

  function syncUi(notify) {
    const clarity = clarityPercent();
    sliderFocus.value = String(state.focus);
    sliderBright.value = String(state.brightness);
    valFocus.textContent = state.focus + '%';
    valBright.textContent = state.brightness + '%';
    readoutMag.textContent = state.magnification.replace('x', '×');
    readoutClarity.textContent = clarity + '%';
    readoutClarity.style.color = clarity >= 85 ? '#4ade80' : (clarity >= 60 ? '#fbbf24' : '#f87171');
    readoutStain.textContent = state.stain;
    btnLabels.textContent = 'Organelle Labels: ' + (state.showLabels ? 'ON' : 'OFF');
    btnLabels.classList.toggle('active', state.showLabels);

    document.querySelectorAll('#mag-btns [data-mag]').forEach(function (b) {
      b.classList.toggle('active', b.getAttribute('data-mag') === state.magnification);
    });
    document.querySelectorAll('#stain-btns [data-stain]').forEach(function (b) {
      b.classList.toggle('active', b.getAttribute('data-stain') === state.stain);
    });

    if (notify) {
      window.VirtualLab.updateState(
        {
          magnification: state.magnification,
          stain: state.stain,
          focus: String(state.focus),
          brightness: String(state.brightness)
        },
        {
          clarity: clarityLabel(clarity),
          visibleStructures: visibleStructuresSummary()
        }
      );
    }
  }

  function seededRand(i, j) {
    const n = Math.sin(i * 127.1 + j * 311.7) * 43758.5453;
    return n - Math.floor(n);
  }

  function drawScene() {
    const { ctx, width, height } = window.VirtualLab.setupHiDpiCanvas(canvas);
    ctx.clearRect(0, 0, width, height);

    const cx = width * 0.5;
    const cy = height * 0.5;
    const radius = Math.max(95, Math.min(width, height) * 0.44);
    const palette = STAINS[state.stain] || STAINS.Unstained;
    const zoom = MAG_SCALE[state.magnification] || 1.0;
    const err = focusError();
    const blurPx = Math.min(10, err * 0.22);

    // Circular microscope field clip
    ctx.save();
    ctx.beginPath();
    ctx.arc(cx, cy, radius, 0, Math.PI * 2);
    ctx.clip();

    // Base brightfield background scaled by illumination
    ctx.fillStyle = palette.bg;
    ctx.fillRect(cx - radius, cy - radius, radius * 2, radius * 2);

    if (blurPx > 0.3 && typeof ctx.filter === 'string') {
      ctx.filter = 'blur(' + blurPx.toFixed(1) + 'px)';
    }

    const cellW = 148 * zoom;
    const cellH = 62 * zoom;
    const cols = Math.ceil((radius * 2) / cellW) + 3;
    const rows = Math.ceil((radius * 2) / cellH) + 3;

    const startCol = Math.floor((-radius - state.panX) / cellW) - 1;
    const startRow = Math.floor((-radius - state.panY) / cellH) - 1;

    let labelTarget = null;

    for (let r = startRow; r < startRow + rows; r++) {
      const rowShift = (Math.abs(r) % 2) * (cellW * 0.45);
      for (let c = startCol; c < startCol + cols; c++) {
        const jx = (seededRand(c, r) - 0.5) * 14 * zoom;
        const jy = (seededRand(r, c) - 0.5) * 6 * zoom;
        const x = cx + state.panX + c * cellW + rowShift + jx;
        const y = cy + state.panY + r * cellH + jy;
        const w = cellW * (0.94 + seededRand(c + 3, r) * 0.08);
        const h = cellH * (0.92 + seededRand(c, r + 5) * 0.1);

        // Cytoplasm body
        ctx.fillStyle = palette.cyto;
        ctx.beginPath();
        ctx.roundRect(x + 2, y + 2, w - 4, h - 4, 8 * zoom);
        ctx.fill();

        // Large central vacuole
        ctx.fillStyle = palette.vacuole;
        ctx.beginPath();
        ctx.roundRect(x + 9 * zoom, y + 7 * zoom, w - 18 * zoom, h - 14 * zoom, 10 * zoom);
        ctx.fill();

        // Cell wall (double wall appearance)
        ctx.strokeStyle = palette.wall;
        ctx.lineWidth = Math.max(1.5, 2.8 * zoom);
        ctx.beginPath();
        ctx.roundRect(x, y, w, h, 8 * zoom);
        ctx.stroke();

        // Nucleus pressed near cell edge
        const nucOffsetX = (0.2 + seededRand(c + 9, r + 2) * 0.6) * w;
        const nucOffsetY = (seededRand(c + 1, r + 7) > 0.5 ? 0.28 : 0.72) * h;
        const nx = x + nucOffsetX;
        const ny = y + nucOffsetY;
        const nr = Math.max(4, 9.5 * zoom);

        ctx.fillStyle = palette.nucleus;
        ctx.beginPath();
        ctx.ellipse(nx, ny, nr * 1.15, nr * 0.9, 0.2, 0, Math.PI * 2);
        ctx.fill();

        // Nucleolus visible especially at 100x / 400x and when stained
        if (zoom >= 0.9 && palette.nucleusContrast > 0.5) {
          ctx.fillStyle = palette.nucleolus;
          ctx.beginPath();
          ctx.arc(nx + nr * 0.2, ny - nr * 0.1, Math.max(1.8, nr * 0.32), 0, Math.PI * 2);
          ctx.fill();
        }

        // Pick a central cell for organelle callouts
        const distFromCenter = Math.hypot(x + w / 2 - cx, y + h / 2 - cy);
        if (!labelTarget || distFromCenter < labelTarget.dist) {
          labelTarget = {
            dist: distFromCenter,
            wall: { x: x + w * 0.12, y: y + 2 },
            vacuole: { x: x + w * 0.52, y: y + h * 0.5 },
            cytoplasm: { x: x + w * 0.88, y: y + h * 0.22 },
            nucleus: { x: nx, y: ny }
          };
        }
      }
    }

    ctx.filter = 'none';

    // Illumination vignette / brightness overlay
    const darkAlpha = Math.max(0, (100 - state.brightness) / 100) * 0.72;
    if (darkAlpha > 0.01) {
      ctx.fillStyle = 'rgba(2, 6, 23, ' + darkAlpha.toFixed(2) + ')';
      ctx.fillRect(cx - radius, cy - radius, radius * 2, radius * 2);
    }

    const vig = ctx.createRadialGradient(cx, cy, radius * 0.65, cx, cy, radius);
    vig.addColorStop(0, 'rgba(0,0,0,0)');
    vig.addColorStop(1, 'rgba(2,6,23,0.45)');
    ctx.fillStyle = vig;
    ctx.fillRect(cx - radius, cy - radius, radius * 2, radius * 2);

    // Eyepiece reticle & micrometer scale bar
    ctx.strokeStyle = 'rgba(15, 23, 42, 0.28)';
    ctx.lineWidth = 1;
    ctx.beginPath();
    ctx.moveTo(cx - 16, cy);
    ctx.lineTo(cx + 16, cy);
    ctx.moveTo(cx, cy - 16);
    ctx.lineTo(cx, cy + 16);
    ctx.stroke();

    // Organelle callouts when focused & enabled
    if (state.showLabels && labelTarget && clarityPercent() >= 60) {
      function callout(pt, text, lx, ly) {
        ctx.save();
        ctx.strokeStyle = '#0f172a';
        ctx.lineWidth = 1.8;
        ctx.beginPath();
        ctx.moveTo(pt.x, pt.y);
        ctx.lineTo(lx, ly);
        ctx.stroke();

        ctx.fillStyle = 'rgba(15, 23, 42, 0.88)';
        ctx.beginPath();
        ctx.roundRect(lx - 42, ly - 11, 84, 22, 6);
        ctx.fill();
        ctx.fillStyle = '#f8fafc';
        ctx.font = 'bold 11px sans-serif';
        ctx.textAlign = 'center';
        ctx.fillText(text, lx, ly + 4);
        ctx.restore();
      }
      callout(labelTarget.wall, 'Cell Wall', cx - radius * 0.45, cy - radius * 0.48);
      callout(labelTarget.vacuole, 'Vacuole', cx + radius * 0.44, cy + radius * 0.36);
      callout(labelTarget.cytoplasm, 'Cytoplasm', cx + radius * 0.48, cy - radius * 0.36);
      if (state.stain !== 'Unstained' || zoom >= 1.5) {
        callout(labelTarget.nucleus, 'Nucleus', cx - radius * 0.42, cy + radius * 0.42);
      }
    }

    ctx.restore();

    // Outer eyepiece ring + scale bar
    ctx.save();
    ctx.strokeStyle = '#334155';
    ctx.lineWidth = 6;
    ctx.beginPath();
    ctx.arc(cx, cy, radius, 0, Math.PI * 2);
    ctx.stroke();

    const scaleText = state.magnification === '40x' ? '200 µm' : (state.magnification === '100x' ? '100 µm' : '25 µm');
    const barW = 54;
    const bx = cx - barW / 2;
    const by = cy + radius - 26;
    ctx.fillStyle = 'rgba(15, 23, 42, 0.82)';
    ctx.beginPath();
    ctx.roundRect(bx - 12, by - 16, barW + 24, 24, 6);
    ctx.fill();
    ctx.strokeStyle = '#f8fafc';
    ctx.lineWidth = 2.5;
    ctx.beginPath();
    ctx.moveTo(bx, by);
    ctx.lineTo(bx + barW, by);
    ctx.stroke();
    ctx.fillStyle = '#f8fafc';
    ctx.font = 'bold 10px sans-serif';
    ctx.textAlign = 'center';
    ctx.fillText(scaleText, cx, by - 4);
    ctx.restore();
  }

  canvas.addEventListener('pointerdown', function (e) {
    state.dragging = true;
    state.lastPointer = { x: e.clientX, y: e.clientY };
    canvas.setPointerCapture(e.pointerId);
  });

  canvas.addEventListener('pointermove', function (e) {
    if (!state.dragging) return;
    state.panX = Math.max(-260, Math.min(260, state.panX + (e.clientX - state.lastPointer.x)));
    state.panY = Math.max(-260, Math.min(260, state.panY + (e.clientY - state.lastPointer.y)));
    state.lastPointer = { x: e.clientX, y: e.clientY };
    drawScene();
  });

  function stopDrag() { state.dragging = false; }
  canvas.addEventListener('pointerup', stopDrag);
  canvas.addEventListener('pointercancel', stopDrag);

  document.querySelectorAll('#mag-btns [data-mag]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      state.magnification = btn.getAttribute('data-mag');
      syncUi(true);
      drawScene();
    });
  });

  document.querySelectorAll('#stain-btns [data-stain]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      state.stain = btn.getAttribute('data-stain');
      syncUi(true);
      drawScene();
    });
  });

  sliderFocus.addEventListener('input', function () {
    state.focus = parseInt(sliderFocus.value, 10);
    syncUi(true);
    drawScene();
  });

  sliderBright.addEventListener('input', function () {
    state.brightness = parseInt(sliderBright.value, 10);
    syncUi(true);
    drawScene();
  });

  btnLabels.addEventListener('click', function () {
    state.showLabels = !state.showLabels;
    syncUi(false);
    drawScene();
  });

  document.getElementById('btn-center-stage').addEventListener('click', function () {
    state.panX = 0;
    state.panY = 0;
    drawScene();
  });

  window.addEventListener('resize', drawScene);

  window.VirtualLab.init({
    labId: 'onion_cell',
    title: 'Onion Epidermal Cell',
    version: '1.0',
    onVariableChange: function (key, value) {
      if (key === 'magnification' && OPTIMAL_FOCUS[String(value)]) {
        state.magnification = String(value);
      } else if (key === 'stain' && STAINS[String(value)]) {
        state.stain = String(value);
      } else if (key === 'focus') {
        const n = Number(value);
        if (!isNaN(n)) state.focus = Math.max(0, Math.min(100, Math.round(n)));
      } else if (key === 'brightness') {
        const n = Number(value);
        if (!isNaN(n)) state.brightness = Math.max(25, Math.min(100, Math.round(n)));
      }
      syncUi(true);
      drawScene();
    },
    onTeacherMode: function () {
      drawScene();
    },
    onReset: function () {
      state.magnification = '100x';
      state.stain = 'Unstained';
      state.focus = 55;
      state.brightness = 80;
      state.panX = 0;
      state.panY = 0;
      state.showLabels = true;
      syncUi(true);
      drawScene();
    },
    getSnapshot: function () {
      const clarity = clarityPercent();
      return {
        variables: {
          magnification: state.magnification.replace('x', '×'),
          stain: state.stain,
          focus: state.focus + '%'
        },
        measurements: {
          clarity: clarityLabel(clarity),
          visibleStructures: visibleStructuresSummary()
        },
        summary: state.magnification + ' · ' + state.stain + ' · Clarity ' + clarity + '%'
      };
    }
  });

  syncUi(false);
  drawScene();
})();
