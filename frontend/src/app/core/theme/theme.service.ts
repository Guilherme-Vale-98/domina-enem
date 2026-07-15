import { DOCUMENT } from '@angular/common';
import { Injectable, afterNextRender, inject, signal } from '@angular/core';

const STORAGE_KEY = 'theme';

@Injectable({ providedIn: 'root' })
export class ThemeService {
  private readonly doc = inject(DOCUMENT);

  readonly isDark = signal(false);
  readonly ready = signal(false);

  constructor() {
    afterNextRender(() => {
      this.isDark.set(this.resolveInitial());
      this.ready.set(true);
    });
  }

  toggle(): void {
    const next = !this.isDark();
    this.isDark.set(next);
    this.doc.documentElement.dataset['theme'] = next ? 'dark' : 'light';
    try {
      localStorage.setItem(STORAGE_KEY, next ? 'dark' : 'light');
    } catch {
      return;
    }
  }

  private resolveInitial(): boolean {
    const stored = this.readStored();
    if (stored) {
      return stored === 'dark';
    }
    return this.doc.defaultView?.matchMedia('(prefers-color-scheme: dark)').matches ?? false;
  }

  private readStored(): string | null {
    try {
      const value = localStorage.getItem(STORAGE_KEY);
      return value === 'dark' || value === 'light' ? value : null;
    } catch {
      return null;
    }
  }
}
