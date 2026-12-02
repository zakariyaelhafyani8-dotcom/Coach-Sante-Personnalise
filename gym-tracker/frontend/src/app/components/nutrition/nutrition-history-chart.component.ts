import { AfterViewInit, Component, ElementRef, Input, OnChanges, OnDestroy, SimpleChanges, ViewChild } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Chart, registerables } from 'chart.js';
import { NutritionHistoryDto } from '../../models/gym.models';

Chart.register(...registerables);

@Component({
  selector: 'app-nutrition-history-chart',
  standalone: true,
  imports: [CommonModule],
  template: `<div class="chart-container" [attr.aria-label]="'Graphique ' + type"><canvas #canvas></canvas></div><p class="sr-only" *ngFor="let item of data">{{ item.date }}: {{ value(item) }}</p>`,
  styles: [`.chart-container { position:relative; height:260px; } .sr-only { position:absolute; width:1px; height:1px; overflow:hidden; clip:rect(0,0,0,0); }`]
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

  private rebuild(): void {
    if (!this.canvas || !this.ready) return;
    this.chart?.destroy();
    const labels = this.data.map(item => item.date);
    const values = this.data.map(item => item[this.type] ?? null);
    this.chart = new Chart(this.canvas.nativeElement, {
      type: 'line',
      data: { labels, datasets: [{ label: this.type, data: values, borderColor: '#10b981', backgroundColor: 'rgba(16,185,129,.12)', spanGaps: true, tension: .25, fill: true }] },
      options: { responsive: true, maintainAspectRatio: false, scales: { y: { beginAtZero: true, ticks: { color: '#9ca3af' } }, x: { ticks: { color: '#9ca3af' } } }, plugins: { legend: { labels: { color: '#d1d5db' } } } }
    });
  }

  value(item: NutritionHistoryDto): string { return item[this.type] === null || item[this.type] === undefined ? 'inconnu' : `${item[this.type]}`; }
}
