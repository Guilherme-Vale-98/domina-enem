import { Component, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';
import {
  LucideAngularModule,
  BookOpenCheck,
  ChartNoAxesColumn,
  FileText,
  House,
  LogOut,
  Menu,
  Moon,
  Search,
  Settings,
  Sun,
  X,
} from 'lucide-angular';
import { STUDENT } from '../../core/mock/dashboard.data';
import { ThemeService } from '../../core/theme/theme.service';

interface NavItem {
  label: string;
  route: string;
  icon: typeof House;
}

@Component({
  selector: 'app-shell',
  imports: [RouterLink, RouterLinkActive, LucideAngularModule],
  template: `
    <div class="min-h-dvh bg-surface lg:grid lg:grid-cols-[280px_1fr]">
      @if (menuOpen()) {
        <button
          type="button"
          aria-label="Fechar menu"
          class="fixed inset-0 z-20 bg-ink/40 lg:hidden"
          (click)="menuOpen.set(false)"
        ></button>
      }

      <aside
        class="fixed inset-y-0 left-0 z-30 flex w-70 -translate-x-full flex-col border-r border-border bg-bg transition-transform duration-200 ease-out-quart lg:static lg:z-auto lg:translate-x-0"
        [class.translate-x-0]="menuOpen()"
      >
        <div class="flex h-[74px] items-center justify-between px-6">
          <a routerLink="/inicio" class="rounded-xs text-lg font-semibold text-ink">
            Domina<span class="ml-1.5 tracking-[0.04em] text-primary">ENEM</span>
          </a>
          <button
            type="button"
            aria-label="Fechar menu"
            class="rounded-sm p-1 text-ink-muted hover:text-ink lg:hidden"
            (click)="menuOpen.set(false)"
          >
            <lucide-icon [img]="XIcon" [size]="20" />
          </button>
        </div>

        <nav aria-label="Principal" class="flex flex-1 flex-col gap-1 px-4 py-4">
          @for (item of nav; track item.route) {
            <a
              [routerLink]="item.route"
              routerLinkActive="bg-primary text-on-primary"
              #rla="routerLinkActive"
              [attr.aria-current]="rla.isActive ? 'page' : null"
              (click)="menuOpen.set(false)"
              class="flex items-center gap-3 rounded-sm px-3 py-2.5 text-sm font-medium text-ink-muted transition-colors duration-150 hover:bg-primary-wash hover:text-ink"
            >
              <lucide-icon [img]="item.icon" [size]="18" />
              {{ item.label }}
            </a>
          }
        </nav>

        <div class="flex flex-col gap-1 border-t border-border px-4 py-4">
          @for (item of footerNav; track item.route) {
            <a
              [routerLink]="item.route"
              class="flex items-center gap-3 rounded-sm px-3 py-2.5 text-sm font-medium text-ink-muted transition-colors duration-150 hover:bg-primary-wash hover:text-ink"
            >
              <lucide-icon [img]="item.icon" [size]="18" />
              {{ item.label }}
            </a>
          }
        </div>
      </aside>

      <div class="flex min-w-0 flex-col">
        <header
          class="flex h-[74px] items-center gap-4 border-b border-border bg-bg px-4 sm:px-6"
        >
          <button
            type="button"
            aria-label="Abrir menu"
            class="rounded-sm p-2 text-ink-muted hover:text-ink lg:hidden"
            (click)="menuOpen.set(true)"
          >
            <lucide-icon [img]="MenuIcon" [size]="20" />
          </button>

          <label class="relative min-w-0 flex-1 sm:max-w-96">
            <span class="sr-only">Buscar questões</span>
            <lucide-icon
              [img]="SearchIcon"
              [size]="16"
              class="pointer-events-none absolute top-1/2 left-3 -translate-y-1/2 text-ink-faint"
            />
            <input
              type="search"
              placeholder="Buscar questões"
              class="w-full rounded-sm border border-border-strong bg-surface py-2 pr-3 pl-9 text-sm text-ink placeholder:text-ink-faint"
            />
          </label>

          <div class="ml-auto flex items-center gap-3">
            <button
              type="button"
              (click)="theme.toggle()"
              [attr.aria-pressed]="theme.isDark()"
              [attr.aria-label]="theme.isDark() ? 'Usar tema claro' : 'Usar tema escuro'"
              class="grid size-9 place-items-center rounded-sm text-ink-muted transition-colors duration-150 hover:bg-primary-wash hover:text-ink"
            >
              <lucide-icon [img]="theme.isDark() ? SunIcon : MoonIcon" [size]="18" />
            </button>

            <span
              aria-hidden="true"
              class="grid size-9 place-items-center rounded-full bg-primary-wash text-sm font-semibold text-primary"
              >{{ initial }}</span
            >
            <span class="hidden text-sm font-medium text-ink sm:block">{{ student.firstName }}</span>
          </div>
        </header>

        <main class="min-w-0 flex-1 bg-surface px-4 py-8 sm:px-6 lg:px-8">
          <ng-content />
        </main>
      </div>
    </div>
  `,
})
export class AppShellComponent {
  protected readonly theme = inject(ThemeService);
  protected readonly student = STUDENT;
  protected readonly initial = STUDENT.firstName.charAt(0);
  protected readonly menuOpen = signal(false);

  protected readonly XIcon = X;
  protected readonly MenuIcon = Menu;
  protected readonly SearchIcon = Search;
  protected readonly SunIcon = Sun;
  protected readonly MoonIcon = Moon;

  protected readonly nav: NavItem[] = [
    { label: 'Início', route: '/inicio', icon: House },
    { label: 'Questões', route: '/questoes', icon: FileText },
    { label: 'Simulados', route: '/simulados', icon: BookOpenCheck },
    { label: 'Desempenho', route: '/desempenho', icon: ChartNoAxesColumn },
  ];

  protected readonly footerNav: NavItem[] = [
    { label: 'Configurações', route: '/configuracoes', icon: Settings },
    { label: 'Sair', route: '/entrar', icon: LogOut },
  ];
}
