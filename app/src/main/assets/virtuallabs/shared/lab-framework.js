(function () {
  'use strict';

  // Some WebView builds never resolve height:100%/100vh on <html>/<body> to the
  // actual viewport height (it computes as 0), which collapses every percentage-
  // height layout below it (including the lab-shell grid rows). Pin both to the
  // real pixel height from window.innerHeight, which WebView reports correctly.
  function fixViewportHeight() {
    const h = window.innerHeight + 'px';
    document.documentElement.style.height = h;
    document.body.style.height = h;
  }
  fixViewportHeight();
  window.addEventListener('resize', fixViewportHeight);
  window.addEventListener('orientationchange', fixViewportHeight);

  const state = {
    labId: '',
    title: '',
    version: '1.0',
    teacherMode: false,
    paused: false,
    config: null,
    toastTimer: null
  };

  function postToHost(payload) {
    try {
      const json = JSON.stringify(payload);
      if (window.VirtualLabHost && typeof window.VirtualLabHost.postMessage === 'function') {
        window.VirtualLabHost.postMessage(json);
      } else {
        window.dispatchEvent(new CustomEvent('virtuallab:message', { detail: payload }));
      }
    } catch (err) {
      console.warn('VirtualLab bridge post failed', err);
    }
  }

  function showToast(message) {
    let el = document.getElementById('vl-toast');
    if (!el) {
      el = document.createElement('div');
      el.id = 'vl-toast';
      el.className = 'lab-toast';
      const stage = document.querySelector('.stage-card') || document.body;
      stage.appendChild(el);
    }
    el.textContent = message;
    el.classList.add('visible');
    if (state.toastTimer) clearTimeout(state.toastTimer);
    state.toastTimer = setTimeout(function () {
      el.classList.remove('visible');
    }, 1800);
  }

  function stringifyMap(obj) {
    const out = {};
    if (!obj || typeof obj !== 'object') return out;
    Object.keys(obj).forEach(function (k) {
      const v = obj[k];
      out[k] = v === undefined || v === null ? '' : String(v);
    });
    return out;
  }

  function handleCommand(cmd) {
    if (!cmd || typeof cmd !== 'object') return;
    const cfg = state.config;
    switch (cmd.type) {
      case 'set_variable':
        if (cfg && typeof cfg.onVariableChange === 'function') {
          cfg.onVariableChange(cmd.key, cmd.value);
        }
        break;
      case 'set_variables':
        if (cfg && typeof cfg.onVariableChange === 'function' && cmd.values) {
          Object.keys(cmd.values).forEach(function (k) {
            cfg.onVariableChange(k, cmd.values[k]);
          });
        }
        break;
      case 'reset':
        if (cfg && typeof cfg.onReset === 'function') {
          cfg.onReset();
          showToast('Lab reset');
        }
        break;
      case 'set_teacher_mode':
        state.teacherMode = !!cmd.enabled;
        document.body.classList.toggle('teacher-mode', state.teacherMode);
        if (cfg && typeof cfg.onTeacherMode === 'function') {
          cfg.onTeacherMode(state.teacherMode);
        }
        break;
      case 'record_observation':
        window.VirtualLab.recordObservation();
        break;
      case 'pause':
        state.paused = true;
        if (cfg && typeof cfg.onPause === 'function') cfg.onPause(true);
        break;
      case 'resume':
        state.paused = false;
        if (cfg && typeof cfg.onPause === 'function') cfg.onPause(false);
        break;
      default:
        break;
    }
  }

  window.addEventListener('error', function (e) {
    postToHost({
      type: 'lab_error',
      labId: state.labId,
      message: e && e.message ? e.message : 'Simulation script error'
    });
  });

  window.VirtualLab = {
    init: function (config) {
      state.config = config || {};
      state.labId = config.labId || '';
      state.title = config.title || '';
      state.version = config.version || '1.0';

      if (window.location.search.indexOf('teacherMode=1') !== -1) {
        state.teacherMode = true;
        document.body.classList.add('teacher-mode');
      }

      const recordBtn = document.getElementById('btn-record-observation');
      if (recordBtn) {
        recordBtn.addEventListener('click', function () {
          window.VirtualLab.recordObservation();
        });
      }

      const resetBtn = document.getElementById('btn-reset-lab');
      if (resetBtn) {
        resetBtn.addEventListener('click', function () {
          if (state.config && typeof state.config.onReset === 'function') {
            state.config.onReset();
            showToast('Lab reset');
          }
        });
      }

      postToHost({
        type: 'lab_ready',
        labId: state.labId,
        title: state.title,
        version: state.version,
        supportsTeacherMode: true
      });
    },

    updateState: function (variables, measurements) {
      postToHost({
        type: 'state_changed',
        labId: state.labId,
        variables: stringifyMap(variables),
        measurements: stringifyMap(measurements)
      });
    },

    recordObservation: function () {
      if (!state.config || typeof state.config.getSnapshot !== 'function') return;
      const snap = state.config.getSnapshot() || {};
      const merged = Object.assign(
        {},
        stringifyMap(snap.variables),
        stringifyMap(snap.measurements)
      );
      postToHost({
        type: 'observation',
        labId: state.labId,
        timestamp: Date.now(),
        values: merged,
        summary: snap.summary ? String(snap.summary) : ''
      });
      showToast('Observation recorded');
    },

    onHostCommand: function (cmdOrJson) {
      if (typeof cmdOrJson === 'string') {
        try {
          handleCommand(JSON.parse(cmdOrJson));
        } catch (err) {
          console.warn('Invalid host command JSON', err);
        }
      } else {
        handleCommand(cmdOrJson);
      }
    },

    isTeacherMode: function () {
      return state.teacherMode;
    },

    isPaused: function () {
      return state.paused;
    },

    showToast: showToast,

    setupHiDpiCanvas: function (canvas) {
      const dpr = Math.min(window.devicePixelRatio || 1, 2);
      const rect = canvas.getBoundingClientRect();
      const targetW = Math.max(1, Math.round(rect.width * dpr));
      const targetH = Math.max(1, Math.round(rect.height * dpr));
      if (canvas.width !== targetW || canvas.height !== targetH) {
        canvas.width = targetW;
        canvas.height = targetH;
      }
      const ctx = canvas.getContext('2d');
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
      return { ctx: ctx, width: rect.width, height: rect.height };
    }
  };
})();
