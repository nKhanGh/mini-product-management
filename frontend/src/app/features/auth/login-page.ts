import { ChangeDetectionStrategy, Component } from '@angular/core';

@Component({
  selector: 'app-login-page',
  template: `
    <section>
      <p class="eyebrow">Authentication</p>
      <h1>Login</h1>
      <p>The login form will be implemented in the next frontend task.</p>
    </section>
  `,
  styles: `
    section {
      background: #fff;
      border: 1px solid #e2e8f0;
      border-radius: 0.75rem;
      max-width: 32rem;
      padding: 2rem;
    }

    .eyebrow {
      color: #2563eb;
      font-size: 0.75rem;
      font-weight: 700;
      letter-spacing: 0.08em;
      text-transform: uppercase;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LoginPage {}
