import { ChangeDetectionStrategy, Component } from '@angular/core';
import { RouterOutlet } from '@angular/router';
import { MedicalDisclaimer } from './shared/medical-disclaimer/medical-disclaimer';

@Component({
  selector: 'app-root',
  imports: [RouterOutlet, MedicalDisclaimer],
  changeDetection: ChangeDetectionStrategy.OnPush,
  templateUrl: './app.html',
  styleUrl: './app.scss',
})
export class App {}
