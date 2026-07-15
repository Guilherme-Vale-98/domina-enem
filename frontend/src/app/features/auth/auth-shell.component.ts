import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-auth-shell',
  imports: [RouterLink],
  template: `
    <div
      class="grid min-h-dvh bg-bg lg:grid-cols-[52%_48%] xl:grid-cols-[58%_42%] 2xl:grid-cols-[62%_38%]"
    >
      <div
        aria-hidden="true"
        class="hidden bg-surface bg-[url('/img/estudantes.jpg')] bg-cover bg-top lg:block"
      ></div>

      <div class="flex flex-col px-6 py-10 sm:px-10">
        <div class="mx-auto flex w-full max-w-104 flex-1 flex-col">
          <a routerLink="/entrar" class="w-fit rounded-xs text-lg font-semibold text-ink">
            Domina<span class="ml-1.5 tracking-[0.04em] text-primary">ENEM</span>
          </a>

          <main class="flex flex-1 flex-col justify-center py-12">
            <ng-content />
          </main>

          <p class="text-xs text-ink-muted">Questões oficiais do ENEM, de 2009 a 2023.</p>
        </div>
      </div>
    </div>
  `,
})
export class AuthShellComponent {}
