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
  description?: string | null;
  category: string;
  startTime: string;
  endTime: string;
  status: 'DRAFT' | 'ACTIVE' | 'CLOSED' | 'CANCELLED';
  organizerId: number;
  organizerName: string;
}

interface OrganizerStat {
  organizerId: number;
  organizerName: string;
  totalAuctions: number;
  closedAuctions: number;
  soldItems: number;
  unsoldItems: number;
  revenue: number;
}

interface AdminStats {
  heldAuctions: number;
  soldItems: number;
  unsoldItems: number;
  totalRevenue: number;
  byOrganizer: OrganizerStat[];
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
  stats = signal<AdminStats>({
    heldAuctions: 0,
    soldItems: 0,
    unsoldItems: 0,
    totalRevenue: 0,
    byOrganizer: []
  });
  errorMessage = signal('');
  editingId = signal<number | null>(null);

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

  startEdit(auction: AuctionSummary) {
    this.errorMessage.set('');
    this.editingId.set(auction.id);
    this.form.setValue({
      title: auction.title,
      category: auction.category,
      description: auction.description ?? '',
      startTime: this.toInputDateTime(auction.startTime),
      endTime: this.toInputDateTime(auction.endTime),
      organizerId: auction.organizerId
    });
  }

  cancelEdit() {
    this.editingId.set(null);
    this.form.reset({
      title: '',
      category: '',
      description: '',
      startTime: '',
      endTime: '',
      organizerId: null
    });
  }

  save() {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.errorMessage.set('');
    const raw = this.form.getRawValue();
    const payload = {
      title: raw.title,
      category: raw.category,
      description: raw.description || null,
      startTime: this.normalizeDateTime(raw.startTime),
      endTime: this.normalizeDateTime(raw.endTime),
      organizerId: Number(raw.organizerId)
    };

    const currentEditId = this.editingId();
    const request$ = currentEditId
      ? this.http.put(`${API_URL}/admin/auctions/${currentEditId}`, payload)
      : this.http.post(`${API_URL}/admin/auctions`, payload);

    request$.subscribe({
      next: () => {
        this.cancelEdit();
        this.loadAuctions();
        this.loadStats();
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage.set(err.error?.message ?? 'Could not save auction');
      }
    });
  }

  cancelAuction(id: number) {
    this.errorMessage.set('');
    this.http.patch(`${API_URL}/admin/auctions/${id}/cancel`, {}).subscribe({
      next: () => {
        if (this.editingId() === id) {
          this.cancelEdit();
        }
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
        if (this.editingId() === id) {
          this.cancelEdit();
        }
        this.loadAuctions();
        this.loadStats();
      },
      error: (err: HttpErrorResponse) => {
        this.errorMessage.set(err.error?.message ?? 'Could not delete auction');
      }
    });
  }

  private toInputDateTime(value: string) {
    return value ? value.slice(0, 16) : '';
  }

  private normalizeDateTime(value: string) {
    return value.length === 16 ? `${value}:00` : value;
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
      next: (list) => this.organizers.set(list),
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