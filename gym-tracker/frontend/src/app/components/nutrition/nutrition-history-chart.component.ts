import { AfterViewInit, Component, ElementRef, Input, OnChanges, OnDestroy, SimpleChanges, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Chart, registerables } from 'chart.js';
import { NutritionHistoryDto } from '../../models/gym.models';

Chart.register(...registerables);

const COLORS: Record<string, string> = {
  calories: '#38bdf8',
  proteinG: '#8b5cf6',
  carbohydratesG: '#22c55e',
  fatG: '#f59e0b',
  fiberG: '#2dd4bf'
};

@Component({
  selector: 'app-nutrition-history-chart',
  standalone: true,
  imports: [CommonModule],
  template: `<div class="chart-container" [attr.aria-label]="'Graphique ' + label()"><canvas #canvas role="img"></canvas></div><p class="sr-only" *ngFor="let item of data">{{ item.date }}: {{ value(item) }}</p>`,
  styles: [`.chart-container { position:relative; height:250px; } .sr-only { position:absolute; width:1px; height:1px; overflow:hidden; clip:rect(0,0,0,0); }`]
})
export class NutritionHistoryChartComponent implements AfterViewInit, OnChanges, OnDestroy {
  @ViewChild('canvas') canvas?: ElementRef<HTMLCanvasElement>;
  @Input() data: NutritionHistoryDto[] = [];
  @Input() type: 'calories' | 'proteinG' | 'carbohydratesG' | 'fatG' | 'fiberG' = 'calories';

  private chart: Chart | null = null;
  private ready = false;

  ngAfterViewInit(): void { this.ready = true; this.rebuild(); }
  ngOnChanges(changes: SimpleChanges): void { if (this.ready && (changes['data'] || changes['type'])) this.rebuild(); }
  ngOnDestroy(): void { this.chart?.destroy(); }

  label(): string {
    return ({ calories: 'Calories', proteinG: 'Protéines', carbohydratesG: 'Glucides', fatG: 'Lipides', fiberG: 'Fibres' })[this.type];
  }

  private rebuild(): void {
    if (!this.canvas || !this.ready) return;
    this.chart?.destroy();
    const labels = this.data.map(item => item.date);
    const values = this.data.map(item => item[this.type] ?? null);
    const color = COLORS[this.type] ?? '#38bdf8';
    this.chart = new Chart(this.canvas.nativeElement, {
      type: 'line',
      data: {
        labels,
        datasets: [{
          label: this.label(),
          data: values,
          borderColor: color,
          backgroundColor: hexToRgba(color, 0.12),
          spanGaps: false,
          tension: 0.3,
          fill: true,
          pointRadius: 2.5,
          pointHoverRadius: 5,
          pointBackgroundColor: color,
          borderWidth: 2
        }]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        interaction: { mode: 'index', intersect: false },
        scales: {
          y: { beginAtZero: true, grid: { color: 'rgba(148, 163, 184, 0.1)' }, ticks: { color: '#94a3b8' } },
          x: { grid: { display: false }, ticks: { color: '#94a3b8', maxTicksLimit: 8 } }
        },
        plugins: {
          legend: { display: false },
          tooltip: {
            backgroundColor: '#111c2e',
            borderColor: '#26364d',
            borderWidth: 1,
            titleColor: '#f1f5f9',
            bodyColor: '#94a3b8',
            padding: 10,
            callbacks: {
              label: context => `${context.parsed.y ?? 'inconnu'} ${this.type === 'calories' ? 'kcal' : 'g'}`
            }
          }
        }
      }
    });
  }

  value(item: NutritionHistoryDto): string {
    const raw = item[this.type];
    return raw === null || raw === undefined ? 'inconnu' : `${raw}`;
  }
}

function hexToRgba(hex: string, alpha: number): string {
  const value = hex.replace('#', '');
  const r = parseInt(value.substring(0, 2), 16);
  const g = parseInt(value.substring(2, 4), 16);
  const b = parseInt(value.substring(4, 6), 16);
  return `rgba(${r}, ${g}, ${b}, ${alpha})`;
}
