import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AiService } from '../../services/ai.service';
import { AiExercise, AiHealth, CoachMessage } from '../../models/gym.models';

@Component({
  selector: 'app-coach',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="container">
      <div class="header-section">
        <div>
          <h1 class="page-title">AI Coach</h1>
          <p class="page-subtitle">Ask in French or English — NLP parses your request and the recommender finds the best exercises</p>
        </div>
        <div class="health-strip">
          <span *ngFor="let s of services" class="health-chip" [class.online]="isOnline(s.key)">
            <i class="fa-solid fa-circle"></i> {{ s.label }}
          </span>
        </div>
      </div>

      <div class="grid grid-cols-3 gap-6 coach-grid">
        <div class="card chat-card col-span-2">
          <div class="chat-header">
            <h3><i class="fa-solid fa-robot text-primary"></i> Conversation</h3>
            <span class="badge badge-LEGS">{{ messages().length }} messages</span>
          </div>

          <div class="chat-stream" tabindex="0" role="region" aria-label="Conversation">
            <div *ngFor="let msg of messages()" class="chat-row" [class.mine]="msg.sender === 'USER'">
              <div class="avatar">{{ msg.sender === 'USER' ? 'YO' : 'AI' }}</div>
              <div class="bubble">
                <span class="bubble-sender">{{ msg.sender === 'COACH' ? 'Coach IA' : 'You' }}
                  <small *ngIf="msg.parsedIntent">· {{ msg.parsedIntent }}</small>
                </span>
                <p>{{ msg.message }}</p>
                <small class="bubble-time">{{ formatTime(msg.createdAt) }}</small>
              </div>
            </div>
            <div *ngIf="messages().length === 0 && !sending()" class="empty-chat">
              <i class="fa-solid fa-comments"></i>
              <p>Ask a question to start: “I want to train legs at home with dumbbells”.</p>
            </div>
            <div *ngIf="sending()" class="chat-row">
              <div class="avatar">AI</div>
              <div class="bubble typing"><i class="fa-solid fa-ellipsis"></i> Thinking…</div>
            </div>
          </div>

          <div class="quick-prompts">
            <button *ngFor="let prompt of quickPrompts" type="button" class="prompt-chip" (click)="usePrompt(prompt)">
              {{ prompt }}
            </button>
          </div>

          <p *ngIf="error()" class="error-banner"><i class="fa-solid fa-triangle-exclamation"></i> {{ error() }}</p>

          <form class="chat-form" (ngSubmit)="send()">
            <input class="form-control" type="text" name="draft" [(ngModel)]="draft"
                   placeholder="Describe your workout goal, equipment, injuries…" />
            <button type="submit" class="btn btn-primary" [disabled]="!draft.trim() || sending()">
              <i class="fa-solid fa-paper-plane"></i> Send
            </button>
          </form>
        </div>

        <div class="flex-col gap-4">
          <div class="card rec-card">
            <div class="rec-header">
              <h3><i class="fa-solid fa-dumbbell text-primary"></i> Last Recommendations</h3>
              <span class="badge badge-BACK">{{ recommendations().length }}</span>
            </div>
            <div *ngFor="let ex of recommendations()" class="rec-item">
              <img *ngIf="ex.image_url" [src]="ex.image_url" [alt]="ex.name" class="rec-thumb" loading="lazy" (error)="onImageError($event)" />
              <div class="rec-body">
                <div class="rec-top">
                  <span class="rec-name">{{ ex.name }}</span>
                  <span class="rec-score" *ngIf="ex.score !== undefined">{{ ex.score | number:'1.2-2' }}</span>
                </div>
                <span class="badge badge-equipment" *ngIf="ex.matched">{{ ex.matched }}</span>
                <p *ngIf="ex.description" class="rec-desc">{{ ex.description }}</p>
              </div>
            </div>
            <p *ngIf="recommendations().length === 0" class="hint">Recommendations from your latest chat will appear here.</p>
          </div>

          <div class="card tips-card">
            <h3><i class="fa-solid fa-lightbulb text-amber"></i> How it works</h3>
            <ol>
              <li>NLP service parses intent, muscles, equipment and constraints.</li>
              <li>Exercise service ranks exercises with the ML recommender.</li>
              <li>Every exchange is saved to your coaching history.</li>
            </ol>
          </div>
        </div>
      </div>
    </div>
  `,
  styles: [`
    .header-section { display: flex; align-items: flex-start; justify-content: space-between; flex-wrap: wrap; gap: 1rem; margin-bottom: 1.5rem; }
    .page-title { font-size: 2rem; color: #fff; }
    .page-subtitle { color: var(--text-muted); font-size: 0.95rem; max-width: 760px; }
    .health-strip { display: flex; flex-wrap: wrap; gap: 0.4rem; }
    .health-chip { font-size: 0.7rem; font-weight: 700; text-transform: uppercase; padding: 0.3rem 0.6rem; border-radius: 9999px; background: rgba(239,68,68,0.12); color: #f87171; border: 1px solid rgba(239,68,68,0.25); }
    .health-chip i { font-size: 0.55rem; margin-right: 0.3rem; }
    .health-chip.online { background: rgba(56, 189, 248, 0.12); color: #38bdf8; border-color: rgba(56, 189, 248, 0.25); }
    .coach-grid { align-items: start; }
    .col-span-2 { grid-column: span 2; }
    .chat-card { padding: 0; overflow: hidden; display: flex; flex-direction: column; height: 680px; }
    .chat-header { display: flex; align-items: center; justify-content: space-between; padding: 1rem 1.25rem; border-bottom: 1px solid var(--border-color); }
    .chat-header h3 { font-size: 1.1rem; color: #fff; display: flex; align-items: center; gap: 0.5rem; }
    .chat-stream { flex: 1; overflow-y: auto; padding: 1.25rem; display: flex; flex-direction: column; gap: 1rem; }
    .chat-row { display: flex; gap: 0.75rem; align-items: flex-start; max-width: 85%; }
    .chat-row.mine { align-self: flex-end; flex-direction: row-reverse; }
    .avatar { width: 34px; height: 34px; border-radius: 50%; flex-shrink: 0; display: flex; align-items: center; justify-content: center; font-size: 0.7rem; font-weight: 800; color: #fff; background: linear-gradient(135deg, #8b5cf6, #8b5cf6); }
    .chat-row.mine .avatar { background: linear-gradient(135deg, #38bdf8, #0ea5e9); }
    .bubble { background: rgba(255,255,255,0.04); border: 1px solid var(--border-color); border-radius: var(--radius-md); padding: 0.7rem 0.9rem; }
    .chat-row.mine .bubble { background: rgba(56, 189, 248, 0.1); border-color: rgba(56, 189, 248, 0.25); }
    .bubble-sender { font-size: 0.7rem; font-weight: 700; text-transform: uppercase; color: var(--primary); letter-spacing: 0.05em; }
    .bubble-sender small { color: var(--text-dim); text-transform: none; letter-spacing: 0; }
    .bubble p { font-size: 0.9rem; color: var(--text-main); margin-top: 0.3rem; white-space: pre-wrap; }
    .bubble-time { display: block; font-size: 0.65rem; color: var(--text-dim); margin-top: 0.35rem; }
    .typing { color: var(--text-muted); font-size: 0.85rem; }
    .empty-chat { text-align: center; margin: auto; color: var(--text-dim); }
    .empty-chat i { font-size: 2.5rem; }
    .empty-chat p { font-size: 0.9rem; margin-top: 0.75rem; }
    .quick-prompts { display: flex; gap: 0.4rem; overflow-x: auto; padding: 0.75rem 1.25rem 0; }
    .prompt-chip { background: rgba(139, 92, 246, 0.1); border: 1px solid rgba(139, 92, 246, 0.3); color: #c4b5fd; border-radius: 9999px; padding: 0.35rem 0.75rem; font-size: 0.75rem; cursor: pointer; white-space: nowrap; }
    .error-banner { margin: 0.5rem 1.25rem; color: #f87171; font-size: 0.8rem; }
    .chat-form { display: flex; gap: 0.75rem; padding: 1rem 1.25rem 1.25rem; }
    .rec-card, .tips-card { padding: 1.25rem; }
    .rec-header { display: flex; align-items: center; justify-content: space-between; margin-bottom: 1rem; }
    .rec-header h3, .tips-card h3 { font-size: 1rem; color: #fff; display: flex; align-items: center; gap: 0.5rem; }
    .rec-item { border-top: 1px solid var(--border-color); padding: 0.75rem 0; display: flex; gap: 0.75rem; align-items: flex-start; }
    .rec-thumb { width: 64px; height: 64px; object-fit: cover; border-radius: var(--radius-sm); flex-shrink: 0; background: rgba(255,255,255,0.05); }
    .rec-body { flex: 1; min-width: 0; }
    .rec-top { display: flex; justify-content: space-between; gap: 0.5rem; }
    .rec-name { font-weight: 700; font-size: 0.9rem; color: #fff; }
    .rec-score { color: #38bdf8; font-weight: 700; font-size: 0.85rem; }
    .rec-desc { font-size: 0.75rem; color: var(--text-dim); margin-top: 0.35rem; }
    .hint { font-size: 0.8rem; color: var(--text-dim); }
    .tips-card ol { margin: 0.75rem 0 0 1.1rem; color: var(--text-muted); font-size: 0.8rem; }
    .tips-card li { margin-bottom: 0.4rem; }
    @media (max-width: 1024px) { .coach-grid { grid-template-columns: 1fr; } .col-span-2 { grid-column: auto; } .chat-card { height: 560px; } }
  `]
})
export class CoachComponent implements OnInit {
  private aiService = inject(AiService);

  messages = signal<CoachMessage[]>([]);
  recommendations = signal<AiExercise[]>([]);
  health = signal<AiHealth | null>(null);
  sending = signal(false);
  error = signal<string | null>(null);
  draft = '';

  services: { label: string; key: 'nlp' | 'exercise' | 'nutrition' | 'lifestyle' }[] = [
    { label: 'NLP', key: 'nlp' },
    { label: 'Exercises', key: 'exercise' },
    { label: 'Nutrition', key: 'nutrition' },
    { label: 'Lifestyle', key: 'lifestyle' }
  ];

  quickPrompts = [
    'Leg workout with dumbbells at home',
    'Upper body hypertrophy, no equipment',
    'Full body session for a beginner, 30 minutes',
    'Back and biceps with barbell'
  ];

  ngOnInit(): void {
    this.loadChat();
    this.loadHealth();
  }

  loadChat(): void {
    this.aiService.getChat().subscribe({
      next: items => this.messages.set(items),
      error: () => this.error.set('Could not load the coach conversation.')
    });
  }

  loadHealth(): void {
    this.aiService.getHealth().subscribe({
      next: status => this.health.set(status),
      error: () => this.health.set(null)
    });
  }

  usePrompt(prompt: string): void {
    this.draft = prompt;
  }

  send(): void {
    const text = this.draft.trim();
    if (!text || this.sending()) return;

    const now = new Date().toISOString();
    this.messages.update(prev => [...prev, { sender: 'USER', message: text, createdAt: now }]);
    this.draft = '';
    this.sending.set(true);
    this.error.set(null);

    this.aiService.coach({ message: text, topN: 5, lambda: 0.7 }).subscribe({
      next: response => {
        this.recommendations.set(response.recommendations || []);
        this.messages.update(prev => [...prev, {
          sender: 'COACH',
          message: response.reply,
          parsedIntent: response.parsed?.intent,
          createdAt: response.timestamp || now
        }]);
        this.sending.set(false);
      },
      error: err => {
        this.error.set(err?.error?.message || 'The coach service is unavailable right now.');
        this.sending.set(false);
      }
    });
  }

  isOnline(key: 'nlp' | 'exercise' | 'nutrition' | 'lifestyle'): boolean {
    const status = this.health()?.[key];
    return status ? status['status'] === 'ok' || status['status'] === 'healthy' || status['status'] === 'up' : false;
  }

  formatTime(value?: string): string {
    if (!value) return '';
    const date = new Date(value);
    return isNaN(date.getTime()) ? '' : date.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
  }

  onImageError(event: Event): void {
    (event.target as HTMLImageElement).style.display = 'none';
  }
}
