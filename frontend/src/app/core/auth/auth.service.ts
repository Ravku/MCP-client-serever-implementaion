import { Injectable } from '@angular/core';
import Keycloak from 'keycloak-js';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly keycloak = new Keycloak({
    url: 'http://localhost:8081',
    realm: 'careassist',
    clientId: 'careassist-ui',
  });

  loggedIn = false;
  username = 'Clinician';

  get token(): string | undefined {
    return this.keycloak.token;
  }

  async initialize(): Promise<void> {
    this.loggedIn = await this.keycloak.init({ onLoad: 'check-sso', pkceMethod: 'S256' });
    this.username = this.keycloak.tokenParsed?.['preferred_username'] || 'Clinician';
  }

  login(): void {
    if (this.loggedIn) {
      void this.keycloak.logout({ redirectUri: location.origin });
      return;
    }

    void this.keycloak.login({ redirectUri: location.origin });
  }
}
