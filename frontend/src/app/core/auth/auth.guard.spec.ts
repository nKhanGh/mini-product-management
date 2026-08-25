import { TestBed } from '@angular/core/testing';
import { provideRouter, Router } from '@angular/router';

import { AuthSessionService } from './auth-session.service';
import { authGuard } from './auth.guard';

describe('authGuard', () => {
  const session = {
    hasAccessToken: vi.fn(),
  };

  beforeEach(() => {
    session.hasAccessToken.mockReset();

    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: AuthSessionService, useValue: session }],
    });
  });

  it('allows navigation when an access token exists', () => {
    session.hasAccessToken.mockReturnValue(true);

    const result = TestBed.runInInjectionContext(() =>
      authGuard({} as never, { url: '/products' } as never),
    );

    expect(result).toBe(true);
  });

  it('redirects unauthenticated users to login with a return URL', () => {
    session.hasAccessToken.mockReturnValue(false);

    const result = TestBed.runInInjectionContext(() =>
      authGuard({} as never, { url: '/products' } as never),
    );
    const serializedUrl = TestBed.inject(Router).serializeUrl(result as never);

    expect(serializedUrl).toBe('/login?returnUrl=%2Fproducts');
  });
});
