import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Router } from '@angular/router';
import { API_URL } from './api';
import { LoginResponse } from './auth.models';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private http = inject(HttpClient);
  private router = inject(Router);

  login(email: string, password: string) {
    return this.http.post<LoginResponse>(`${API_URL}/auth/login`, { email, password });
  }

  saveSession(response: LoginResponse) {
    localStorage.setItem('token', response.token);
    localStorage.setItem('role', response.role);
    localStorage.setItem('fullName', response.fullName);
    localStorage.setItem('userId', String(response.userId));
  }

  token() {
    return localStorage.getItem('token');
  }

  role() {
    return localStorage.getItem('role');
  }

  fullName() {
    return localStorage.getItem('fullName');
  }

  isLoggedIn() {
    return !!this.token();
  }

  logout() {
    localStorage.clear();
    this.router.navigate(['/login']);
  }
}