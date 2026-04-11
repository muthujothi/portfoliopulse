/* ── State ── */
let rowCount = 0;
let gaugeChart = null, sectorChart = null, capChart = null;
let validateTimers = {};

/* ── Init ── */
document.addEventListener('DOMContentLoaded', () => {
  addRow();
  addRow();
  addRow();
});

/* ── Row management ── */
function addRow() {
  rowCount++;
  const id = rowCount;
  const container = document.getElementById('holdings-container');
  const div = document.createElement('div');
  div.className = 'holding-row';
  div.id = `row-${id}`;
  div.innerHTML = `
    <input type="text" class="ticker-input" placeholder="AAPL / RELIANCE.NS"
      oninput="scheduleValidate(${id})" id="ticker-${id}" autocomplete="off">
    <input type="number" class="units-input" placeholder="Units" min="1" id="units-${id}" value="">
    <span class="ticker-status" id="status-${id}"></span>
    <button class="btn btn-danger btn-sm" onclick="removeRow(${id})">✕</button>
  `;
  container.appendChild(div);
  document.getElementById(`ticker-${id}`).focus();
}

function removeRow(id) {
  const row = document.getElementById(`row-${id}`);
  if (row) row.remove();
}

/* ── Ticker validation ── */
function scheduleValidate(id) {
  clearTimeout(validateTimers[id]);
  const ticker = document.getElementById(`ticker-${id}`).value.trim().toUpperCase();
  const statusEl = document.getElementById(`status-${id}`);

  if (!ticker) { statusEl.textContent = ''; return; }
  statusEl.textContent = 'checking…';
  statusEl.className = 'ticker-status ticker-loading';

  validateTimers[id] = setTimeout(() => validateTicker(id, ticker), 700);
}

async function validateTicker(id, ticker) {
  const statusEl = document.getElementById(`status-${id}`);
  try {
    const res = await fetch(`/api/portfolio/validate-ticker?ticker=${encodeURIComponent(ticker)}`);
    const data = await res.json();
    if (data.valid) {
      statusEl.textContent = '✓ ' + (data.companyName || ticker);
      statusEl.className = 'ticker-status ticker-valid';
    } else if (!ticker.includes('.')) {
      // Retry with .NS suffix — common case for Indian NSE tickers entered without suffix
      const nsTicker = ticker + '.NS';
      const res2 = await fetch(`/api/portfolio/validate-ticker?ticker=${encodeURIComponent(nsTicker)}`);
      const data2 = await res2.json();
      if (data2.valid) {
        // Auto-correct the input field and accept
        const inputEl = document.getElementById(`ticker-${id}`);
        if (inputEl) inputEl.value = nsTicker;
        statusEl.textContent = '✓ ' + (data2.companyName || nsTicker);
        statusEl.className = 'ticker-status ticker-valid';
      } else {
        statusEl.textContent = '✗ Not found (try adding .NS for Indian stocks)';
        statusEl.className = 'ticker-status ticker-invalid';
      }
    } else {
      statusEl.textContent = '✗ Not found';
      statusEl.className = 'ticker-status ticker-invalid';
    }
  } catch {
    statusEl.textContent = '';
    statusEl.className = 'ticker-status';
  }
}

/* ── Collect holdings from form ── */
function collectHoldings() {
  const rows = document.querySelectorAll('.holding-row');
  const holdings = [];
  for (const row of rows) {
    const id = row.id.replace('row-', '');
    const ticker = (document.getElementById(`ticker-${id}`)?.value || '').trim().toUpperCase();
    const units  = parseInt(document.getElementById(`units-${id}`)?.value || '0', 10);
    if (ticker && units > 0) holdings.push({ ticker, units });
  }
  return holdings;
}

/* ── Analyse ── */
async function analyze() {
  hideError();
  const holdings = collectHoldings();

  if (holdings.length === 0) {
    showError('Please add at least one holding with units > 0.');
    return;
  }

  // Duplicate check (frontend only)
  const tickers = holdings.map(h => h.ticker);
  const dupes = tickers.filter((t, i) => tickers.indexOf(t) !== i);
  if (dupes.length > 0) {
    showError('Duplicate tickers: ' + [...new Set(dupes)].join(', '));
    return;
  }

  document.getElementById('analyze-btn').disabled = true;
  showProgress('Submitting portfolio…', 10);

  try {
    const res = await fetch('/api/portfolio/analyze', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ holdings })
    });

    if (!res.ok) {
      const err = await res.json();
      showError(err.error || 'Server error. Please try again.');
      document.getElementById('analyze-btn').disabled = false;
      hideProgress();
      return;
    }

    const { requestId } = await res.json();
    document.getElementById('input-section').style.display = 'none';
    subscribeProgress(requestId);

  } catch (e) {
    showError('Network error: ' + e.message);
    document.getElementById('analyze-btn').disabled = false;
    hideProgress();
  }
}

/* ── SSE progress ── */
function subscribeProgress(requestId) {
  showProgress('Fetching market data…', 30);
  const es = new EventSource(`/api/portfolio/progress/${requestId}`);
  let resultHandled = false;

  es.addEventListener('progress', (e) => {
    const data = JSON.parse(e.data);
    switch (data.phase) {
      case 'FETCHING':
        showProgress('Fetching market data…', 50);
        break;
      case 'SCORING':
        showProgress('Scoring portfolio…', 80);
        break;
      case 'COMPLETE':
        showProgress('Done!', 100);
        resultHandled = true;
        es.close();
        fetchResult(requestId);
        break;
      case 'ERROR':
        resultHandled = true;
        es.close();
        hideProgress();
        document.getElementById('input-section').style.display = '';
        document.getElementById('analyze-btn').disabled = false;
        showError(data.message || 'Analysis failed. Please try again.');
        break;
    }
  });

  es.onerror = () => {
    es.close();
    if (!resultHandled) {
      // SSE dropped before COMPLETE — try to fetch result anyway
      fetchResult(requestId);
    }
  };
}

/* ── Fetch result ── */
async function fetchResult(requestId) {
  try {
    const res = await fetch(`/api/portfolio/result/${requestId}`);
    if (res.status === 404) {
      reset();
      showError('Result not found. Please try again.');
      return;
    }
    const data = await res.json();
    renderResults(data);
  } catch (e) {
    showError('Failed to load result: ' + e.message);
  }
}

/* ── Render results ── */
function renderResults(data) {
  hideProgress();
  document.getElementById('results-section').style.display = 'block';

  // Warnings
  const wc = document.getElementById('warnings-container');
  wc.innerHTML = '';
  if (data.warnings?.length) {
    data.warnings.forEach(w => {
      wc.innerHTML += `<div class="warning-box">⚠ ${w}</div>`;
    });
  }

  // Overall score
  document.getElementById('overall-score').textContent = data.overallScore;
  document.getElementById('overall-label').textContent = data.overallLabel;
  document.getElementById('overall-label').style.color = scoreColor(data.overallScore);
  renderGauge(data.overallScore);

  // Sub-scores
  renderSubScores(data.subScores);

  // Charts
  renderSectorChart(data.sectorAllocation || []);
  renderCapChart(data.holdings || []);

  // Holdings table
  renderHoldings(data.holdings || [], data.currency);
}

/* ── Gauge (doughnut) ── */
function renderGauge(score) {
  if (gaugeChart) gaugeChart.destroy();
  const ctx = document.getElementById('gauge-chart').getContext('2d');
  const color = scoreColor(score);
  gaugeChart = new Chart(ctx, {
    type: 'doughnut',
    data: {
      datasets: [{
        data: [score, 100 - score],
        backgroundColor: [color, '#e2e8f0'],
        borderWidth: 0,
        circumference: 180,
        rotation: 270
      }]
    },
    options: {
      responsive: true,
      cutout: '72%',
      plugins: { legend: { display: false }, tooltip: { enabled: false } }
    }
  });
}

/* ── Sub-score cards ── */
const SUB_SCORE_LABELS = {
  concentration:   'Concentration Risk',
  sectorDiversity: 'Sector Diversity',
  marketCap:       'Market Cap Mix',
  volatility:      'Volatility',
  benchmarkMatch:  'Benchmark Match'
};

function renderSubScores(subScores) {
  const grid = document.getElementById('subscores-grid');
  grid.innerHTML = '';
  for (const [key, s] of Object.entries(subScores || {})) {
    const isPending = s.label === 'Pending';
    grid.innerHTML += `
      <div class="score-card">
        <div style="font-size:.8rem;color:#64748b;margin-bottom:4px">
          ${SUB_SCORE_LABELS[key] || key}
          ${isPending ? '<span class="pending-badge">Coming soon</span>' : ''}
        </div>
        <div class="score-num" style="color:${scoreColor(s.score)}">${s.score}</div>
        <div class="score-tag ${scoreTagClass(s.score)}">${s.label}</div>
        <div class="recommendation">${s.recommendation}</div>
      </div>`;
  }
}

/* ── Sector pie chart ── */
function renderSectorChart(sectorAllocation) {
  if (sectorChart) sectorChart.destroy();
  const labels = sectorAllocation.map(s => s.sector);
  const values = sectorAllocation.map(s => parseFloat(s.weight));
  const ctx = document.getElementById('sector-chart').getContext('2d');
  sectorChart = new Chart(ctx, {
    type: 'doughnut',
    data: {
      labels,
      datasets: [{ data: values, backgroundColor: PIE_COLORS.slice(0, labels.length), borderWidth: 1 }]
    },
    options: {
      responsive: true,
      plugins: {
        legend: { position: 'right', labels: { font: { size: 11 }, boxWidth: 12 } },
        tooltip: { callbacks: { label: ctx => ` ${ctx.label}: ${(ctx.raw * 100).toFixed(1)}%` } }
      }
    }
  });
}

/* ── Market-cap bar chart ── */
function renderCapChart(holdings) {
  if (capChart) capChart.destroy();
  const caps = { Large: 0, Mid: 0, Small: 0 };
  holdings.forEach(h => { caps[h.marketCapCategory] = (caps[h.marketCapCategory] || 0) + parseFloat(h.weight); });

  const ctx = document.getElementById('cap-chart').getContext('2d');
  capChart = new Chart(ctx, {
    type: 'bar',
    data: {
      labels: ['Large', 'Mid', 'Small'],
      datasets: [
        { label: 'Portfolio', data: [caps.Large, caps.Mid, caps.Small], backgroundColor: '#3b82f6' },
        { label: 'Ideal',     data: [0.60,      0.30,     0.10       ], backgroundColor: '#e2e8f0' }
      ]
    },
    options: {
      responsive: true,
      scales: {
        y: { max: 1, ticks: { format: { style: 'percent' }, callback: v => (v * 100).toFixed(0) + '%' } }
      },
      plugins: { legend: { position: 'top', labels: { font: { size: 11 }, boxWidth: 12 } } }
    }
  });
}

/* ── Holdings table ── */
function renderHoldings(holdings, currency) {
  const tbody = document.getElementById('holdings-tbody');
  tbody.innerHTML = '';
  const fmt = new Intl.NumberFormat('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  for (const h of holdings) {
    const betaStr = h.betaIsFallback
      ? `${h.beta.toFixed(2)} <span title="Sector-avg fallback" style="color:#64748b">*</span>`
      : h.beta.toFixed(2);
    tbody.innerHTML += `
      <tr>
        <td><strong>${h.ticker}</strong></td>
        <td>${h.companyName || '—'}</td>
        <td>${h.sector}</td>
        <td>${h.marketCapCategory}</td>
        <td>${fmt.format(h.price)}</td>
        <td>${h.units}</td>
        <td>${currency} ${fmt.format(h.value)}</td>
        <td>${(parseFloat(h.weight) * 100).toFixed(1)}%</td>
        <td>${betaStr}</td>
      </tr>`;
  }
}

/* ── Reset ── */
function reset() {
  document.getElementById('input-section').style.display = 'block';
  document.getElementById('results-section').style.display = 'none';
  document.getElementById('progress-section').style.display = 'none';
  document.getElementById('analyze-btn').disabled = false;
  hideError();
  if (gaugeChart)  { gaugeChart.destroy();  gaugeChart  = null; }
  if (sectorChart) { sectorChart.destroy(); sectorChart = null; }
  if (capChart)    { capChart.destroy();    capChart    = null; }
}

/* ── Helpers ── */
function showProgress(label, pct) {
  document.getElementById('progress-section').style.display = 'block';
  document.getElementById('progress-bar').style.width = pct + '%';
  document.getElementById('progress-label').textContent = label;
}

function hideProgress() { document.getElementById('progress-section').style.display = 'none'; }

function showError(msg) {
  const el = document.getElementById('form-error');
  el.textContent = msg;
  el.style.display = '';
}

function hideError() {
  const el = document.getElementById('form-error');
  el.textContent = '';
  el.style.display = 'none';
}

function scoreColor(score) {
  if (score >= 70) return '#16a34a';
  if (score >= 40) return '#d97706';
  return '#dc2626';
}

function scoreTagClass(score) {
  if (score >= 70) return 'tag-green';
  if (score === 50) return 'tag-grey'; // pending stubs
  if (score >= 40) return 'tag-yellow';
  return 'tag-red';
}

const PIE_COLORS = [
  '#3b82f6','#f59e0b','#10b981','#ef4444','#8b5cf6',
  '#06b6d4','#f97316','#84cc16','#ec4899','#6366f1','#14b8a6'
];
