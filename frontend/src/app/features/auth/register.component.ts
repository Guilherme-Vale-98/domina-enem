import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth/auth.service';
import { FieldMessages, TextFieldComponent } from '../../shared/ui/text-field.component';
import { AuthShellComponent } from './auth-shell.component';

@Component({
  selector: 'app-register',
  imports: [ReactiveFormsModule, RouterLink, AuthShellComponent, TextFieldComponent],
  template: `
    <app-auth-shell>
      <h1 class="text-xl font-semibold text-ink">Criar conta</h1>
      <p class="mt-3 text-ink-muted">
        Pratique com provas reais e descubra onde você está perdendo pontos.
      </p>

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
          fieldId="nome"
          label="Nome"
          autocomplete="name"
          [control]="nameControl"
          [messages]="nameMessages"
        />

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
          autocomplete="new-password"
          hint="Ao menos 8 caracteres."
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
          {{ submitting() ? 'Criando conta…' : 'Criar conta' }}
        </button>
      </form>

      <p class="mt-10 text-sm text-ink-muted">
        Já tem conta?
        <a
          routerLink="/entrar"
          class="rounded-xs font-medium text-primary underline underline-offset-2 hover:text-primary-hover"
          >Entrar</a
        >
      </p>
    </app-auth-shell>
  `,
})
export class RegisterComponent {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly submitting = signal(false);
  protected readonly formError = signal<string | null>(null);

  protected readonly nameControl = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required],
  });

  protected readonly emailControl = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.email],
  });

  protected readonly passwordControl = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.minLength(8)],
  });

  protected readonly form = new FormGroup({
    name: this.nameControl,
    email: this.emailControl,
    password: this.passwordControl,
  });

  protected readonly nameMessages: FieldMessages = {
    required: 'Informe seu nome.',
  };

  protected readonly emailMessages: FieldMessages = {
    required: 'Informe seu e-mail.',
    email: 'Esse e-mail não parece válido.',
  };

  protected readonly passwordMessages: FieldMessages = {
    required: 'Crie uma senha.',
    minlength: 'A senha precisa ter ao menos 8 caracteres.',
  };

  protected submit(): void {
    this.formError.set(null);

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.submitting.set(true);
    this.auth.register(this.form.getRawValue()).subscribe({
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
    if (status === 409) {
      return 'Já existe uma conta com esse e-mail.';
    }
    return 'Não foi possível criar sua conta agora. Tente novamente em instantes.';
  }
}
