import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { FieldMessages, TextFieldComponent } from '../../shared/ui/text-field.component';
import { AuthShellComponent } from './auth-shell.component';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink, AuthShellComponent, TextFieldComponent],
  template: `
    <app-auth-shell>
      <h1 class="text-xl font-semibold text-ink">Que bom te ver de novo</h1>
      <p class="mt-3 text-ink-muted">Continue de onde você parou.</p>

      <form [formGroup]="form" (ngSubmit)="submit()" class="mt-10 grid gap-6" novalidate>
        @if (formError()) {
          <p
            role="alert"
            class="rounded-sm border border-danger bg-danger-wash px-4 py-3 text-sm text-danger-ink"
          >
            {{ formError() }}
          </p>
        }

        <app-text-field
          fieldId="email"
          label="E-mail"
          type="email"
          autocomplete="email"
          [control]="emailControl"
          [messages]="emailMessages"
        />

        <app-text-field
          fieldId="senha"
          label="Senha"
          type="password"
          autocomplete="current-password"
          [revealable]="true"
          [control]="passwordControl"
          [messages]="passwordMessages"
        />

        <button
          type="submit"
          [disabled]="submitting()"
          [attr.aria-busy]="submitting()"
          class="mt-2 inline-flex min-h-12 w-full items-center justify-center rounded-sm bg-primary px-5 text-base font-medium text-on-primary transition-colors duration-150 ease-out-quart hover:bg-primary-hover active:bg-primary-active disabled:cursor-not-allowed disabled:opacity-60"
        >
          {{ submitting() ? 'Entrando…' : 'Entrar' }}
        </button>
      </form>

      <p class="mt-10 text-sm text-ink-muted">
        Ainda não tem conta?
        <a
          routerLink="/criar-conta"
          class="rounded-xs font-medium text-primary underline underline-offset-2 hover:text-primary-hover"
          >Criar conta</a
        >
      </p>
    </app-auth-shell>
  `,
})
export class LoginComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly submitting = signal(false);
  protected readonly formError = signal<string | null>(null);

  protected readonly emailControl = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.email],
  });

  protected readonly passwordControl = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required],
  });

  protected readonly form = new FormGroup({
    email: this.emailControl,
    password: this.passwordControl,
  });

  protected readonly emailMessages: FieldMessages = {
    required: 'Informe seu e-mail.',
    email: 'Esse e-mail não parece válido.',
  };

  protected readonly passwordMessages: FieldMessages = {
    required: 'Informe sua senha.',
  };

  protected submit(): void {
    this.formError.set(null);

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.submitting.set(true);
    this.auth.login(this.form.getRawValue()).subscribe({
      next: () => {
        this.submitting.set(false);
        this.router.navigateByUrl('/');
      },
      error: (error: unknown) => {
        this.submitting.set(false);
        this.formError.set(this.messageFor(error));
      },
    });
  }

  private messageFor(error: unknown): string {
    const status = (error as { status?: number })?.status;
    if (status === 401 || status === 400) {
      return 'E-mail ou senha incorretos.';
    }
    return 'Não foi possível entrar agora. Tente novamente em instantes.';
  }
}
