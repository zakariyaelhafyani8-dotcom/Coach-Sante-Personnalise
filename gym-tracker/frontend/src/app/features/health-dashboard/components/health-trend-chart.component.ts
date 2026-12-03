import { AfterViewInit, Component, ElementRef, Input, OnChanges, OnDestroy, SimpleChanges, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Chart, registerables } from 'chart.js';
import { HealthTrendDto } from '../models/health-dashboard.models';

Chart.register(...registerables);

@Component({
  selector: 'app-health-trend-chart',
  standalone: true,
  imports: [CommonModule],
  template: `<div class="chart-wrap" [attr.aria-label]="trend?.metric + ' trend'"><canvas #canvas role="img"></canvas></div><p class="sr-only" *ngFor="let p of trend?.points">{{ p.date }}: {{ p.dataAvailable ? p.value : 'unknown' }}{{ p.hasPartialNutritionData ? ', partial data' : '' }}</p>`,
  styles: [`.chart-wrap { position:relative; height:250px; }.sr-only { position:absolute; width:1px; height:1px; overflow:hidden; clip:rect(0,0,0,0); }`]
})
export class HealthTrendChartComponent implements AfterViewInit, OnChanges, OnDestroy {
  @ViewChild('canvas') canvas?: ElementRef<HTMLCanvasElement>;
  @Input() trend?: HealthTrendDto | null;
  private chart?: Chart; private ready = false;

  ngAfterViewInit(): void { this.ready = true; this.rebuild(); }
  ngOnChanges(changes: SimpleChanges): void { if (this.ready && changes['trend']) this.rebuild(); }
  ngOnDestroy(): void { this.chart?.destroy(); }

  private rebuild(): void {
    if (!this.canvas || !this.ready || !this.trend) { this.chart?.destroy(); return; }
    this.chart?.destroy();
    const points = this.trend.points ?? [];
    this.chart = new Chart(this.canvas.nativeElement, {
      type: 'line',
      data: {
        labels: points.map(p => p.date),
        datasets: [{
          label: `${this.trend.metric} (${this.trend.unit})`,
          data: points.map(p => p.dataAvailable ? p.value ?? null : null),
          borderColor: '#38bdf8',
          backgroundColor: 'rgba(56, 189, 248, .12)',
          spanGaps: false,
          tension: .25,
          fill: true,
          borderWidth: 2,
          pointRadius: 2.5,
          pointHoverRadius: 5,
          pointBackgroundColor: '#38bdf8'
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        interaction: { mode: 'index', intersect: false },
        scales: {
          y: { beginAtZero: false, grid: { color: 'rgba(148, 163, 184, 0.1)' }, ticks: { color: '#94a3b8' } },
          x: { grid: { display: false }, ticks: { color: '#94a3b8', maxTicksLimit: 8 } }
        },
        plugins: {
          legend: { labels: { color: '#94a3b8', usePointStyle: true } },
          tooltip: {
            backgroundColor: '#111c2e',
            borderColor: '#26364d',
            borderWidth: 1,
            titleColor: '#f1f5f9',
            bodyColor: '#94a3b8',
            padding: 10,
            callbacks: {
              label: context => `${context.parsed.y ?? 'inconnu'} ${this.trend?.unit ?? ''}`
            }
          }
        }
      }
    });
  }
}
