import { ChangeDetectionStrategy, Component } from '@angular/core';

@Component({
  selector: 'app-product-list-page',
  template: `
    <section>
      <p class="eyebrow">Protected route</p>
      <h1>Products</h1>
      <p>HTTP and routing are ready for the product feature implementation.</p>
    </section>
  `,
  styles: `
    section {
      background: #fff;
      border: 1px solid #e2e8f0;
      border-radius: 0.75rem;
      padding: 2rem;
    }

    .eyebrow {
      color: #15803d;
      font-size: 0.75rem;
      font-weight: 700;
      letter-spacing: 0.08em;
      text-transform: uppercase;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ProductListPage {}
