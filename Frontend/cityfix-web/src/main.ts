import { bootstrapApplication } from '@angular/platform-browser';
import { AppComponent } from './app/app.component';
import { appConfig } from './app/app.config';

bootstrapApplication(AppComponent, appConfig).catch(error => {
  console.error(error);
  document.body.textContent = 'Connexion impossible : vérifiez que Keycloak est démarré (http://localhost:8180), puis rechargez la page.';
});
