import { Component, input } from '@angular/core';
import { Icon } from './icon';

/**
 * Bandeau affiché sur les pages qui utilisent encore des données de démonstration.
 * Il indique quel microservice doit être branché, sur quel port, et par qui.
 */
@Component({
  selector: 'app-demo-banner',
  imports: [Icon],
  template: `
    <div class="demo-banner" role="note">
      <app-icon name="database" [size]="18" />
      <p>
        Données de démonstration. Cette page sera branchée sur
        <code>{{ service() }}</code> (port {{ port() }}, {{ base() }}) par {{ responsable() }}.
      </p>
    </div>
  `
})
export class DemoBanner {
  readonly service = input.required<string>();
  readonly port = input.required<number>();
  readonly base = input.required<string>();
  readonly responsable = input.required<string>();
}
