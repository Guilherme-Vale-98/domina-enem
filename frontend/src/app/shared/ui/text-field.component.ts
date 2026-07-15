import { Component, computed, input, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';

export type FieldMessages = Record<string, string>;

@Component({
  selector: 'app-text-field',
  imports: [ReactiveFormsModule],
  template: `
    <div class="grid gap-2">
      <label [for]="fieldId()" class="text-sm font-medium text-ink">{{ label() }}</label>

      <div class="relative">
        <input
          [id]="fieldId()"
          [type]="inputType()"
          [formControl]="control()"
          [autocomplete]="autocomplete()"
          [attr.aria-invalid]="isInvalid() ? 'true' : null"
          [attr.aria-describedby]="describedBy()"
          [class.pr-24]="revealable()"
          class="w-full rounded-sm border border-border-strong bg-surface px-3.5 py-3 text-base text-ink transition-colors duration-150 placeholder:text-ink-faint hover:border-ink-faint disabled:cursor-not-allowed disabled:opacity-60 aria-invalid:border-danger"
        />

        @if (revealable()) {
          <button
            type="button"
            (click)="toggleReveal()"
            [attr.aria-pressed]="revealed()"
            class="absolute inset-y-0 right-0 rounded-sm px-3 text-sm font-medium text-ink-muted transition-colors duration-150 hover:text-ink"
          >
            {{ revealed() ? 'Ocultar' : 'Mostrar' }}
          </button>
        }
      </div>

      @if (hint() && !isInvalid()) {
        <p [id]="fieldId() + '-hint'" class="text-sm text-ink-muted">{{ hint() }}</p>
      }

      @if (isInvalid()) {
        <p [id]="fieldId() + '-error'" role="alert" class="text-sm text-danger-ink">{{ errorText() }}</p>
      }
    </div>
  `,
})
export class TextFieldComponent {
  readonly fieldId = input.required<string>();
  readonly label = input.required<string>();
  readonly control = input.required<FormControl<string>>();
  readonly type = input<'text' | 'email' | 'password'>('text');
  readonly autocomplete = input<string>('off');
  readonly hint = input<string | null>(null);
  readonly messages = input<FieldMessages>({});
  readonly revealable = input(false);

  protected readonly revealed = signal(false);

  protected readonly inputType = computed(() =>
    this.revealable() && this.revealed() ? 'text' : this.type(),
  );

  protected toggleReveal(): void {
    this.revealed.update((value) => !value);
  }

  protected isInvalid(): boolean {
    const control = this.control();
    return control.invalid && control.touched;
  }

  protected errorText(): string {
    const errors = this.control().errors;
    if (!errors) {
      return '';
    }
    const key = Object.keys(errors)[0];
    return this.messages()[key] ?? 'Verifique este campo.';
  }

  protected describedBy(): string | null {
    if (this.isInvalid()) {
      return `${this.fieldId()}-error`;
    }
    return this.hint() ? `${this.fieldId()}-hint` : null;
  }
}
