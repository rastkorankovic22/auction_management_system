import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { API_URL } from '../../core/api';
import { AuthService } from '../../core/auth.service';

interface OrganizerOption {
  id: number;
  fullName: string;
  active: boolean;
}

interface AuctionSummary {
  id: number;
  title: string;
  category: string;
  startTime: string;
  endTime: string;
  status: 'DRAFT' | 'ACTIVE' | 'CLOSED' | 'CANCELLED';
  organizerId: number;
  organizerName: string;
}

interface AdminStats {
  heldAuctions: number;
  soldItems: number;
  totalRevenue: number;
}

@Component({
  selector: 'app-admin-home',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './admin-home.html',
  styleUrl: './admin-home.css'
})
export class AdminHome {
  private http = inject(HttpClient);
  private auth = inject(AuthService);

  fullName = this.auth.fullName();
  auctions = signal<AuctionSummary[]>([]);
  organizers = signal<OrganizerOption[]>([]);
  stats = signal<AdminStats>({ heldAuctions: 0, soldItems: 0, totalRevenue: 0 });
  errorMessage = signal('');

  selectedStatus = signal('');
  selectedOrganizerId = signal('');

  form = new FormGroup({
    title: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(150)] }),
    category: new FormControl('', { nonNullable: true, validators: [Validators.required, Validators.maxLength(80)] }),
    description: new FormControl('', { nonNullable: true }),
    startTime: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    endTime: new FormControl('', { nonNullable: true, validators: [Validators.required] }),
    organizerId: new FormControl<number | null>(null, { validators: [Validators.required] })
  });

  constructor() {
    this.loadOrganizers();
    this.loadStats();
    this.loadAuctions();
  }

  logout() {
    this.auth.logout();
  }

  onStatusFilter(value: string) {
    this.selectedStatus.set(value);
    this.loadAuctions();
  }

  onOrganizerFilter(value: string) {
    this.selectedOrganizerId.set(value);
    this.loadAuctions();
  }

  create() {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.errorMessage.set('');
    const raw = this.form.getRawValue();
    this.http.post(`${API_URL}/admin/auctions`, {
      ...raw,
      organizerId: Number(raw.organizerId)
    }).subscribe({
      next: () => {
        this.form.reset({
          title: '',
          category: '',
          description: '',
          startTime: '',
          endTime: '',
          organizerId: null
        });
        this.loadAuctions();
        this.loadStats();
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage.set(err.error?.message ?? 'Could not create auction');
      }
    });
  }

  cancel(id: number) {
    this.errorMessage.set('');
    this.http.patch(`${API_URL}/admin/auctions/${id}/cancel`, {}).subscribe({
      next: () => {
        this.loadAuctions();
        this.loadStats();
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage.set(err.error?.message ?? 'Could not cancel auction');
      }
    });
  }

  remove(id: number) {
    this.errorMessage.set('');
    this.http.delete(`${API_URL}/admin/auctions/${id}`).subscribe({
      next: () => {
        this.loadAuctions();
        this.loadStats();
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage.set(err.error?.message ?? 'Could not delete auction');
      }
    });
  }

  private loadAuctions() {
    const params = new URLSearchParams();
    if (this.selectedStatus()) {
      params.set('status', this.selectedStatus());
    }
    if (this.selectedOrganizerId()) {
      params.set('organizerId', this.selectedOrganizerId());
    }
    const query = params.toString();
    const url = `${API_URL}/admin/auctions${query ? `?${query}` : ''}`;

    this.http.get<AuctionSummary[]>(url).subscribe({
      next: (data) => this.auctions.set(data),
      error: () => this.errorMessage.set('Could not load auctions')
    });
  }

  private loadOrganizers() {
    this.http.get<OrganizerOption[]>(`${API_URL}/admin/users`).subscribe({
      next: (list) => this.organizers.set(list.filter(u => u.active)),
      error: () => {}
    });
  }

  private loadStats() {
    this.http.get<AdminStats>(`${API_URL}/admin/stats`).subscribe({
      next: (data) => this.stats.set(data),
      error: () => {}
    });
  }
}