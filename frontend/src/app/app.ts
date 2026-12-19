import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Expense, ExpenseInput, ExpenseService, Summary } from './expense.service';

@Component({
  selector: 'app-root',
  imports: [CommonModule, FormsModule],
  templateUrl: './app.html',
  styleUrl: './app.css',
})
export class App implements OnInit {
  private readonly api = inject(ExpenseService);

  readonly month = signal(this.currentMonth());
  readonly expenses = signal<Expense[]>([]);
  readonly summary = signal<Summary | null>(null);
  readonly categories = signal<string[]>([]);
  readonly paymentMethods = signal<string[]>([]);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly editingId = signal<number | null>(null);

  search = '';
  filterCategory = '';
  budgetInput: number | null = null;

  form: ExpenseInput = this.emptyForm();

  readonly budgetPercent = computed(() => {
    const s = this.summary();
    if (!s || !s.budget || s.budget <= 0) return 0;
    return Math.min(100, Math.round((s.total / s.budget) * 100));
  });

  readonly maxCategoryTotal = computed(() => {
    const s = this.summary();
    if (!s || s.byCategory.length === 0) return 0;
    return Math.max(...s.byCategory.map((c) => c.total));
  });

  readonly maxDayTotal = computed(() => {
    const s = this.summary();
    if (!s || s.byDay.length === 0) return 0;
    return Math.max(...s.byDay.map((d) => d.total));
  });

  ngOnInit(): void {
    this.api.meta().subscribe({
      next: (meta) => {
        this.categories.set(meta.categories);
        this.paymentMethods.set(meta.paymentMethods);
        if (!this.form.category && meta.categories.length) this.form.category = meta.categories[0];
        if (!this.form.paymentMethod && meta.paymentMethods.length) {
          this.form.paymentMethod = meta.paymentMethods[0];
        }
      },
      error: () => this.error.set('Could not load categories. Is the backend running?'),
    });
    this.reload();
  }

  reload(): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.list(this.month(), this.filterCategory, this.search.trim()).subscribe({
      next: (res) => {
        this.expenses.set(res.expenses);
        this.loading.set(false);
      },
      error: (err) => {
        this.loading.set(false);
        this.error.set(this.message(err, 'Could not load expenses'));
      },
    });
    this.api.summary(this.month()).subscribe({
      next: (s) => {
        this.summary.set(s);
        this.budgetInput = s.budget;
      },
      error: () => undefined,
    });
  }

  changeMonth(delta: number): void {
    const [y, m] = this.month().split('-').map(Number);
    const d = new Date(y, m - 1 + delta, 1);
    this.month.set(`${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}`);
    this.cancelEdit();
    this.reload();
  }

  goToCurrentMonth(): void {
    this.month.set(this.currentMonth());
    this.reload();
  }

  monthLabel(): string {
    const [y, m] = this.month().split('-').map(Number);
    return new Date(y, m - 1, 1).toLocaleDateString('en-IN', { month: 'long', year: 'numeric' });
  }

  submit(): void {
    const input: ExpenseInput = {
      ...this.form,
      title: this.form.title.trim(),
      amount: Number(this.form.amount),
      note: this.form.note?.trim() ? this.form.note.trim() : null,
    };
    if (!input.title || !(input.amount > 0) || !input.date) {
      this.error.set('Please enter a title, an amount greater than zero, and a date.');
      return;
    }
    const id = this.editingId();
    const request = id === null ? this.api.create(input) : this.api.update(id, input);
    request.subscribe({
      next: () => {
        this.cancelEdit();
        this.reload();
      },
      error: (err) => this.error.set(this.message(err, 'Could not save the expense')),
    });
  }

  edit(expense: Expense): void {
    this.editingId.set(expense.id);
    this.form = {
      title: expense.title,
      amount: expense.amount,
      category: expense.category,
      date: expense.date,
      paymentMethod: expense.paymentMethod,
      note: expense.note ?? '',
    };
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  cancelEdit(): void {
    this.editingId.set(null);
    this.form = this.emptyForm();
    if (this.categories().length) this.form.category = this.categories()[0];
    if (this.paymentMethods().length) this.form.paymentMethod = this.paymentMethods()[0];
  }

  remove(expense: Expense): void {
    if (!window.confirm(`Delete "${expense.title}" (${this.inr(expense.amount)})?`)) return;
    this.api.delete(expense.id).subscribe({
      next: () => this.reload(),
      error: (err) => this.error.set(this.message(err, 'Could not delete the expense')),
    });
  }

  saveBudget(): void {
    const amount = this.budgetInput === null || this.budgetInput === undefined || (this.budgetInput as unknown) === ''
      ? null
      : Number(this.budgetInput);
    this.api.setBudget(this.month(), amount).subscribe({
      next: () => this.reload(),
      error: (err) => this.error.set(this.message(err, 'Could not save the budget')),
    });
  }

  exportCsv(): void {
    window.location.href = this.api.exportUrl(this.month());
  }

  inr(value: number | null | undefined): string {
    if (value === null || value === undefined) return '—';
    return '₹' + value.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
  }

  dayLabel(date: string): string {
    return new Date(date + 'T00:00:00').toLocaleDateString('en-IN', { day: 'numeric', month: 'short' });
  }

  barWidth(total: number, max: number): string {
    if (!max) return '0%';
    return Math.max(2, Math.round((total / max) * 100)) + '%';
  }

  private emptyForm(): ExpenseInput {
    return {
      title: '',
      amount: null as unknown as number,
      category: '',
      date: new Date().toISOString().slice(0, 10),
      paymentMethod: '',
      note: '',
    };
  }

  private currentMonth(): string {
    const now = new Date();
    return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}`;
  }

  private message(err: unknown, fallback: string): string {
    const e = err as { error?: { error?: string } };
    return e?.error?.error ?? fallback;
  }
}
