import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

export interface Expense {
  id: number;
  title: string;
  amount: number;
  category: string;
  date: string;
  paymentMethod: string;
  note: string | null;
}

export interface ExpenseInput {
  title: string;
  amount: number;
  category: string;
  date: string;
  paymentMethod: string;
  note: string | null;
}

export interface CategoryTotal {
  category: string;
  total: number;
  count: number;
}

export interface DayTotal {
  date: string;
  total: number;
}

export interface Summary {
  month: string;
  total: number;
  count: number;
  budget: number | null;
  remaining: number | null;
  byCategory: CategoryTotal[];
  byDay: DayTotal[];
}

export interface Meta {
  categories: string[];
  paymentMethods: string[];
}

@Injectable({ providedIn: 'root' })
export class ExpenseService {
  private readonly http = inject(HttpClient);

  meta(): Observable<Meta> {
    return this.http.get<Meta>('/api/meta');
  }

  list(month: string, category: string, q: string): Observable<{ month: string; expenses: Expense[] }> {
    let params = new HttpParams().set('month', month);
    if (category) params = params.set('category', category);
    if (q) params = params.set('q', q);
    return this.http.get<{ month: string; expenses: Expense[] }>('/api/expenses', { params });
  }

  create(input: ExpenseInput): Observable<{ expense: Expense }> {
    return this.http.post<{ expense: Expense }>('/api/expenses', input);
  }

  update(id: number, input: ExpenseInput): Observable<{ expense: Expense }> {
    return this.http.put<{ expense: Expense }>(`/api/expenses/${id}`, input);
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`/api/expenses/${id}`);
  }

  summary(month: string): Observable<Summary> {
    return this.http.get<Summary>('/api/summary', { params: new HttpParams().set('month', month) });
  }

  setBudget(month: string, amount: number | null): Observable<{ month: string; amount: number | null }> {
    return this.http.put<{ month: string; amount: number | null }>('/api/budget', { month, amount });
  }

  exportUrl(month: string): string {
    return `/api/export.csv?month=${encodeURIComponent(month)}`;
  }
}
