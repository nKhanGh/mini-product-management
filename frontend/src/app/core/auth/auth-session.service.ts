import { DOCUMENT } from '@angular/common';
import { inject, Injectable } from '@angular/core';

const ACCESS_TOKEN_KEY = 'accessToken';

@Injectable({ providedIn: 'root' })
export class AuthSessionService {
  private readonly storage = inject(DOCUMENT).defaultView?.localStorage;

  hasAccessToken(): boolean {
    return Boolean(this.storage?.getItem(ACCESS_TOKEN_KEY));
  }
}
