(function () {
  'use strict';

  const GATES = {
    AND:  { unary: false, expr: 'Y = A · B',     fn: function (a, b) { return (a & b) ? 1 : 0; } },
    OR:   { unary: false, expr: 'Y = A + B',     fn: function (a, b) { return (a | b) ? 1 : 0; } },
    NOT:  { unary: true,  expr: 'Y = Ā',         fn: function (a)    { return a ? 0 : 1; } },
    NAND: { unary: false, expr: 'Y = (A · B)′',  fn: function (a, b) { return (a & b) ? 0 : 1; } },
    NOR:  { unary: false, expr: 'Y = (A + B)′',  fn: function (a, b) { return (a | b) ? 0 : 1; } },
    XOR:  { unary: false, expr: 'Y = A ⊕ B',     fn: function (a, b) { return (a ^ b) ? 1 : 0; } },
    XNOR: { unary: false, expr: 'Y = (A ⊕ B)′',  fn: function (a, b) { return (a ^ b) ? 0 : 1; } }
  };

  const state = {
    gate: 'AND',
    inputA: 0,
    inputB: 1,
    pulsePhase: 0
  };

  const canvas = document.getElementById('gates-canvas');
  const subtitle = document.getElementById('gate-subtitle');
  const readoutExpr = document.getElementById('readout-expr');
  const readoutOut = document.getElementById('readout-output');
  const btnA = document.getElementById('btn-input-a');
  const btnB = document.getElementById('btn-input-b');
  const pillA = document.getElementById('pill-a');
  const pillB = document.getElementById('pill-b');
  const truthTable = document.getElementById('truth-table');

  function outputVal() {
    const spec = GATES[state.gate] || GATES.AND;
    return spec.fn(state.inputA, state.inputB);
  }

  function setPill(el, val) {
    el.textContent = val ? '1 (HIGH)' : '0 (LOW)';
    el.className = 'toggle-pill ' + (val ? 'high' : 'low');
  }

  function renderTruthTable() {
    const spec = GATES[state.gate];
    if (spec.unary) {
      let html = '<thead><tr><th>A</th><th>Output Y</th></tr></thead><tbody>';
      [0, 1].forEach(function (a) {
        const y = spec.fn(a, 0);
        const active = state.inputA === a ? ' class="active-row"' : '';
        html += '<tr data-a="' + a + '" data-b="0"' + active + '><td>' + a + '</td><td>' + y + '</td></tr>';
      });
      html += '</tbody>';
      truthTable.innerHTML = html;
    } else {
      let html = '<thead><tr><th>A</th><th>B</th><th>Output Y</th></tr></thead><tbody>';
      [[0, 0], [0, 1], [1, 0], [1, 1]].forEach(function (pair) {
        const y = spec.fn(pair[0], pair[1]);
        const active = (state.inputA === pair[0] && state.inputB === pair[1]) ? ' class="active-row"' : '';
        html += '<tr data-a="' + pair[0] + '" data-b="' + pair[1] + '"' + active + '><td>' + pair[0] + '</td><td>' + pair[1] + '</td><td>' + y + '</td></tr>';
      });
      html += '</tbody>';
      truthTable.innerHTML = html;
    }

    truthTable.querySelectorAll('tbody tr').forEach(function (row) {
      row.addEventListener('click', function () {
        state.inputA = parseInt(row.getAttribute('data-a'), 10);
        if (!spec.unary) state.inputB = parseInt(row.getAttribute('data-b'), 10);
        syncUi(true);
      });
    });
  }

  function syncUi(notify) {
    const spec = GATES[state.gate];
    const y = outputVal();
    subtitle.textContent = state.gate + ' Gate';
    readoutExpr.textContent = spec.expr;
    readoutOut.textContent = y ? '1 (HIGH)' : '0 (LOW)';
    readoutOut.style.color = y ? '#4ade80' : '#94a3b8';

    setPill(pillA, state.inputA);
    setPill(pillB, state.inputB);
    btnB.style.display = spec.unary ? 'none' : 'flex';

    document.querySelectorAll('#gate-buttons [data-gate]').forEach(function (b) {
      b.classList.toggle('active', b.getAttribute('data-gate') === state.gate);
    });

    renderTruthTable();

    if (notify) {
      window.VirtualLab.updateState(
        {
          gate: state.gate,
          inputA: String(state.inputA),
          inputB: spec.unary ? '—' : String(state.inputB)
        },
        {
          outputY: String(y),
          expression: spec.expr
        }
      );
    }
  }

  function drawWire(ctx, x1, y1, x2, y2, high, phase) {
    ctx.save();
    ctx.strokeStyle = high ? '#22c55e' : '#475569';
    ctx.lineWidth = window.VirtualLab.isTeacherMode() ? 6 : 4.5;
    if (high) {
      ctx.shadowColor = 'rgba(34, 197, 94, 0.55)';
      ctx.shadowBlur = 10;
    }
    ctx.beginPath();
    ctx.moveTo(x1, y1);
    ctx.lineTo(x2, y2);
    ctx.stroke();

    if (high) {
      ctx.shadowBlur = 0;
      ctx.fillStyle = '#bbf7d0';
      for (let i = 0; i < 3; i++) {
        const t = (phase + i / 3) % 1;
        const px = x1 + (x2 - x1) * t;
        const py = y1 + (y2 - y1) * t;
        ctx.beginPath();
        ctx.arc(px, py, 3.8, 0, Math.PI * 2);
        ctx.fill();
      }
    }
    ctx.restore();
  }

  function drawGateBody(ctx, cx, cy, w, h, gate) {
    const left = cx - w / 2;
    const right = cx + w / 2;
    const top = cy - h / 2;
    const bottom = cy + h / 2;
    const inverted = gate === 'NOT' || gate === 'NAND' || gate === 'NOR' || gate === 'XNOR';
    const baseRight = inverted ? right - 14 : right;

    ctx.save();
    ctx.fillStyle = '#1e293b';
    ctx.strokeStyle = '#e2e8f0';
    ctx.lineWidth = 3.5;

    if (gate === 'NOT') {
      ctx.beginPath();
      ctx.moveTo(left + 12, top + 8);
      ctx.lineTo(baseRight, cy);
      ctx.lineTo(left + 12, bottom - 8);
      ctx.closePath();
      ctx.fill();
      ctx.stroke();
    } else if (gate === 'AND' || gate === 'NAND') {
      const r = h / 2;
      ctx.beginPath();
      ctx.moveTo(left, top);
      ctx.lineTo(baseRight - r, top);
      ctx.arc(baseRight - r, cy, r, -Math.PI / 2, Math.PI / 2);
      ctx.lineTo(left, bottom);
      ctx.closePath();
      ctx.fill();
      ctx.stroke();
    } else {
      // OR / NOR / XOR / XNOR curved body
      const isXor = gate === 'XOR' || gate === 'XNOR';
      const bodyLeft = isXor ? left + 16 : left;
      ctx.beginPath();
      ctx.moveTo(bodyLeft, top);
      ctx.quadraticCurveTo(bodyLeft + (baseRight - bodyLeft) * 0.55, top, baseRight, cy);
      ctx.quadraticCurveTo(bodyLeft + (baseRight - bodyLeft) * 0.55, bottom, bodyLeft, bottom);
      ctx.quadraticCurveTo(bodyLeft + 24, cy, bodyLeft, top);
      ctx.closePath();
      ctx.fill();
      ctx.stroke();

      if (isXor) {
        ctx.beginPath();
        ctx.moveTo(left, top + 2);
        ctx.quadraticCurveTo(left + 24, cy, left, bottom - 2);
        ctx.stroke();
      }
    }

    if (inverted) {
      ctx.fillStyle = '#0f172a';
      ctx.beginPath();
      ctx.arc(baseRight + 8, cy, 8, 0, Math.PI * 2);
      ctx.fill();
      ctx.stroke();
    }

    ctx.fillStyle = '#f8fafc';
    ctx.font = 'bold 16px sans-serif';
    ctx.textAlign = 'center';
    ctx.fillText(gate, cx - (inverted ? 6 : 0), cy + 6);
    ctx.restore();
  }

  function drawScene(dt) {
    const { ctx, width, height } = window.VirtualLab.setupHiDpiCanvas(canvas);
    ctx.clearRect(0, 0, width, height);

    if (!window.VirtualLab.isPaused()) {
      state.pulsePhase = (state.pulsePhase + dt * 0.85) % 1;
    }

    const spec = GATES[state.gate];
    const y = outputVal();
    const cx = width * 0.5;
    const cy = height * 0.5;
    const gateW = Math.min(165, width * 0.28);
    const gateH = Math.min(112, height * 0.34);

    const inX = Math.max(58, cx - gateW * 1.15);
    const outX = Math.min(width - 58, cx + gateW * 1.15);
    const inAY = spec.unary ? cy : cy - gateH * 0.28;
    const inBY = cy + gateH * 0.28;

    drawWire(ctx, inX, inAY, cx - gateW / 2 + 6, inAY, state.inputA === 1, state.pulsePhase);
    if (!spec.unary) {
      drawWire(ctx, inX, inBY, cx - gateW / 2 + 6, inBY, state.inputB === 1, state.pulsePhase);
    }
    drawWire(ctx, cx + gateW / 2, cy, outX, cy, y === 1, state.pulsePhase);

    drawGateBody(ctx, cx, cy, gateW, gateH, state.gate);

    // Input node badges
    function drawPin(x, py, label, val) {
      ctx.save();
      ctx.fillStyle = val ? '#16a34a' : '#1e293b';
      ctx.strokeStyle = val ? '#4ade80' : '#64748b';
      ctx.lineWidth = 3;
      ctx.beginPath();
      ctx.roundRect(x - 32, py - 24, 64, 48, 12);
      ctx.fill();
      ctx.stroke();
      ctx.fillStyle = '#ffffff';
      ctx.font = 'bold 13px sans-serif';
      ctx.textAlign = 'center';
      ctx.fillText(label + ' = ' + val, x, py + 5);
      ctx.restore();
    }

    drawPin(inX - 18, inAY, 'A', state.inputA);
    if (!spec.unary) drawPin(inX - 18, inBY, 'B', state.inputB);

    // Output LED bulb
    ctx.save();
    if (y === 1) {
      const grad = ctx.createRadialGradient(outX + 18, cy, 4, outX + 18, cy, 48);
      grad.addColorStop(0, 'rgba(74, 222, 128, 0.85)');
      grad.addColorStop(1, 'rgba(74, 222, 128, 0)');
      ctx.fillStyle = grad;
      ctx.beginPath();
      ctx.arc(outX + 18, cy, 48, 0, Math.PI * 2);
      ctx.fill();
    }
    ctx.fillStyle = y ? '#22c55e' : '#1e293b';
    ctx.strokeStyle = y ? '#bbf7d0' : '#64748b';
    ctx.lineWidth = 3.5;
    ctx.beginPath();
    ctx.arc(outX + 18, cy, 26, 0, Math.PI * 2);
    ctx.fill();
    ctx.stroke();
    ctx.fillStyle = '#ffffff';
    ctx.font = 'bold 16px sans-serif';
    ctx.textAlign = 'center';
    ctx.fillText('Y=' + y, outX + 18, cy + 6);
    ctx.restore();
  }

  // Canvas tap on input A / input B pins also toggles!
  canvas.addEventListener('pointerdown', function (e) {
    const rect = canvas.getBoundingClientRect();
    const px = e.clientX - rect.left;
    const py = e.clientY - rect.top;
    if (px < rect.width * 0.36) {
      const spec = GATES[state.gate];
      if (spec.unary || py < rect.height * 0.5) {
        state.inputA = state.inputA ? 0 : 1;
      } else {
        state.inputB = state.inputB ? 0 : 1;
      }
      syncUi(true);
    }
  });

  document.querySelectorAll('#gate-buttons [data-gate]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      state.gate = btn.getAttribute('data-gate');
      syncUi(true);
    });
  });

  btnA.addEventListener('click', function () {
    state.inputA = state.inputA ? 0 : 1;
    syncUi(true);
  });

  btnB.addEventListener('click', function () {
    state.inputB = state.inputB ? 0 : 1;
    syncUi(true);
  });

  let lastTs = performance.now();
  function frame(now) {
    const dt = Math.min(0.05, (now - lastTs) / 1000);
    lastTs = now;
    drawScene(dt);
    requestAnimationFrame(frame);
  }

  window.VirtualLab.init({
    labId: 'logic_gates',
    title: 'Digital Logic Gates',
    version: '1.0',
    onVariableChange: function (key, value) {
      if (key === 'gate') {
        const g = String(value).toUpperCase();
        if (GATES[g]) state.gate = g;
      } else if (key === 'inputA') {
        state.inputA = Number(value) ? 1 : 0;
      } else if (key === 'inputB') {
        state.inputB = Number(value) ? 1 : 0;
      }
      syncUi(true);
    },
    onReset: function () {
      state.gate = 'AND';
      state.inputA = 0;
      state.inputB = 1;
      syncUi(true);
    },
    getSnapshot: function () {
      const spec = GATES[state.gate];
      const y = outputVal();
      const bText = spec.unary ? '—' : String(state.inputB);
      return {
        variables: {
          gate: state.gate,
          inputA: String(state.inputA),
          inputB: bText
        },
        measurements: {
          outputY: String(y),
          expression: spec.expr
        },
        summary: state.gate + ' (A=' + state.inputA + (spec.unary ? '' : ', B=' + bText) + ') -> Y=' + y
      };
    }
  });

  syncUi(false);
  requestAnimationFrame(frame);
})();
