/**
 * charts.js - Lightweight Vanilla CSS Charts (Bar and Conic-Gradient Donut)
 */
export function createDonutChart(slices = []) {
  // slices: [{ label, value, color }]
  const total = slices.reduce((sum, s) => sum + s.value, 0);
  const container = document.createElement('div');
  container.className = 'donut-chart-box';

  const donut = document.createElement('div');
  donut.className = 'donut-circle';

  let currentPercent = 0;
  const gradientParts = [];

  slices.forEach(s => {
    const pct = total > 0 ? (s.value / total) * 100 : 0;
    const start = currentPercent;
    const end = currentPercent + pct;
    gradientParts.push(`${s.color} ${start.toFixed(1)}% ${end.toFixed(1)}%`);
    currentPercent = end;
  });

  donut.style.setProperty('--donut-slices', gradientParts.join(', ') || '#E2E8F0 0% 100%');

  const legend = document.createElement('div');
  legend.className = 'chart-legend';

  slices.forEach(s => {
    const item = document.createElement('div');
    item.className = 'legend-item';

    const colorBox = document.createElement('div');
    colorBox.className = 'legend-color';
    colorBox.style.backgroundColor = s.color;

    const text = document.createElement('span');
    const pct = total > 0 ? Math.round((s.value / total) * 100) : 0;
    text.textContent = `${s.label}: ${s.value} (${pct}%)`;

    item.appendChild(colorBox);
    item.appendChild(text);
    legend.appendChild(item);
  });

  container.appendChild(donut);
  container.appendChild(legend);
  return container;
}

export function createBarChart(bars = [], maxVal = null) {
  // bars: [{ label, value, displayValue, color }]
  const highest = maxVal || Math.max(...bars.map(b => b.value), 1);
  const container = document.createElement('div');
  container.className = 'bar-chart-box';

  bars.forEach(b => {
    const row = document.createElement('div');
    row.className = 'bar-row';

    const labelGroup = document.createElement('div');
    labelGroup.className = 'bar-label-group';

    const lbl = document.createElement('span');
    lbl.textContent = b.label;

    const val = document.createElement('span');
    val.textContent = b.displayValue || b.value;

    labelGroup.appendChild(lbl);
    labelGroup.appendChild(val);

    const track = document.createElement('div');
    track.className = 'bar-track';

    const fill = document.createElement('div');
    fill.className = 'bar-fill';
    fill.style.backgroundColor = b.color || 'var(--color-accent)';
    const pct = Math.min(100, (b.value / highest) * 100);
    fill.style.width = `${pct}%`;

    track.appendChild(fill);
    row.appendChild(labelGroup);
    row.appendChild(track);
    container.appendChild(row);
  });

  return container;
}
