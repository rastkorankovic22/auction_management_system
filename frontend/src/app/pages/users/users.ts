import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { API_URL } from '../../core/api';
import { AuthService } from '../../core/auth.service';

interface Organizer {
  id: number;
  fullName: string;
  email: string;
  active: boolean;
  activeAuctions: number;
  finishedAuctions: number;
}

@Component({
  selector: 'app-users',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './users.html',
  styleUrl: './users.css'
})
export class Users {
  private http = inject(HttpClient);
  private auth = inject(AuthService);

  fullName = this.auth.fullName();
  organizers = signal<Organizer[]>([]);
  errorMessage = signal('');

  form = new FormGroup({
    fullName: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(100)] }),
    email: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.email] }),
    password: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.minLength(8)] })
  });

  constructor() {
    this.load();
  }

  logout() {
    this.auth.logout();
  }

  submit() {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.errorMessage.set('');
    this.http.post(`${API_URL}/admin/users`, this.form.getRawValue()).subscribe({
      next: () => {
        this.form.reset();
        this.load();
      },
      error: (error: HttpErrorResponse) => {
        this.errorMessage.set(error.error?.message ?? 'Could not create organizer');
      }
    });
  }

  setActive(organizer: Organizer, active: boolean) {
    this.errorMessage.set('');
    this.http.patch(`${API_URL}/admin/users/${organizer.id}/status`, { active }).subscribe({
      next: () => this.load(),
      error: (error: HttpErrorResponse) => {
        this.errorMessage.set(error.error?.message ?? 'Could not update status');
      }
    });
  }

  private load() {
    this.http.get<Organizer[]>(`${API_URL}/admin/users`).subscribe({
      next: (items) => this.organizers.set(items),
      error: () => this.errorMessage.set('Could not load organizers')
    });
  }
}