import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LucideAngularModule, ArrowRight, Target, TriangleAlert } from 'lucide-angular';
import { AppShellComponent } from '../shell/app-shell.component';
import {
  ARCHIVE,
  AREA_PERFORMANCE,
  PerformanceLevel,
  STUDENT,
  SUGGESTIONS,
} from '../../core/mock/dashboard.data';

@Component({
  selector: 'app-home',
  imports: [RouterLink, LucideAngularModule, AppShellComponent],
  template: `
    <app-shell>
      <div class="mx-auto max-w-6xl">
        <h1 class="text-xl font-semibold text-ink">Bom te ver, {{ student.firstName }}</h1>
        <p class="mt-2 text-ink-muted">
          Você respondeu {{ student.answered }} questões. Veja onde está perdendo pontos.
        </p>

        <div class="mt-8 grid gap-4 sm:grid-cols-2">
          <div class="rounded-md border border-border bg-bg p-5">
            <div class="flex items-center gap-2 text-ink-muted">
              <lucide-icon [img]="TargetIcon" [size]="16" />
              <h2 class="text-sm font-medium">Taxa de acerto</h2>
            </div>
            <p class="mt-3 text-xl font-semibold text-ink">{{ student.accuracy }}%</p>
            <p class="mt-1 text-sm text-ink-muted">
              {{ correctTotal }} de {{ student.answered }} questões
            </p>
          </div>

          <div class="rounded-md border border-border bg-bg p-5">
            <div class="flex items-center gap-2 text-ink-muted">
              <lucide-icon [img]="AlertIcon" [size]="16" />
              <h2 class="text-sm font-medium">Área mais fraca</h2>
            </div>
            <p class="mt-3 text-xl font-semibold text-ink">{{ student.weakest.shortLabel }}</p>
            <p class="mt-1 text-sm text-danger-ink">
              {{ student.weakest.accuracy }}% de acerto · {{ student.weakest.answered }} questões
            </p>
          </div>
        </div>

        <div class="mt-6 grid gap-6 xl:grid-cols-[1.6fr_1fr]">
          <section class="rounded-md border border-border bg-bg" aria-labelledby="desempenho">
            <div class="border-b border-border px-5 py-4">
              <h2 id="desempenho" class="font-semibold text-ink">Desempenho por área</h2>
              <p class="mt-1 text-sm text-ink-muted">Da mais fraca para a mais forte.</p>
            </div>

            <ul class="divide-y divide-border">
              @for (area of areas; track area.discipline) {
                <li class="flex flex-wrap items-center gap-x-4 gap-y-3 px-5 py-4">
                  <div class="min-w-0 flex-1">
                    <p class="truncate font-medium text-ink">{{ area.shortLabel }}</p>
                    <p class="mt-0.5 truncate text-sm text-ink-muted">
                      {{ area.correct }} de {{ area.answered }} questões
                    </p>
                  </div>

                  <div class="flex w-full items-center gap-3 sm:w-56">
                    <div
                      aria-hidden="true"
                      class="h-1.5 flex-1 overflow-hidden rounded-full bg-primary-wash"
                    >
                      <div
                        class="h-full rounded-full"
                        [class]="barClass(area.level)"
                        [style.width.%]="area.accuracy"
                      ></div>
                    </div>
                    <span class="w-10 text-right text-sm font-medium text-ink"
                      >{{ area.accuracy }}%</span
                    >
                  </div>

                  <span
                    class="rounded-xs px-2 py-0.5 text-xs font-medium"
                    [class]="badgeClass(area.level)"
                    >{{ levelLabel(area.level) }}</span
                  >
                </li>
              }
            </ul>
          </section>

          <section class="rounded-md border border-border bg-bg" aria-labelledby="recomendado">
            <div class="border-b border-border px-5 py-4">
              <h2 id="recomendado" class="font-semibold text-ink">Recomendado para você</h2>
              <p class="mt-1 text-sm text-ink-muted">Escolhido pelo seu desempenho.</p>
            </div>

            <ul class="divide-y divide-border">
              @for (item of suggestions; track item.discipline + item.year) {
                <li class="flex items-center gap-3 px-5 py-3.5">
                  <div class="min-w-0 flex-1">
                    <p class="truncate text-sm font-medium text-ink">
                      {{ item.shortLabel }} · {{ item.year }}
                    </p>
                    <p class="mt-0.5 truncate text-xs text-ink-muted">
                      {{ item.remaining }} questões · {{ item.reason }}
                    </p>
                  </div>
                  <a
                    routerLink="/questoes"
                    class="inline-flex shrink-0 items-center gap-1 rounded-sm border border-border-strong px-2.5 py-1.5 text-xs font-medium text-ink transition-colors duration-150 hover:bg-primary-wash"
                  >
                    Praticar
                    <lucide-icon [img]="ArrowIcon" [size]="12" />
                  </a>
                </li>
              }
            </ul>

            <p class="border-t border-border px-5 py-3 text-xs text-ink-muted">
              {{ archive.totalQuestions }} questões oficiais · {{ archive.firstYear }}–{{
                archive.lastYear
              }}
            </p>
          </section>
        </div>
      </div>
    </app-shell>
  `,
})
export class HomeComponent {
  protected readonly student = STUDENT;
  protected readonly areas = AREA_PERFORMANCE;
  protected readonly suggestions = SUGGESTIONS;
  protected readonly archive = ARCHIVE;
  protected readonly correctTotal = AREA_PERFORMANCE.reduce((sum, a) => sum + a.correct, 0);

  protected readonly TargetIcon = Target;
  protected readonly AlertIcon = TriangleAlert;
  protected readonly ArrowIcon = ArrowRight;

  protected levelLabel(level: PerformanceLevel): string {
    return { forte: 'Forte', atencao: 'Atenção', critico: 'Crítico' }[level];
  }

  protected barClass(level: PerformanceLevel): string {
    return {
      forte: 'bg-success',
      atencao: 'bg-warning',
      critico: 'bg-danger',
    }[level];
  }

  protected badgeClass(level: PerformanceLevel): string {
    return {
      forte: 'bg-success-wash text-success-ink',
      atencao: 'bg-warning-wash text-warning-ink',
      critico: 'bg-danger-wash text-danger-ink',
    }[level];
  }
}
