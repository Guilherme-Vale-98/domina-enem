import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { AuthSession, Credentials, RegisterPayload } from './auth.models';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly base = '/bff/api/auth';

  login(credentials: Credentials): Observable<AuthSession> {
    return this.http.post<AuthSession>(`${this.base}/login`, credentials);
  }

  register(payload: RegisterPayload): Observable<AuthSession> {
    return this.http.post<AuthSession>(`${this.base}/register`, payload);
  }
}
